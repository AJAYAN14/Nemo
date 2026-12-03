package com.jian.nemo.core.data.sync

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.jian.nemo.core.common.di.ApplicationScope
import com.jian.nemo.core.common.util.DateTimeUtils
import com.jian.nemo.core.data.local.NemoDatabase
import com.jian.nemo.core.data.local.dao.GrammarDao
import com.jian.nemo.core.data.local.dao.GrammarStudyStateDao
import com.jian.nemo.core.data.local.dao.StudyRecordDao
import com.jian.nemo.core.data.local.dao.StudyRecordShardDao
import com.jian.nemo.core.data.local.dao.SyncOutboxDao
import com.jian.nemo.core.data.local.dao.WordDao
import com.jian.nemo.core.data.local.dao.WordStudyStateDao
import com.jian.nemo.core.data.local.entity.GrammarStudyStateEntity
import com.jian.nemo.core.data.local.entity.StudyRecordEntity
import com.jian.nemo.core.data.local.entity.StudyRecordShardEntity
import com.jian.nemo.core.data.local.entity.SyncOutboxEntity
import com.jian.nemo.core.data.local.entity.WordStudyStateEntity
import com.jian.nemo.core.data.mapper.GrammarMapper.toDomainModel
import com.jian.nemo.core.data.mapper.WordMapper
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.repository.DictionarySyncStatus
import com.jian.nemo.core.domain.sync.InitialSyncStatus
import com.jian.nemo.core.domain.sync.RealtimeSyncController
import com.jian.nemo.core.domain.sync.RemoteStudyStateChange
import com.jian.nemo.core.domain.sync.SyncEventBus
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min

@Singleton
class RealtimeSyncEngine @Inject constructor(
    private val supabase: SupabaseClient,
    private val database: NemoDatabase,
    private val wordDao: WordDao,
    private val grammarDao: GrammarDao,
    private val wordStudyStateDao: WordStudyStateDao,
    private val grammarStudyStateDao: GrammarStudyStateDao,
    private val studyRecordDao: StudyRecordDao,
    private val studyRecordShardDao: StudyRecordShardDao,
    private val syncOutboxDao: SyncOutboxDao,
    private val metadataStore: SyncMetadataStore,
    private val dictionarySyncManager: DictionarySyncManager,
    private val syncEventBus: SyncEventBus,
    @ApplicationContext private val context: Context,
    @ApplicationScope private val externalScope: CoroutineScope
) : RealtimeSyncController {

    private val syncMutex = Mutex()
    private val pushMutex = Mutex()
    private val channelMutex = Mutex()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val clockHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var activeUserId: String? = null

    @Volatile
    private var activeChannel: RealtimeChannel? = null

    private var channelCollectorJobs: MutableList<Job> = mutableListOf()
    private var debouncePushJob: Job? = null
    private var disconnectJob: Job? = null
    private var sessionJob: Job? = null
    private var syncJob: Job? = null

    @Volatile
    private var isStarted = false

    @Volatile
    private var phaseACompletedUserId: String? = null

    @Volatile
    private var phaseBCompletedUserId: String? = null

    private val _initialSyncStatus = MutableStateFlow(InitialSyncStatus.Idle)
    override val initialSyncStatusFlow: StateFlow<InitialSyncStatus> = _initialSyncStatus.asStateFlow()

    override suspend fun isInitialSyncCompletedForCurrentUser(): Boolean {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return true
        return phaseBCompletedUserId == userId || metadataStore.getInitialMigratedUserId() == userId
    }

    override fun retryInitialSync() {
        val userId = supabase.auth.currentUserOrNull()?.id
        if (userId != null) {
            activeUserId = userId
            launchSyncPipeline(userId)
        } else {
            externalScope.launch(Dispatchers.IO) {
                if (!dictionarySyncManager.isDictionaryReady()) {
                    dictionarySyncManager.performDictionarySync(forceIncremental = true)
                }
            }
        }
    }

    fun startObservingSession() {
        if (isStarted) return
        isStarted = true
        sessionJob = externalScope.launch(Dispatchers.IO) {
            supabase.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val userId = supabase.auth.currentUserOrNull()?.id ?: return@collect
                        val switched = activeUserId != null && activeUserId != userId
                        activeUserId = userId
                        if (switched) {
                            phaseACompletedUserId = null
                            phaseBCompletedUserId = null
                            _initialSyncStatus.value = InitialSyncStatus.Idle
                            closeChannelInternal()
                        }
                        launchSyncPipeline(userId)
                    }

                    is SessionStatus.NotAuthenticated -> {
                        activeUserId = null
                        phaseACompletedUserId = null
                        phaseBCompletedUserId = null
                        _initialSyncStatus.value = InitialSyncStatus.Idle
                        closeChannelInternal()
                    }

                    else -> Unit
                }
            }
        }
    }

    override suspend fun onForeground() {
        disconnectJob?.cancel()
        disconnectJob = null
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        activeUserId = userId
        launchSyncPipeline(userId)
    }

    override fun onBackground() {
        val userId = activeUserId ?: return
        externalScope.launch(Dispatchers.IO) {
            runCatching { flushOutbox(userId) }
        }
        disconnectJob?.cancel()
        disconnectJob = externalScope.launch(Dispatchers.IO) {
            delay(BACKGROUND_DISCONNECT_DELAY_MS)
            closeChannelInternal()
        }
    }

    override suspend fun enqueueFullReconcile(forceOverwriteShards: Boolean) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        withContext(Dispatchers.IO) {
            if (!waitUntilDictionaryReady()) return@withContext
            syncMutex.withLock {
                reconcileAllLocalAndRemote(userId, forceOverwriteShards)
                metadataStore.setInitialMigratedUserId(userId)
                phaseACompletedUserId = userId
                phaseBCompletedUserId = userId
                _initialSyncStatus.value = InitialSyncStatus.Ready
            }
            flushOutbox(userId)
        }
    }

    override suspend fun stopAndClearOnLogout() {
        withContext(Dispatchers.IO) {
            debouncePushJob?.cancel()
            disconnectJob?.cancel()
            syncJob?.cancel()
            activeUserId = null
            phaseACompletedUserId = null
            phaseBCompletedUserId = null
            _initialSyncStatus.value = InitialSyncStatus.Idle
            closeChannelInternal()
            syncMutex.withLock {
                pushMutex.withLock {
                    syncOutboxDao.clearAll()
                    studyRecordShardDao.clearAll()
                    metadataStore.clearSyncCursors()
                }
            }
            runCatching {
                WorkManager.getInstance(context).cancelUniqueWork(RETRY_WORK_NAME)
            }
        }
    }

    suspend fun enqueueWordState(entity: WordStudyStateEntity) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        val rawId = wordDao.getRawIdByIdSync(entity.wordId) ?: return
        val deviceId = metadataStore.getOrCreateDeviceId()
        val dto = entity.toRemoteDto(userId, rawId, deviceId)
        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "word:$rawId",
                entityType = SyncEntityTypes.WORD_STATE,
                payloadJson = json.encodeToString(dto),
                clientTimestamp = entity.lastModifiedTime
            )
        )
        triggerDebouncedPush()
    }

    suspend fun enqueueWordStatesBatch(entities: List<WordStudyStateEntity>) {
        if (entities.isEmpty()) return
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        val deviceId = metadataStore.getOrCreateDeviceId()
        val rawIdMap = wordDao.getAllWordsSync().associate { it.id to it.rawId }
        val outboxItems = entities.mapNotNull { state ->
            val rawId = rawIdMap[state.wordId] ?: return@mapNotNull null
            val dto = state.toRemoteDto(userId, rawId, deviceId)
            SyncOutboxEntity(
                entityKey = "word:$rawId",
                entityType = SyncEntityTypes.WORD_STATE,
                payloadJson = json.encodeToString(dto),
                clientTimestamp = state.lastModifiedTime
            )
        }
        if (outboxItems.isNotEmpty()) {
            outboxItems.chunked(OUTBOX_WRITE_CHUNK).forEach { chunk ->
                syncOutboxDao.upsertAll(chunk)
            }
            triggerDebouncedPush()
        }
    }

    suspend fun enqueueGrammarState(entity: GrammarStudyStateEntity) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        val rawId = grammarDao.getRawIdByIdSync(entity.grammarId) ?: return
        val deviceId = metadataStore.getOrCreateDeviceId()
        val dto = entity.toRemoteDto(userId, rawId, deviceId)
        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "grammar:$rawId",
                entityType = SyncEntityTypes.GRAMMAR_STATE,
                payloadJson = json.encodeToString(dto),
                clientTimestamp = entity.lastModifiedTime
            )
        )
        triggerDebouncedPush()
    }

    suspend fun enqueueGrammarStatesBatch(entities: List<GrammarStudyStateEntity>) {
        if (entities.isEmpty()) return
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        val deviceId = metadataStore.getOrCreateDeviceId()
        val rawIdMap = grammarDao.getAllGrammarsSync().associate { it.id to it.rawId }
        val outboxItems = entities.mapNotNull { state ->
            val rawId = rawIdMap[state.grammarId] ?: return@mapNotNull null
            val dto = state.toRemoteDto(userId, rawId, deviceId)
            SyncOutboxEntity(
                entityKey = "grammar:$rawId",
                entityType = SyncEntityTypes.GRAMMAR_STATE,
                payloadJson = json.encodeToString(dto),
                clientTimestamp = state.lastModifiedTime
            )
        }
        if (outboxItems.isNotEmpty()) {
            outboxItems.chunked(OUTBOX_WRITE_CHUNK).forEach { chunk ->
                syncOutboxDao.upsertAll(chunk)
            }
            triggerDebouncedPush()
        }
    }

    suspend fun enqueueStudyShard(shard: StudyRecordShardEntity) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        val deviceId = metadataStore.getOrCreateDeviceId()
        val dto = shard.toRemoteDto(userId, deviceId)
        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "shard:${shard.date}:${shard.deviceId}",
                entityType = SyncEntityTypes.STUDY_SHARD,
                payloadJson = json.encodeToString(dto),
                clientTimestamp = shard.lastModifiedTime
            )
        )
        triggerDebouncedPush()
    }

    override suspend fun enqueueResetProgress() {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        val deviceId = metadataStore.getOrCreateDeviceId()
        val nextEpoch = metadataStore.getResetEpoch() + 1L
        val now = DateTimeUtils.getCurrentCompensatedMillis()
        metadataStore.setResetEpoch(nextEpoch)

        syncMutex.withLock {
            studyRecordShardDao.clearAll()
            syncOutboxDao.clearAll()
            val metaDto = RemoteSyncMetaDto(
                userId = userId,
                resetEpoch = nextEpoch,
                sourceDeviceId = deviceId
            )
            syncOutboxDao.upsert(
                SyncOutboxEntity(
                    entityKey = "meta:reset",
                    entityType = SyncEntityTypes.SYNC_META,
                    payloadJson = json.encodeToString(metaDto),
                    clientTimestamp = now
                )
            )
        }
        triggerDebouncedPush()
    }

    suspend fun enqueueLearningSession(
        mode: String,
        ids: List<Int>,
        currentIndex: Int,
        level: String,
        sessionDate: Long,
        steps: Map<Int, Int>,
        waitingUntil: Long,
        isAnswerShown: Boolean,
        isCleared: Boolean,
        lastModifiedTime: Long
    ) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        val deviceId = metadataStore.getOrCreateDeviceId()

        val idToRawMap = if (mode == "word") {
            wordDao.getAllWordsSync().associate { it.id to it.rawId }
        } else {
            grammarDao.getAllGrammarsSync().associate { it.id to it.rawId }
        }

        val rawIds = if (isCleared) emptyList() else ids.mapNotNull { idToRawMap[it] }
        val rawSteps = if (isCleared) {
            emptyMap()
        } else {
            steps.entries.mapNotNull { (id, step) ->
                val raw = idToRawMap[id] ?: return@mapNotNull null
                raw to step
            }.toMap()
        }

        val dto = RemoteLearningSessionDto(
            userId = userId,
            mode = mode,
            itemRawIds = rawIds,
            currentIndex = if (isCleared) 0 else currentIndex.coerceAtLeast(0),
            level = level,
            sessionDate = sessionDate,
            stepsJson = json.encodeToString(rawSteps),
            waitingUntil = if (isCleared) 0L else waitingUntil,
            isAnswerShown = if (isCleared) false else isAnswerShown,
            isCleared = isCleared,
            lastModifiedTime = lastModifiedTime,
            sourceDeviceId = deviceId
        )

        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "session:$mode",
                entityType = SyncEntityTypes.LEARNING_SESSION,
                payloadJson = json.encodeToString(dto),
                clientTimestamp = lastModifiedTime
            )
        )
        triggerDebouncedPush()
    }

    suspend fun enqueueLearningPreferences(snapshot: LearningPreferencesSnapshot) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        val deviceId = metadataStore.getOrCreateDeviceId()
        val dto = snapshot.toRemoteDto(userId, deviceId)
        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "prefs:learning",
                entityType = SyncEntityTypes.LEARNING_PREFERENCES,
                payloadJson = json.encodeToString(dto),
                clientTimestamp = dto.lastModifiedTime
            )
        )
        triggerDebouncedPush()
    }

    suspend fun getLocalDeviceId(): String = metadataStore.getOrCreateDeviceId()

    suspend fun getCurrentResetEpoch(): Long = metadataStore.getResetEpoch()

    suspend fun flushPendingOutbox(): Boolean {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return true
        return flushOutbox(userId)
    }

    private fun triggerDebouncedPush() {
        debouncePushJob?.cancel()
        debouncePushJob = externalScope.launch(Dispatchers.IO) {
            delay(PUSH_DEBOUNCE_MS)
            val userId = supabase.auth.currentUserOrNull()?.id ?: return@launch
            val allSucceeded = flushOutbox(userId)
            if (!allSucceeded) {
                scheduleRetryWorker()
            }
        }
    }

    private fun launchSyncPipeline(userId: String) {
        syncJob?.cancel()
        syncJob = externalScope.launch(Dispatchers.IO) {
            try {
                val alreadyMigrated = metadataStore.getInitialMigratedUserId() == userId
                if (alreadyMigrated) {
                    phaseACompletedUserId = userId
                    phaseBCompletedUserId = userId
                    _initialSyncStatus.value = InitialSyncStatus.Ready
                } else {
                    _initialSyncStatus.value = InitialSyncStatus.Syncing
                }

                calibrateServerClockOffset()
                if (activeUserId != userId) return@launch

                // 阶段 A：不依赖词库的同步数据（重置纪元、学习偏好、每日分片），登录后立刻恢复
                syncMutex.withLock {
                    if (!alreadyMigrated) {
                        reconcileNonDictionaryData(userId)
                    } else {
                        pullDeltaNonDictionaryData(userId)
                    }
                    phaseACompletedUserId = userId
                }

                // 若词库尚未就绪，主动触发一次词库同步并在失败时标记失败状态
                if (!dictionarySyncManager.isDictionaryReady()) {
                    dictionarySyncManager.performDictionarySync(forceIncremental = true)
                    if (!dictionarySyncManager.isDictionaryReady()) {
                        if (dictionarySyncManager.syncStatusFlow.value == DictionarySyncStatus.Failed) {
                            if (!alreadyMigrated) {
                                _initialSyncStatus.value = InitialSyncStatus.Failed
                            }
                            scheduleRetryWorker()
                            return@launch
                        }
                        if (!waitUntilDictionaryReady()) {
                            if (!alreadyMigrated) {
                                _initialSyncStatus.value = InitialSyncStatus.Failed
                            }
                            return@launch
                        }
                    }
                }
                if (activeUserId != userId) return@launch

                // 阶段 B：依赖词库 raw_id 映射的同步数据（单词进度、语法进度、学习会话）
                syncMutex.withLock {
                    if (metadataStore.getInitialMigratedUserId() != userId) {
                        val hasUnmatched = reconcileDictionaryDependentData(userId)
                        if (hasUnmatched) {
                            // 尝试增量拉取一次词库后再重试一次未匹配项
                            dictionarySyncManager.performDictionarySync(forceIncremental = true)
                            reconcileDictionaryDependentData(userId)
                        }
                        metadataStore.setInitialMigratedUserId(userId)
                    } else {
                        pullDeltaDictionaryDependentData(userId)
                    }
                    phaseBCompletedUserId = userId
                    _initialSyncStatus.value = InitialSyncStatus.Ready
                }

                flushOutbox(userId)
                ensureRealtimeSubscribed(userId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "同步管线执行失败: ${e.message}", e)
                if (phaseBCompletedUserId != userId && metadataStore.getInitialMigratedUserId() != userId) {
                    _initialSyncStatus.value = InitialSyncStatus.Failed
                }
                scheduleRetryWorker()
            }
        }
    }

    private suspend fun waitUntilDictionaryReady(): Boolean {
        if (dictionarySyncManager.isDictionaryReady()) return true
        return runCatching {
            dictionarySyncManager.isDictionaryReadyFlow.first { it }
        }.getOrDefault(false)
    }

    private suspend fun ensureRealtimeSubscribed(userId: String) {
        channelMutex.withLock {
            if (activeUserId != userId) return
            val existing = activeChannel
            if (existing != null && existing.status.value == RealtimeChannel.Status.SUBSCRIBED) {
                return
            }
            closeChannelLocked()

            val channel = supabase.realtime.channel("nemo-sync-$userId")
            val wordFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = TABLE_WORD_STATES
            }
            val grammarFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = TABLE_GRAMMAR_STATES
            }
            val shardFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = TABLE_STUDY_SHARDS
            }
            val metaFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = TABLE_SYNC_META
            }
            val sessionFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = TABLE_LEARNING_SESSIONS
            }
            val prefsFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = TABLE_LEARNING_PREFERENCES
            }

            channelCollectorJobs += wordFlow.onEach { action ->
                handleWordRealtimeAction(action)
            }.launchIn(externalScope)

            channelCollectorJobs += grammarFlow.onEach { action ->
                handleGrammarRealtimeAction(action)
            }.launchIn(externalScope)

            channelCollectorJobs += shardFlow.onEach { action ->
                handleShardRealtimeAction(action)
            }.launchIn(externalScope)

            channelCollectorJobs += metaFlow.onEach { action ->
                handleMetaRealtimeAction(action)
            }.launchIn(externalScope)

            channelCollectorJobs += sessionFlow.onEach { action ->
                handleSessionRealtimeAction(action)
            }.launchIn(externalScope)

            channelCollectorJobs += prefsFlow.onEach { action ->
                handleLearningPreferencesRealtimeAction(action)
            }.launchIn(externalScope)

            channelCollectorJobs += channel.status.onEach { status ->
                if (status == RealtimeChannel.Status.SUBSCRIBED && activeUserId == userId) {
                    externalScope.launch(Dispatchers.IO) {
                        runCatching {
                            syncMutex.withLock { pullDeltaInternal(userId) }
                            flushOutbox(userId)
                        }
                    }
                }
            }.launchIn(externalScope)

            activeChannel = channel
            channel.subscribe()
        }
    }

    private suspend fun closeChannelInternal() {
        channelMutex.withLock {
            closeChannelLocked()
        }
    }

    private suspend fun closeChannelLocked() {
        channelCollectorJobs.forEach { it.cancel() }
        channelCollectorJobs.clear()
        val ch = activeChannel
        activeChannel = null
        if (ch != null) {
            runCatching { supabase.realtime.removeChannel(ch) }
        }
    }

    private suspend fun handleWordRealtimeAction(action: PostgresAction) {
        val dto = when (action) {
            is PostgresAction.Insert -> runCatching { action.decodeRecord<RemoteWordStudyStateDto>() }.getOrNull()
            is PostgresAction.Update -> runCatching { action.decodeRecord<RemoteWordStudyStateDto>() }.getOrNull()
            else -> null
        } ?: return

        val localDeviceId = metadataStore.getOrCreateDeviceId()
        if (dto.sourceDeviceId == localDeviceId) return

        syncMutex.withLock {
            val result = applyRemoteWordStates(listOf(dto))
            if (result.unmatchedCount == 0) {
                dto.updatedAt?.let { advanceWordCursor(it) }
            }
            result.events.forEach { syncEventBus.emit(it) }
        }
    }

    private suspend fun handleGrammarRealtimeAction(action: PostgresAction) {
        val dto = when (action) {
            is PostgresAction.Insert -> runCatching { action.decodeRecord<RemoteGrammarStudyStateDto>() }.getOrNull()
            is PostgresAction.Update -> runCatching { action.decodeRecord<RemoteGrammarStudyStateDto>() }.getOrNull()
            else -> null
        } ?: return

        val localDeviceId = metadataStore.getOrCreateDeviceId()
        if (dto.sourceDeviceId == localDeviceId) return

        syncMutex.withLock {
            val result = applyRemoteGrammarStates(listOf(dto))
            if (result.unmatchedCount == 0) {
                dto.updatedAt?.let { advanceGrammarCursor(it) }
            }
            result.events.forEach { syncEventBus.emit(it) }
        }
    }

    private suspend fun handleShardRealtimeAction(action: PostgresAction) {
        val dto = when (action) {
            is PostgresAction.Insert -> runCatching { action.decodeRecord<RemoteStudyRecordShardDto>() }.getOrNull()
            is PostgresAction.Update -> runCatching { action.decodeRecord<RemoteStudyRecordShardDto>() }.getOrNull()
            else -> null
        } ?: return

        val localDeviceId = metadataStore.getOrCreateDeviceId()
        if (dto.sourceDeviceId == localDeviceId) return

        syncMutex.withLock {
            applyRemoteStudyShards(listOf(dto))
            dto.updatedAt?.let { advanceShardCursor(it) }
        }
    }

    private suspend fun handleMetaRealtimeAction(action: PostgresAction) {
        val dto = when (action) {
            is PostgresAction.Insert -> runCatching { action.decodeRecord<RemoteSyncMetaDto>() }.getOrNull()
            is PostgresAction.Update -> runCatching { action.decodeRecord<RemoteSyncMetaDto>() }.getOrNull()
            else -> null
        } ?: return

        val localDeviceId = metadataStore.getOrCreateDeviceId()
        if (dto.sourceDeviceId == localDeviceId) return

        syncMutex.withLock {
            applyRemoteSyncMeta(dto)
        }
    }

    private suspend fun handleSessionRealtimeAction(action: PostgresAction) {
        val dto = when (action) {
            is PostgresAction.Insert -> runCatching { action.decodeRecord<RemoteLearningSessionDto>() }.getOrNull()
            is PostgresAction.Update -> runCatching { action.decodeRecord<RemoteLearningSessionDto>() }.getOrNull()
            else -> null
        } ?: return

        val localDeviceId = metadataStore.getOrCreateDeviceId()
        if (dto.sourceDeviceId == localDeviceId) return

        syncMutex.withLock {
            val events = applyRemoteLearningSessions(listOf(dto))
            dto.updatedAt?.let { advanceSessionCursor(it) }
            events.forEach { syncEventBus.emit(it) }
        }
    }

    private suspend fun handleLearningPreferencesRealtimeAction(action: PostgresAction) {
        val dto = when (action) {
            is PostgresAction.Insert -> runCatching { action.decodeRecord<RemoteLearningPreferencesDto>() }.getOrNull()
            is PostgresAction.Update -> runCatching { action.decodeRecord<RemoteLearningPreferencesDto>() }.getOrNull()
            else -> null
        } ?: return

        val localDeviceId = metadataStore.getOrCreateDeviceId()
        if (dto.sourceDeviceId == localDeviceId) return

        syncMutex.withLock {
            applyRemoteLearningPreferences(dto)
        }
    }

    private suspend fun reconcileAllLocalAndRemote(
        userId: String,
        forceOverwriteShards: Boolean = false
    ) {
        reconcileNonDictionaryData(userId, forceOverwriteShards)
        reconcileDictionaryDependentData(userId)
    }

    private suspend fun reconcileNonDictionaryData(
        userId: String,
        forceOverwriteShards: Boolean = false
    ) {
        val remoteMeta = fetchRemoteSyncMeta(userId)
        if (remoteMeta != null) {
            applyRemoteSyncMeta(remoteMeta)
        }

        val remotePrefs = fetchRemoteLearningPreferences(userId)
        if (remotePrefs != null) {
            applyRemoteLearningPreferences(remotePrefs)
        }

        val remoteShards = fetchAllRemoteStudyShards(userId)
        applyRemoteStudyShards(remoteShards)
        remoteShards.maxOfOrNull { it.updatedAt ?: "" }?.takeIf { it.isNotBlank() }?.let { advanceShardCursor(it) }

        reconcileLocalStudyRecordsWithRemoteShards(userId, remoteShards, forceOverwriteShards)

        val localPrefs = metadataStore.readLocalLearningPreferences()
        if (SyncMergeRules.shouldInitializeRemoteLearningPreferences(remotePrefs)) {
            val initialized = if (localPrefs.lastModifiedTime <= 0L) {
                val now = DateTimeUtils.getCurrentCompensatedMillis()
                metadataStore.setLocalLearningPreferencesModifiedTime(now)
                localPrefs.copy(lastModifiedTime = now)
            } else {
                localPrefs
            }
            enqueueLearningPreferences(initialized)
        } else if (remotePrefs != null && localPrefs.lastModifiedTime > remotePrefs.lastModifiedTime) {
            enqueueLearningPreferences(localPrefs)
        }
    }

    private suspend fun reconcileDictionaryDependentData(userId: String): Boolean {
        val remoteWords = fetchAllRemoteWordStates(userId)
        val remoteGrammars = fetchAllRemoteGrammarStates(userId)
        val remoteSessions = fetchAllRemoteLearningSessions(userId)

        val wordResult = applyRemoteWordStates(remoteWords)
        val grammarResult = applyRemoteGrammarStates(remoteGrammars)
        val sessionEvents = applyRemoteLearningSessions(remoteSessions)

        if (wordResult.unmatchedCount == 0) {
            remoteWords.maxOfOrNull { it.updatedAt ?: "" }?.takeIf { it.isNotBlank() }?.let { advanceWordCursor(it) }
        } else {
            Log.w(TAG, "发现 ${wordResult.unmatchedCount} 条远端单词进度未匹配到本地词库，暂缓推进游标")
        }
        if (grammarResult.unmatchedCount == 0) {
            remoteGrammars.maxOfOrNull { it.updatedAt ?: "" }?.takeIf { it.isNotBlank() }?.let { advanceGrammarCursor(it) }
        } else {
            Log.w(TAG, "发现 ${grammarResult.unmatchedCount} 条远端语法进度未匹配到本地词库，暂缓推进游标")
        }
        remoteSessions.maxOfOrNull { it.updatedAt ?: "" }?.takeIf { it.isNotBlank() }?.let { advanceSessionCursor(it) }

        val remoteWordByRawId = remoteWords.associateBy { it.wordRawId }
        val wordRawMap = wordDao.getAllWordsSync().associate { it.id to it.rawId }
        val localWordsToPush = wordStudyStateDao.getAllSync().filter { local ->
            val rawId = wordRawMap[local.wordId] ?: return@filter false
            val remote = remoteWordByRawId[rawId]
            remote == null || local.lastModifiedTime > remote.lastModifiedTime
        }
        if (localWordsToPush.isNotEmpty()) {
            enqueueWordStatesBatch(localWordsToPush)
        }

        val remoteGrammarByRawId = remoteGrammars.associateBy { it.grammarRawId }
        val grammarRawMap = grammarDao.getAllGrammarsSync().associate { it.id to it.rawId }
        val localGrammarsToPush = grammarStudyStateDao.getAllSync().filter { local ->
            val rawId = grammarRawMap[local.grammarId] ?: return@filter false
            val remote = remoteGrammarByRawId[rawId]
            remote == null || local.lastModifiedTime > remote.lastModifiedTime
        }
        if (localGrammarsToPush.isNotEmpty()) {
            enqueueGrammarStatesBatch(localGrammarsToPush)
        }

        val remoteSessionByMode = remoteSessions.associateBy { it.mode }
        for (mode in listOf("word", "grammar")) {
            val localSnap = metadataStore.readLocalSessionSnapshot(mode) ?: continue
            val remote = remoteSessionByMode[mode]
            if (remote == null || localSnap.lastModifiedTime > remote.lastModifiedTime) {
                enqueueLearningSession(
                    mode = localSnap.mode,
                    ids = localSnap.ids,
                    currentIndex = localSnap.currentIndex,
                    level = localSnap.level,
                    sessionDate = localSnap.sessionDate,
                    steps = localSnap.steps,
                    waitingUntil = localSnap.waitingUntil,
                    isAnswerShown = localSnap.isAnswerShown,
                    isCleared = false,
                    lastModifiedTime = localSnap.lastModifiedTime
                )
            }
        }

        wordResult.events.forEach { syncEventBus.emit(it) }
        grammarResult.events.forEach { syncEventBus.emit(it) }
        sessionEvents.forEach { syncEventBus.emit(it) }

        return wordResult.unmatchedCount > 0 || grammarResult.unmatchedCount > 0
    }

    private suspend fun reconcileLocalStudyRecordsWithRemoteShards(
        userId: String,
        remoteShards: List<RemoteStudyRecordShardDto>,
        forceOverwriteShards: Boolean = false
    ) {
        val localDeviceId = metadataStore.getOrCreateDeviceId()
        val resetEpoch = metadataStore.getResetEpoch()
        val resetHour = metadataStore.getLearningDayResetHour()
        val today = DateTimeUtils.getLearningDay(resetHour)
        val now = DateTimeUtils.getCurrentCompensatedMillis()

        val localRecords = studyRecordDao.getAllStudyRecordsSync()
        if (localRecords.isEmpty()) return

        val remoteByDate = remoteShards.filter { it.resetEpoch >= resetEpoch && !it.isDeleted }.groupBy { it.date }
        val shardsToPersist = mutableListOf<StudyRecordShardEntity>()

        for (record in localRecords) {
            val existingLocalShards = studyRecordShardDao.getShardsForDate(record.date)
            if (!forceOverwriteShards && existingLocalShards.isNotEmpty()) continue

            val shardsForDate = remoteByDate[record.date].orEmpty()
            if (record.date < today) {
                val mergedLegacy = SyncMergeRules.mergeLegacyStudyRecord(
                    localRecord = record,
                    remoteShardsForDate = shardsForDate,
                    resetEpoch = resetEpoch,
                    timestamp = now
                )
                shardsToPersist += mergedLegacy
            } else {
                val otherDevicesSumLearnedW = shardsForDate.filter { it.deviceId != localDeviceId }.sumOf { it.learnedWords }
                val otherDevicesSumLearnedG = shardsForDate.filter { it.deviceId != localDeviceId }.sumOf { it.learnedGrammars }
                val otherDevicesSumReviewedW = shardsForDate.filter { it.deviceId != localDeviceId }.sumOf { it.reviewedWords }
                val otherDevicesSumReviewedG = shardsForDate.filter { it.deviceId != localDeviceId }.sumOf { it.reviewedGrammars }
                val otherDevicesSumSkippedW = shardsForDate.filter { it.deviceId != localDeviceId }.sumOf { it.skippedWords }
                val otherDevicesSumSkippedG = shardsForDate.filter { it.deviceId != localDeviceId }.sumOf { it.skippedGrammars }
                val otherDevicesSumTest = shardsForDate.filter { it.deviceId != localDeviceId }.sumOf { it.testCount }

                val ownRemote = if (forceOverwriteShards) null else shardsForDate.firstOrNull { it.deviceId == localDeviceId }
                val shard = StudyRecordShardEntity(
                    date = record.date,
                    deviceId = localDeviceId,
                    learnedWords = maxOf(ownRemote?.learnedWords ?: 0, (record.learnedWords - otherDevicesSumLearnedW).coerceAtLeast(0)),
                    learnedGrammars = maxOf(ownRemote?.learnedGrammars ?: 0, (record.learnedGrammars - otherDevicesSumLearnedG).coerceAtLeast(0)),
                    reviewedWords = maxOf(ownRemote?.reviewedWords ?: 0, (record.reviewedWords - otherDevicesSumReviewedW).coerceAtLeast(0)),
                    reviewedGrammars = maxOf(ownRemote?.reviewedGrammars ?: 0, (record.reviewedGrammars - otherDevicesSumReviewedG).coerceAtLeast(0)),
                    skippedWords = maxOf(ownRemote?.skippedWords ?: 0, (record.skippedWords - otherDevicesSumSkippedW).coerceAtLeast(0)),
                    skippedGrammars = maxOf(ownRemote?.skippedGrammars ?: 0, (record.skippedGrammars - otherDevicesSumSkippedG).coerceAtLeast(0)),
                    testCount = maxOf(ownRemote?.testCount ?: 0, (record.testCount - otherDevicesSumTest).coerceAtLeast(0)),
                    resetEpoch = resetEpoch,
                    isDeleted = record.isDeleted,
                    deletedTime = record.deletedTime,
                    lastModifiedTime = maxOf(record.timestamp, now)
                )
                shardsToPersist += shard
            }
        }

        if (shardsToPersist.isNotEmpty()) {
            database.withTransaction {
                studyRecordShardDao.upsertAll(shardsToPersist)
                recomputeAggregatedStudyRecords(shardsToPersist.map { it.date }.distinct(), resetEpoch)
            }
            shardsToPersist.forEach { enqueueStudyShard(it) }
            metadataStore.refreshDerivedStreakStats()
        }
    }

    private suspend fun pullDeltaInternal(userId: String) {
        pullDeltaNonDictionaryData(userId)
        pullDeltaDictionaryDependentData(userId)
    }

    private suspend fun pullDeltaNonDictionaryData(userId: String) {
        val remoteMeta = fetchRemoteSyncMeta(userId)
        if (remoteMeta != null) {
            applyRemoteSyncMeta(remoteMeta)
        }

        val remotePrefs = fetchRemoteLearningPreferences(userId)
        if (remotePrefs != null) {
            applyRemoteLearningPreferences(remotePrefs)
        }

        val shardCursor = metadataStore.getShardCursor()
        val remoteShards = fetchStudyShardsSince(userId, shardCursor)
        applyRemoteStudyShards(remoteShards)
        remoteShards.lastOrNull()?.updatedAt?.let { advanceShardCursor(it) }

        val localPrefs = metadataStore.readLocalLearningPreferences()
        if (SyncMergeRules.shouldInitializeRemoteLearningPreferences(remotePrefs)) {
            val initialized = if (localPrefs.lastModifiedTime <= 0L) {
                val now = DateTimeUtils.getCurrentCompensatedMillis()
                metadataStore.setLocalLearningPreferencesModifiedTime(now)
                localPrefs.copy(lastModifiedTime = now)
            } else {
                localPrefs
            }
            enqueueLearningPreferences(initialized)
        } else if (remotePrefs != null && localPrefs.lastModifiedTime > remotePrefs.lastModifiedTime) {
            enqueueLearningPreferences(localPrefs)
        }
    }

    private suspend fun pullDeltaDictionaryDependentData(userId: String) {
        val wordCursor = metadataStore.getWordCursor()
        val grammarCursor = metadataStore.getGrammarCursor()
        val sessionCursor = metadataStore.getSessionCursor()

        val remoteWords = fetchWordStatesSince(userId, wordCursor)
        val remoteGrammars = fetchGrammarStatesSince(userId, grammarCursor)
        val remoteSessions = fetchLearningSessionsSince(userId, sessionCursor)

        val wordResult = applyRemoteWordStates(remoteWords)
        val grammarResult = applyRemoteGrammarStates(remoteGrammars)
        val sessionEvents = applyRemoteLearningSessions(remoteSessions)

        if (wordResult.unmatchedCount == 0) {
            remoteWords.lastOrNull()?.updatedAt?.let { advanceWordCursor(it) }
        }
        if (grammarResult.unmatchedCount == 0) {
            remoteGrammars.lastOrNull()?.updatedAt?.let { advanceGrammarCursor(it) }
        }
        remoteSessions.lastOrNull()?.updatedAt?.let { advanceSessionCursor(it) }

        wordResult.events.forEach { syncEventBus.emit(it) }
        grammarResult.events.forEach { syncEventBus.emit(it) }
        sessionEvents.forEach { syncEventBus.emit(it) }
    }

    private suspend fun applyRemoteSyncMeta(meta: RemoteSyncMetaDto) {
        val localEpoch = metadataStore.getResetEpoch()
        if (meta.resetEpoch > localEpoch) {
            val now = DateTimeUtils.getCurrentCompensatedMillis()
            database.withTransaction {
                wordStudyStateDao.resetAllProgress(now)
                grammarStudyStateDao.resetAllProgress(now)
                studyRecordDao.deleteAll(now)
                studyRecordShardDao.clearAll()
                syncOutboxDao.clearAll()
            }
            metadataStore.setResetEpoch(meta.resetEpoch)
            metadataStore.applyRemoteSessionToLocal("word", emptyList(), 0, "GLOBAL", 0L, emptyMap(), 0L, false, true, now)
            metadataStore.applyRemoteSessionToLocal("grammar", emptyList(), 0, "GLOBAL", 0L, emptyMap(), 0L, false, true, now)
            metadataStore.refreshDerivedStreakStats()
            syncEventBus.emit(RemoteStudyStateChange.ProgressReset)
        }
    }

    private suspend fun applyRemoteLearningPreferences(dto: RemoteLearningPreferencesDto) {
        val localModified = metadataStore.getLocalLearningPreferencesModifiedTime()
        if (!SyncMergeRules.shouldAcceptRemoteLearningPreferences(localModified, dto)) return
        val resetHourChanged = metadataStore.applyRemoteLearningPreferences(dto.toSnapshot())
        if (resetHourChanged) {
            metadataStore.refreshDerivedStreakStats()
        }
    }

    private suspend fun applyRemoteLearningSessions(dtos: List<RemoteLearningSessionDto>): List<RemoteStudyStateChange.SessionUpdated> {
        if (dtos.isEmpty()) return emptyList()
        val resetHour = metadataStore.getLearningDayResetHour()
        val today = DateTimeUtils.getLearningDay(resetHour)
        val events = mutableListOf<RemoteStudyStateChange.SessionUpdated>()

        for (dto in dtos) {
            val localModified = metadataStore.getLocalSessionModifiedTime(dto.mode)
            if (!SyncMergeRules.shouldAcceptRemoteSession(localModified, dto)) continue
            if (!dto.isCleared && dto.sessionDate != today) continue

            val learningMode = if (dto.mode == "grammar") LearningMode.Grammar else LearningMode.Word
            if (dto.isCleared || dto.itemRawIds.isEmpty()) {
                metadataStore.applyRemoteSessionToLocal(
                    mode = dto.mode,
                    ids = emptyList(),
                    currentIndex = 0,
                    level = dto.level,
                    sessionDate = dto.sessionDate,
                    steps = emptyMap(),
                    waitingUntil = 0L,
                    isAnswerShown = false,
                    isCleared = true,
                    lastModifiedTime = dto.lastModifiedTime
                )
                events += RemoteStudyStateChange.SessionUpdated(learningMode, isCleared = true)
            } else {
                val rawToIdMap = if (dto.mode == "word") {
                    wordDao.getAllWordsSync().associate { it.rawId to it.id }
                } else {
                    grammarDao.getAllGrammarsSync().associate { it.rawId to it.id }
                }
                val mappedIds = dto.itemRawIds.mapNotNull { rawToIdMap[it] }
                if (mappedIds.isEmpty()) continue

                val rawSteps = runCatching {
                    json.decodeFromString<Map<String, Int>>(dto.stepsJson)
                }.getOrDefault(emptyMap())
                val mappedSteps = rawSteps.entries.mapNotNull { (raw, step) ->
                    val id = rawToIdMap[raw] ?: return@mapNotNull null
                    id to step
                }.toMap()

                metadataStore.applyRemoteSessionToLocal(
                    mode = dto.mode,
                    ids = mappedIds,
                    currentIndex = dto.currentIndex,
                    level = dto.level,
                    sessionDate = dto.sessionDate,
                    steps = mappedSteps,
                    waitingUntil = dto.waitingUntil,
                    isAnswerShown = dto.isAnswerShown,
                    isCleared = false,
                    lastModifiedTime = dto.lastModifiedTime
                )
                events += RemoteStudyStateChange.SessionUpdated(learningMode, isCleared = false)
            }
        }
        return events
    }

    private data class ApplyWordResult(
        val events: List<RemoteStudyStateChange.WordStateChanged>,
        val unmatchedCount: Int
    )

    private data class ApplyGrammarResult(
        val events: List<RemoteStudyStateChange.GrammarStateChanged>,
        val unmatchedCount: Int
    )

    private suspend fun applyRemoteWordStates(dtos: List<RemoteWordStudyStateDto>): ApplyWordResult {
        if (dtos.isEmpty()) return ApplyWordResult(emptyList(), 0)
        val resetHour = metadataStore.getLearningDayResetHour()
        val today = DateTimeUtils.getLearningDay(resetHour)
        val events = mutableListOf<RemoteStudyStateChange.WordStateChanged>()
        val toInsert = mutableListOf<WordStudyStateEntity>()
        val wordEntityMap = mutableMapOf<Int, com.jian.nemo.core.data.local.entity.WordEntity>()
        var unmatchedCount = 0

        for (dto in dtos) {
            val wordEntity = wordDao.getWordByRawId(dto.wordRawId)
            if (wordEntity == null) {
                unmatchedCount++
                continue
            }
            val local = wordStudyStateDao.getByWordId(wordEntity.id)
            if (SyncMergeRules.shouldAcceptRemoteWord(local, dto)) {
                val mapped = dto.toLocalEntity(wordEntity.id)
                toInsert += mapped
                wordEntityMap[wordEntity.id] = wordEntity
            }
        }

        if (toInsert.isNotEmpty()) {
            toInsert.chunked(OUTBOX_WRITE_CHUNK).forEach { chunk ->
                wordStudyStateDao.insertAll(chunk)
            }
            for (state in toInsert) {
                val wordEntity = wordEntityMap[state.wordId] ?: continue
                val domainWord = WordMapper.toDomainModel(wordEntity, state)
                events += RemoteStudyStateChange.WordStateChanged(
                    wordId = state.wordId,
                    isCompletedOrUnavailable = SyncMergeRules.isWordCompletedOrUnavailable(state, today),
                    updatedWord = domainWord
                )
            }
        }
        return ApplyWordResult(events, unmatchedCount)
    }

    private suspend fun applyRemoteGrammarStates(dtos: List<RemoteGrammarStudyStateDto>): ApplyGrammarResult {
        if (dtos.isEmpty()) return ApplyGrammarResult(emptyList(), 0)
        val resetHour = metadataStore.getLearningDayResetHour()
        val today = DateTimeUtils.getLearningDay(resetHour)
        val events = mutableListOf<RemoteStudyStateChange.GrammarStateChanged>()
        val toInsert = mutableListOf<GrammarStudyStateEntity>()
        var unmatchedCount = 0

        for (dto in dtos) {
            val grammarEntity = grammarDao.getGrammarByRawId(dto.grammarRawId)
            if (grammarEntity == null) {
                unmatchedCount++
                continue
            }
            val local = grammarStudyStateDao.getByGrammarId(grammarEntity.id)
            if (SyncMergeRules.shouldAcceptRemoteGrammar(local, dto)) {
                toInsert += dto.toLocalEntity(grammarEntity.id)
            }
        }

        if (toInsert.isNotEmpty()) {
            toInsert.chunked(OUTBOX_WRITE_CHUNK).forEach { chunk ->
                grammarStudyStateDao.insertAll(chunk)
            }
            for (state in toInsert) {
                val fullGrammar = grammarDao.getGrammarWithUsagesSync(state.grammarId)?.toDomainModel() ?: continue
                events += RemoteStudyStateChange.GrammarStateChanged(
                    grammarId = state.grammarId,
                    isCompletedOrUnavailable = SyncMergeRules.isGrammarCompletedOrUnavailable(state, today),
                    updatedGrammar = fullGrammar
                )
            }
        }
        return ApplyGrammarResult(events, unmatchedCount)
    }

    private suspend fun applyRemoteStudyShards(dtos: List<RemoteStudyRecordShardDto>) {
        if (dtos.isEmpty()) return
        val resetEpoch = metadataStore.getResetEpoch()
        val toInsert = mutableListOf<StudyRecordShardEntity>()
        for (dto in dtos) {
            if (dto.resetEpoch < resetEpoch) continue
            val local = studyRecordShardDao.getByKey(dto.date, dto.deviceId)
            if (SyncMergeRules.shouldAcceptRemoteShard(local, dto)) {
                toInsert += dto.toLocalEntity()
            }
        }
        if (toInsert.isEmpty()) return

        database.withTransaction {
            studyRecordShardDao.upsertAll(toInsert)
            recomputeAggregatedStudyRecords(toInsert.map { it.date }.distinct(), resetEpoch)
        }
        metadataStore.refreshDerivedStreakStats()
    }

    private suspend fun recomputeAggregatedStudyRecords(dates: List<Long>, minEpoch: Long) {
        for (date in dates) {
            val agg = studyRecordShardDao.aggregateActiveForDate(date, minEpoch)
            if (agg == null) {
                studyRecordDao.markDeletedByDate(date, DateTimeUtils.getCurrentCompensatedMillis())
            } else {
                studyRecordDao.insert(
                    StudyRecordEntity(
                        date = agg.date,
                        learnedWords = agg.learnedWords.coerceAtLeast(0),
                        learnedGrammars = agg.learnedGrammars.coerceAtLeast(0),
                        reviewedWords = agg.reviewedWords.coerceAtLeast(0),
                        reviewedGrammars = agg.reviewedGrammars.coerceAtLeast(0),
                        skippedWords = agg.skippedWords.coerceAtLeast(0),
                        skippedGrammars = agg.skippedGrammars.coerceAtLeast(0),
                        testCount = agg.testCount.coerceAtLeast(0),
                        isDeleted = false,
                        deletedTime = 0L,
                        timestamp = agg.lastModifiedTime
                    )
                )
            }
        }
    }

    private suspend fun flushOutbox(userId: String): Boolean = pushMutex.withLock {
        val now = System.currentTimeMillis()
        var hasFailure = false
        val migratedUser = metadataStore.getInitialMigratedUserId()
        val isPhaseAReady = phaseACompletedUserId == userId || migratedUser == userId
        val isPhaseBReady = phaseBCompletedUserId == userId || migratedUser == userId

        while (true) {
            val batch = syncOutboxDao.getReadyItems(nowMillis = now, limit = OUTBOX_PUSH_BATCH)
            if (batch.isEmpty()) break

            val wordItems = if (isPhaseBReady) batch.filter { it.entityType == SyncEntityTypes.WORD_STATE } else emptyList()
            val grammarItems = if (isPhaseBReady) batch.filter { it.entityType == SyncEntityTypes.GRAMMAR_STATE } else emptyList()
            val shardItems = batch.filter { it.entityType == SyncEntityTypes.STUDY_SHARD }
            val sessionItems = if (isPhaseBReady) batch.filter { it.entityType == SyncEntityTypes.LEARNING_SESSION } else emptyList()
            val prefsItems = if (isPhaseAReady) batch.filter { it.entityType == SyncEntityTypes.LEARNING_PREFERENCES } else emptyList()
            val metaItems = batch.filter { it.entityType == SyncEntityTypes.SYNC_META }
            val hasDeferredItems = (batch.size > wordItems.size + grammarItems.size + shardItems.size + sessionItems.size + prefsItems.size + metaItems.size)

            if (metaItems.isNotEmpty()) {
                val ok = pushBatch(metaItems) { items ->
                    supabase.postgrest[TABLE_WORD_STATES].delete {
                        filter { eq("user_id", userId) }
                    }
                    supabase.postgrest[TABLE_GRAMMAR_STATES].delete {
                        filter { eq("user_id", userId) }
                    }
                    supabase.postgrest[TABLE_STUDY_SHARDS].delete {
                        filter { eq("user_id", userId) }
                    }
                    supabase.postgrest[TABLE_LEARNING_SESSIONS].delete {
                        filter { eq("user_id", userId) }
                    }
                    val dtos = items.map { json.decodeFromString<RemoteSyncMetaDto>(it.payloadJson).copy(userId = userId) }
                    supabase.postgrest[TABLE_SYNC_META].upsert(dtos) {
                        onConflict = "user_id"
                    }
                }
                if (!ok) hasFailure = true
            }

            if (wordItems.isNotEmpty()) {
                val ok = pushBatch(wordItems) { items ->
                    val dtos = items.map { json.decodeFromString<RemoteWordStudyStateDto>(it.payloadJson).copy(userId = userId) }
                    supabase.postgrest[TABLE_WORD_STATES].upsert(dtos) {
                        onConflict = "user_id,word_raw_id"
                    }
                }
                if (!ok) hasFailure = true
            }

            if (grammarItems.isNotEmpty()) {
                val ok = pushBatch(grammarItems) { items ->
                    val dtos = items.map { json.decodeFromString<RemoteGrammarStudyStateDto>(it.payloadJson).copy(userId = userId) }
                    supabase.postgrest[TABLE_GRAMMAR_STATES].upsert(dtos) {
                        onConflict = "user_id,grammar_raw_id"
                    }
                }
                if (!ok) hasFailure = true
            }

            if (shardItems.isNotEmpty()) {
                val ok = pushBatch(shardItems) { items ->
                    val dtos = items.map { json.decodeFromString<RemoteStudyRecordShardDto>(it.payloadJson).copy(userId = userId) }
                    supabase.postgrest[TABLE_STUDY_SHARDS].upsert(dtos) {
                        onConflict = "user_id,date,device_id"
                    }
                }
                if (!ok) hasFailure = true
            }

            if (sessionItems.isNotEmpty()) {
                val ok = pushBatch(sessionItems) { items ->
                    val dtos = items.map { json.decodeFromString<RemoteLearningSessionDto>(it.payloadJson).copy(userId = userId) }
                    supabase.postgrest[TABLE_LEARNING_SESSIONS].upsert(dtos) {
                        onConflict = "user_id,mode"
                    }
                }
                if (!ok) hasFailure = true
            }

            if (prefsItems.isNotEmpty()) {
                val ok = pushBatch(prefsItems) { items ->
                    val latest = items.maxByOrNull { it.clientTimestamp } ?: return@pushBatch
                    val dto = json.decodeFromString<RemoteLearningPreferencesDto>(latest.payloadJson).copy(userId = userId)
                    supabase.postgrest[TABLE_LEARNING_PREFERENCES].upsert(dto) {
                        onConflict = "user_id"
                    }
                }
                if (!ok) hasFailure = true
            }

            if (hasFailure || hasDeferredItems || batch.size < OUTBOX_PUSH_BATCH) break
        }

        return !hasFailure && syncOutboxDao.getCount() == 0
    }

    private suspend fun pushBatch(
        items: List<SyncOutboxEntity>,
        uploader: suspend (List<SyncOutboxEntity>) -> Unit
    ): Boolean {
        return try {
            uploader(items)
            items.forEach { item ->
                syncOutboxDao.deleteIfNotUpdated(item.entityKey, item.clientTimestamp)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "批量推送失败: ${e.message}", e)
            val now = System.currentTimeMillis()
            items.forEach { item ->
                val backoffMs = min(60_000L, 1_000L * (1L shl item.retryCount.coerceAtMost(6)))
                syncOutboxDao.markRetryIfNotUpdated(
                    entityKey = item.entityKey,
                    pushedTimestamp = item.clientTimestamp,
                    nextRetryAt = now + backoffMs
                )
            }
            false
        }
    }

    private suspend fun fetchRemoteSyncMeta(userId: String): RemoteSyncMetaDto? {
        return runCatching {
            supabase.postgrest[TABLE_SYNC_META]
                .select {
                    filter { eq("user_id", userId) }
                    limit(1)
                }
                .decodeList<RemoteSyncMetaDto>()
                .firstOrNull()
        }.getOrNull()
    }

    private suspend fun fetchRemoteLearningPreferences(userId: String): RemoteLearningPreferencesDto? {
        return runCatching {
            supabase.postgrest[TABLE_LEARNING_PREFERENCES]
                .select {
                    filter { eq("user_id", userId) }
                    limit(1)
                }
                .decodeList<RemoteLearningPreferencesDto>()
                .firstOrNull()
        }.getOrNull()
    }

    private suspend fun fetchAllRemoteWordStates(userId: String): List<RemoteWordStudyStateDto> {
        return fetchPaged { from, to ->
            supabase.postgrest[TABLE_WORD_STATES]
                .select {
                    filter { eq("user_id", userId) }
                    order("updated_at", Order.ASCENDING)
                    range(from, to)
                }
                .decodeList()
        }
    }

    private suspend fun fetchAllRemoteGrammarStates(userId: String): List<RemoteGrammarStudyStateDto> {
        return fetchPaged { from, to ->
            supabase.postgrest[TABLE_GRAMMAR_STATES]
                .select {
                    filter { eq("user_id", userId) }
                    order("updated_at", Order.ASCENDING)
                    range(from, to)
                }
                .decodeList()
        }
    }

    private suspend fun fetchAllRemoteStudyShards(userId: String): List<RemoteStudyRecordShardDto> {
        return fetchPaged { from, to ->
            supabase.postgrest[TABLE_STUDY_SHARDS]
                .select {
                    filter { eq("user_id", userId) }
                    order("updated_at", Order.ASCENDING)
                    range(from, to)
                }
                .decodeList()
        }
    }

    private suspend fun fetchWordStatesSince(userId: String, cursor: String?): List<RemoteWordStudyStateDto> {
        if (cursor.isNullOrBlank()) return fetchAllRemoteWordStates(userId)
        return fetchPaged { from, to ->
            supabase.postgrest[TABLE_WORD_STATES]
                .select {
                    filter {
                        eq("user_id", userId)
                        gt("updated_at", cursor)
                    }
                    order("updated_at", Order.ASCENDING)
                    range(from, to)
                }
                .decodeList()
        }
    }

    private suspend fun fetchGrammarStatesSince(userId: String, cursor: String?): List<RemoteGrammarStudyStateDto> {
        if (cursor.isNullOrBlank()) return fetchAllRemoteGrammarStates(userId)
        return fetchPaged { from, to ->
            supabase.postgrest[TABLE_GRAMMAR_STATES]
                .select {
                    filter {
                        eq("user_id", userId)
                        gt("updated_at", cursor)
                    }
                    order("updated_at", Order.ASCENDING)
                    range(from, to)
                }
                .decodeList()
        }
    }

    private suspend fun fetchStudyShardsSince(userId: String, cursor: String?): List<RemoteStudyRecordShardDto> {
        if (cursor.isNullOrBlank()) return fetchAllRemoteStudyShards(userId)
        return fetchPaged { from, to ->
            supabase.postgrest[TABLE_STUDY_SHARDS]
                .select {
                    filter {
                        eq("user_id", userId)
                        gt("updated_at", cursor)
                    }
                    order("updated_at", Order.ASCENDING)
                    range(from, to)
                }
                .decodeList()
        }
    }

    private suspend fun fetchAllRemoteLearningSessions(userId: String): List<RemoteLearningSessionDto> {
        return fetchPaged { from, to ->
            supabase.postgrest[TABLE_LEARNING_SESSIONS]
                .select {
                    filter { eq("user_id", userId) }
                    order("updated_at", Order.ASCENDING)
                    range(from, to)
                }
                .decodeList()
        }
    }

    private suspend fun fetchLearningSessionsSince(userId: String, cursor: String?): List<RemoteLearningSessionDto> {
        if (cursor.isNullOrBlank()) return fetchAllRemoteLearningSessions(userId)
        return fetchPaged { from, to ->
            supabase.postgrest[TABLE_LEARNING_SESSIONS]
                .select {
                    filter {
                        eq("user_id", userId)
                        gt("updated_at", cursor)
                    }
                    order("updated_at", Order.ASCENDING)
                    range(from, to)
                }
                .decodeList()
        }
    }

    private suspend fun <T> fetchPaged(pageLoader: suspend (Long, Long) -> List<T>): List<T> {
        val all = mutableListOf<T>()
        var offset = 0L
        while (true) {
            val page = pageLoader(offset, offset + PAGE_SIZE - 1)
            all += page
            if (page.size < PAGE_SIZE) break
            offset += PAGE_SIZE
        }
        return all
    }

    private suspend fun advanceWordCursor(candidate: String) {
        val cur = metadataStore.getWordCursor()
        if (cur.isNullOrBlank() || candidate > cur) {
            metadataStore.setWordCursor(candidate)
        }
    }

    private suspend fun advanceGrammarCursor(candidate: String) {
        val cur = metadataStore.getGrammarCursor()
        if (cur.isNullOrBlank() || candidate > cur) {
            metadataStore.setGrammarCursor(candidate)
        }
    }

    private suspend fun advanceShardCursor(candidate: String) {
        val cur = metadataStore.getShardCursor()
        if (cur.isNullOrBlank() || candidate > cur) {
            metadataStore.setShardCursor(candidate)
        }
    }

    private suspend fun advanceSessionCursor(candidate: String) {
        val cur = metadataStore.getSessionCursor()
        if (cur.isNullOrBlank() || candidate > cur) {
            metadataStore.setSessionCursor(candidate)
        }
    }

    private fun calibrateServerClockOffset() {
        runCatching {
            val url = supabase.supabaseUrl.trimEnd('/') + "/rest/v1/"
            val req = Request.Builder()
                .url(url)
                .head()
                .addHeader("apikey", supabase.supabaseKey)
                .build()
            val before = System.currentTimeMillis()
            clockHttpClient.newCall(req).execute().use { resp ->
                val after = System.currentTimeMillis()
                val dateHeader = resp.header("Date") ?: return
                val serverMillis = ZonedDateTime.parse(dateHeader, DateTimeFormatter.RFC_1123_DATE_TIME)
                    .toInstant()
                    .toEpochMilli()
                val localMidpoint = (before + after) / 2L
                DateTimeUtils.setServerTimeOffset(serverMillis - localMidpoint)
            }
        }
    }

    private fun scheduleRetryWorker() {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<SyncRetryWorker>()
                .setConstraints(constraints)
                .setInitialDelay(10, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                RETRY_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    companion object {
        private const val TAG = "RealtimeSyncEngine"
        private const val TABLE_WORD_STATES = "user_word_study_states"
        private const val TABLE_GRAMMAR_STATES = "user_grammar_study_states"
        private const val TABLE_STUDY_SHARDS = "user_study_record_shards"
        private const val TABLE_SYNC_META = "user_sync_meta"
        private const val TABLE_LEARNING_SESSIONS = "user_learning_sessions"
        private const val TABLE_LEARNING_PREFERENCES = "user_learning_preferences"
        private const val PUSH_DEBOUNCE_MS = 200L
        private const val BACKGROUND_DISCONNECT_DELAY_MS = 30_000L
        private const val OUTBOX_PUSH_BATCH = 200
        private const val OUTBOX_WRITE_CHUNK = 500
        private const val PAGE_SIZE = 1000L
        private const val RETRY_WORK_NAME = "nemo_realtime_sync_retry"
    }
}

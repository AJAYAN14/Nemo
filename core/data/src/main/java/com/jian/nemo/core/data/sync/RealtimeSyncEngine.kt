package com.jian.nemo.core.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.room.withTransaction
import androidx.work.BackoffPolicy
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
import com.jian.nemo.core.domain.repository.AuthRepository
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.repository.DictionarySyncStatus
import com.jian.nemo.core.domain.sync.ForegroundSyncStatus
import com.jian.nemo.core.domain.sync.FullReconcileOutcome
import com.jian.nemo.core.domain.sync.FullReconcilePhase
import com.jian.nemo.core.domain.sync.FullReconcileProgress
import com.jian.nemo.core.domain.sync.InitialSyncStatus
import com.jian.nemo.core.domain.sync.PreLogoutSyncResult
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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
import kotlinx.coroutines.withTimeoutOrNull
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
    private val authRepository: dagger.Lazy<AuthRepository>,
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

    private val pipelineLock = Any()

    @Volatile
    private var activeUserId: String? = null

    @Volatile
    private var syncingUserId: String? = null

    @Volatile
    private var isCurrentSyncForceReconcile: Boolean = false

    @Volatile
    private var forceFullReconcileUserId: String? = null

    @Volatile
    private var sawNotAuthenticated: Boolean = false

    @Volatile
    internal var activeChannel: RealtimeChannel? = null

    private var channelCollectorJobs: MutableList<Job> = mutableListOf()
    private var debouncePushJob: Job? = null
    private var realtimeCatchUpJob: Job? = null
    private var disconnectJob: Job? = null
    private var sessionJob: Job? = null
    private var syncJob: Job? = null

    @Volatile
    private var isStarted = false

    @Volatile
    private var phaseACompletedUserId: String? = null

    @Volatile
    private var phaseBCompletedUserId: String? = null

    @Volatile
    private var hasCompletedSessionInitialPull: Boolean = false

    @Volatile
    private var lastClockCalibrationAtMs: Long = 0L

    @Volatile
    private var lastDeltaPullCompletedAtMs: Long = 0L

    private val _initialSyncStatus = MutableStateFlow(InitialSyncStatus.Idle)
    override val initialSyncStatusFlow: StateFlow<InitialSyncStatus> = _initialSyncStatus.asStateFlow()

    private val _foregroundSyncStatus = MutableStateFlow(ForegroundSyncStatus.Idle)
    override val foregroundSyncStatusFlow: StateFlow<ForegroundSyncStatus> = _foregroundSyncStatus.asStateFlow()

    override suspend fun isInitialSyncCompletedForCurrentUser(): Boolean {
        val userId = resolveBoundUserId()?.takeIf { it.isNotBlank() } ?: return true
        if (forceFullReconcileUserId == userId) return false
        return phaseBCompletedUserId == userId ||
            metadataStore.getInitialMigratedUserId() == userId
    }

    override fun retryInitialSync() {
        val userId = supabase.auth.currentUserOrNull()?.id
        if (userId != null) {
            activeUserId = userId
            launchSyncPipeline(userId, forceFullReconcile = forceFullReconcileUserId == userId)
        } else {
            externalScope.launch(Dispatchers.IO) {
                if (!dictionarySyncManager.isDictionaryReady()) {
                    dictionarySyncManager.performDictionarySync(forceIncremental = true)
                }
            }
        }
    }

    override fun retryForegroundSync() {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        activeUserId = userId
        launchSyncPipeline(
            userId = userId,
            forceFullReconcile = forceFullReconcileUserId == userId,
            forceForegroundBlocking = true
        )
    }

    override suspend fun onAuthenticatedSession(userId: String, forceFullReconcile: Boolean) {
        withContext(Dispatchers.IO) {
            val (switched, effectiveForce) = synchronized(pipelineLock) {
                val isSwitched = activeUserId != null && activeUserId != userId
                val recovered = sawNotAuthenticated
                sawNotAuthenticated = false
                activeUserId = userId
                isSwitched to (forceFullReconcile || recovered || forceFullReconcileUserId == userId)
            }
            if (switched) {
                _initialSyncStatus.value = InitialSyncStatus.Idle
                closeChannelInternal()
            }
            launchSyncPipeline(userId, forceFullReconcile = effectiveForce)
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
                        val (switched, effectiveForce) = synchronized(pipelineLock) {
                            val isSwitched = activeUserId != null && activeUserId != userId
                            val recovered = sawNotAuthenticated
                            sawNotAuthenticated = false
                            activeUserId = userId
                            isSwitched to (recovered || forceFullReconcileUserId == userId)
                        }
                        if (switched) {
                            _initialSyncStatus.value = InitialSyncStatus.Idle
                            closeChannelInternal()
                        }
                        launchSyncPipeline(
                            userId = userId,
                            forceFullReconcile = effectiveForce
                        )
                    }

                    is SessionStatus.NotAuthenticated -> {
                        realtimeCatchUpJob?.cancel()
                        realtimeCatchUpJob = null
                        synchronized(pipelineLock) {
                            syncJob?.cancel()
                            syncJob = null
                            syncingUserId = null
                            isCurrentSyncForceReconcile = false
                            sawNotAuthenticated = true
                            activeUserId = null
                            phaseACompletedUserId = null
                            phaseBCompletedUserId = null
                            hasCompletedSessionInitialPull = false
                        }
                        _initialSyncStatus.value = InitialSyncStatus.Idle
                        _foregroundSyncStatus.value = ForegroundSyncStatus.Idle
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
        launchSyncPipeline(userId, forceFullReconcile = forceFullReconcileUserId == userId)
    }

    override fun onBackground() {
        val userId = supabase.auth.currentUserOrNull()?.id ?: activeUserId ?: return
        externalScope.launch(Dispatchers.IO) {
            val allSucceeded = runCatching { flushOutbox(userId) }
                .onFailure { if (it is CancellationException) throw it }
                .getOrDefault(false)
            if (!allSucceeded) {
                scheduleRetryWorkerNow()
            }
        }
        disconnectJob?.cancel()
        disconnectJob = externalScope.launch(Dispatchers.IO) {
            delay(BACKGROUND_DISCONNECT_DELAY_MS)
            closeChannelInternal()
        }
    }

    override suspend fun enqueueFullReconcile(forceOverwriteShards: Boolean) {
        enqueueFullReconcileWithProgress(forceOverwriteShards = forceOverwriteShards)
    }

    override suspend fun enqueueFullReconcileWithProgress(
        forceOverwriteShards: Boolean,
        onProgress: (FullReconcileProgress) -> Unit
    ): FullReconcileOutcome {
        val userId = resolveBoundUserId()?.takeIf { it.isNotBlank() }
            ?: return FullReconcileOutcome(success = false, errorMessage = "当前未登录云端账号")
        val deferred = externalScope.async(Dispatchers.IO) {
            onProgress(FullReconcileProgress(FullReconcilePhase.PREPARING))
            if (!waitUntilDictionaryReady()) {
                val msg = "基础词库尚未准备就绪，请先等待词库同步完成"
                onProgress(FullReconcileProgress(FullReconcilePhase.FAILED, errorMessage = msg))
                return@async FullReconcileOutcome(success = false, errorMessage = msg)
            }
            onProgress(FullReconcileProgress(FullReconcilePhase.RECONCILING))
            try {
                withContext(NonCancellable) {
                    syncMutex.withLock {
                        reconcileAllLocalAndRemote(
                            userId = userId,
                            forceOverwriteShards = forceOverwriteShards,
                            preserveLocalOnRemoteReset = forceOverwriteShards
                        )
                        phaseACompletedUserId = userId
                        phaseBCompletedUserId = userId
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = formatSyncErrorMessage("同步对账失败", e)
                Log.e(TAG, "enqueueFullReconcile 对账失败: $msg", e)
                scheduleRetryWorkerNow()
                if (metadataStore.getInitialMigratedUserId() != userId) {
                    _initialSyncStatus.value = InitialSyncStatus.Failed
                }
                onProgress(FullReconcileProgress(FullReconcilePhase.FAILED, errorMessage = msg))
                return@async FullReconcileOutcome(success = false, errorMessage = msg)
            }

            val totalPending = syncOutboxDao.getCount()
            onProgress(FullReconcileProgress(FullReconcilePhase.UPLOADING, 0, totalPending))
            val result = flushOutboxWithDiagnostics(
                userId = userId,
                ignoreBackoff = forceOverwriteShards
            ) { completed, total ->
                onProgress(FullReconcileProgress(FullReconcilePhase.UPLOADING, completed, total))
            }
            if (result.allSucceeded) {
                if (forceFullReconcileUserId == userId) {
                    forceFullReconcileUserId = null
                }
                metadataStore.setInitialMigratedUserId(userId)
                _initialSyncStatus.value = InitialSyncStatus.Ready
                onProgress(
                    FullReconcileProgress(
                        phase = FullReconcilePhase.COMPLETED,
                        completedItems = totalPending,
                        totalItems = totalPending
                    )
                )
                FullReconcileOutcome(
                    success = true,
                    uploadedItems = totalPending,
                    totalItems = totalPending
                )
            } else {
                scheduleRetryWorkerNow()
                if (metadataStore.getInitialMigratedUserId() != userId) {
                    _initialSyncStatus.value = InitialSyncStatus.Failed
                }
                val err = result.errorMessage ?: "部分云端数据上传失败，请检查网络后重试"
                onProgress(
                    FullReconcileProgress(
                        phase = FullReconcilePhase.FAILED,
                        completedItems = result.uploadedCount,
                        totalItems = totalPending,
                        errorMessage = err
                    )
                )
                FullReconcileOutcome(
                    success = false,
                    uploadedItems = result.uploadedCount,
                    totalItems = totalPending,
                    errorMessage = err
                )
            }
        }
        return deferred.await()
    }

    suspend fun performScheduledRetry(): Boolean = withContext(Dispatchers.IO) {
        runCatching { supabase.auth.awaitInitialization() }
            .onFailure { if (it is CancellationException) throw it }
        val userId = supabase.auth.currentUserOrNull()?.id ?: return@withContext true
        activeUserId = userId

        val needsInitialReconcile =
            metadataStore.getInitialMigratedUserId() != userId ||
                forceFullReconcileUserId == userId ||
                _initialSyncStatus.value == InitialSyncStatus.Failed

        if (needsInitialReconcile && phaseBCompletedUserId != userId) {
            if (!dictionarySyncManager.isDictionaryReady()) {
                dictionarySyncManager.performDictionarySync(forceIncremental = true)
                if (!dictionarySyncManager.isDictionaryReady()) {
                    _initialSyncStatus.value = InitialSyncStatus.Failed
                    return@withContext false
                }
            }
            syncMutex.withLock {
                reconcileNonDictionaryData(userId)
                phaseACompletedUserId = userId
                val hasUnmatched = reconcileDictionaryDependentData(userId)
                if (hasUnmatched) {
                    dictionarySyncManager.performDictionarySync(forceIncremental = true)
                    reconcileDictionaryDependentData(userId)
                }
                phaseBCompletedUserId = userId
            }
        }

        val flushed = flushOutbox(userId)
        if (flushed && phaseBCompletedUserId == userId) {
            if (forceFullReconcileUserId == userId) {
                forceFullReconcileUserId = null
            }
            metadataStore.setInitialMigratedUserId(userId)
            _initialSyncStatus.value = InitialSyncStatus.Ready
        } else if (!flushed && metadataStore.getInitialMigratedUserId() != userId) {
            _initialSyncStatus.value = InitialSyncStatus.Failed
        }
        flushed
    }

    private suspend fun stopRuntimeTasksOnly() {
        debouncePushJob?.cancel()
        realtimeCatchUpJob?.cancel()
        realtimeCatchUpJob = null
        disconnectJob?.cancel()
        synchronized(pipelineLock) {
            syncJob?.cancel()
            syncJob = null
            syncingUserId = null
            isCurrentSyncForceReconcile = false
        }
        activeUserId = null
        forceFullReconcileUserId = null
        sawNotAuthenticated = false
        phaseACompletedUserId = null
        phaseBCompletedUserId = null
        hasCompletedSessionInitialPull = false
        _initialSyncStatus.value = InitialSyncStatus.Idle
        _foregroundSyncStatus.value = ForegroundSyncStatus.Idle
        closeChannelInternal()
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(RETRY_WORK_NAME)
        }
    }

    override suspend fun stopForLogoutPreservingLocalData() {
        withContext(Dispatchers.IO) {
            stopRuntimeTasksOnly()
        }
    }

    override suspend fun flushPendingBeforeLogout(timeoutMs: Long): PreLogoutSyncResult =
        withContext(Dispatchers.IO) {
            val pendingBefore = syncOutboxDao.getCount()
            if (pendingBefore <= 0) {
                return@withContext PreLogoutSyncResult.Ready
            }
            val userId = supabase.auth.currentUserOrNull()?.id
                ?: return@withContext PreLogoutSyncResult.PendingFailed(pendingBefore)
            debouncePushJob?.cancel()
            withTimeoutOrNull(timeoutMs) {
                runCatching { flushOutbox(userId) }
                    .onFailure { if (it is CancellationException) throw it }
            }
            val remaining = syncOutboxDao.getCount()
            if (remaining <= 0) {
                PreLogoutSyncResult.Ready
            } else {
                PreLogoutSyncResult.PendingFailed(remaining)
            }
        }

    override suspend fun stopAndClearOnLogout() {
        withContext(Dispatchers.IO) {
            stopRuntimeTasksOnly()
            syncMutex.withLock {
                pushMutex.withLock {
                    syncOutboxDao.clearAll()
                    studyRecordShardDao.clearAll()
                    metadataStore.clearSyncCursors()
                }
            }
        }
    }

    private suspend fun resolveBoundUserId(): String? {
        return supabase.auth.currentUserOrNull()?.id
            ?: runCatching { database.userDao().getCurrentUserSnapshot()?.id }.getOrNull()
    }

    suspend fun enqueueWordState(entity: WordStudyStateEntity) {
        val userId = resolveBoundUserId() ?: return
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

    suspend fun enqueueWordStatesBatch(entities: List<WordStudyStateEntity>, triggerPush: Boolean = true) {
        if (entities.isEmpty()) return
        val userId = resolveBoundUserId() ?: return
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
            database.withTransaction {
                outboxItems.chunked(OUTBOX_WRITE_CHUNK).forEach { chunk ->
                    syncOutboxDao.upsertAll(chunk)
                }
            }
            if (triggerPush) {
                triggerDebouncedPush()
            }
        }
    }

    suspend fun enqueueGrammarState(entity: GrammarStudyStateEntity) {
        val userId = resolveBoundUserId() ?: return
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

    suspend fun enqueueGrammarStatesBatch(entities: List<GrammarStudyStateEntity>, triggerPush: Boolean = true) {
        if (entities.isEmpty()) return
        val userId = resolveBoundUserId() ?: return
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
            database.withTransaction {
                outboxItems.chunked(OUTBOX_WRITE_CHUNK).forEach { chunk ->
                    syncOutboxDao.upsertAll(chunk)
                }
            }
            if (triggerPush) {
                triggerDebouncedPush()
            }
        }
    }

    suspend fun enqueueStudyShard(shard: StudyRecordShardEntity, triggerPush: Boolean = true) {
        val userId = resolveBoundUserId() ?: return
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
        if (triggerPush) {
            triggerDebouncedPush()
        }
    }

    override suspend fun enqueueResetProgress() {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        val deviceId = metadataStore.getOrCreateDeviceId()
        val nextEpoch = metadataStore.getResetEpoch() + 1L
        val now = DateTimeUtils.getCurrentCompensatedMillis()
        metadataStore.setResetEpoch(nextEpoch)

        syncMutex.withLock {
            database.withTransaction {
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
        lastModifiedTime: Long,
        triggerPush: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val userId = resolveBoundUserId() ?: return@withContext
        val deviceId = metadataStore.getOrCreateDeviceId()

        val idToRawMap = if (isCleared) {
            emptyMap()
        } else {
            val targetIds = (ids + steps.keys).distinct()
            if (targetIds.isEmpty()) {
                emptyMap()
            } else if (mode == "word") {
                targetIds.chunked(900)
                    .flatMap { chunk -> wordDao.getIdAndRawIdsByIds(chunk) }
                    .associate { it.id to it.rawId }
            } else {
                targetIds.chunked(900)
                    .flatMap { chunk -> grammarDao.getIdAndRawIdsByIds(chunk) }
                    .associate { it.id to it.rawId }
            }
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
        if (triggerPush) {
            triggerDebouncedPush()
        }
    }

    suspend fun enqueueLearningPreferences(snapshot: LearningPreferencesSnapshot, triggerPush: Boolean = true) {
        val userId = resolveBoundUserId() ?: return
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
        if (triggerPush) {
            triggerDebouncedPush()
        }
    }

    suspend fun getLocalDeviceId(): String = metadataStore.getOrCreateDeviceId()

    suspend fun getCurrentResetEpoch(): Long = metadataStore.getResetEpoch()

    suspend fun flushPendingOutbox(): Boolean {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return true
        val flushed = flushOutbox(userId)
        if (!flushed) {
            scheduleRetryWorkerNow()
        }
        return flushed
    }

    private fun triggerDebouncedPush() {
        if (supabase.auth.currentUserOrNull()?.id == null) return
        debouncePushJob?.cancel()
        debouncePushJob = externalScope.launch(Dispatchers.IO) {
            delay(PUSH_DEBOUNCE_MS)
            val userId = supabase.auth.currentUserOrNull()?.id ?: return@launch
            val allSucceeded = flushOutbox(userId)
            if (!allSucceeded) {
                scheduleRetryWorkerNow()
            }
        }
    }

    internal fun launchSyncPipeline(
        userId: String,
        forceFullReconcile: Boolean = false,
        forceForegroundBlocking: Boolean = false
    ) {
        val jobToStart: Job
        synchronized(pipelineLock) {
            val activeJob = syncJob
            if (activeJob?.isActive == true && syncingUserId == userId) {
                if (!forceFullReconcile || isCurrentSyncForceReconcile) {
                    return
                }
                activeJob.cancel()
            } else if (activeJob?.isActive == true && syncingUserId != userId) {
                activeJob.cancel()
            }
            val clearPersistedMigration = forceFullReconcile
            if (forceFullReconcile) {
                forceFullReconcileUserId = userId
                phaseACompletedUserId = null
                phaseBCompletedUserId = null
                hasCompletedSessionInitialPull = false
                _initialSyncStatus.value = InitialSyncStatus.Syncing
                _foregroundSyncStatus.value = ForegroundSyncStatus.Idle
            } else if (forceFullReconcileUserId == userId) {
                _initialSyncStatus.value = InitialSyncStatus.Syncing
                _foregroundSyncStatus.value = ForegroundSyncStatus.Idle
            } else if (syncingUserId != null && syncingUserId != userId) {
                phaseACompletedUserId = null
                phaseBCompletedUserId = null
                hasCompletedSessionInitialPull = false
            }
            syncingUserId = userId
            isCurrentSyncForceReconcile = forceFullReconcile
            lateinit var launched: Job
            launched = externalScope.launch(Dispatchers.IO) {
                var shouldTrackForegroundStatus = false
                try {
                    if (clearPersistedMigration) {
                        metadataStore.clearInitialMigratedUserId()
                    }
                    val shouldForceFull = forceFullReconcile || forceFullReconcileUserId == userId
                    val alreadyMigrated = !shouldForceFull && metadataStore.getInitialMigratedUserId() == userId
                    val needsBlockingForegroundSync = alreadyMigrated && (
                        forceForegroundBlocking ||
                            !hasCompletedSessionInitialPull ||
                            !isRealtimeChannelSubscribed()
                        )
                    val networkAvailable = isNetworkAvailable()

                    if (alreadyMigrated) {
                        phaseACompletedUserId = userId
                        phaseBCompletedUserId = userId
                        _initialSyncStatus.value = InitialSyncStatus.Ready
                        if (needsBlockingForegroundSync) {
                            if (networkAvailable) {
                                shouldTrackForegroundStatus = true
                                _foregroundSyncStatus.value = ForegroundSyncStatus.Syncing
                            } else {
                                _foregroundSyncStatus.value = ForegroundSyncStatus.Idle
                                return@launch
                            }
                        }
                    } else {
                        _initialSyncStatus.value = InitialSyncStatus.Syncing
                        _foregroundSyncStatus.value = ForegroundSyncStatus.Idle
                    }

                    triggerAsyncClockCalibrationIfNeeded()
                    if (activeUserId != userId) return@launch

                    val canFastConcurrentPull = alreadyMigrated && dictionarySyncManager.isDictionaryReady()
                    if (canFastConcurrentPull) {
                        pullDeltaAllConcurrently(userId)
                    } else {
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
                                    } else if (shouldTrackForegroundStatus) {
                                        _foregroundSyncStatus.value = ForegroundSyncStatus.Failed
                                    }
                                    scheduleRetryWorkerNow()
                                    return@launch
                                }
                                if (!waitUntilDictionaryReady()) {
                                    if (!alreadyMigrated) {
                                        _initialSyncStatus.value = InitialSyncStatus.Failed
                                    } else if (shouldTrackForegroundStatus) {
                                        _foregroundSyncStatus.value = ForegroundSyncStatus.Failed
                                    }
                                    scheduleRetryWorkerNow()
                                    return@launch
                                }
                            }
                        }
                        if (activeUserId != userId) return@launch

                        // 阶段 B：依赖词库 raw_id 映射的同步数据（单词进度、语法进度、学习会话）
                        syncMutex.withLock {
                            if (shouldForceFull || metadataStore.getInitialMigratedUserId() != userId) {
                                val hasUnmatched = reconcileDictionaryDependentData(userId)
                                if (hasUnmatched) {
                                    // 尝试增量拉取一次词库后再重试一次未匹配项
                                    dictionarySyncManager.performDictionarySync(forceIncremental = true)
                                    reconcileDictionaryDependentData(userId)
                                }
                            } else {
                                pullDeltaDictionaryDependentData(userId)
                            }
                            phaseBCompletedUserId = userId
                        }
                    }

                    hasCompletedSessionInitialPull = true
                    lastDeltaPullCompletedAtMs = System.currentTimeMillis()
                    if (shouldTrackForegroundStatus) {
                        _foregroundSyncStatus.value = ForegroundSyncStatus.Ready
                    }

                    val allFlushed = flushOutbox(userId)
                    if (allFlushed) {
                        if (forceFullReconcileUserId == userId) {
                            forceFullReconcileUserId = null
                        }
                        metadataStore.setInitialMigratedUserId(userId)
                        _initialSyncStatus.value = InitialSyncStatus.Ready
                    } else {
                        scheduleRetryWorkerNow()
                        if (!alreadyMigrated) {
                            _initialSyncStatus.value = InitialSyncStatus.Failed
                        }
                    }

                    runCatching {
                        ensureRealtimeSubscribed(userId)
                    }.onFailure { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Realtime 订阅建立失败，将在后续重连: ${e.message}")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "同步管线执行失败: ${e.message}", e)
                    if (phaseBCompletedUserId != userId && metadataStore.getInitialMigratedUserId() != userId) {
                        _initialSyncStatus.value = InitialSyncStatus.Failed
                    } else if (shouldTrackForegroundStatus) {
                        _foregroundSyncStatus.value = if (isNetworkAvailable()) {
                            ForegroundSyncStatus.Failed
                        } else {
                            ForegroundSyncStatus.Idle
                        }
                    }
                    scheduleRetryWorkerNow()
                } finally {
                    synchronized(pipelineLock) {
                        if (syncJob === launched) {
                            syncJob = null
                            syncingUserId = null
                            isCurrentSyncForceReconcile = false
                        }
                    }
                }
            }
            syncJob = launched
            jobToStart = launched
        }
        @Suppress("UNUSED_VARIABLE")
        val unused = jobToStart
    }

    private fun isRealtimeChannelSubscribed(): Boolean {
        return activeChannel?.status?.value == RealtimeChannel.Status.SUBSCRIBED
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = runCatching {
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }.getOrNull() ?: return true
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun triggerAsyncClockCalibrationIfNeeded() {
        val now = System.currentTimeMillis()
        if (now - lastClockCalibrationAtMs < CLOCK_CALIBRATION_INTERVAL_MS) return
        externalScope.launch(Dispatchers.IO) {
            calibrateServerClockOffset()
        }
    }

    private suspend fun waitUntilDictionaryReady(): Boolean {
        if (dictionarySyncManager.isDictionaryReady()) return true
        return try {
            dictionarySyncManager.isDictionaryReadyFlow.first { it }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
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
            val deletedAccountFlow = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                table = TABLE_DELETED_ACCOUNTS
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

            channelCollectorJobs += deletedAccountFlow.onEach { action ->
                val deletedUserId = action.record["user_id"]?.toString()?.trim('"')
                if (deletedUserId == null || deletedUserId == userId) {
                    externalScope.launch(Dispatchers.IO) {
                        authRepository.get().verifyAccountStillExists()
                    }
                }
            }.launchIn(externalScope)

            channelCollectorJobs += channel.status.onEach { status ->
                if (status == RealtimeChannel.Status.SUBSCRIBED && activeUserId == userId) {
                    externalScope.launch(Dispatchers.IO) {
                        val stillExists = runCatching {
                            authRepository.get().verifyAccountStillExists()
                        }.getOrDefault(true)
                        if (!stillExists) return@launch
                        val allSucceeded = runCatching {
                            val elapsedSincePull = System.currentTimeMillis() - lastDeltaPullCompletedAtMs
                            if (elapsedSincePull >= REALTIME_SUBSCRIBED_SKIP_PULL_MS) {
                                syncMutex.withLock { pullDeltaInternal(userId) }
                                lastDeltaPullCompletedAtMs = System.currentTimeMillis()
                            }
                            flushOutbox(userId)
                        }.onFailure { e ->
                            if (e is CancellationException) throw e
                            Log.e(TAG, "Realtime 重连同步失败: ${e.message}", e)
                        }.getOrDefault(false)
                        if (!allSucceeded) {
                            scheduleRetryWorkerNow()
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

    internal suspend fun handleWordRealtimeAction(action: PostgresAction) {
        val dto = when (action) {
            is PostgresAction.Insert -> runCatching { action.decodeRecord<RemoteWordStudyStateDto>() }.getOrNull()
            is PostgresAction.Update -> runCatching { action.decodeRecord<RemoteWordStudyStateDto>() }.getOrNull()
            else -> null
        } ?: return

        val localDeviceId = metadataStore.getOrCreateDeviceId()
        if (dto.sourceDeviceId == localDeviceId) return

        syncMutex.withLock {
            val result = applyRemoteWordStates(listOf(dto))
            result.events.forEach { syncEventBus.emit(it) }
        }
        scheduleRealtimeCatchUpPull()
    }

    internal suspend fun handleGrammarRealtimeAction(action: PostgresAction) {
        val dto = when (action) {
            is PostgresAction.Insert -> runCatching { action.decodeRecord<RemoteGrammarStudyStateDto>() }.getOrNull()
            is PostgresAction.Update -> runCatching { action.decodeRecord<RemoteGrammarStudyStateDto>() }.getOrNull()
            else -> null
        } ?: return

        val localDeviceId = metadataStore.getOrCreateDeviceId()
        if (dto.sourceDeviceId == localDeviceId) return

        syncMutex.withLock {
            val result = applyRemoteGrammarStates(listOf(dto))
            result.events.forEach { syncEventBus.emit(it) }
        }
        scheduleRealtimeCatchUpPull()
    }

    internal suspend fun handleShardRealtimeAction(action: PostgresAction) {
        val dto = when (action) {
            is PostgresAction.Insert -> runCatching { action.decodeRecord<RemoteStudyRecordShardDto>() }.getOrNull()
            is PostgresAction.Update -> runCatching { action.decodeRecord<RemoteStudyRecordShardDto>() }.getOrNull()
            else -> null
        } ?: return

        val localDeviceId = metadataStore.getOrCreateDeviceId()
        if (dto.sourceDeviceId == localDeviceId) return

        syncMutex.withLock {
            applyRemoteStudyShards(listOf(dto))
        }
        scheduleRealtimeCatchUpPull()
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

    internal suspend fun handleSessionRealtimeAction(action: PostgresAction) {
        val dto = when (action) {
            is PostgresAction.Insert -> runCatching { action.decodeRecord<RemoteLearningSessionDto>() }.getOrNull()
            is PostgresAction.Update -> runCatching { action.decodeRecord<RemoteLearningSessionDto>() }.getOrNull()
            else -> null
        } ?: return

        val localDeviceId = metadataStore.getOrCreateDeviceId()
        if (dto.sourceDeviceId == localDeviceId) return

        syncMutex.withLock {
            val events = applyRemoteLearningSessions(listOf(dto))
            events.forEach { syncEventBus.emit(it) }
        }
        scheduleRealtimeCatchUpPull()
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
        scheduleRealtimeCatchUpPull()
    }

    private fun scheduleRealtimeCatchUpPull() {
        val userId = activeUserId ?: supabase.auth.currentUserOrNull()?.id ?: return
        realtimeCatchUpJob?.cancel()
        realtimeCatchUpJob = externalScope.launch(Dispatchers.IO) {
            delay(REALTIME_CATCHUP_DEBOUNCE_MS)
            if (activeUserId != userId) return@launch
            runCatching {
                syncMutex.withLock {
                    pullDeltaInternal(userId)
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Realtime 防抖补拉失败: ${e.message}")
            }
        }
    }

    private suspend fun reconcileAllLocalAndRemote(
        userId: String,
        forceOverwriteShards: Boolean = false,
        preserveLocalOnRemoteReset: Boolean = false
    ) {
        reconcileNonDictionaryData(
            userId = userId,
            forceOverwriteShards = forceOverwriteShards,
            preserveLocalOnRemoteReset = preserveLocalOnRemoteReset
        )
        reconcileDictionaryDependentData(userId)
    }

    private suspend fun reconcileNonDictionaryData(
        userId: String,
        forceOverwriteShards: Boolean = false,
        preserveLocalOnRemoteReset: Boolean = false
    ) {
        val remoteMeta = fetchRemoteSyncMeta(userId)
        if (remoteMeta != null) {
            if (preserveLocalOnRemoteReset) {
                val localEpoch = metadataStore.getResetEpoch()
                if (remoteMeta.resetEpoch > localEpoch) {
                    metadataStore.setResetEpoch(remoteMeta.resetEpoch)
                }
            } else {
                applyRemoteSyncMeta(remoteMeta)
            }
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
            enqueueLearningPreferences(initialized, triggerPush = false)
        } else if (remotePrefs != null && localPrefs.lastModifiedTime > remotePrefs.lastModifiedTime) {
            enqueueLearningPreferences(localPrefs, triggerPush = false)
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
            if (remote == null && local.isEmptyNoOpState()) return@filter false
            remote == null || local.lastModifiedTime > remote.lastModifiedTime
        }
        if (localWordsToPush.isNotEmpty()) {
            enqueueWordStatesBatch(localWordsToPush, triggerPush = false)
        }

        val remoteGrammarByRawId = remoteGrammars.associateBy { it.grammarRawId }
        val grammarRawMap = grammarDao.getAllGrammarsSync().associate { it.id to it.rawId }
        val localGrammarsToPush = grammarStudyStateDao.getAllSync().filter { local ->
            val rawId = grammarRawMap[local.grammarId] ?: return@filter false
            val remote = remoteGrammarByRawId[rawId]
            if (remote == null && local.isEmptyNoOpState()) return@filter false
            remote == null || local.lastModifiedTime > remote.lastModifiedTime
        }
        if (localGrammarsToPush.isNotEmpty()) {
            enqueueGrammarStatesBatch(localGrammarsToPush, triggerPush = false)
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
                    lastModifiedTime = localSnap.lastModifiedTime,
                    triggerPush = false
                )
            }
        }

        wordResult.events.forEach { syncEventBus.emit(it) }
        grammarResult.events.forEach { syncEventBus.emit(it) }
        sessionEvents.forEach { syncEventBus.emit(it) }

        return wordResult.unmatchedCount > 0 || grammarResult.unmatchedCount > 0
    }

    internal suspend fun reconcileLocalStudyRecordsWithRemoteShards(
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
        val allLocalShards = studyRecordShardDao.getAllSync()
        if (localRecords.isEmpty() && allLocalShards.isEmpty()) return

        val localShardsByDate = allLocalShards.groupBy { it.date }
        val remoteByDate = remoteShards.filter { it.resetEpoch >= resetEpoch && !it.isDeleted }.groupBy { it.date }
        val remoteShardByKey = remoteShards.associateBy { it.date to it.deviceId }
        val shardsToPersist = mutableListOf<StudyRecordShardEntity>()
        val shardsToEnqueue = mutableListOf<StudyRecordShardEntity>()

        for (record in localRecords) {
            val existingLocalShards = localShardsByDate[record.date].orEmpty()
            val shardsForDate = remoteByDate[record.date].orEmpty()

            if (!forceOverwriteShards && existingLocalShards.isNotEmpty()) {
                for (localShard in existingLocalShards) {
                    if (localShard.resetEpoch < resetEpoch) continue
                    val remoteMatch = remoteShardByKey[localShard.date to localShard.deviceId]
                    if (shouldPushExistingShard(localShard, remoteMatch)) {
                        shardsToEnqueue += localShard
                    }
                }

                val activeExisting = existingLocalShards.filter { it.resetEpoch >= resetEpoch && !it.isDeleted }
                val sumLW = activeExisting.sumOf { it.learnedWords }
                val sumLG = activeExisting.sumOf { it.learnedGrammars }
                val sumRW = activeExisting.sumOf { it.reviewedWords }
                val sumRG = activeExisting.sumOf { it.reviewedGrammars }
                val sumSW = activeExisting.sumOf { it.skippedWords }
                val sumSG = activeExisting.sumOf { it.skippedGrammars }
                val sumT = activeExisting.sumOf { it.testCount }
                if (record.learnedWords > sumLW || record.learnedGrammars > sumLG ||
                    record.reviewedWords > sumRW || record.reviewedGrammars > sumRG ||
                    record.skippedWords > sumSW || record.skippedGrammars > sumSG ||
                    record.testCount > sumT
                ) {
                    val targetDeviceId = if (record.date < today) SyncEntityTypes.LEGACY_SHARD_DEVICE_ID else localDeviceId
                    val baseShard = existingLocalShards.firstOrNull { it.deviceId == targetDeviceId }
                        ?: StudyRecordShardEntity(
                            date = record.date,
                            deviceId = targetDeviceId,
                            resetEpoch = resetEpoch,
                            lastModifiedTime = maxOf(record.timestamp, now)
                        )
                    val patched = baseShard.copy(
                        learnedWords = baseShard.learnedWords + (record.learnedWords - sumLW).coerceAtLeast(0),
                        learnedGrammars = baseShard.learnedGrammars + (record.learnedGrammars - sumLG).coerceAtLeast(0),
                        reviewedWords = baseShard.reviewedWords + (record.reviewedWords - sumRW).coerceAtLeast(0),
                        reviewedGrammars = baseShard.reviewedGrammars + (record.reviewedGrammars - sumRG).coerceAtLeast(0),
                        skippedWords = baseShard.skippedWords + (record.skippedWords - sumSW).coerceAtLeast(0),
                        skippedGrammars = baseShard.skippedGrammars + (record.skippedGrammars - sumSG).coerceAtLeast(0),
                        testCount = baseShard.testCount + (record.testCount - sumT).coerceAtLeast(0),
                        resetEpoch = resetEpoch,
                        isDeleted = record.isDeleted,
                        deletedTime = record.deletedTime,
                        lastModifiedTime = maxOf(baseShard.lastModifiedTime, record.timestamp, now)
                    )
                    shardsToPersist += patched
                    shardsToEnqueue += patched
                }
                continue
            }

            if (record.date < today) {
                val mergedLegacy = SyncMergeRules.mergeLegacyStudyRecord(
                    localRecord = record,
                    remoteShardsForDate = shardsForDate,
                    resetEpoch = resetEpoch,
                    timestamp = now
                )
                shardsToPersist += mergedLegacy
                shardsToEnqueue += mergedLegacy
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
                shardsToEnqueue += shard
            }
        }

        val processedDates = localRecords.mapTo(HashSet()) { it.date }
        for (localShard in allLocalShards) {
            if (localShard.date in processedDates) continue
            if (localShard.resetEpoch < resetEpoch) continue
            val remoteMatch = remoteShardByKey[localShard.date to localShard.deviceId]
            if (shouldPushExistingShard(localShard, remoteMatch)) {
                shardsToEnqueue += localShard
            }
        }

        val dedupedPersist = shardsToPersist.associateBy { it.date to it.deviceId }.values.toList()
        val dedupedEnqueue = shardsToEnqueue.associateBy { it.date to it.deviceId }.values.toList()
        val outboxItems = dedupedEnqueue.map { shard ->
            val dto = shard.toRemoteDto(userId, localDeviceId)
            SyncOutboxEntity(
                entityKey = "shard:${shard.date}:${shard.deviceId}",
                entityType = SyncEntityTypes.STUDY_SHARD,
                payloadJson = json.encodeToString(dto),
                clientTimestamp = shard.lastModifiedTime
            )
        }

        if (dedupedPersist.isNotEmpty() || outboxItems.isNotEmpty()) {
            database.withTransaction {
                if (dedupedPersist.isNotEmpty()) {
                    studyRecordShardDao.upsertAll(dedupedPersist)
                    recomputeAggregatedStudyRecords(dedupedPersist.map { it.date }.distinct(), resetEpoch)
                }
                if (outboxItems.isNotEmpty()) {
                    outboxItems.chunked(OUTBOX_WRITE_CHUNK).forEach { chunk ->
                        syncOutboxDao.upsertAll(chunk)
                    }
                }
            }
            if (dedupedPersist.isNotEmpty()) {
                metadataStore.refreshDerivedStreakStats()
            }
        }
    }

    private fun shouldPushExistingShard(
        local: StudyRecordShardEntity,
        remote: RemoteStudyRecordShardDto?
    ): Boolean {
        if (remote == null) return true
        if (local.resetEpoch > remote.resetEpoch) return true
        if (local.resetEpoch < remote.resetEpoch) return false
        if (local.lastModifiedTime > remote.lastModifiedTime) return true
        if (local.lastModifiedTime < remote.lastModifiedTime) return false
        return local.learnedWords > remote.learnedWords ||
            local.learnedGrammars > remote.learnedGrammars ||
            local.reviewedWords > remote.reviewedWords ||
            local.reviewedGrammars > remote.reviewedGrammars ||
            local.skippedWords > remote.skippedWords ||
            local.skippedGrammars > remote.skippedGrammars ||
            local.testCount > remote.testCount ||
            local.isDeleted != remote.isDeleted
    }

    private suspend fun pullDeltaAllConcurrently(userId: String) {
        val shardCursor = metadataStore.getShardCursor()
        val wordCursor = metadataStore.getWordCursor()
        val grammarCursor = metadataStore.getGrammarCursor()
        val sessionCursor = metadataStore.getSessionCursor()

        val (remoteMeta, remotePrefs, remoteShards, remoteWords, remoteGrammars, remoteSessions) = coroutineScope {
            val metaDeferred = async { fetchRemoteSyncMeta(userId) }
            val prefsDeferred = async { fetchRemoteLearningPreferences(userId) }
            val shardsDeferred = async { fetchStudyShardsSince(userId, shardCursor) }
            val wordsDeferred = async { fetchWordStatesSince(userId, wordCursor) }
            val grammarsDeferred = async { fetchGrammarStatesSince(userId, grammarCursor) }
            val sessionsDeferred = async { fetchLearningSessionsSince(userId, sessionCursor) }

            PullDeltaBundle(
                meta = metaDeferred.await(),
                prefs = prefsDeferred.await(),
                shards = shardsDeferred.await(),
                words = wordsDeferred.await(),
                grammars = grammarsDeferred.await(),
                sessions = sessionsDeferred.await()
            )
        }

        val (wordEvents, grammarEvents, sessionEvents) = syncMutex.withLock {
            applyRemoteNonDictionaryDelta(remoteMeta, remotePrefs, remoteShards)
            applyRemoteDictionaryDependentDelta(remoteWords, remoteGrammars, remoteSessions)
        }

        wordEvents.forEach { syncEventBus.emit(it) }
        grammarEvents.forEach { syncEventBus.emit(it) }
        sessionEvents.forEach { syncEventBus.emit(it) }
    }

    private suspend fun applyRemoteNonDictionaryDelta(
        remoteMeta: RemoteSyncMetaDto?,
        remotePrefs: RemoteLearningPreferencesDto?,
        remoteShards: List<RemoteStudyRecordShardDto>
    ) {
        if (remoteMeta != null) {
            applyRemoteSyncMeta(remoteMeta)
        }

        if (remotePrefs != null) {
            applyRemoteLearningPreferences(remotePrefs)
        }

        applyRemoteStudyShards(remoteShards)
        remoteShards.maxOfOrNull { it.updatedAt ?: "" }?.takeIf { it.isNotBlank() }?.let { advanceShardCursor(it) }

        val localPrefs = metadataStore.readLocalLearningPreferences()
        if (SyncMergeRules.shouldInitializeRemoteLearningPreferences(remotePrefs)) {
            val initialized = if (localPrefs.lastModifiedTime <= 0L) {
                val now = DateTimeUtils.getCurrentCompensatedMillis()
                metadataStore.setLocalLearningPreferencesModifiedTime(now)
                localPrefs.copy(lastModifiedTime = now)
            } else {
                localPrefs
            }
            enqueueLearningPreferences(initialized, triggerPush = false)
        } else if (remotePrefs != null && localPrefs.lastModifiedTime > remotePrefs.lastModifiedTime) {
            enqueueLearningPreferences(localPrefs, triggerPush = false)
        }
    }

    private suspend fun applyRemoteDictionaryDependentDelta(
        remoteWords: List<RemoteWordStudyStateDto>,
        remoteGrammars: List<RemoteGrammarStudyStateDto>,
        remoteSessions: List<RemoteLearningSessionDto>
    ): Triple<List<RemoteStudyStateChange.WordStateChanged>, List<RemoteStudyStateChange.GrammarStateChanged>, List<RemoteStudyStateChange.SessionUpdated>> {
        val wordResult = applyRemoteWordStates(remoteWords)
        val grammarResult = applyRemoteGrammarStates(remoteGrammars)
        val appliedSessions = applyRemoteLearningSessions(remoteSessions)

        if (wordResult.unmatchedCount == 0) {
            remoteWords.maxOfOrNull { it.updatedAt ?: "" }?.takeIf { it.isNotBlank() }?.let { advanceWordCursor(it) }
        }
        if (grammarResult.unmatchedCount == 0) {
            remoteGrammars.maxOfOrNull { it.updatedAt ?: "" }?.takeIf { it.isNotBlank() }?.let { advanceGrammarCursor(it) }
        }
        remoteSessions.maxOfOrNull { it.updatedAt ?: "" }?.takeIf { it.isNotBlank() }?.let { advanceSessionCursor(it) }

        return Triple(wordResult.events, grammarResult.events, appliedSessions)
    }

    private data class PullDeltaBundle(
        val meta: RemoteSyncMetaDto?,
        val prefs: RemoteLearningPreferencesDto?,
        val shards: List<RemoteStudyRecordShardDto>,
        val words: List<RemoteWordStudyStateDto>,
        val grammars: List<RemoteGrammarStudyStateDto>,
        val sessions: List<RemoteLearningSessionDto>
    )

    private suspend fun pullDeltaInternal(userId: String) {
        pullDeltaNonDictionaryData(userId)
        pullDeltaDictionaryDependentData(userId)
    }

    private suspend fun pullDeltaNonDictionaryData(userId: String) {
        val remoteMeta = fetchRemoteSyncMeta(userId)
        val remotePrefs = fetchRemoteLearningPreferences(userId)
        val shardCursor = metadataStore.getShardCursor()
        val remoteShards = fetchStudyShardsSince(userId, shardCursor)
        applyRemoteNonDictionaryDelta(remoteMeta, remotePrefs, remoteShards)
    }

    private suspend fun pullDeltaDictionaryDependentData(userId: String) {
        val wordCursor = metadataStore.getWordCursor()
        val grammarCursor = metadataStore.getGrammarCursor()
        val sessionCursor = metadataStore.getSessionCursor()

        val remoteWords = fetchWordStatesSince(userId, wordCursor)
        val remoteGrammars = fetchGrammarStatesSince(userId, grammarCursor)
        val remoteSessions = fetchLearningSessionsSince(userId, sessionCursor)

        val (wordEvents, grammarEvents, sessionEvents) = applyRemoteDictionaryDependentDelta(
            remoteWords,
            remoteGrammars,
            remoteSessions
        )

        wordEvents.forEach { syncEventBus.emit(it) }
        grammarEvents.forEach { syncEventBus.emit(it) }
        sessionEvents.forEach { syncEventBus.emit(it) }
    }

    private suspend fun applyRemoteSyncMeta(meta: RemoteSyncMetaDto) {
        val localEpoch = metadataStore.getResetEpoch()
        if (meta.resetEpoch > localEpoch) {
            val now = DateTimeUtils.getCurrentCompensatedMillis()
            database.withTransaction {
                wordStudyStateDao.resetAllProgress(now)
                wordStudyStateDao.deletePureProgressRows()
                grammarStudyStateDao.resetAllProgress(now)
                grammarStudyStateDao.deletePureProgressRows()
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
                val rawSteps = runCatching {
                    json.decodeFromString<Map<String, Int>>(dto.stepsJson)
                }.getOrDefault(emptyMap())
                val requiredRawIds = (dto.itemRawIds + rawSteps.keys).distinct()
                val rawToIdMap = if (dto.mode == "word") {
                    fetchWordsByRawIdsMap(requiredRawIds).mapValues { it.value.id }
                } else {
                    fetchGrammarsByRawIdsMap(requiredRawIds).mapValues { it.value.id }
                }
                val mappedIds = dto.itemRawIds.mapNotNull { rawToIdMap[it] }
                if (mappedIds.isEmpty()) continue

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

    internal data class ApplyWordResult(
        val events: List<RemoteStudyStateChange.WordStateChanged>,
        val unmatchedCount: Int
    )

    internal data class ApplyGrammarResult(
        val events: List<RemoteStudyStateChange.GrammarStateChanged>,
        val unmatchedCount: Int
    )

    internal suspend fun applyRemoteWordStates(dtos: List<RemoteWordStudyStateDto>): ApplyWordResult {
        if (dtos.isEmpty()) return ApplyWordResult(emptyList(), 0)
        val resetHour = metadataStore.getLearningDayResetHour()
        val today = DateTimeUtils.getLearningDay(resetHour)
        val events = mutableListOf<RemoteStudyStateChange.WordStateChanged>()
        val toInsert = mutableListOf<WordStudyStateEntity>()
        val wordEntityMap = mutableMapOf<Int, com.jian.nemo.core.data.local.entity.WordEntity>()
        var unmatchedCount = 0

        val wordsByRawId = fetchWordsByRawIdsMap(dtos.map { it.wordRawId }.distinct())
        val matchedPairs = dtos.mapNotNull { dto ->
            val wordEntity = wordsByRawId[dto.wordRawId]
            if (wordEntity == null) {
                unmatchedCount++
                null
            } else {
                dto to wordEntity
            }
        }
        val matchedWordIds = matchedPairs.map { it.second.id }.distinct()
        val localStatesById = if (matchedWordIds.isEmpty()) {
            emptyMap()
        } else if (matchedWordIds.size > SQLITE_IN_CHUNK) {
            wordStudyStateDao.getAllSync().associateBy { it.wordId }
        } else {
            wordStudyStateDao.getStatesByIds(matchedWordIds).associateBy { it.wordId }
        }

        val pendingStateById = HashMap<Int, WordStudyStateEntity>()
        for ((dto, wordEntity) in matchedPairs) {
            val local = pendingStateById[wordEntity.id] ?: localStatesById[wordEntity.id]
            if (SyncMergeRules.shouldAcceptRemoteWord(local, dto)) {
                val mapped = dto.toLocalEntity(wordEntity.id)
                pendingStateById[wordEntity.id] = mapped
                wordEntityMap[wordEntity.id] = wordEntity
            }
        }
        toInsert += pendingStateById.values

        if (toInsert.isNotEmpty()) {
            database.withTransaction {
                toInsert.chunked(OUTBOX_WRITE_CHUNK).forEach { chunk ->
                    wordStudyStateDao.insertAll(chunk)
                }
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

    internal suspend fun applyRemoteGrammarStates(dtos: List<RemoteGrammarStudyStateDto>): ApplyGrammarResult {
        if (dtos.isEmpty()) return ApplyGrammarResult(emptyList(), 0)
        val resetHour = metadataStore.getLearningDayResetHour()
        val today = DateTimeUtils.getLearningDay(resetHour)
        val events = mutableListOf<RemoteStudyStateChange.GrammarStateChanged>()
        val toInsert = mutableListOf<GrammarStudyStateEntity>()
        var unmatchedCount = 0

        val grammarsByRawId = fetchGrammarsByRawIdsMap(dtos.map { it.grammarRawId }.distinct())
        val matchedPairs = dtos.mapNotNull { dto ->
            val grammarEntity = grammarsByRawId[dto.grammarRawId]
            if (grammarEntity == null) {
                unmatchedCount++
                null
            } else {
                dto to grammarEntity
            }
        }
        val matchedGrammarIds = matchedPairs.map { it.second.id }.distinct()
        val localStatesById = if (matchedGrammarIds.isEmpty()) {
            emptyMap()
        } else if (matchedGrammarIds.size > SQLITE_IN_CHUNK) {
            grammarStudyStateDao.getAllSync().associateBy { it.grammarId }
        } else {
            grammarStudyStateDao.getStatesByIds(matchedGrammarIds).associateBy { it.grammarId }
        }

        val pendingStateById = HashMap<Int, GrammarStudyStateEntity>()
        for ((dto, grammarEntity) in matchedPairs) {
            val local = pendingStateById[grammarEntity.id] ?: localStatesById[grammarEntity.id]
            if (SyncMergeRules.shouldAcceptRemoteGrammar(local, dto)) {
                pendingStateById[grammarEntity.id] = dto.toLocalEntity(grammarEntity.id)
            }
        }
        toInsert += pendingStateById.values

        if (toInsert.isNotEmpty()) {
            database.withTransaction {
                toInsert.chunked(OUTBOX_WRITE_CHUNK).forEach { chunk ->
                    grammarStudyStateDao.insertAll(chunk)
                }
            }
            val fullGrammarsById = toInsert.map { it.grammarId }
                .distinct()
                .chunked(SQLITE_IN_CHUNK)
                .flatMap { chunk -> grammarDao.getGrammarsByIdsWithUsages(chunk) }
                .associateBy { it.grammar.id }

            for (state in toInsert) {
                val fullGrammar = fullGrammarsById[state.grammarId]?.toDomainModel() ?: continue
                events += RemoteStudyStateChange.GrammarStateChanged(
                    grammarId = state.grammarId,
                    isCompletedOrUnavailable = SyncMergeRules.isGrammarCompletedOrUnavailable(state, today),
                    updatedGrammar = fullGrammar
                )
            }
        }
        return ApplyGrammarResult(events, unmatchedCount)
    }

    private suspend fun fetchWordsByRawIdsMap(rawIds: List<String>): Map<String, com.jian.nemo.core.data.local.entity.WordEntity> {
        if (rawIds.isEmpty()) return emptyMap()
        return if (rawIds.size <= SQLITE_IN_CHUNK) {
            wordDao.getWordsByRawIds(rawIds).associateBy { it.rawId }
        } else {
            rawIds.chunked(SQLITE_IN_CHUNK).flatMap { wordDao.getWordsByRawIds(it) }.associateBy { it.rawId }
        }
    }

    private suspend fun fetchGrammarsByRawIdsMap(rawIds: List<String>): Map<String, com.jian.nemo.core.data.local.entity.GrammarEntity> {
        if (rawIds.isEmpty()) return emptyMap()
        return if (rawIds.size <= SQLITE_IN_CHUNK) {
            grammarDao.getGrammarsByRawIds(rawIds).associateBy { it.rawId }
        } else {
            rawIds.chunked(SQLITE_IN_CHUNK).flatMap { grammarDao.getGrammarsByRawIds(it) }.associateBy { it.rawId }
        }
    }

    internal suspend fun applyRemoteStudyShards(dtos: List<RemoteStudyRecordShardDto>) {
        if (dtos.isEmpty()) return
        val resetEpoch = metadataStore.getResetEpoch()
        val localShardsMap = if (dtos.size > 20) {
            studyRecordShardDao.getAllSync().associateBy { it.date to it.deviceId }
        } else {
            null
        }
        val pendingByKey = LinkedHashMap<Pair<Long, String>, StudyRecordShardEntity>()
        for (dto in dtos) {
            if (dto.resetEpoch < resetEpoch) continue
            val key = dto.date to dto.deviceId
            val local = pendingByKey[key] ?: localShardsMap?.get(key) ?: studyRecordShardDao.getByKey(dto.date, dto.deviceId)
            if (SyncMergeRules.shouldAcceptRemoteShard(local, dto)) {
                pendingByKey[key] = dto.toLocalEntity()
            }
        }
        val toInsert = pendingByKey.values.toList()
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

    private data class FlushOutboxResult(
        val allSucceeded: Boolean,
        val uploadedCount: Int,
        val errorMessage: String? = null
    )

    internal suspend fun flushOutbox(userId: String): Boolean {
        return flushOutboxWithDiagnostics(userId).allSucceeded
    }

    private suspend fun flushOutboxWithDiagnostics(
        userId: String,
        ignoreBackoff: Boolean = false,
        onUploadProgress: (completed: Int, total: Int) -> Unit = { _, _ -> }
    ): FlushOutboxResult = pushMutex.withLock {
        val queryLimitTime = if (ignoreBackoff) Long.MAX_VALUE else System.currentTimeMillis()
        val totalItems = syncOutboxDao.getCount()
        var uploadedCount = 0
        var hasFailure = false
        var lastErrorMessage: String? = null
        val migratedUser = metadataStore.getInitialMigratedUserId()
        val isPhaseAReady = phaseACompletedUserId == userId || migratedUser == userId
        val isPhaseBReady = phaseBCompletedUserId == userId || migratedUser == userId

        val recordBatchDone: (Int) -> Unit = { batchSize ->
            uploadedCount = (uploadedCount + batchSize).coerceAtMost(maxOf(totalItems, uploadedCount + batchSize))
            onUploadProgress(uploadedCount, maxOf(totalItems, uploadedCount))
        }

        val metaErr = flushEntityType(SyncEntityTypes.SYNC_META, queryLimitTime, recordBatchDone) { items ->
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
        if (metaErr != null) {
            hasFailure = true
            lastErrorMessage = metaErr
        }

        if (isPhaseAReady) {
            val prefsErr = flushEntityType(SyncEntityTypes.LEARNING_PREFERENCES, queryLimitTime, recordBatchDone) { items ->
                val latest = items.maxByOrNull { it.clientTimestamp } ?: return@flushEntityType
                val dto = json.decodeFromString<RemoteLearningPreferencesDto>(latest.payloadJson).copy(userId = userId)
                supabase.postgrest[TABLE_LEARNING_PREFERENCES].upsert(dto) {
                    onConflict = "user_id"
                }
            }
            if (prefsErr != null) {
                hasFailure = true
                lastErrorMessage = prefsErr
            }
        }

        val shardErr = flushEntityType(SyncEntityTypes.STUDY_SHARD, queryLimitTime, recordBatchDone) { items ->
            val dtos = items.map { json.decodeFromString<RemoteStudyRecordShardDto>(it.payloadJson).copy(userId = userId) }
            supabase.postgrest[TABLE_STUDY_SHARDS].upsert(dtos) {
                onConflict = "user_id,date,device_id"
            }
        }
        if (shardErr != null) {
            hasFailure = true
            lastErrorMessage = shardErr
        }

        if (isPhaseBReady) {
            val sessionErr = flushEntityType(SyncEntityTypes.LEARNING_SESSION, queryLimitTime, recordBatchDone) { items ->
                val dtos = items.map { json.decodeFromString<RemoteLearningSessionDto>(it.payloadJson).copy(userId = userId) }
                supabase.postgrest[TABLE_LEARNING_SESSIONS].upsert(dtos) {
                    onConflict = "user_id,mode"
                }
            }
            if (sessionErr != null) {
                hasFailure = true
                lastErrorMessage = sessionErr
            }

            val grammarErr = flushEntityType(SyncEntityTypes.GRAMMAR_STATE, queryLimitTime, recordBatchDone) { items ->
                val dtos = items.map { json.decodeFromString<RemoteGrammarStudyStateDto>(it.payloadJson).copy(userId = userId) }
                supabase.postgrest[TABLE_GRAMMAR_STATES].upsert(dtos) {
                    onConflict = "user_id,grammar_raw_id"
                }
            }
            if (grammarErr != null) {
                hasFailure = true
                lastErrorMessage = grammarErr
            }

            val wordErr = flushEntityType(SyncEntityTypes.WORD_STATE, queryLimitTime, recordBatchDone) { items ->
                val dtos = items.map { json.decodeFromString<RemoteWordStudyStateDto>(it.payloadJson).copy(userId = userId) }
                supabase.postgrest[TABLE_WORD_STATES].upsert(dtos) {
                    onConflict = "user_id,word_raw_id"
                }
            }
            if (wordErr != null) {
                hasFailure = true
                lastErrorMessage = wordErr
            }
        }

        FlushOutboxResult(
            allSucceeded = !hasFailure && syncOutboxDao.getCount() == 0,
            uploadedCount = uploadedCount,
            errorMessage = lastErrorMessage
        )
    }

    private suspend fun flushEntityType(
        entityType: String,
        now: Long,
        onBatchSucceeded: (Int) -> Unit = {},
        uploader: suspend (List<SyncOutboxEntity>) -> Unit
    ): String? {
        while (true) {
            val batch = syncOutboxDao.getReadyItemsByType(
                entityType = entityType,
                nowMillis = now,
                limit = OUTBOX_PUSH_BATCH
            )
            if (batch.isEmpty()) return null
            val errorMsg = pushBatch(batch, uploader)
            if (errorMsg != null) return errorMsg
            onBatchSucceeded(batch.size)
            if (batch.size < OUTBOX_PUSH_BATCH) return null
        }
    }

    private suspend fun pushBatch(
        items: List<SyncOutboxEntity>,
        uploader: suspend (List<SyncOutboxEntity>) -> Unit
    ): String? {
        return try {
            uploader(items)
            items.forEach { item ->
                syncOutboxDao.deleteIfNotUpdated(item.entityKey, item.clientTimestamp)
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "批量推送失败: ${e.message}", e)
            val now = System.currentTimeMillis()
            items.forEach { item ->
                val backoffMs = computeRetryBackoffMs(item.retryCount)
                syncOutboxDao.markRetryIfNotUpdated(
                    entityKey = item.entityKey,
                    pushedTimestamp = item.clientTimestamp,
                    nextRetryAt = now + backoffMs
                )
            }
            formatSyncErrorMessage("上传云端失败", e)
        }
    }

    private fun formatSyncErrorMessage(prefix: String, e: Exception): String {
        val detail = e.message?.takeIf { it.isNotBlank() } ?: e::class.java.simpleName
        return "$prefix：$detail"
    }

    internal suspend fun fetchRemoteSyncMeta(userId: String): RemoteSyncMetaDto? {
        return supabase.postgrest[TABLE_SYNC_META]
            .select {
                filter { eq("user_id", userId) }
                limit(1)
            }
            .decodeList<RemoteSyncMetaDto>()
            .firstOrNull()
    }

    internal suspend fun fetchRemoteLearningPreferences(userId: String): RemoteLearningPreferencesDto? {
        return supabase.postgrest[TABLE_LEARNING_PREFERENCES]
            .select {
                filter { eq("user_id", userId) }
                limit(1)
            }
            .decodeList<RemoteLearningPreferencesDto>()
            .firstOrNull()
    }

    private suspend fun fetchAllRemoteWordStates(userId: String): List<RemoteWordStudyStateDto> {
        return fetchPaged { from, to ->
            supabase.postgrest[TABLE_WORD_STATES]
                .select {
                    filter { eq("user_id", userId) }
                    order("updated_at", Order.ASCENDING)
                    order("word_raw_id", Order.ASCENDING)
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
                    order("grammar_raw_id", Order.ASCENDING)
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
                    order("date", Order.ASCENDING)
                    order("device_id", Order.ASCENDING)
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
                    order("word_raw_id", Order.ASCENDING)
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
                    order("grammar_raw_id", Order.ASCENDING)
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
                    order("date", Order.ASCENDING)
                    order("device_id", Order.ASCENDING)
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
                    order("mode", Order.ASCENDING)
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
                    order("mode", Order.ASCENDING)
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
        try {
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
                lastClockCalibrationAtMs = System.currentTimeMillis()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "校准服务端时钟偏移失败: ${e.message}")
        }
    }

    internal suspend fun scheduleRetryWorkerNow() {
        val minNextRetryAt = runCatching { syncOutboxDao.getMinNextRetryAt() }
            .onFailure { if (it is CancellationException) throw it }
            .getOrNull()
        val delayMs = computeNextWorkerDelayMs(minNextRetryAt, System.currentTimeMillis())
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<SyncRetryWorker>()
                .setConstraints(constraints)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BASE_RETRY_BACKOFF_MS, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                RETRY_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    internal fun computeRetryBackoffMs(retryCount: Int): Long {
        val shift = retryCount.coerceAtLeast(0).coerceAtMost(5)
        return min(MAX_RETRY_BACKOFF_MS, BASE_RETRY_BACKOFF_MS * (1L shl shift))
    }

    internal fun computeNextWorkerDelayMs(minNextRetryAt: Long?, nowMs: Long): Long {
        if (minNextRetryAt == null) return MIN_WORKER_DELAY_MS
        return (minNextRetryAt - nowMs).coerceIn(MIN_WORKER_DELAY_MS, MAX_RETRY_BACKOFF_MS)
    }

    companion object {
        private const val TAG = "RealtimeSyncEngine"
        private const val TABLE_WORD_STATES = "user_word_study_states"
        private const val TABLE_GRAMMAR_STATES = "user_grammar_study_states"
        private const val TABLE_STUDY_SHARDS = "user_study_record_shards"
        private const val TABLE_SYNC_META = "user_sync_meta"
        private const val TABLE_LEARNING_SESSIONS = "user_learning_sessions"
        private const val TABLE_LEARNING_PREFERENCES = "user_learning_preferences"
        private const val TABLE_DELETED_ACCOUNTS = "deleted_accounts"
        private const val PUSH_DEBOUNCE_MS = 200L
        private const val REALTIME_CATCHUP_DEBOUNCE_MS = 2_000L
        private const val BACKGROUND_DISCONNECT_DELAY_MS = 30_000L
        private const val CLOCK_CALIBRATION_INTERVAL_MS = 30 * 60 * 1000L
        private const val REALTIME_SUBSCRIBED_SKIP_PULL_MS = 5_000L
        private const val OUTBOX_PUSH_BATCH = 200
        private const val OUTBOX_WRITE_CHUNK = 500
        private const val SQLITE_IN_CHUNK = 500
        private const val PAGE_SIZE = 1000L
        private const val BASE_RETRY_BACKOFF_MS = 10_000L
        private const val MIN_WORKER_DELAY_MS = 10_000L
        private const val MAX_RETRY_BACKOFF_MS = 300_000L
        private const val RETRY_WORK_NAME = "nemo_realtime_sync_retry"
    }
}

private fun WordStudyStateEntity.isEmptyNoOpState(): Boolean =
    repetitionCount == 0 &&
        interval == 0 &&
        firstLearnedDate == null &&
        lastReviewedDate == null &&
        !isFavorite &&
        !isSkipped &&
        buriedUntilDay == 0L &&
        !isDeleted

private fun GrammarStudyStateEntity.isEmptyNoOpState(): Boolean =
    repetitionCount == 0 &&
        interval == 0 &&
        firstLearnedDate == null &&
        lastReviewedDate == null &&
        !isFavorite &&
        !isSkipped &&
        buriedUntilDay == 0L &&
        !isDeleted

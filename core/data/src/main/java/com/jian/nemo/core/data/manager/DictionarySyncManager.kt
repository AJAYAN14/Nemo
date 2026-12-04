package com.jian.nemo.core.data.manager

import android.util.Log
import com.jian.nemo.core.common.util.DateTimeUtils
import com.jian.nemo.core.data.local.dao.*
import com.jian.nemo.core.data.local.entity.*
import com.jian.nemo.core.data.local.NemoDatabase
import com.jian.nemo.core.domain.model.WordDto
import com.jian.nemo.core.domain.model.DictionarySyncResult
import com.jian.nemo.core.domain.model.GrammarDto
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.repository.DictionarySyncStatus
import com.jian.nemo.core.domain.repository.SettingsRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import com.jian.nemo.core.data.util.DataSeedService
import com.jian.nemo.core.domain.repository.ContentRepository
import com.jian.nemo.core.domain.repository.ContentUpdateApplier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.withLock

import javax.inject.Inject
import javax.inject.Singleton
import androidx.room.withTransaction
import io.github.jan.supabase.postgrest.query.filter.PostgrestFilterBuilder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put

@Serializable
data class SyncMetaDto(
    @SerialName("min_compatible_version") val minVersion: Int
)

@Singleton
class DictionarySyncManagerImpl @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val wordDao: WordDao,
    private val grammarDao: GrammarDao,
    private val wordStudyStateDao: WordStudyStateDao,
    private val grammarStudyStateDao: GrammarStudyStateDao,
    private val studyRecordDao: StudyRecordDao,
    private val testRecordDao: TestRecordDao,
    private val wrongAnswerDao: WrongAnswerDao,
    private val grammarWrongAnswerDao: GrammarWrongAnswerDao,
    private val favoriteQuestionDao: FavoriteQuestionDao,
    private val settingsRepository: SettingsRepository,
    private val database: NemoDatabase,

    private val dataSeedService: DataSeedService,
    private val contentRepository: ContentRepository,
    private val contentUpdateApplier: ContentUpdateApplier
) : DictionarySyncManager {
    private val syncMutex = kotlinx.coroutines.sync.Mutex()

    private val _isSyncing = MutableStateFlow(false)
    override val isSyncingFlow: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isBlockingSyncing = MutableStateFlow(false)

    private val _syncStatus = MutableStateFlow(DictionarySyncStatus.Idle)
    override val syncStatusFlow: StateFlow<DictionarySyncStatus> = _syncStatus.asStateFlow()

    private val _readyCheckTrigger = MutableStateFlow(0L)

    private suspend fun checkCountsAndAnchorReady(): Boolean {
        val wordCount = wordDao.getWordCount()
        val grammarCount = grammarDao.getGrammarCount()
        if (wordCount < MIN_WORD_COUNT || grammarCount < MIN_GRAMMAR_COUNT) return false
        val fullSynced = settingsRepository.getIsFullDictionarySynced()
        val lastVersion = settingsRepository.getLastContentVersion()
        return fullSynced || lastVersion > 0
    }

    override suspend fun isDictionaryReady(): Boolean = withContext(Dispatchers.IO) {
        if (_isBlockingSyncing.value) return@withContext false
        checkCountsAndAnchorReady()
    }

    override val isDictionaryReadyFlow: Flow<Boolean> = combine(
        _isBlockingSyncing,
        _readyCheckTrigger,
        settingsRepository.lastContentVersionFlow,
        settingsRepository.isFullDictionarySyncedFlow
    ) { blockingSyncing, _, lastVersion, fullSynced ->
        if (blockingSyncing) {
            false
        } else {
            val wordCount = wordDao.getWordCount()
            val grammarCount = grammarDao.getGrammarCount()
            wordCount >= MIN_WORD_COUNT && grammarCount >= MIN_GRAMMAR_COUNT && (fullSynced || lastVersion > 0)
        }
    }

    override suspend fun performDictionarySync(
        force: Boolean,
        forceIncremental: Boolean
    ): DictionarySyncResult {
        return performDictionarySyncInternal(force, forceIncremental)
    }

    private suspend fun performDictionarySyncInternal(
        force: Boolean = false,
        forceIncremental: Boolean = false
    ): DictionarySyncResult = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val wasReadyBeforeSync = checkCountsAndAnchorReady()
            _isSyncing.value = true
            if (!wasReadyBeforeSync) {
                _isBlockingSyncing.value = true
                _syncStatus.value = DictionarySyncStatus.Syncing
            }
            try {
                Log.d(TAG, "开始检查字典同步...")
                val remoteVersion = contentRepository.getRemoteContentVersion()
                val lastVersion = settingsRepository.getLastContentVersion()

                val hasAppliedV23Fix = settingsRepository.getHasAppliedV23Fix()
                var forceFullSync = force
                if (!hasAppliedV23Fix) {
                    Log.w(TAG, "检测到尚未应用 v23 同形词修复，执行云端全量拉取")
                    forceFullSync = true
                }

                val oldGlobalSyncTimestamp = settingsRepository.getLastDictionarySyncTimestamp()

                var lastWordSyncTimestamp = if (forceFullSync) 0L else settingsRepository.getLastWordSyncTimestamp()
                var lastGrammarSyncTimestamp = if (forceFullSync) 0L else settingsRepository.getLastGrammarSyncTimestamp()
                var lastWordRelationSyncTimestamp = if (forceFullSync) 0L else settingsRepository.getLastWordRelationSyncTimestamp()

                if (!forceFullSync && lastWordSyncTimestamp == 0L && oldGlobalSyncTimestamp > 0L) {
                    lastWordSyncTimestamp = oldGlobalSyncTimestamp
                }
                if (!forceFullSync && lastGrammarSyncTimestamp == 0L && oldGlobalSyncTimestamp > 0L) {
                    lastGrammarSyncTimestamp = oldGlobalSyncTimestamp
                }
                if (!forceFullSync && lastWordRelationSyncTimestamp == 0L && oldGlobalSyncTimestamp > 0L) {
                    lastWordRelationSyncTimestamp = oldGlobalSyncTimestamp
                }

                val wordCount = wordDao.getWordCount()
                val grammarCount = grammarDao.getGrammarCount()
                val isFullSynced = settingsRepository.getIsFullDictionarySynced()
                val isDatabaseIncomplete = wordCount < MIN_WORD_COUNT || grammarCount < MIN_GRAMMAR_COUNT || (!isFullSynced && lastVersion == 0)
                val isAnySyncRequired = lastWordSyncTimestamp == 0L || lastGrammarSyncTimestamp == 0L || lastWordRelationSyncTimestamp == 0L

                Log.i(TAG, "词库同步状态检查: RemoteV=$remoteVersion, LocalV=$lastVersion, WordTS=$lastWordSyncTimestamp, GrammarTS=$lastGrammarSyncTimestamp, WordRelTS=$lastWordRelationSyncTimestamp, WordCount=$wordCount, GrammarCount=$grammarCount, incomplete=$isDatabaseIncomplete, force=$forceFullSync, forceIncremental=$forceIncremental")

                if (forceFullSync || forceIncremental || (remoteVersion != null && (remoteVersion > lastVersion || isDatabaseIncomplete || isAnySyncRequired))) {
                    val isFullSync = forceFullSync || isDatabaseIncomplete || (lastWordSyncTimestamp == 0L && lastGrammarSyncTimestamp == 0L && lastWordRelationSyncTimestamp == 0L)
                    Log.i(TAG, "开始同步词库 (${if (isFullSync) "全量模式" else "增量模式"}): force=$forceFullSync, forceIncremental=$forceIncremental, V$lastVersion -> V$remoteVersion")

                    val (allWords: List<WordDto>, allGrammars: List<GrammarDto>, allWordRelations: List<com.jian.nemo.core.domain.model.WordRelationDto>) = coroutineScope {
                        if (isFullSync) {
                            val w = async { contentRepository.fetchAllRemoteWords() }
                            val g = async { contentRepository.fetchAllRemoteGrammars() }
                            val r = async { contentRepository.fetchAllRemoteWordRelations() }
                            Triple(w.await(), g.await(), r.await())
                        } else {
                            val wordTimestampStr = DateTimeUtils.formatIso8601(java.util.Date(lastWordSyncTimestamp))
                            val grammarTimestampStr = DateTimeUtils.formatIso8601(java.util.Date(lastGrammarSyncTimestamp))
                            val wordRelationTimestampStr = DateTimeUtils.formatIso8601(java.util.Date(lastWordRelationSyncTimestamp))

                            Log.d(TAG, "增量拉取时间戳: Word=$wordTimestampStr, Grammar=$grammarTimestampStr, WordRelation=$wordRelationTimestampStr")

                            val w = async { contentRepository.fetchWordsModifiedSince(wordTimestampStr) }
                            val g = async { contentRepository.fetchGrammarsModifiedSince(grammarTimestampStr) }
                            val r = async { contentRepository.fetchWordRelationsModifiedSince(wordRelationTimestampStr) }
                            Triple(w.await(), g.await(), r.await())
                        }
                    }

                    if (isFullSync && (allWords.size < MIN_WORD_COUNT || allGrammars.size < MIN_GRAMMAR_COUNT)) {
                        throw IllegalStateException("词库全量拉取数据不完整: words=${allWords.size}, grammars=${allGrammars.size}")
                    }

                    Log.i(TAG, "下载完成: ${allWords.size} 单词, ${allGrammars.size} 语法, ${allWordRelations.size} 相关词")

                    if (allWords.isNotEmpty()) {
                        contentUpdateApplier.applyAllWords(allWords, isFullSync)
                    }
                    if (allGrammars.isNotEmpty()) {
                        contentUpdateApplier.applyAllGrammars(allGrammars, isFullSync)
                    }
                    if (allWordRelations.isNotEmpty() || isFullSync) {
                        contentUpdateApplier.applyAllWordRelations(allWordRelations, isFullSync)
                    }

                    // Supabase 的 updated_at 是微秒级，转为毫秒会丢失精度，加 1 毫秒跳过已拉取记录
                    val maxWordTimestamp = allWords.mapNotNull { DateTimeUtils.parseIso8601(it.updatedAt)?.time }.maxOrNull()?.plus(1L) ?: 0L
                    val maxGrammarTimestamp = allGrammars.mapNotNull { DateTimeUtils.parseIso8601(it.updatedAt)?.time }.maxOrNull()?.plus(1L) ?: 0L
                    val maxWordRelationTimestamp = allWordRelations.mapNotNull { DateTimeUtils.parseIso8601(it.createdAt ?: "")?.time }.maxOrNull()?.plus(1L) ?: 0L

                    var newWordSyncTimestamp = maxOf(lastWordSyncTimestamp, maxWordTimestamp)
                    if (isFullSync && newWordSyncTimestamp == 0L) newWordSyncTimestamp = System.currentTimeMillis()
                    if (newWordSyncTimestamp > lastWordSyncTimestamp) {
                        settingsRepository.setLastWordSyncTimestamp(newWordSyncTimestamp)
                    }

                    var newGrammarSyncTimestamp = maxOf(lastGrammarSyncTimestamp, maxGrammarTimestamp)
                    if (isFullSync && newGrammarSyncTimestamp == 0L) newGrammarSyncTimestamp = System.currentTimeMillis()
                    if (newGrammarSyncTimestamp > lastGrammarSyncTimestamp) {
                        settingsRepository.setLastGrammarSyncTimestamp(newGrammarSyncTimestamp)
                    }

                    var newWordRelationSyncTimestamp = maxOf(lastWordRelationSyncTimestamp, maxWordRelationTimestamp)
                    if (isFullSync && newWordRelationSyncTimestamp == 0L) newWordRelationSyncTimestamp = System.currentTimeMillis()
                    if (newWordRelationSyncTimestamp > lastWordRelationSyncTimestamp) {
                        settingsRepository.setLastWordRelationSyncTimestamp(newWordRelationSyncTimestamp)
                    }

                    val finalGlobalTS = maxOf(newWordSyncTimestamp, newGrammarSyncTimestamp, newWordRelationSyncTimestamp)
                    settingsRepository.setLastDictionarySyncTimestamp(finalGlobalTS)

                    remoteVersion?.let {
                        settingsRepository.setLastContentVersion(it)
                    }
                    if (isFullSync) {
                        settingsRepository.setIsFullDictionarySynced(true)
                    }
                    if (!hasAppliedV23Fix) {
                        settingsRepository.setHasAppliedV23Fix(true)
                    }

                    if (checkCountsAndAnchorReady()) {
                        _syncStatus.value = DictionarySyncStatus.Ready
                    }

                    Log.i(TAG, "Dictionary sync task finished")

                    return@withContext DictionarySyncResult(
                        updatedWords = allWords.size,
                        updatedGrammars = allGrammars.size,
                        updatedWordRelations = allWordRelations.size,
                        isFullSync = isFullSync,
                        localVersion = lastVersion,
                        remoteVersion = remoteVersion ?: lastVersion
                    )
                } else {
                    if (checkCountsAndAnchorReady()) {
                        _syncStatus.value = DictionarySyncStatus.Ready
                    }
                    Log.i(TAG, "词库检查结果: 无需更新 (本地 V$lastVersion, 远程 V$remoteVersion)")
                    return@withContext DictionarySyncResult(
                        localVersion = lastVersion,
                        remoteVersion = remoteVersion ?: lastVersion
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "字典同步失败: ${e.message}", e)
                _syncStatus.value = if (checkCountsAndAnchorReady()) {
                    DictionarySyncStatus.Ready
                } else {
                    DictionarySyncStatus.Failed
                }
                DictionarySyncResult()
            } finally {
                _isBlockingSyncing.value = false
                _isSyncing.value = false
                _readyCheckTrigger.value = System.currentTimeMillis()
            }
        }
    }

    companion object {
        private const val TAG = "SupabaseSyncManager"
        private const val MIN_WORD_COUNT = 1000
        private const val MIN_GRAMMAR_COUNT = 200
        private const val TABLE_WORD_STATES = "user_word_states"
        private const val TABLE_GRAMMAR_STATES = "user_grammar_states"
        private const val TABLE_STUDY_RECORDS = "user_study_records"
        private const val TABLE_TEST_RECORDS = "user_test_records"
        private const val TABLE_WRONG_ANSWERS = "user_wrong_answers"
        private const val TABLE_GRAMMAR_WRONG_ANSWERS = "user_grammar_wrong_answers"
        private const val TABLE_FAVORITE_QUESTIONS = "favorite_questions"
        private const val TABLE_USER_SETTINGS = "user_settings"
        private const val TABLE_SYNC_META = "sync_meta"
        private const val BATCH_SIZE = 200
        private const val SYNC_SCHEMA_VERSION = 1
    }


}

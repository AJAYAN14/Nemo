package com.jian.nemo.core.data.sync

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.jian.nemo.core.data.local.NemoDatabase
import com.jian.nemo.core.data.local.dao.GrammarDao
import com.jian.nemo.core.data.local.dao.GrammarStudyStateDao
import com.jian.nemo.core.data.local.dao.StudyRecordDao
import com.jian.nemo.core.data.local.dao.StudyRecordShardDao
import com.jian.nemo.core.data.local.dao.SyncOutboxDao
import com.jian.nemo.core.data.local.dao.UserDao
import com.jian.nemo.core.data.local.dao.WordDao
import com.jian.nemo.core.data.local.dao.WordStudyStateDao
import com.jian.nemo.core.data.local.entity.GrammarEntity
import com.jian.nemo.core.data.local.entity.GrammarStudyStateEntity
import com.jian.nemo.core.data.local.entity.StudyRecordEntity
import com.jian.nemo.core.data.local.entity.StudyRecordShardEntity
import com.jian.nemo.core.data.local.entity.SyncOutboxEntity
import com.jian.nemo.core.data.local.entity.WordEntity
import com.jian.nemo.core.data.local.entity.WordStudyStateEntity
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.sync.ForegroundSyncStatus
import com.jian.nemo.core.domain.sync.FullReconcilePhase
import com.jian.nemo.core.domain.sync.FullReconcileProgress
import com.jian.nemo.core.domain.sync.InitialSyncStatus
import com.jian.nemo.core.domain.sync.PreLogoutSyncResult
import com.jian.nemo.core.domain.sync.SyncEventBus
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.ktor.client.engine.HttpClientEngineBase
import io.ktor.client.engine.HttpClientEngineCapability
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.callContext
import io.ktor.client.plugins.HttpTimeoutCapability
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpProtocolVersion
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.utils.io.InternalAPI
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.ByteReadChannel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RealtimeSyncEngineTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val externalScope = TestScope(testDispatcher)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private lateinit var supabase: SupabaseClient
    private lateinit var realSupabase: SupabaseClient
    private lateinit var fakeHttpEngine: FakeHttpClientEngine
    private lateinit var authPlugin: Auth
    private lateinit var database: NemoDatabase
    private lateinit var wordDao: WordDao
    private lateinit var grammarDao: GrammarDao
    private lateinit var wordStudyStateDao: WordStudyStateDao
    private lateinit var grammarStudyStateDao: GrammarStudyStateDao
    private lateinit var studyRecordDao: StudyRecordDao
    private lateinit var studyRecordShardDao: StudyRecordShardDao
    private lateinit var syncOutboxDao: InMemorySyncOutboxDao
    private lateinit var userDao: UserDao
    private lateinit var metadataStore: SyncMetadataStore
    private lateinit var dictionarySyncManager: DictionarySyncManager
    private lateinit var syncEventBus: SyncEventBus
    private lateinit var context: Context
    private lateinit var engine: RealtimeSyncEngine

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.v(any(), any()) } returns 0
        every { Log.d(any(), any()) } returns 0
        every { Log.i(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0

        mockkStatic("androidx.room.RoomDatabaseKt")
        mockkStatic("io.github.jan.supabase.auth.AuthKt")
        mockkStatic("io.github.jan.supabase.postgrest.PostgrestKt")

        fakeHttpEngine = FakeHttpClientEngine()
        realSupabase = createSupabaseClient(
            supabaseUrl = "https://test.supabase.co",
            supabaseKey = "test-anon-key"
        ) {
            httpEngine = fakeHttpEngine
            defaultSerializer = KotlinXSerializer(json)
            install(Postgrest)
        }

        supabase = mockk(relaxed = true)
        authPlugin = mockk(relaxed = true)
        every { supabase.auth } returns authPlugin
        every { supabase.postgrest } returns realSupabase.postgrest

        val userInfo = mockk<UserInfo>(relaxed = true)
        every { userInfo.id } returns "user-1"
        every { authPlugin.currentUserOrNull() } returns userInfo

        database = mockk(relaxed = true)
        coEvery { database.withTransaction(any<suspend () -> Any?>()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }

        wordDao = mockk(relaxed = true)
        grammarDao = mockk(relaxed = true)
        wordStudyStateDao = mockk(relaxed = true)
        grammarStudyStateDao = mockk(relaxed = true)
        studyRecordDao = mockk(relaxed = true)
        studyRecordShardDao = mockk(relaxed = true)
        syncOutboxDao = InMemorySyncOutboxDao()
        userDao = mockk(relaxed = true)
        every { database.userDao() } returns userDao

        metadataStore = mockk(relaxed = true)
        coEvery { metadataStore.getOrCreateDeviceId() } returns "dev-local"
        coEvery { metadataStore.getResetEpoch() } returns 0L
        coEvery { metadataStore.getLearningDayResetHour() } returns 4
        coEvery { metadataStore.getInitialMigratedUserId() } returns "user-1"

        dictionarySyncManager = mockk(relaxed = true)
        coEvery { dictionarySyncManager.isDictionaryReady() } returns true

        syncEventBus = mockk(relaxed = true)
        context = mockk(relaxed = true)

        engine = RealtimeSyncEngine(
            supabase = supabase,
            database = database,
            wordDao = wordDao,
            grammarDao = grammarDao,
            wordStudyStateDao = wordStudyStateDao,
            grammarStudyStateDao = grammarStudyStateDao,
            studyRecordDao = studyRecordDao,
            studyRecordShardDao = studyRecordShardDao,
            syncOutboxDao = syncOutboxDao,
            metadataStore = metadataStore,
            dictionarySyncManager = dictionarySyncManager,
            syncEventBus = syncEventBus,
            authRepository = dagger.Lazy { mockk(relaxed = true) },
            context = context,
            externalScope = externalScope
        )
    }

    @After
    fun tearDown() {
        externalScope.cancel()
        fakeHttpEngine.close()
        unmockkStatic("androidx.room.RoomDatabaseKt")
        unmockkStatic("io.github.jan.supabase.auth.AuthKt")
        unmockkStatic("io.github.jan.supabase.postgrest.PostgrestKt")
        unmockkStatic(Log::class)
    }

    @Test
    fun `flushOutbox isolates word failures and still pushes shards, prefs, and sessions`() = runTest {
        fakeHttpEngine.handler = { req ->
            if (req.url.encodedPath.endsWith("/user_word_study_states")) {
                throw RuntimeException("word upsert error")
            }
            "[]"
        }

        // 先放 250 条早时间戳 word_state 在队头，再放较晚的 shard / prefs / session 在队尾
        for (i in 1..250) {
            syncOutboxDao.upsert(
                SyncOutboxEntity(
                    entityKey = "word:W_$i",
                    entityType = SyncEntityTypes.WORD_STATE,
                    payloadJson = json.encodeToString(RemoteWordStudyStateDto(userId = "user-1", wordRawId = "W_$i")),
                    clientTimestamp = i.toLong()
                )
            )
        }
        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "shard:20000:dev-local",
                entityType = SyncEntityTypes.STUDY_SHARD,
                payloadJson = json.encodeToString(RemoteStudyRecordShardDto(userId = "user-1", date = 20000L, deviceId = "dev-local")),
                clientTimestamp = 10_000L
            )
        )
        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "prefs:learning",
                entityType = SyncEntityTypes.LEARNING_PREFERENCES,
                payloadJson = json.encodeToString(RemoteLearningPreferencesDto(userId = "user-1", lastModifiedTime = 10_001L)),
                clientTimestamp = 10_001L
            )
        )
        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "session:word",
                entityType = SyncEntityTypes.LEARNING_SESSION,
                payloadJson = json.encodeToString(RemoteLearningSessionDto(userId = "user-1", mode = "word", lastModifiedTime = 10_002L)),
                clientTimestamp = 10_002L
            )
        )

        val result = engine.flushOutbox("user-1")

        assertFalse(result)
        // 队尾的 shard / prefs / session 必须已成功推送并清除，不被前 250 条失败的 word_state 阻塞
        assertEquals(250, syncOutboxDao.getCount())
        assertTrue(syncOutboxDao.items.keys.all { it.startsWith("word:") })
        // 失败的那批(前200条)退避时间应 >= now + 10_000L
        val retried = syncOutboxDao.items["word:W_1"]!!
        assertEquals(1, retried.retryCount)
        assertTrue(retried.nextRetryAt > System.currentTimeMillis() + 5_000L)
    }

    @Test
    fun `flushOutbox drains more than 200 items across multiple batches`() = runTest {
        val uploadedCounts = mutableListOf<Int>()
        fakeHttpEngine.handler = { req ->
            if (req.url.encodedPath.endsWith("/user_word_study_states")) {
                val bodyText = readRequestBodyText(req)
                val count = if (bodyText.isNotBlank()) json.parseToJsonElement(bodyText).jsonArray.size else 0
                uploadedCounts += count
            }
            "[]"
        }

        for (i in 1..450) {
            syncOutboxDao.upsert(
                SyncOutboxEntity(
                    entityKey = "word:W_$i",
                    entityType = SyncEntityTypes.WORD_STATE,
                    payloadJson = json.encodeToString(RemoteWordStudyStateDto(userId = "user-1", wordRawId = "W_$i")),
                    clientTimestamp = i.toLong()
                )
            )
        }

        val result = engine.flushOutbox("user-1")

        assertTrue(result)
        assertEquals(0, syncOutboxDao.getCount())
        assertEquals(listOf(200, 200, 50), uploadedCounts)
    }

    @Test
    fun `backoff and worker delay align without backoff inversion`() {
        assertEquals(10_000L, engine.computeRetryBackoffMs(0))
        assertEquals(20_000L, engine.computeRetryBackoffMs(1))
        assertEquals(40_000L, engine.computeRetryBackoffMs(2))
        assertEquals(80_000L, engine.computeRetryBackoffMs(3))
        assertEquals(160_000L, engine.computeRetryBackoffMs(4))
        assertEquals(300_000L, engine.computeRetryBackoffMs(5))
        assertEquals(300_000L, engine.computeRetryBackoffMs(9))

        assertEquals(10_000L, engine.computeNextWorkerDelayMs(null, 1_000L))
        assertEquals(10_000L, engine.computeNextWorkerDelayMs(5_000L, 1_000L))
        assertEquals(80_000L, engine.computeNextWorkerDelayMs(81_000L, 1_000L))
        assertEquals(300_000L, engine.computeNextWorkerDelayMs(900_000L, 1_000L))
    }

    @Test
    fun `reconcileLocalStudyRecordsWithRemoteShards atomically persists and enqueues existing unpushed shards`() = runTest {
        val localRecord = StudyRecordEntity(
            date = 20000L,
            learnedWords = 12,
            timestamp = 5_000L
        )
        val existingUnpushedShard = StudyRecordShardEntity(
            date = 20000L,
            deviceId = "dev-local",
            learnedWords = 12,
            resetEpoch = 0L,
            lastModifiedTime = 5_000L
        )
        val alreadySyncedOtherDeviceShard = StudyRecordShardEntity(
            date = 20000L,
            deviceId = "dev-other",
            learnedWords = 3,
            resetEpoch = 0L,
            lastModifiedTime = 2_000L
        )
        val remoteShards = listOf(
            RemoteStudyRecordShardDto(
                userId = "user-1",
                date = 20000L,
                deviceId = "dev-other",
                learnedWords = 3,
                resetEpoch = 0L,
                lastModifiedTime = 2_000L
            )
        )

        coEvery { studyRecordDao.getAllStudyRecordsSync() } returns listOf(localRecord)
        coEvery { studyRecordShardDao.getAllSync() } returns listOf(existingUnpushedShard, alreadySyncedOtherDeviceShard)

        engine.reconcileLocalStudyRecordsWithRemoteShards("user-1", remoteShards, forceOverwriteShards = false)

        // 即使 existingLocalShards 非空，远端缺失的 dev-local 分片依然必须入队；而远端已有的 dev-other 不重推
        coVerify(exactly = 1) { database.withTransaction(any<suspend () -> Any?>()) }
        assertEquals(1, syncOutboxDao.getCount())
        assertTrue(syncOutboxDao.items.containsKey("shard:20000:dev-local"))
        assertFalse(syncOutboxDao.items.containsKey("shard:20000:dev-other"))
    }

    @Test(expected = HttpRequestException::class)
    fun `fetchRemoteLearningPreferences propagates network errors instead of swallowing`() = runTest {
        fakeHttpEngine.handler = { req ->
            if (req.url.encodedPath.endsWith("/user_learning_preferences")) {
                throw IllegalStateException("network failure")
            }
            "[]"
        }

        engine.fetchRemoteLearningPreferences("user-1")
    }

    @Test(expected = HttpRequestException::class)
    fun `fetchRemoteSyncMeta propagates network errors instead of swallowing`() = runTest {
        fakeHttpEngine.handler = { req ->
            if (req.url.encodedPath.endsWith("/user_sync_meta")) {
                throw IllegalStateException("network failure")
            }
            "[]"
        }

        engine.fetchRemoteSyncMeta("user-1")
    }

    @Test
    fun `applyRemoteWordStates avoids N+1 queries and writes inside a single transaction`() = runTest {
        val words = (1..3).map { id ->
            WordEntity(
                id = id,
                rawId = "W_$id",
                japanese = "単語$id",
                hiragana = "たんご$id",
                chinese = "中文$id",
                level = "N5"
            )
        }
        val remoteDtos = (1..3).map { id ->
            RemoteWordStudyStateDto(
                userId = "user-1",
                wordRawId = "W_$id",
                repetitionCount = 2,
                lastModifiedTime = 5000L
            )
        }

        coEvery { wordDao.getWordsByRawIds(listOf("W_1", "W_2", "W_3")) } returns words
        coEvery { wordStudyStateDao.getStatesByIds(listOf(1, 2, 3)) } returns listOf(
            WordStudyStateEntity(wordId = 1, repetitionCount = 1, lastModifiedTime = 1000L)
        )

        val result = engine.applyRemoteWordStates(remoteDtos)

        assertEquals(0, result.unmatchedCount)
        assertEquals(3, result.events.size)
        coVerify(exactly = 1) { wordDao.getWordsByRawIds(listOf("W_1", "W_2", "W_3")) }
        coVerify(exactly = 0) { wordDao.getAllWordsSync() }
        coVerify(exactly = 0) { wordDao.getWordByRawId(any()) }
        coVerify(exactly = 1) { database.withTransaction(any<suspend () -> Any?>()) }
        coVerify(exactly = 1) { wordStudyStateDao.insertAll(match { it.size == 3 }) }
    }

    @Test
    fun `enqueueFullReconcile does not mark initial migration complete when flushOutbox fails`() = runTest {
        coEvery { metadataStore.getInitialMigratedUserId() } returns null

        fakeHttpEngine.handler = { req ->
            if (req.method != HttpMethod.Get && req.url.encodedPath.endsWith("/user_learning_preferences")) {
                throw RuntimeException("upload failed")
            }
            "[]"
        }

        coEvery { wordDao.getAllWordsSync() } returns emptyList()
        coEvery { grammarDao.getAllGrammarsSync() } returns emptyList()
        coEvery { wordStudyStateDao.getAllSync() } returns emptyList()
        coEvery { grammarStudyStateDao.getAllSync() } returns emptyList()
        coEvery { studyRecordDao.getAllStudyRecordsSync() } returns emptyList()
        coEvery { studyRecordShardDao.getAllSync() } returns emptyList()

        // 模拟本地已有学习偏好需初始化上传，但上传失败
        coEvery { metadataStore.readLocalLearningPreferences() } returns LearningPreferencesSnapshot(
            dailyGoal = 20,
            grammarDailyGoal = 10,
            learningDayResetHour = 4,
            isRandomNewContentEnabled = true,
            targetRetention = 0.9f,
            learningSteps = "1 10",
            relearningSteps = "1 10",
            sessionBatchSize = 20,
            maxDailyReviews = 0,
            backlogNewItemStrategy = "taste",
            leechThreshold = 5,
            leechAction = "skip",
            learnAheadLimit = 20,
            lastModifiedTime = 1000L
        )

        engine.enqueueFullReconcile()

        coVerify(exactly = 0) { metadataStore.setInitialMigratedUserId(any()) }
        assertEquals(InitialSyncStatus.Failed, engine.initialSyncStatusFlow.value)
    }

    @Test
    fun `reconcileLocalStudyRecordsWithRemoteShards pushes shard when timestamp matches but local count is larger`() = runTest {
        val localRecord = StudyRecordEntity(
            date = 20001L,
            learnedWords = 15,
            timestamp = 5_000L
        )
        val existingShard = StudyRecordShardEntity(
            date = 20001L,
            deviceId = "dev-local",
            learnedWords = 15,
            resetEpoch = 0L,
            lastModifiedTime = 5_000L
        )
        val staleRemoteShard = RemoteStudyRecordShardDto(
            userId = "user-1",
            date = 20001L,
            deviceId = "dev-local",
            learnedWords = 8,
            resetEpoch = 0L,
            lastModifiedTime = 5_000L
        )

        coEvery { studyRecordDao.getAllStudyRecordsSync() } returns listOf(localRecord)
        coEvery { studyRecordShardDao.getAllSync() } returns listOf(existingShard)

        engine.reconcileLocalStudyRecordsWithRemoteShards("user-1", listOf(staleRemoteShard), forceOverwriteShards = false)

        assertEquals(1, syncOutboxDao.getCount())
        assertTrue(syncOutboxDao.items.containsKey("shard:20001:dev-local"))
    }

    @Test
    fun `performScheduledRetry awaits auth initialization before resolving session`() = runTest {
        var initialized = false
        every { authPlugin.currentUserOrNull() } answers {
            if (initialized) {
                mockk<UserInfo>(relaxed = true).apply { every { id } returns "user-1" }
            } else {
                null
            }
        }
        coEvery { authPlugin.awaitInitialization() } coAnswers {
            initialized = true
        }

        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "prefs:learning",
                entityType = SyncEntityTypes.LEARNING_PREFERENCES,
                payloadJson = json.encodeToString(RemoteLearningPreferencesDto(userId = "user-1", lastModifiedTime = 100L)),
                clientTimestamp = 100L
            )
        )

        val result = engine.performScheduledRetry()

        assertTrue(result)
        coVerify(exactly = 1) { authPlugin.awaitInitialization() }
        assertEquals(0, syncOutboxDao.getCount())
    }

    @Test
    fun `reauth session event does not clobber active force reconcile pipeline phase flags`() = runTest {
        val sessionStatusFlow = kotlinx.coroutines.flow.MutableStateFlow<SessionStatus>(SessionStatus.Initializing)
        every { authPlugin.sessionStatus } returns sessionStatusFlow

        // 模拟运行到拉取阶段 A 期间阻塞，等待并发 Authenticated 事件触发
        val prefsFetchStarted = kotlinx.coroutines.CompletableDeferred<Unit>()
        val prefsFetchGate = kotlinx.coroutines.CompletableDeferred<Unit>()
        coEvery { metadataStore.getInitialMigratedUserId() } returns null
        coEvery { wordDao.getAllWordsSync() } returns emptyList()
        coEvery { grammarDao.getAllGrammarsSync() } returns emptyList()
        coEvery { wordStudyStateDao.getAllSync() } returns emptyList()
        coEvery { grammarStudyStateDao.getAllSync() } returns emptyList()
        coEvery { studyRecordDao.getAllStudyRecordsSync() } returns emptyList()
        coEvery { studyRecordShardDao.getAllSync() } returns emptyList()
        coEvery { metadataStore.readLocalLearningPreferences() } returns LearningPreferencesSnapshot(
            dailyGoal = 20,
            grammarDailyGoal = 10,
            learningDayResetHour = 4,
            isRandomNewContentEnabled = true,
            targetRetention = 0.9f,
            learningSteps = "1 10",
            relearningSteps = "1 10",
            sessionBatchSize = 20,
            maxDailyReviews = 0,
            backlogNewItemStrategy = "taste",
            leechThreshold = 5,
            leechAction = "skip",
            learnAheadLimit = 20,
            lastModifiedTime = 1000L
        )

        var wordUploadCalled = false
        fakeHttpEngine.handler = { req ->
            if (req.url.encodedPath.endsWith("/user_learning_preferences") && req.method == HttpMethod.Get) {
                prefsFetchStarted.complete(Unit)
                prefsFetchGate.await()
            } else if (req.url.encodedPath.endsWith("/user_word_study_states") && req.method != HttpMethod.Get) {
                wordUploadCalled = true
            }
            "[]"
        }

        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "word:W_1",
                entityType = SyncEntityTypes.WORD_STATE,
                payloadJson = json.encodeToString(RemoteWordStudyStateDto(userId = "user-1", wordRawId = "W_1")),
                clientTimestamp = 1000L
            )
        )

        engine.startObservingSession()
        sessionStatusFlow.value = SessionStatus.NotAuthenticated(isSignOut = false)
        withContext(Dispatchers.Default) {
            kotlinx.coroutines.delay(50L)
        }
        // 触发同账号强制重登对账，并卡在阶段 A 拉取点
        val reauthJob = launch {
            engine.onAuthenticatedSession("user-1", forceFullReconcile = true)
        }
        reauthJob.join()
        withContext(Dispatchers.Default) {
            withTimeout(5_000L) {
                prefsFetchStarted.await()
            }
            // 并发注入来自 sessionStatus 的 Authenticated，不应打断或清零正在运行的阶段标记
            sessionStatusFlow.value = SessionStatus.Authenticated(mockk<UserSession>(relaxed = true), mockk(relaxed = true))
            kotlinx.coroutines.delay(50L)
            prefsFetchGate.complete(Unit)
            withTimeout(5_000L) {
                engine.initialSyncStatusFlow.first { it == InitialSyncStatus.Ready || it == InitialSyncStatus.Failed }
            }
        }

        assertTrue("并发 Authenticated 事件不得破坏正在运行的阶段 B 标记导致漏推 word_state", wordUploadCalled)
        assertEquals(0, syncOutboxDao.getCount())
        assertEquals(InitialSyncStatus.Ready, engine.initialSyncStatusFlow.value)
    }

    @Test
    fun `enqueueFullReconcile skips zero corpse states when remote has no row`() = runTest {
        coEvery { wordDao.getAllWordsSync() } returns listOf(
            WordEntity(id = 1, rawId = "W_ZERO", japanese = "空", hiragana = "から", chinese = "空", level = "N5"),
            WordEntity(id = 2, rawId = "W_ACTIVE", japanese = "学", hiragana = "がく", chinese = "学", level = "N5")
        )
        coEvery { grammarDao.getAllGrammarsSync() } returns listOf(
            GrammarEntity(id = 10, rawId = "G_ZERO", grammar = "空语法", grammarLevel = "N5")
        )
        coEvery { wordStudyStateDao.getAllSync() } returns listOf(
            WordStudyStateEntity(wordId = 1, repetitionCount = 0, interval = 0, lastModifiedTime = 9000L),
            WordStudyStateEntity(wordId = 2, repetitionCount = 2, interval = 3, firstLearnedDate = 20000L, lastModifiedTime = 9000L)
        )
        coEvery { grammarStudyStateDao.getAllSync() } returns listOf(
            GrammarStudyStateEntity(grammarId = 10, repetitionCount = 0, interval = 0, lastModifiedTime = 9000L)
        )
        coEvery { studyRecordDao.getAllStudyRecordsSync() } returns emptyList()
        coEvery { studyRecordShardDao.getAllSync() } returns emptyList()

        val uploadedWordKeys = mutableListOf<String>()
        var grammarPostCount = 0
        fakeHttpEngine.handler = { req ->
            if (req.method != HttpMethod.Get && req.url.encodedPath.endsWith("/user_word_study_states")) {
                val arr = json.parseToJsonElement(readRequestBodyText(req)).jsonArray
                arr.forEach { uploadedWordKeys += it.toString() }
            }
            if (req.method != HttpMethod.Get && req.url.encodedPath.endsWith("/user_grammar_study_states")) {
                grammarPostCount++
            }
            "[]"
        }

        engine.enqueueFullReconcile(forceOverwriteShards = true)

        assertEquals(1, uploadedWordKeys.size)
        assertTrue(uploadedWordKeys.first().contains("W_ACTIVE"))
        assertFalse(uploadedWordKeys.first().contains("W_ZERO"))
        assertEquals(0, grammarPostCount)
    }

    @Test
    fun `enqueueFullReconcile with forceOverwriteShards aligns remote resetEpoch without wiping imported local data`() = runTest {
        coEvery { metadataStore.getResetEpoch() } returns 1L
        coEvery { wordDao.getAllWordsSync() } returns listOf(
            WordEntity(id = 1, rawId = "W_IMPORTED", japanese = "復", hiragana = "ふく", chinese = "恢复", level = "N5")
        )
        coEvery { grammarDao.getAllGrammarsSync() } returns emptyList()
        coEvery { wordStudyStateDao.getAllSync() } returns listOf(
            WordStudyStateEntity(wordId = 1, repetitionCount = 3, interval = 5, firstLearnedDate = 20000L, lastModifiedTime = 9999L)
        )
        coEvery { grammarStudyStateDao.getAllSync() } returns emptyList()
        coEvery { studyRecordDao.getAllStudyRecordsSync() } returns emptyList()
        coEvery { studyRecordShardDao.getAllSync() } returns emptyList()

        var uploadedWordCount = 0
        fakeHttpEngine.handler = { req ->
            when {
                req.method == HttpMethod.Get && req.url.encodedPath.endsWith("/user_sync_meta") ->
                    """[{"user_id":"user-1","reset_epoch":5,"source_device_id":"other-dev"}]"""
                req.method != HttpMethod.Get && req.url.encodedPath.endsWith("/user_word_study_states") -> {
                    uploadedWordCount += json.parseToJsonElement(readRequestBodyText(req)).jsonArray.size
                    "[]"
                }
                else -> "[]"
            }
        }

        engine.enqueueFullReconcile(forceOverwriteShards = true)

        coVerify(exactly = 0) { wordStudyStateDao.resetAllProgress(any()) }
        coVerify(exactly = 0) { grammarStudyStateDao.resetAllProgress(any()) }
        coVerify(exactly = 1) { metadataStore.setResetEpoch(5L) }
        assertEquals(1, uploadedWordCount)
    }

    @Test
    fun `enqueueFullReconcile continues uploading on externalScope when caller job is cancelled`() = runTest {
        coEvery { wordDao.getAllWordsSync() } returns listOf(
            WordEntity(id = 1, rawId = "W_SAFE", japanese = "保", hiragana = "ほ", chinese = "保护", level = "N5")
        )
        coEvery { grammarDao.getAllGrammarsSync() } returns emptyList()
        coEvery { wordStudyStateDao.getAllSync() } returns listOf(
            WordStudyStateEntity(wordId = 1, repetitionCount = 1, interval = 1, firstLearnedDate = 20000L, lastModifiedTime = 8888L)
        )
        coEvery { grammarStudyStateDao.getAllSync() } returns emptyList()
        coEvery { studyRecordDao.getAllStudyRecordsSync() } returns emptyList()
        coEvery { studyRecordShardDao.getAllSync() } returns emptyList()

        val metaFetchStarted = kotlinx.coroutines.CompletableDeferred<Unit>()
        val metaFetchGate = kotlinx.coroutines.CompletableDeferred<Unit>()
        val uploadDone = kotlinx.coroutines.CompletableDeferred<Unit>()

        fakeHttpEngine.handler = { req ->
            when {
                req.method == HttpMethod.Get && req.url.encodedPath.endsWith("/user_sync_meta") -> {
                    metaFetchStarted.complete(Unit)
                    metaFetchGate.await()
                    "[]"
                }
                req.method != HttpMethod.Get && req.url.encodedPath.endsWith("/user_word_study_states") -> {
                    uploadDone.complete(Unit)
                    "[]"
                }
                else -> "[]"
            }
        }

        val callerJob = launch {
            engine.enqueueFullReconcile(forceOverwriteShards = true)
        }
        withContext(Dispatchers.Default) {
            withTimeout(5_000L) { metaFetchStarted.await() }
            callerJob.cancel()
            metaFetchGate.complete(Unit)
            withTimeout(5_000L) { uploadDone.await() }
            withTimeout(5_000L) {
                engine.initialSyncStatusFlow.first { it == InitialSyncStatus.Ready }
            }
        }

        assertEquals(0, syncOutboxDao.getCount())
    }

    @Test
    fun `realtime word and grammar actions do not advance pull cursors`() = runTest {
        val wordEntity = WordEntity(id = 1, rawId = "W_LATE", japanese = "遅", hiragana = "おそ", chinese = "迟", level = "N5")
        val grammarEntity = GrammarEntity(id = 10, rawId = "G_LATE", grammar = "遅れる", grammarLevel = "N5")
        coEvery { wordDao.getAllWordsSync() } returns listOf(wordEntity)
        coEvery { wordDao.getWordsByRawIds(any()) } returns listOf(wordEntity)
        coEvery { grammarDao.getAllGrammarsSync() } returns listOf(grammarEntity)
        coEvery { grammarDao.getGrammarsByRawIds(any()) } returns listOf(grammarEntity)
        coEvery { wordStudyStateDao.getStatesByIds(any()) } returns emptyList()
        coEvery { grammarStudyStateDao.getStatesByIds(any()) } returns emptyList()

        val wordRecord = kotlinx.serialization.json.buildJsonObject {
            put("user_id", kotlinx.serialization.json.JsonPrimitive("user-1"))
            put("word_raw_id", kotlinx.serialization.json.JsonPrimitive("W_LATE"))
            put("repetition_count", kotlinx.serialization.json.JsonPrimitive(2))
            put("last_modified_time", kotlinx.serialization.json.JsonPrimitive(5000L))
            put("source_device_id", kotlinx.serialization.json.JsonPrimitive("other-device"))
            put("updated_at", kotlinx.serialization.json.JsonPrimitive("2026-12-04T05:56:15.918152+00:00"))
        }
        val grammarRecord = kotlinx.serialization.json.buildJsonObject {
            put("user_id", kotlinx.serialization.json.JsonPrimitive("user-1"))
            put("grammar_raw_id", kotlinx.serialization.json.JsonPrimitive("G_LATE"))
            put("repetition_count", kotlinx.serialization.json.JsonPrimitive(1))
            put("last_modified_time", kotlinx.serialization.json.JsonPrimitive(5000L))
            put("source_device_id", kotlinx.serialization.json.JsonPrimitive("other-device"))
            put("updated_at", kotlinx.serialization.json.JsonPrimitive("2026-12-04T05:56:08.852379+00:00"))
        }

        val wordAction = mockk<PostgresAction.Insert>(relaxed = true)
        every { wordAction.record } returns wordRecord
        val grammarAction = mockk<PostgresAction.Insert>(relaxed = true)
        every { grammarAction.record } returns grammarRecord

        engine.handleWordRealtimeAction(wordAction)
        engine.handleGrammarRealtimeAction(grammarAction)

        coVerify(exactly = 0) { metadataStore.setWordCursor(any()) }
        coVerify(exactly = 0) { metadataStore.setGrammarCursor(any()) }
    }

    @Test
    fun `enqueueFullReconcileWithProgress reports batch upload progress and returns error detail on failure`() = runTest {
        val words = (1..250).map { id ->
            WordEntity(id = id, rawId = "W_$id", japanese = "語$id", hiragana = "ご$id", chinese = "意$id", level = "N5")
        }
        val states = (1..250).map { id ->
            WordStudyStateEntity(wordId = id, repetitionCount = 2, interval = 3, firstLearnedDate = 20000L, lastModifiedTime = 9000L)
        }
        coEvery { wordDao.getAllWordsSync() } returns words
        coEvery { grammarDao.getAllGrammarsSync() } returns emptyList()
        coEvery { wordStudyStateDao.getAllSync() } returns states
        coEvery { grammarStudyStateDao.getAllSync() } returns emptyList()
        coEvery { studyRecordDao.getAllStudyRecordsSync() } returns emptyList()
        coEvery { studyRecordShardDao.getAllSync() } returns emptyList()

        var postBatchCall = 0
        fakeHttpEngine.handler = { req ->
            if (req.method != HttpMethod.Get && req.url.encodedPath.endsWith("/user_word_study_states")) {
                postBatchCall++
                if (postBatchCall == 2) {
                    throw IllegalStateException("timeout simulated")
                }
            }
            "[]"
        }

        val progressEvents = mutableListOf<FullReconcileProgress>()
        val outcome = engine.enqueueFullReconcileWithProgress(forceOverwriteShards = true) {
            progressEvents += it
        }

        assertFalse(outcome.success)
        assertEquals(202, outcome.uploadedItems)
        assertEquals(252, outcome.totalItems)
        assertTrue(outcome.errorMessage?.contains("timeout simulated") == true)
        assertTrue(progressEvents.any { it.phase == FullReconcilePhase.UPLOADING && it.completedItems == 202 && it.totalItems == 252 })
        assertTrue(progressEvents.any { it.phase == FullReconcilePhase.FAILED })
    }

    @Test
    fun `stopForLogoutPreservingLocalData preserves outbox shards and sync cursors`() = runTest {
        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "word:W_1",
                entityType = SyncEntityTypes.WORD_STATE,
                payloadJson = "{}",
                clientTimestamp = 1000L
            )
        )

        engine.stopForLogoutPreservingLocalData()

        assertEquals(1, syncOutboxDao.getCount())
        coVerify(exactly = 0) { studyRecordShardDao.clearAll() }
        coVerify(exactly = 0) { metadataStore.clearSyncCursors() }
    }

    @Test
    fun `flushPendingBeforeLogout returns Ready when outbox is empty`() = runTest {
        val result = engine.flushPendingBeforeLogout()
        assertEquals(PreLogoutSyncResult.Ready, result)
    }

    @Test
    fun `flushPendingBeforeLogout returns PendingFailed when user session is null`() = runTest {
        every { authPlugin.currentUserOrNull() } returns null
        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "word:W_1",
                entityType = SyncEntityTypes.WORD_STATE,
                payloadJson = "{}",
                clientTimestamp = 1000L
            )
        )

        val result = engine.flushPendingBeforeLogout()

        assertEquals(PreLogoutSyncResult.PendingFailed(pendingCount = 1), result)
    }

    @Test
    fun `flushPendingBeforeLogout returns Ready when outbox flushes successfully`() = runTest {
        val dto = RemoteLearningPreferencesDto(
            userId = "user-1",
            dailyGoal = 25,
            grammarDailyGoal = 10,
            learningDayResetHour = 4,
            isRandomNewContentEnabled = true,
            targetRetention = 0.9f,
            learningSteps = "1 10",
            relearningSteps = "1 10",
            sessionBatchSize = 20,
            maxDailyReviews = 0,
            backlogNewItemStrategy = "taste",
            leechThreshold = 5,
            leechAction = "skip",
            learnAheadLimit = 20,
            lastModifiedTime = 2000L,
            sourceDeviceId = "dev-local"
        )
        syncOutboxDao.upsert(
            SyncOutboxEntity(
                entityKey = "prefs:learning",
                entityType = SyncEntityTypes.LEARNING_PREFERENCES,
                payloadJson = json.encodeToString(dto),
                clientTimestamp = 2000L
            )
        )
        fakeHttpEngine.handler = { "[]" }

        val result = engine.flushPendingBeforeLogout()

        assertEquals(PreLogoutSyncResult.Ready, result)
        assertEquals(0, syncOutboxDao.getCount())
    }

    @Test
    fun `foreground concurrent delta pull updates foregroundSyncStatusFlow to Ready and applies word state`() = runTest {
        val wordEntity = WordEntity(id = 1, rawId = "W_MORNING", japanese = "朝", hiragana = "あさ", chinese = "早上", level = "N5")
        coEvery { wordDao.getWordsByRawIds(any()) } returns listOf(wordEntity)
        coEvery { wordStudyStateDao.getStatesByIds(any()) } returns emptyList()

        val requestedPaths = java.util.Collections.synchronizedSet(mutableSetOf<String>())
        val wordPullGate = kotlinx.coroutines.CompletableDeferred<Unit>()
        val wordPullStarted = kotlinx.coroutines.CompletableDeferred<Unit>()

        fakeHttpEngine.handler = { req ->
            requestedPaths += req.url.encodedPath
            when {
                req.url.encodedPath.endsWith("/user_word_study_states") && req.method == HttpMethod.Get -> {
                    wordPullStarted.complete(Unit)
                    wordPullGate.await()
                    """[{"user_id":"user-1","word_raw_id":"W_MORNING","repetition_count":2,"last_modified_time":8000,"updated_at":"2026-12-05T07:00:00Z"}]"""
                }
                else -> "[]"
            }
        }

        engine.onForeground()

        withContext(Dispatchers.Default) {
            withTimeout(5_000L) { wordPullStarted.await() }
            assertEquals(ForegroundSyncStatus.Syncing, engine.foregroundSyncStatusFlow.value)
            wordPullGate.complete(Unit)
            withTimeout(5_000L) {
                engine.foregroundSyncStatusFlow.first { it == ForegroundSyncStatus.Ready }
            }
        }

        assertTrue(requestedPaths.any { it.endsWith("/user_sync_meta") })
        assertTrue(requestedPaths.any { it.endsWith("/user_learning_preferences") })
        assertTrue(requestedPaths.any { it.endsWith("/user_study_record_shards") })
        assertTrue(requestedPaths.any { it.endsWith("/user_word_study_states") })
        assertTrue(requestedPaths.any { it.endsWith("/user_grammar_study_states") })
        assertTrue(requestedPaths.any { it.endsWith("/user_learning_sessions") })
        coVerify(atLeast = 1) { wordStudyStateDao.insertAll(match { list -> list.any { it.wordId == 1 && it.repetitionCount == 2 } }) }
    }

    @Test
    fun `foreground delta pull transitions to Failed on error and recovers via retryForegroundSync`() = runTest {
        var shouldFail = true
        fakeHttpEngine.handler = { req ->
            if (shouldFail && req.url.encodedPath.endsWith("/user_word_study_states")) {
                throw IllegalStateException("network timeout")
            }
            "[]"
        }

        engine.onForeground()

        withContext(Dispatchers.Default) {
            withTimeout(5_000L) {
                engine.foregroundSyncStatusFlow.first { it == ForegroundSyncStatus.Failed }
            }
        }

        shouldFail = false
        engine.retryForegroundSync()

        withContext(Dispatchers.Default) {
            withTimeout(5_000L) {
                engine.foregroundSyncStatusFlow.first { it == ForegroundSyncStatus.Ready }
            }
        }
    }

    @Test
    fun `short background return with subscribed channel does not block foreground button`() = runTest {
        val mockChannel = mockk<RealtimeChannel>(relaxed = true)
        every { mockChannel.status } returns kotlinx.coroutines.flow.MutableStateFlow(RealtimeChannel.Status.SUBSCRIBED)

        fakeHttpEngine.handler = { "[]" }

        engine.onForeground()
        withContext(Dispatchers.Default) {
            withTimeout(5_000L) {
                engine.foregroundSyncStatusFlow.first { it == ForegroundSyncStatus.Ready }
            }
        }
        engine.activeChannel = mockChannel

        val syncStatusHistory = mutableListOf<ForegroundSyncStatus>()
        val collectJob = launch {
            engine.foregroundSyncStatusFlow.collect { syncStatusHistory += it }
        }

        engine.onForeground()
        withContext(Dispatchers.Default) {
            kotlinx.coroutines.delay(100L)
        }
        collectJob.cancel()

        assertFalse(syncStatusHistory.contains(ForegroundSyncStatus.Syncing))
    }

    private class InMemorySyncOutboxDao : SyncOutboxDao {
        val items = linkedMapOf<String, SyncOutboxEntity>()

        override suspend fun upsert(item: SyncOutboxEntity) {
            items[item.entityKey] = item
        }

        override suspend fun upsertAll(items: List<SyncOutboxEntity>) {
            items.forEach { this.items[it.entityKey] = it }
        }

        override suspend fun getReadyItems(nowMillis: Long, limit: Int): List<SyncOutboxEntity> {
            return items.values
                .filter { it.nextRetryAt <= nowMillis }
                .sortedBy { it.clientTimestamp }
                .take(limit)
        }

        override suspend fun getReadyItemsByType(entityType: String, nowMillis: Long, limit: Int): List<SyncOutboxEntity> {
            return items.values
                .filter { it.entityType == entityType && it.nextRetryAt <= nowMillis }
                .sortedBy { it.clientTimestamp }
                .take(limit)
        }

        override suspend fun getMinNextRetryAt(): Long? {
            return items.values.minOfOrNull { it.nextRetryAt }
        }

        override suspend fun getCount(): Int = items.size

        override suspend fun deleteIfNotUpdated(entityKey: String, pushedTimestamp: Long) {
            val cur = items[entityKey] ?: return
            if (cur.clientTimestamp <= pushedTimestamp) {
                items.remove(entityKey)
            }
        }

        override suspend fun markRetryIfNotUpdated(entityKey: String, pushedTimestamp: Long, nextRetryAt: Long) {
            val cur = items[entityKey] ?: return
            if (cur.clientTimestamp <= pushedTimestamp) {
                items[entityKey] = cur.copy(
                    retryCount = cur.retryCount + 1,
                    nextRetryAt = nextRetryAt
                )
            }
        }

        override suspend fun clearAll() {
            items.clear()
        }
    }

    private fun readRequestBodyText(request: HttpRequestData): String {
        return when (val body = request.body) {
            is TextContent -> body.text
            is OutgoingContent.ByteArrayContent -> body.bytes().decodeToString()
            else -> ""
        }
    }

    private class FakeHttpClientEngine : HttpClientEngineBase("fake-supabase") {
        override val config: HttpClientEngineConfig = HttpClientEngineConfig().apply {
            dispatcher = Dispatchers.Unconfined
        }
        override val supportedCapabilities: Set<HttpClientEngineCapability<*>> = setOf(HttpTimeoutCapability)
        var handler: suspend (HttpRequestData) -> String = { "[]" }

        @InternalAPI
        override suspend fun execute(data: HttpRequestData): HttpResponseData {
            val bodyJson = handler(data)
            return HttpResponseData(
                statusCode = HttpStatusCode.OK,
                requestTime = GMTDate(),
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                version = HttpProtocolVersion.HTTP_1_1,
                body = ByteReadChannel(bodyJson),
                callContext = callContext()
            )
        }
    }
}

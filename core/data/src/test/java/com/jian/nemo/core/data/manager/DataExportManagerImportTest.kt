package com.jian.nemo.core.data.manager

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.jian.nemo.core.data.local.NemoDatabase
import com.jian.nemo.core.data.local.dao.FavoriteQuestionDao
import com.jian.nemo.core.data.local.dao.GrammarDao
import com.jian.nemo.core.data.local.dao.GrammarStudyStateDao
import com.jian.nemo.core.data.local.dao.GrammarWrongAnswerDao
import com.jian.nemo.core.data.local.dao.StudyRecordDao
import com.jian.nemo.core.data.local.dao.TestRecordDao
import com.jian.nemo.core.data.local.dao.WordDao
import com.jian.nemo.core.data.local.dao.WordStudyStateDao
import com.jian.nemo.core.data.local.dao.WrongAnswerDao
import com.jian.nemo.core.data.local.entity.GrammarEntity
import com.jian.nemo.core.data.local.entity.GrammarStudyStateEntity
import com.jian.nemo.core.data.local.entity.StudyRecordEntity
import com.jian.nemo.core.data.local.entity.WordEntity
import com.jian.nemo.core.data.local.entity.WordStudyStateEntity
import com.jian.nemo.core.domain.model.ExportInfo
import com.jian.nemo.core.domain.model.GrammarProgress
import com.jian.nemo.core.domain.model.NemoExportData
import com.jian.nemo.core.domain.model.StudyRecordItem
import com.jian.nemo.core.domain.model.UserData
import com.jian.nemo.core.domain.model.UserProfile
import com.jian.nemo.core.domain.model.WordProgress
import com.jian.nemo.core.domain.model.WrongAnswersData
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.repository.SettingsRepository
import com.jian.nemo.core.domain.sync.FullReconcileOutcome
import com.jian.nemo.core.domain.sync.RealtimeSyncController
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DataExportManagerImportTest {

    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    private lateinit var database: NemoDatabase
    private lateinit var wordDao: WordDao
    private lateinit var grammarDao: GrammarDao
    private lateinit var wordStudyStateDao: WordStudyStateDao
    private lateinit var grammarStudyStateDao: GrammarStudyStateDao
    private lateinit var wrongAnswerDao: WrongAnswerDao
    private lateinit var grammarWrongAnswerDao: GrammarWrongAnswerDao
    private lateinit var favoriteQuestionDao: FavoriteQuestionDao
    private lateinit var testRecordDao: TestRecordDao
    private lateinit var studyRecordDao: StudyRecordDao
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var realtimeSyncController: RealtimeSyncController
    private lateinit var dictionarySyncManager: DictionarySyncManager
    private lateinit var context: Context
    private lateinit var manager: DataExportManager

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.d(any(), any()) } returns 0
        every { Log.i(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Log.e(any(), any(), any()) } returns 0

        mockkStatic("androidx.room.RoomDatabaseKt")

        database = mockk(relaxed = true)
        coEvery { database.withTransaction(any<suspend () -> Any?>()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }

        wordDao = mockk(relaxed = true)
        grammarDao = mockk(relaxed = true)
        wordStudyStateDao = mockk(relaxed = true)
        grammarStudyStateDao = mockk(relaxed = true)
        wrongAnswerDao = mockk(relaxed = true)
        grammarWrongAnswerDao = mockk(relaxed = true)
        favoriteQuestionDao = mockk(relaxed = true)
        testRecordDao = mockk(relaxed = true)
        studyRecordDao = mockk(relaxed = true)

        every { database.wordDao() } returns wordDao
        every { database.grammarDao() } returns grammarDao
        every { database.wordStudyStateDao() } returns wordStudyStateDao
        every { database.grammarStudyStateDao() } returns grammarStudyStateDao
        every { database.wrongAnswerDao() } returns wrongAnswerDao
        every { database.grammarWrongAnswerDao() } returns grammarWrongAnswerDao
        every { database.favoriteQuestionDao() } returns favoriteQuestionDao
        every { database.testRecordDao() } returns testRecordDao
        every { database.studyRecordDao() } returns studyRecordDao

        settingsRepository = mockk(relaxed = true)
        realtimeSyncController = mockk(relaxed = true)
        coEvery {
            realtimeSyncController.enqueueFullReconcileWithProgress(
                forceOverwriteShards = any(),
                onProgress = any()
            )
        } returns FullReconcileOutcome(success = true)
        dictionarySyncManager = mockk(relaxed = true)
        coEvery { dictionarySyncManager.isDictionaryReady() } returns true
        context = mockk(relaxed = true)

        manager = DataExportManager(
            database = database,
            settingsRepository = settingsRepository,
            realtimeSyncController = realtimeSyncController,
            dictionarySyncManager = dagger.Lazy { dictionarySyncManager },
            context = context
        )
    }

    @After
    fun tearDown() {
        unmockkStatic(Log::class)
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    @Test
    fun `importMerge overrides reset empty local progress even when backup timestamp is older and lifts timestamp`() = runTest {
        val olderBackupTime = 1_700_000_000_000L
        val newerLocalResetTime = System.currentTimeMillis() + 5_000L

        coEvery { wordDao.getAllWordsSync() } returns listOf(
            WordEntity(id = 1, rawId = "N5_001", japanese = "猫", hiragana = "ねこ", chinese = "猫", level = "N5")
        )
        coEvery { grammarDao.getAllGrammarsSync() } returns listOf(
            GrammarEntity(id = 10, rawId = "G_N5_001", grammar = "は", grammarLevel = "N5")
        )
        coEvery { wordStudyStateDao.getAllSync() } returns listOf(
            WordStudyStateEntity(
                wordId = 1,
                repetitionCount = 0,
                interval = 0,
                firstLearnedDate = null,
                lastReviewedDate = null,
                isFavorite = false,
                lastModifiedTime = newerLocalResetTime
            )
        )
        coEvery { grammarStudyStateDao.getAllSync() } returns listOf(
            GrammarStudyStateEntity(
                grammarId = 10,
                repetitionCount = 0,
                interval = 0,
                firstLearnedDate = null,
                lastReviewedDate = null,
                isFavorite = true,
                lastModifiedTime = newerLocalResetTime
            )
        )
        coEvery { wrongAnswerDao.getAllWrongAnswersSync() } returns emptyList()
        coEvery { grammarWrongAnswerDao.getAllWrongAnswersSync() } returns emptyList()
        coEvery { favoriteQuestionDao.getAllFavoriteQuestionsSync() } returns emptyList()
        coEvery { testRecordDao.getAllTestRecordsSync() } returns emptyList()
        coEvery { studyRecordDao.getAllStudyRecordsSync() } returns emptyList()

        val insertedWords = mutableListOf<WordStudyStateEntity>()
        val insertedGrammars = mutableListOf<GrammarStudyStateEntity>()
        val insertedStudyRecords = mutableListOf<StudyRecordEntity>()
        coEvery { wordStudyStateDao.insert(capture(insertedWords)) } returns Unit
        coEvery { grammarStudyStateDao.insert(capture(insertedGrammars)) } returns Unit
        coEvery { studyRecordDao.insert(capture(insertedStudyRecords)) } returns Unit

        val exportData = NemoExportData(
            exportInfo = ExportInfo(
                appName = "Nemo",
                version = 2,
                exportDate = "2026-12-01T00:00:00Z"
            ),
            userData = UserData(
                profile = UserProfile(
                    userId = "old-user",
                    username = "OldUser",
                    email = "old@example.com"
                ),
                wordProgress = listOf(
                    WordProgress(
                        wordId = 999,
                        srsLevel = 4,
                        stability = 12f,
                        difficulty = 4f,
                        interval = 14,
                        nextReviewDate = 20500L,
                        isFavorite = true,
                        isSkipped = false,
                        lastModifiedTime = olderBackupTime,
                        lastReviewedDate = 20486L,
                        firstLearnedDate = 20400L,
                        type = 2,
                        rawId = "N5_001"
                    )
                ),
                grammarProgress = listOf(
                    GrammarProgress(
                        grammarId = 888,
                        srsLevel = 3,
                        stability = 8f,
                        difficulty = 5f,
                        interval = 7,
                        nextReviewDate = 20500L,
                        isFavorite = false,
                        isSkipped = false,
                        lastModifiedTime = olderBackupTime,
                        lastReviewedDate = 20493L,
                        firstLearnedDate = 20410L,
                        type = 2,
                        rawId = "G_N5_001"
                    )
                ),
                wrongAnswers = WrongAnswersData(words = emptyList(), grammars = emptyList()),
                testRecords = emptyList(),
                studyRecords = listOf(
                    StudyRecordItem(
                        date = 20486L,
                        learnedWords = 15,
                        learnedGrammars = 3,
                        reviewedWords = 20,
                        reviewedGrammars = 5,
                        timestamp = olderBackupTime
                    )
                ),
                favoriteQuestions = emptyList()
            )
        )

        val beforeImport = System.currentTimeMillis() - 10_000L
        val result = manager.importData(json.encodeToString(exportData), ImportStrategy.MERGE)

        assertTrue(result.success)
        assertEquals(1, insertedWords.size)
        assertEquals(4, insertedWords[0].repetitionCount)
        assertEquals(14, insertedWords[0].interval)
        assertTrue(insertedWords[0].lastModifiedTime >= beforeImport)

        assertEquals(1, insertedGrammars.size)
        assertEquals(3, insertedGrammars[0].repetitionCount)
        assertTrue("保留重置前已收藏标记", insertedGrammars[0].isFavorite)
        assertTrue(insertedGrammars[0].lastModifiedTime >= beforeImport)

        assertEquals(1, insertedStudyRecords.size)
        assertTrue(insertedStudyRecords[0].timestamp >= beforeImport)
        coVerify(exactly = 1) {
            realtimeSyncController.enqueueFullReconcileWithProgress(
                forceOverwriteShards = true,
                onProgress = any()
            )
        }
    }
}

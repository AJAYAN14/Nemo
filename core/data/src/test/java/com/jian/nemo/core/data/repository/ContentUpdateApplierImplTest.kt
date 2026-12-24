package com.jian.nemo.core.data.repository

import android.util.Log
import androidx.room.withTransaction
import com.jian.nemo.core.data.local.NemoDatabase
import com.jian.nemo.core.data.local.dao.GrammarDao
import com.jian.nemo.core.data.local.dao.GrammarExampleDao
import com.jian.nemo.core.data.local.dao.GrammarTestQuestionDao
import com.jian.nemo.core.data.local.dao.GrammarUsageDao
import com.jian.nemo.core.data.local.dao.WordDao
import com.jian.nemo.core.data.local.dao.WordRelationDao
import com.jian.nemo.core.domain.model.GrammarContentDto
import com.jian.nemo.core.domain.model.GrammarDto
import com.jian.nemo.core.domain.model.RemoteGrammarTestQuestionDto
import com.jian.nemo.core.domain.model.WordDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ContentUpdateApplierImplTest {

    private lateinit var database: NemoDatabase
    private lateinit var wordDao: WordDao
    private lateinit var grammarDao: GrammarDao
    private lateinit var grammarUsageDao: GrammarUsageDao
    private lateinit var grammarExampleDao: GrammarExampleDao
    private lateinit var wordRelationDao: WordRelationDao
    private lateinit var grammarTestQuestionDao: GrammarTestQuestionDao
    private lateinit var applier: ContentUpdateApplierImpl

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
        database = mockk(relaxed = true)
        coEvery { database.withTransaction(any<suspend () -> Any?>()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }

        wordDao = mockk(relaxed = true)
        grammarDao = mockk(relaxed = true)
        grammarUsageDao = mockk(relaxed = true)
        grammarExampleDao = mockk(relaxed = true)
        wordRelationDao = mockk(relaxed = true)
        grammarTestQuestionDao = mockk(relaxed = true)

        applier = ContentUpdateApplierImpl(
            database = database,
            wordDao = wordDao,
            grammarDao = grammarDao,
            grammarUsageDao = grammarUsageDao,
            grammarExampleDao = grammarExampleDao,
            wordRelationDao = wordRelationDao,
            grammarTestQuestionDao = grammarTestQuestionDao,
            json = Json { ignoreUnknownKeys = true }
        )
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
        unmockkStatic(Log::class)
    }

    @Test
    fun `applyAllWords full sync chunks delisting below SQLite 999 limit and uses transaction`() = runTest {
        val remoteWords = (1..1500).map { id ->
            WordDto(
                id = id,
                japanese = "単語$id",
                hiragana = "たんご$id",
                chinese = "释义$id",
                level = "N5",
                rawId = "N5_$id"
            )
        }
        val localActiveIds = (1..2700).toList()
        val delistChunks = mutableListOf<List<Int>>()

        coEvery { wordDao.getActiveWordIds() } returns localActiveIds
        coEvery { wordDao.markAsDelisted(capture(delistChunks)) } answers {
            firstArg<List<Int>>().size
        }

        applier.applyAllWords(remoteWords, isFullSync = true)

        coVerify(exactly = 1) { database.withTransaction(any<suspend () -> Any?>()) }
        coVerify(exactly = 0) { wordDao.markAllMissingAsDelisted(any()) }
        assertTrue(delistChunks.isNotEmpty())
        assertTrue(delistChunks.all { it.size <= 500 })
        val totalDelisted = delistChunks.flatten()
        assertTrue(totalDelisted == (1501..2700).toList())
    }

    @Test
    fun `applyAllGrammars full sync uses transaction and chunks delisting below SQLite 999 limit`() = runTest {
        val remoteGrammars = (1..1050).map { id ->
            GrammarDto(
                id = id,
                rawId = "G_$id",
                level = "N4",
                title = "语法$id",
                content = GrammarContentDto(usages = emptyList())
            )
        }
        val localActiveIds = (1..2200).toList()
        val delistChunks = mutableListOf<List<Int>>()

        coEvery { grammarDao.getActiveGrammarIds() } returns localActiveIds
        coEvery { grammarDao.markAsDelisted(capture(delistChunks)) } answers {
            firstArg<List<Int>>().size
        }

        applier.applyAllGrammars(remoteGrammars, isFullSync = true)

        coVerify(exactly = 1) { database.withTransaction(any<suspend () -> Any?>()) }
        coVerify(exactly = 0) { grammarDao.markAllMissingAsDelisted(any()) }
        assertTrue(delistChunks.all { it.size <= 500 })
        assertTrue(delistChunks.flatten() == (1051..2200).toList())
    }

    @Test
    fun `applyAllGrammarTestQuestions full sync uses transaction and chunks delisting`() = runTest {
        val remoteQuestions = (1..600).map { index ->
            RemoteGrammarTestQuestionDto(
                id = "GT_N5_$index",
                level = "N5",
                targetGrammarId = "N5_001",
                targetUsageIndex = 0,
                type = "CHOICE",
                question = "問題$index",
                options = listOf("は", "が", "に", "を"),
                correctIndex = 0,
                explanation = "解説$index"
            )
        }
        val localActiveIds = (1..1200).map { "GT_N5_$it" }
        val delistChunks = mutableListOf<List<String>>()

        coEvery { grammarTestQuestionDao.getActiveIds() } returns localActiveIds
        coEvery { grammarTestQuestionDao.markAsDelisted(capture(delistChunks)) } answers {
            firstArg<List<String>>().size
        }

        applier.applyAllGrammarTestQuestions(remoteQuestions, isFullSync = true)

        coVerify(exactly = 1) { database.withTransaction(any<suspend () -> Any?>()) }
        assertTrue(delistChunks.isNotEmpty())
        assertTrue(delistChunks.all { it.size <= 500 })
        assertTrue(delistChunks.flatten() == (601..1200).map { "GT_N5_$it" })
    }
}

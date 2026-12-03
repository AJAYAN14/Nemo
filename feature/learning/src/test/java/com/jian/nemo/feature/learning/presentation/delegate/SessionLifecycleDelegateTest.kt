package com.jian.nemo.feature.learning.presentation.delegate

import com.jian.nemo.core.common.Result
import com.jian.nemo.core.domain.model.DictionarySyncResult
import com.jian.nemo.core.domain.model.Word
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.repository.DictionarySyncStatus
import com.jian.nemo.core.domain.repository.GrammarRepository
import com.jian.nemo.core.domain.repository.SettingsRepository
import com.jian.nemo.core.domain.repository.WordRepository
import com.jian.nemo.core.domain.sync.InitialSyncStatus
import com.jian.nemo.core.domain.sync.RealtimeSyncController
import com.jian.nemo.core.domain.usecase.grammar.GetDueGrammarsUseCase
import com.jian.nemo.core.domain.usecase.grammar.GetLearningGrammarsUseCase
import com.jian.nemo.core.domain.usecase.grammar.GetNewGrammarsUseCase
import com.jian.nemo.core.domain.usecase.grammar.GetTodayLearnedGrammarsCountUseCase
import com.jian.nemo.core.domain.usecase.word.GetDueWordsUseCase
import com.jian.nemo.core.domain.usecase.word.GetLearningWordsUseCase
import com.jian.nemo.core.domain.usecase.word.GetNewWordsUseCase
import com.jian.nemo.core.domain.usecase.word.GetTodayLearnedWordsCountUseCase
import com.jian.nemo.core.data.manager.CloudBackupManager
import com.jian.nemo.feature.learning.domain.LearningSessionPolicy
import com.jian.nemo.feature.learning.domain.SessionLoadResult
import com.jian.nemo.feature.learning.domain.SessionLoader
import com.jian.nemo.feature.learning.domain.SrsIntervalPreview
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.feature.learning.presentation.LearningStatus
import com.jian.nemo.feature.learning.presentation.LearningUiState
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * SessionLifecycleDelegate 独立单元测试 (系统设计 §8.1.2 / UserStory US-2 / F2)
 *
 * 覆盖：
 * 1. exitLearning: 清空快照、清空计时、彻底重置 UI 状态
 * 2. changeLearningMode: 切换模式并触发新模式会话启动
 * 3. handleStart: 设置 Loading 状态，清空快照，加载新会话
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionLifecycleDelegateTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private val stateFlow = MutableStateFlow(LearningUiState())
    private val testStateUpdater = object : StateUpdater {
        override fun update(transform: (LearningUiState) -> LearningUiState) {
            stateFlow.update(transform)
        }
        override val currentState: LearningUiState get() = stateFlow.value
    }

    private val sessionState = LearningSessionState()
    private val sessionLoader = mockk<SessionLoader>(relaxed = true)
    private val learningSessionPolicy = mockk<LearningSessionPolicy>(relaxed = true)
    private val wordRepository = mockk<WordRepository>(relaxed = true)
    private val grammarRepository = mockk<GrammarRepository>(relaxed = true)
    private val getNewWordsUseCase = mockk<GetNewWordsUseCase>(relaxed = true)
    private val getDueWordsUseCase = mockk<GetDueWordsUseCase>(relaxed = true)
    private val getLearningWordsUseCase = mockk<GetLearningWordsUseCase>(relaxed = true)
    private val getTodayLearnedWordsCountUseCase = mockk<GetTodayLearnedWordsCountUseCase>(relaxed = true)
    private val getNewGrammarsUseCase = mockk<GetNewGrammarsUseCase>(relaxed = true)
    private val getDueGrammarsUseCase = mockk<GetDueGrammarsUseCase>(relaxed = true)
    private val getLearningGrammarsUseCase = mockk<GetLearningGrammarsUseCase>(relaxed = true)
    private val getTodayLearnedGrammarsCountUseCase = mockk<GetTodayLearnedGrammarsCountUseCase>(relaxed = true)
    private val settingsRepository = mockk<SettingsRepository>(relaxed = true)
    private val cloudBackupManager = mockk<CloudBackupManager>(relaxed = true)
    private val settingsDelegate = mockk<SettingsDelegate>(relaxed = true)
    private val undoDelegate = mockk<UndoDelegate>(relaxed = true)
    private val statsTimerDelegate = mockk<StatsTimerDelegate>(relaxed = true)
    private val queueNavigationDelegate = mockk<QueueNavigationDelegate>(relaxed = true)
    private val srsIntervalPreview = mockk<SrsIntervalPreview>(relaxed = true)

    private lateinit var sessionLifecycleDelegate: SessionLifecycleDelegate

    private fun createTestWord(id: Int): Word {
        return Word(
            id = id,
            rawId = "test_$id",
            japanese = "言葉$id",
            hiragana = "ことば",
            chinese = "词汇",
            level = "N1",
            repetitionCount = 0,
            interval = 0,
            type = 0
        )
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        every { settingsRepository.dailyGoalFlow } returns flowOf(20)
        every { settingsRepository.grammarDailyGoalFlow } returns flowOf(20)
        every { settingsRepository.learningDayResetHourFlow } returns flowOf(4)
        every { settingsRepository.wordLapsesFlow } returns flowOf(emptyMap())
        every { settingsRepository.grammarLapsesFlow } returns flowOf(emptyMap())
        every { settingsRepository.sessionBatchSizeFlow } returns flowOf(20)
        every { settingsRepository.backlogNewItemStrategyFlow } returns flowOf("FIFO")
        every { settingsRepository.maxDailyReviewsFlow } returns flowOf(50)
        every { settingsRepository.isRandomNewContentEnabledFlow } returns flowOf(false)
        coEvery { settingsRepository.getWordSession() } returns flowOf(null)
        coEvery { settingsRepository.getGrammarSession() } returns flowOf(null)

        every { getTodayLearnedWordsCountUseCase() } returns flowOf(Result.Success(5))
        every { getTodayLearnedGrammarsCountUseCase() } returns flowOf(Result.Success(3))
        every { wordRepository.getDueWordsCount(any()) } returns flowOf(10)
        every { grammarRepository.getDueGrammarsCount(any()) } returns flowOf(8)

        sessionLifecycleDelegate = SessionLifecycleDelegate(
            sessionLoader = sessionLoader,
            learningSessionPolicy = learningSessionPolicy,
            wordRepository = wordRepository,
            grammarRepository = grammarRepository,
            getNewWordsUseCase = getNewWordsUseCase,
            getDueWordsUseCase = getDueWordsUseCase,
            getLearningWordsUseCase = getLearningWordsUseCase,
            getTodayLearnedWordsCountUseCase = getTodayLearnedWordsCountUseCase,
            getNewGrammarsUseCase = getNewGrammarsUseCase,
            getDueGrammarsUseCase = getDueGrammarsUseCase,
            getLearningGrammarsUseCase = getLearningGrammarsUseCase,
            getTodayLearnedGrammarsCountUseCase = getTodayLearnedGrammarsCountUseCase,
            settingsRepository = settingsRepository,
            cloudBackupManager = cloudBackupManager,
            sessionState = sessionState,
            stateUpdater = testStateUpdater,
            scope = testScope,
            settingsDelegate = settingsDelegate,
            undoDelegate = undoDelegate,
            statsTimerDelegate = statsTimerDelegate,
            queueNavigationDelegate = queueNavigationDelegate,
            srsIntervalPreview = srsIntervalPreview
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `exitLearning - resets UI state, clears snapshots and clears timer`() {
        testStateUpdater.update {
            it.copy(
                learningMode = LearningMode.Word,
                completedToday = 15,
                status = LearningStatus.Learning
            )
        }

        sessionLifecycleDelegate.exitLearning()

        verify(exactly = 1) { undoDelegate.clearSnapshots() }
        verify(exactly = 1) { statsTimerDelegate.clearSessionTimer() }
        assertEquals(LearningUiState(), testStateUpdater.currentState)
    }

    @Test
    fun `changeLearningMode - updates mode and triggers handleStart`() = testScope.runTest {
        testStateUpdater.update { it.copy(learningMode = LearningMode.Word) }

        sessionLifecycleDelegate.changeLearningMode(LearningMode.Grammar)
        testScheduler.runCurrent()

        assertEquals(LearningMode.Grammar, testStateUpdater.currentState.learningMode)
        verify(atLeast = 1) { undoDelegate.clearSnapshots() }
    }

    @Test
    fun `handleStart - sets status to Loading and transitions to Learning when new session loaded`() = testScope.runTest {
        val word = createTestWord(1)
        coEvery {
            sessionLoader.loadSession<Word>(
                level = any(),
                dailyGoal = any(),
                completedToday = any(),
                savedSession = any(),
                getItemsByIds = any(),
                getDueItems = any(),
                getNewItems = any(),
                getLearningItems = any(),
                getItemId = any(),
                filterByLevel = any(),
                isItemNew = any(),
                sessionBatchSize = any(),
                backlogStrategy = any(),
                maxDailyReviews = any(),
                todayReviewedCount = any(),
                todayEpochDay = any()
            )
        } returns SessionLoadResult.NewSession(
            items = listOf(word),
            dueCount = 0,
            newCount = 1,
            dailyGoal = 20,
            completedToday = 5
        )

        testStateUpdater.update { it.copy(status = LearningStatus.Idle) }

        sessionLifecycleDelegate.handleStart()

        // 验证执行完毕后进入 Learning 状态，且各属性正确装填
        advanceUntilIdle()
        assertEquals(LearningStatus.Learning, testStateUpdater.currentState.status)
        assertEquals("GLOBAL", testStateUpdater.currentState.selectedLevel)
        assertEquals(word, testStateUpdater.currentState.currentWord)
        assertEquals(20, testStateUpdater.currentState.dailyGoal)
        assertEquals(5, testStateUpdater.currentState.completedToday)
        verify(exactly = 1) { undoDelegate.clearSnapshots() }
    }

    @Test
    fun `handleStart - enters PreparingData and never clears session when dictionary fails to prepare`() = testScope.runTest {
        val dictManager = mockk<DictionarySyncManager>(relaxed = true)
        val syncController = mockk<RealtimeSyncController>(relaxed = true)
        every { dictManager.isSyncingFlow } returns MutableStateFlow(false)
        every { dictManager.syncStatusFlow } returns MutableStateFlow(DictionarySyncStatus.Failed)
        coEvery { dictManager.isDictionaryReady() } returns false
        coEvery { dictManager.performDictionarySync(any(), any()) } returns DictionarySyncResult()
        every { syncController.initialSyncStatusFlow } returns MutableStateFlow(InitialSyncStatus.Ready)
        coEvery { syncController.isInitialSyncCompletedForCurrentUser() } returns true

        val guardedDelegate = SessionLifecycleDelegate(
            sessionLoader = sessionLoader,
            learningSessionPolicy = learningSessionPolicy,
            wordRepository = wordRepository,
            grammarRepository = grammarRepository,
            getNewWordsUseCase = getNewWordsUseCase,
            getDueWordsUseCase = getDueWordsUseCase,
            getLearningWordsUseCase = getLearningWordsUseCase,
            getTodayLearnedWordsCountUseCase = getTodayLearnedWordsCountUseCase,
            getNewGrammarsUseCase = getNewGrammarsUseCase,
            getDueGrammarsUseCase = getDueGrammarsUseCase,
            getLearningGrammarsUseCase = getLearningGrammarsUseCase,
            getTodayLearnedGrammarsCountUseCase = getTodayLearnedGrammarsCountUseCase,
            settingsRepository = settingsRepository,
            cloudBackupManager = cloudBackupManager,
            sessionState = sessionState,
            stateUpdater = testStateUpdater,
            scope = testScope,
            settingsDelegate = settingsDelegate,
            undoDelegate = undoDelegate,
            statsTimerDelegate = statsTimerDelegate,
            queueNavigationDelegate = queueNavigationDelegate,
            srsIntervalPreview = srsIntervalPreview,
            dictionarySyncManager = dictManager,
            realtimeSyncController = syncController
        )

        guardedDelegate.handleStart()
        advanceUntilIdle()

        assertEquals(LearningStatus.Error, testStateUpdater.currentState.status)
        verify(exactly = 0) { queueNavigationDelegate.clearSession() }
    }

    @Test
    fun `handleStart - waits in PreparingData then loads session once dictionary and initial sync become ready`() = testScope.runTest {
        val word = createTestWord(2)
        val dictManager = mockk<DictionarySyncManager>(relaxed = true)
        val syncController = mockk<RealtimeSyncController>(relaxed = true)
        var ready = false
        val syncStatusFlow = MutableStateFlow(DictionarySyncStatus.Syncing)
        val initialStatusFlow = MutableStateFlow(InitialSyncStatus.Syncing)

        every { dictManager.isSyncingFlow } returns MutableStateFlow(false)
        every { dictManager.syncStatusFlow } returns syncStatusFlow
        coEvery { dictManager.isDictionaryReady() } answers { ready }
        coEvery { dictManager.performDictionarySync(any(), any()) } answers {
            ready = true
            syncStatusFlow.value = DictionarySyncStatus.Ready
            DictionarySyncResult(updatedWords = 1000, updatedGrammars = 200)
        }
        every { syncController.initialSyncStatusFlow } returns initialStatusFlow
        coEvery { syncController.isInitialSyncCompletedForCurrentUser() } answers {
            initialStatusFlow.value == InitialSyncStatus.Ready
        }
        coEvery {
            sessionLoader.loadSession<Word>(
                level = any(),
                dailyGoal = any(),
                completedToday = any(),
                savedSession = any(),
                getItemsByIds = any(),
                getDueItems = any(),
                getNewItems = any(),
                getLearningItems = any(),
                getItemId = any(),
                filterByLevel = any(),
                isItemNew = any(),
                sessionBatchSize = any(),
                backlogStrategy = any(),
                maxDailyReviews = any(),
                todayReviewedCount = any(),
                todayEpochDay = any()
            )
        } returns SessionLoadResult.NewSession(
            items = listOf(word),
            dueCount = 0,
            newCount = 1,
            dailyGoal = 20,
            completedToday = 5
        )

        val guardedDelegate = SessionLifecycleDelegate(
            sessionLoader = sessionLoader,
            learningSessionPolicy = learningSessionPolicy,
            wordRepository = wordRepository,
            grammarRepository = grammarRepository,
            getNewWordsUseCase = getNewWordsUseCase,
            getDueWordsUseCase = getDueWordsUseCase,
            getLearningWordsUseCase = getLearningWordsUseCase,
            getTodayLearnedWordsCountUseCase = getTodayLearnedWordsCountUseCase,
            getNewGrammarsUseCase = getNewGrammarsUseCase,
            getDueGrammarsUseCase = getDueGrammarsUseCase,
            getLearningGrammarsUseCase = getLearningGrammarsUseCase,
            getTodayLearnedGrammarsCountUseCase = getTodayLearnedGrammarsCountUseCase,
            settingsRepository = settingsRepository,
            cloudBackupManager = cloudBackupManager,
            sessionState = sessionState,
            stateUpdater = testStateUpdater,
            scope = testScope,
            settingsDelegate = settingsDelegate,
            undoDelegate = undoDelegate,
            statsTimerDelegate = statsTimerDelegate,
            queueNavigationDelegate = queueNavigationDelegate,
            srsIntervalPreview = srsIntervalPreview,
            dictionarySyncManager = dictManager,
            realtimeSyncController = syncController
        )

        guardedDelegate.handleStart()
        runCurrent()
        assertEquals(LearningStatus.PreparingData, testStateUpdater.currentState.status)
        verify(exactly = 0) { queueNavigationDelegate.clearSession() }

        initialStatusFlow.value = InitialSyncStatus.Ready
        advanceUntilIdle()

        assertEquals(LearningStatus.Learning, testStateUpdater.currentState.status)
        assertEquals(word, testStateUpdater.currentState.currentWord)
    }

    @Test
    fun `handleBonusStart - uses learningDayResetHourFlow to lock session day and partition overdue items`() = testScope.runTest {
        val customResetHour = 6
        val expectedLogicalDay = com.jian.nemo.core.common.util.DateTimeUtils.getLearningDay(customResetHour)
        val dueWord = createTestWord(101).copy(repetitionCount = 2, type = 2, interval = 3)
        every { settingsRepository.learningDayResetHourFlow } returns flowOf(customResetHour)
        every { getDueWordsUseCase() } returns flowOf(Result.Success(listOf(dueWord)))
        every {
            learningSessionPolicy.partitionOverdueItems(listOf(dueWord), expectedLogicalDay)
        } returns com.jian.nemo.feature.learning.domain.OverduePartition(
            p0UrgentRescue = emptyList(),
            p1DeepOverdue = emptyList(),
            p2RegularCurrent = listOf(dueWord),
            p3Stale = emptyList()
        )

        sessionLifecycleDelegate.handleBonusStart(
            count = 10,
            bonusMode = com.jian.nemo.core.ui.component.dialog.BonusMode.ReviewBacklog
        )
        advanceUntilIdle()

        assertEquals(expectedLogicalDay, sessionState.sessionLockedDay)
        verify(exactly = 1) {
            learningSessionPolicy.partitionOverdueItems(listOf(dueWord), expectedLogicalDay)
        }
        assertEquals(LearningStatus.Learning, testStateUpdater.currentState.status)
        assertEquals(dueWord, testStateUpdater.currentState.currentWord)
    }

    @Test
    fun `reconcileActiveSessionForGoalChange - dynamically trims untouched new cards while keeping step-0 card`() = testScope.runTest {
        val step0Word = createTestWord(1).copy(type = 1)
        val untouchedWord = createTestWord(2)
        val realLoader = SessionLoader(LearningSessionPolicy())
        val delegateWithRealLoader = SessionLifecycleDelegate(
            sessionLoader = realLoader,
            learningSessionPolicy = learningSessionPolicy,
            wordRepository = wordRepository,
            grammarRepository = grammarRepository,
            getNewWordsUseCase = getNewWordsUseCase,
            getDueWordsUseCase = getDueWordsUseCase,
            getLearningWordsUseCase = getLearningWordsUseCase,
            getTodayLearnedWordsCountUseCase = getTodayLearnedWordsCountUseCase,
            getNewGrammarsUseCase = getNewGrammarsUseCase,
            getDueGrammarsUseCase = getDueGrammarsUseCase,
            getLearningGrammarsUseCase = getLearningGrammarsUseCase,
            getTodayLearnedGrammarsCountUseCase = getTodayLearnedGrammarsCountUseCase,
            settingsRepository = settingsRepository,
            cloudBackupManager = cloudBackupManager,
            sessionState = sessionState,
            stateUpdater = testStateUpdater,
            scope = testScope,
            settingsDelegate = settingsDelegate,
            undoDelegate = undoDelegate,
            statsTimerDelegate = statsTimerDelegate,
            queueNavigationDelegate = queueNavigationDelegate,
            srsIntervalPreview = srsIntervalPreview
        )

        coEvery { wordRepository.getWordsByIds(any()) } returns listOf(step0Word, untouchedWord)
        every { getTodayLearnedWordsCountUseCase() } returns flowOf(Result.Success(10))
        sessionState.learningSteps[1] = 0
        testStateUpdater.update {
            it.copy(
                learningMode = LearningMode.Word,
                status = LearningStatus.Learning,
                wordList = listOf(step0Word, untouchedWord),
                currentIndex = 0,
                currentWord = step0Word,
                dailyGoal = 20,
                completedToday = 10
            )
        }

        delegateWithRealLoader.reconcileActiveSessionForGoalChange(5)
        advanceUntilIdle()

        assertEquals(listOf(1), testStateUpdater.currentState.wordList.map { it.id })
        assertEquals(5, testStateUpdater.currentState.dailyGoal)
        assertEquals(0, sessionState.learningSteps[1])
    }
}

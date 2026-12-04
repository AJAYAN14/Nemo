package com.jian.nemo.feature.user

import com.jian.nemo.core.common.Result
import com.jian.nemo.core.domain.model.User
import com.jian.nemo.core.domain.repository.AuthRepository
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.repository.DictionarySyncStatus
import com.jian.nemo.core.domain.sync.InitialSyncStatus
import com.jian.nemo.core.domain.sync.RealtimeSyncController
import com.jian.nemo.core.domain.usecase.auth.GetUserFlowUseCase
import com.jian.nemo.core.domain.usecase.auth.LogoutUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InitialSyncViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var dictionarySyncManager: DictionarySyncManager
    private lateinit var realtimeSyncController: RealtimeSyncController
    private lateinit var authRepository: AuthRepository
    private lateinit var getUserFlowUseCase: GetUserFlowUseCase
    private lateinit var logoutUseCase: LogoutUseCase

    private lateinit var isDictReadyFlow: MutableStateFlow<Boolean>
    private lateinit var dictSyncStatusFlow: MutableStateFlow<DictionarySyncStatus>
    private lateinit var isDictSyncingFlow: MutableStateFlow<Boolean>
    private lateinit var initialSyncStatusFlow: MutableStateFlow<InitialSyncStatus>
    private lateinit var userFlow: MutableStateFlow<User?>

    private var initialCompleted = false

    private val testUser = User(
        id = "user-1",
        username = "NemoUser",
        email = "nemo@example.com",
        avatarUrl = null,
        sessionToken = "token-1"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        isDictReadyFlow = MutableStateFlow(false)
        dictSyncStatusFlow = MutableStateFlow(DictionarySyncStatus.Syncing)
        isDictSyncingFlow = MutableStateFlow(true)
        initialSyncStatusFlow = MutableStateFlow(InitialSyncStatus.Idle)
        userFlow = MutableStateFlow(testUser)
        initialCompleted = false

        dictionarySyncManager = mockk(relaxed = true)
        every { dictionarySyncManager.isDictionaryReadyFlow } returns isDictReadyFlow
        every { dictionarySyncManager.syncStatusFlow } returns dictSyncStatusFlow
        every { dictionarySyncManager.isSyncingFlow } returns isDictSyncingFlow
        coEvery { dictionarySyncManager.isDictionaryReady() } answers { isDictReadyFlow.value }

        realtimeSyncController = mockk(relaxed = true)
        every { realtimeSyncController.initialSyncStatusFlow } returns initialSyncStatusFlow
        coEvery { realtimeSyncController.isInitialSyncCompletedForCurrentUser() } answers { initialCompleted }

        authRepository = mockk(relaxed = true)
        every { authRepository.getUserFlow() } returns userFlow
        getUserFlowUseCase = GetUserFlowUseCase(authRepository)

        logoutUseCase = mockk(relaxed = true)
        coEvery { logoutUseCase() } returns Result.Success(Unit)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): InitialSyncViewModel {
        return InitialSyncViewModel(
            dictionarySyncManager = dictionarySyncManager,
            realtimeSyncController = realtimeSyncController,
            getUserFlowUseCase = getUserFlowUseCase,
            logoutUseCase = logoutUseCase
        )
    }

    @Test
    fun `emits preparing dictionary when dictionary is not ready`() = runTest(testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals(InitialSyncStage.PREPARING_DICTIONARY, vm.uiState.value.stage)
    }

    @Test
    fun `emits failed dictionary when dictionary sync fails`() = runTest(testDispatcher) {
        isDictReadyFlow.value = false
        dictSyncStatusFlow.value = DictionarySyncStatus.Failed

        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals(InitialSyncStage.FAILED_DICTIONARY, vm.uiState.value.stage)
    }

    @Test
    fun `emits syncing user data when dictionary ready and initial sync syncing or idle incomplete`() = runTest(testDispatcher) {
        isDictReadyFlow.value = true
        dictSyncStatusFlow.value = DictionarySyncStatus.Ready
        initialSyncStatusFlow.value = InitialSyncStatus.Idle
        initialCompleted = false

        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals(InitialSyncStage.SYNCING_USER_DATA, vm.uiState.value.stage)

        initialSyncStatusFlow.value = InitialSyncStatus.Syncing
        advanceUntilIdle()
        assertEquals(InitialSyncStage.SYNCING_USER_DATA, vm.uiState.value.stage)
    }

    @Test
    fun `emits failed user data when dictionary ready and initial sync fails`() = runTest(testDispatcher) {
        isDictReadyFlow.value = true
        dictSyncStatusFlow.value = DictionarySyncStatus.Ready
        initialSyncStatusFlow.value = InitialSyncStatus.Failed

        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals(InitialSyncStage.FAILED_USER_DATA, vm.uiState.value.stage)
    }

    @Test
    fun `emits ready when dictionary ready and initial sync completed`() = runTest(testDispatcher) {
        isDictReadyFlow.value = true
        dictSyncStatusFlow.value = DictionarySyncStatus.Ready
        initialSyncStatusFlow.value = InitialSyncStatus.Ready
        initialCompleted = true

        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals(InitialSyncStage.READY, vm.uiState.value.stage)
    }

    @Test
    fun `retry invokes realtimeSyncController retryInitialSync`() = runTest(testDispatcher) {
        isDictReadyFlow.value = true
        dictSyncStatusFlow.value = DictionarySyncStatus.Ready
        initialSyncStatusFlow.value = InitialSyncStatus.Failed

        val vm = createViewModel()
        advanceUntilIdle()

        vm.retry()
        verify(atLeast = 1) { realtimeSyncController.retryInitialSync() }
    }

    @Test
    fun `logout invokes logoutUseCase and callback`() = runTest(testDispatcher) {
        isDictReadyFlow.value = false
        dictSyncStatusFlow.value = DictionarySyncStatus.Failed

        val vm = createViewModel()
        advanceUntilIdle()

        var loggedOut = false
        vm.logout { loggedOut = true }
        advanceUntilIdle()

        coVerify(exactly = 1) { logoutUseCase() }
        assertTrue(loggedOut)
        assertFalse(vm.uiState.value.isLoggingOut)
    }
}

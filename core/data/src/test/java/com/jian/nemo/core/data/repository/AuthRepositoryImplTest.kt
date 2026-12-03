package com.jian.nemo.core.data.repository

import com.jian.nemo.core.data.local.NemoDatabase
import com.jian.nemo.core.data.local.dao.UserDao
import com.jian.nemo.core.data.local.entity.UserEntity
import com.jian.nemo.core.data.util.DataSeedService
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.repository.SettingsRepository
import com.jian.nemo.core.domain.sync.RealtimeSyncController
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositoryImplTest {

    private val testDispatcher = StandardTestDispatcher()
    private val externalScope = TestScope(testDispatcher)

    private lateinit var supabase: SupabaseClient
    private lateinit var authPlugin: Auth
    private lateinit var sessionStatusFlow: MutableStateFlow<SessionStatus>
    private lateinit var userDao: UserDao
    private lateinit var database: NemoDatabase
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var dataSeedService: DataSeedService
    private lateinit var realtimeSyncController: RealtimeSyncController
    private lateinit var dictionarySyncManager: DictionarySyncManager

    private var storedUser: UserEntity? = null

    @Before
    fun setUp() {
        mockkStatic("io.github.jan.supabase.auth.AuthKt")

        supabase = mockk(relaxed = true)
        authPlugin = mockk(relaxed = true)
        sessionStatusFlow = MutableStateFlow(SessionStatus.Initializing)
        every { supabase.auth } returns authPlugin
        every { authPlugin.sessionStatus } returns sessionStatusFlow

        userDao = mockk(relaxed = true)
        coEvery { userDao.getCurrentUserSnapshot() } answers { storedUser }
        coEvery { userDao.insert(any()) } answers {
            storedUser = firstArg()
        }
        coEvery { userDao.deleteAll() } answers {
            storedUser = null
        }

        database = mockk(relaxed = true)
        coEvery { database.clearAllTables() } answers {
            storedUser = null
        }
        settingsRepository = mockk(relaxed = true)
        dataSeedService = mockk(relaxed = true)
        realtimeSyncController = mockk(relaxed = true)
        dictionarySyncManager = mockk(relaxed = true)
        coEvery { dictionarySyncManager.isDictionaryReady() } returns true
    }

    @After
    fun tearDown() {
        unmockkStatic("io.github.jan.supabase.auth.AuthKt")
    }

    private fun createRepository(): AuthRepositoryImpl {
        return AuthRepositoryImpl(
            supabase = supabase,
            userDao = userDao,
            database = database,
            settingsRepository = settingsRepository,
            dataSeedService = dataSeedService,
            realtimeSyncController = realtimeSyncController,
            dictionarySyncManager = dagger.Lazy { dictionarySyncManager },
            externalScope = externalScope
        )
    }

    @Test
    fun `notAuthenticated with cached user preserves local user and flags cloud session expired`() = runTest(testDispatcher) {
        storedUser = UserEntity(
            id = "user-a",
            username = "JIAN",
            email = "jian@example.com",
            sessionToken = "old-token"
        )
        val repo = createRepository()

        sessionStatusFlow.value = SessionStatus.NotAuthenticated(isSignOut = false)
        externalScope.advanceUntilIdle()

        assertTrue(repo.isSessionResolved.value)
        assertTrue(repo.isCloudSessionExpired.value)
        coVerify(exactly = 0) { database.clearAllTables() }
        coVerify(exactly = 0) { userDao.deleteAll() }
    }

    @Test
    fun `same user reauthentication clears expired flag without wiping local database`() = runTest(testDispatcher) {
        storedUser = UserEntity(
            id = "user-a",
            username = "JIAN",
            email = "jian@example.com",
            sessionToken = "old-token"
        )
        val repo = createRepository()

        sessionStatusFlow.value = SessionStatus.NotAuthenticated(isSignOut = false)
        externalScope.advanceUntilIdle()
        assertTrue(repo.isCloudSessionExpired.value)

        val userInfo = mockk<UserInfo>(relaxed = true)
        every { userInfo.id } returns "user-a"
        every { userInfo.email } returns "jian@example.com"
        every { userInfo.userMetadata } returns null
        every { userInfo.identities } returns emptyList()
        every { userInfo.createdAt } returns null
        every { authPlugin.currentUserOrNull() } returns userInfo

        val session = mockk<UserSession>(relaxed = true)
        every { session.accessToken } returns "fresh-token"
        every { authPlugin.currentSessionOrNull() } returns session

        sessionStatusFlow.value = SessionStatus.Authenticated(session, mockk(relaxed = true))
        externalScope.advanceUntilIdle()

        assertFalse(repo.isCloudSessionExpired.value)
        coVerify(exactly = 0) { database.clearAllTables() }
        coVerify(exactly = 0) { settingsRepository.clearUserData() }
        coVerify(exactly = 1) { realtimeSyncController.onAuthenticatedSession("user-a", forceFullReconcile = true) }
    }

    @Test
    fun `different user authentication clears old local database before saving new user`() = runTest(testDispatcher) {
        storedUser = UserEntity(
            id = "user-a",
            username = "UserA",
            email = "a@example.com",
            sessionToken = "old-token"
        )
        val repo = createRepository()

        sessionStatusFlow.value = SessionStatus.NotAuthenticated(isSignOut = false)
        externalScope.advanceUntilIdle()

        val userInfoB = mockk<UserInfo>(relaxed = true)
        every { userInfoB.id } returns "user-b"
        every { userInfoB.email } returns "b@example.com"
        every { userInfoB.userMetadata } returns null
        every { userInfoB.identities } returns emptyList()
        every { userInfoB.createdAt } returns null
        every { authPlugin.currentUserOrNull() } returns userInfoB

        val sessionB = mockk<UserSession>(relaxed = true)
        every { sessionB.accessToken } returns "token-b"
        every { authPlugin.currentSessionOrNull() } returns sessionB

        sessionStatusFlow.value = SessionStatus.Authenticated(sessionB, mockk(relaxed = true))
        externalScope.advanceUntilIdle()

        assertFalse(repo.isCloudSessionExpired.value)
        coVerify(exactly = 1) { realtimeSyncController.stopAndClearOnLogout() }
        coVerify(exactly = 1) { database.clearAllTables() }
        coVerify(exactly = 1) { settingsRepository.clearUserData() }
        coVerify(exactly = 1) { realtimeSyncController.onAuthenticatedSession("user-b", forceFullReconcile = false) }
    }
}

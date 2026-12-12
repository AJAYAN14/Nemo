package com.jian.nemo.core.data.repository

import com.jian.nemo.core.data.local.NemoDatabase
import com.jian.nemo.core.data.local.dao.UserDao
import com.jian.nemo.core.data.local.entity.UserEntity
import com.jian.nemo.core.data.util.DataSeedService
import com.jian.nemo.core.domain.repository.AvatarStorageRepository
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.repository.LibraryPreloadCache
import com.jian.nemo.core.domain.repository.SettingsRepository
import com.jian.nemo.core.domain.repository.UserScopedCacheCleaner
import com.jian.nemo.core.domain.sync.RealtimeSyncController
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.ktor.client.statement.HttpResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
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
    private lateinit var functionsPlugin: Functions
    private lateinit var sessionStatusFlow: MutableStateFlow<SessionStatus>
    private lateinit var userDao: UserDao
    private lateinit var database: NemoDatabase
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var dataSeedService: DataSeedService
    private lateinit var realtimeSyncController: RealtimeSyncController
    private lateinit var dictionarySyncManager: DictionarySyncManager
    private lateinit var libraryPreloadCache: LibraryPreloadCache
    private lateinit var userScopedCacheCleaner: UserScopedCacheCleaner
    private lateinit var avatarStorageRepository: AvatarStorageRepository

    private var storedUser: UserEntity? = null
    private var lastOwnerUserId: String? = null
    private var remoteAccountDeletedResult: Boolean? = false

    @Before
    fun setUp() {
        mockkStatic("io.github.jan.supabase.auth.AuthKt")
        mockkStatic("io.github.jan.supabase.functions.FunctionsKt")

        supabase = mockk(relaxed = true)
        authPlugin = mockk(relaxed = true)
        functionsPlugin = mockk(relaxed = true)
        sessionStatusFlow = MutableStateFlow(SessionStatus.Initializing)
        every { supabase.auth } returns authPlugin
        every { supabase.functions } returns functionsPlugin
        coEvery { functionsPlugin.invoke(function = "delete-user") } returns mockk<HttpResponse>(relaxed = true)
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
        coEvery { database.clearUserDataTables() } answers {
            storedUser = null
        }
        settingsRepository = mockk(relaxed = true)
        coEvery { settingsRepository.getLastLocalDataOwnerUserId() } answers { lastOwnerUserId }
        coEvery { settingsRepository.setLastLocalDataOwnerUserId(any()) } answers {
            lastOwnerUserId = firstArg<String?>()?.takeIf { it.isNotBlank() }
        }
        coEvery { settingsRepository.clearUserData() } answers {
            lastOwnerUserId = null
        }
        dataSeedService = mockk(relaxed = true)
        realtimeSyncController = mockk(relaxed = true)
        dictionarySyncManager = mockk(relaxed = true)
        coEvery { dictionarySyncManager.isDictionaryReady() } returns true
        libraryPreloadCache = mockk(relaxed = true)
        userScopedCacheCleaner = mockk(relaxed = true)
        avatarStorageRepository = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        unmockkStatic("io.github.jan.supabase.functions.FunctionsKt")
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
            libraryPreloadCache = libraryPreloadCache,
            userScopedCacheCleaners = setOf(userScopedCacheCleaner),
            avatarStorageRepository = avatarStorageRepository,
            externalScope = externalScope
        ).apply {
            remoteAccountDeletionChecker = { remoteAccountDeletedResult }
        }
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
    fun `different user authentication clears old user tables without clearAllTables`() = runTest(testDispatcher) {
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
        coVerify(exactly = 0) { database.clearAllTables() }
        coVerify(exactly = 1) { database.clearUserDataTables() }
        coVerify(exactly = 1) { settingsRepository.clearUserData() }
        coVerify(exactly = 1) { userScopedCacheCleaner.clearUserScopedCache() }
        verify(exactly = 1) { libraryPreloadCache.refreshStudyStates() }
        coVerify(exactly = 1) { settingsRepository.setLastLocalDataOwnerUserId("user-b") }
        coVerify(exactly = 1) { realtimeSyncController.onAuthenticatedSession("user-b", forceFullReconcile = false) }
    }

    @Test
    fun `logout preserves dictionary and local user data while recording last owner and clearing active user`() = runTest(testDispatcher) {
        storedUser = UserEntity(
            id = "user-a",
            username = "UserA",
            email = "a@example.com",
            sessionToken = "old-token"
        )
        val repo = createRepository()

        val result = repo.logout()

        assertTrue(result is com.jian.nemo.core.common.Result.Success)
        coVerify(exactly = 1) { settingsRepository.setLastLocalDataOwnerUserId("user-a") }
        coVerify(exactly = 1) { realtimeSyncController.stopForLogoutPreservingLocalData() }
        coVerify(exactly = 1) { userDao.deleteAll() }
        coVerify(exactly = 1) { settingsRepository.clearUserAvatar() }
        coVerify(exactly = 0) { realtimeSyncController.stopAndClearOnLogout() }
        coVerify(exactly = 0) { database.clearAllTables() }
        coVerify(exactly = 0) { database.clearUserDataTables() }
        coVerify(exactly = 0) { settingsRepository.clearUserData() }
        coVerify(exactly = 0) { userScopedCacheCleaner.clearUserScopedCache() }
    }

    @Test
    fun `same user relogin after logout preserves local data and triggers full reconcile`() = runTest(testDispatcher) {
        storedUser = UserEntity(
            id = "user-a",
            username = "UserA",
            email = "a@example.com",
            sessionToken = "old-token"
        )
        val repo = createRepository()
        repo.logout()
        externalScope.advanceUntilIdle()

        val userInfoA = mockk<UserInfo>(relaxed = true)
        every { userInfoA.id } returns "user-a"
        every { userInfoA.email } returns "a@example.com"
        every { userInfoA.userMetadata } returns null
        every { userInfoA.identities } returns emptyList()
        every { userInfoA.createdAt } returns null
        every { authPlugin.currentUserOrNull() } returns userInfoA

        val sessionA = mockk<UserSession>(relaxed = true)
        every { sessionA.accessToken } returns "token-a-new"
        every { authPlugin.currentSessionOrNull() } returns sessionA

        sessionStatusFlow.value = SessionStatus.Authenticated(sessionA, mockk(relaxed = true))
        externalScope.advanceUntilIdle()

        coVerify(exactly = 0) { database.clearAllTables() }
        coVerify(exactly = 0) { database.clearUserDataTables() }
        coVerify(exactly = 0) { settingsRepository.clearUserData() }
        coVerify(exactly = 1) { realtimeSyncController.onAuthenticatedSession("user-a", forceFullReconcile = true) }
    }

    @Test
    fun `different user login after logout clears old user tables and caches while preserving dictionary`() = runTest(testDispatcher) {
        storedUser = UserEntity(
            id = "user-a",
            username = "UserA",
            email = "a@example.com",
            sessionToken = "old-token"
        )
        val repo = createRepository()
        repo.logout()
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

        coVerify(exactly = 1) { realtimeSyncController.stopAndClearOnLogout() }
        coVerify(exactly = 0) { database.clearAllTables() }
        coVerify(exactly = 1) { database.clearUserDataTables() }
        coVerify(exactly = 1) { settingsRepository.clearUserData() }
        coVerify(exactly = 1) { userScopedCacheCleaner.clearUserScopedCache() }
        verify(exactly = 1) { libraryPreloadCache.refreshStudyStates() }
        coVerify(exactly = 1) { realtimeSyncController.onAuthenticatedSession("user-b", forceFullReconcile = false) }
    }

    @Test
    fun `deleteAccount clears local user data and preserves dictionary`() = runTest(testDispatcher) {
        val userInfo = mockk<UserInfo>(relaxed = true)
        every { userInfo.id } returns "user-a"
        every { userInfo.email } returns "a@example.com"
        every { authPlugin.currentUserOrNull() } returns userInfo

        val repo = createRepository()
        val result = repo.deleteAccount(password = null)

        assertTrue(result is com.jian.nemo.core.common.Result.Success)
        coVerify(exactly = 1) { realtimeSyncController.stopAndClearOnLogout() }
        coVerify(exactly = 0) { database.clearAllTables() }
        coVerify(exactly = 1) { database.clearUserDataTables() }
        coVerify(exactly = 1) { settingsRepository.clearUserData() }
        coVerify(exactly = 1) { userScopedCacheCleaner.clearUserScopedCache() }
        verify(exactly = 1) { libraryPreloadCache.refreshStudyStates() }
    }

    @Test
    fun `verifyAccountStillExists clears local user data and emits event when account deleted on another device`() = runTest(testDispatcher) {
        storedUser = UserEntity(
            id = "user-deleted",
            username = "DeletedUser",
            email = "deleted@example.com",
            sessionToken = "stale-token"
        )
        remoteAccountDeletedResult = false
        val repo = createRepository()
        externalScope.advanceUntilIdle()

        remoteAccountDeletedResult = true
        val stillExists = repo.verifyAccountStillExists()
        externalScope.advanceUntilIdle()

        assertFalse(stillExists)
        assertFalse(repo.isCloudSessionExpired.value)
        assertTrue(storedUser == null)
        assertTrue(repo.isAccountDeletedRemotely.value)
        repo.consumeAccountDeletedNotice()
        assertFalse(repo.isAccountDeletedRemotely.value)
        coVerify(atLeast = 1) { authPlugin.signOut() }
        coVerify(exactly = 1) { realtimeSyncController.stopAndClearOnLogout() }
        coVerify(exactly = 1) { database.clearUserDataTables() }
        coVerify(exactly = 1) { settingsRepository.clearUserData() }
        coVerify(exactly = 1) { userDao.deleteAll() }
        coVerify(exactly = 1) { userScopedCacheCleaner.clearUserScopedCache() }
        verify(exactly = 1) { libraryPreloadCache.refreshStudyStates() }
    }

    @Test
    fun `notAuthenticated clears local user when remote tombstone confirms account deletion`() = runTest(testDispatcher) {
        storedUser = UserEntity(
            id = "user-deleted",
            username = "DeletedUser",
            email = "deleted@example.com",
            sessionToken = "expired-token"
        )
        remoteAccountDeletedResult = true
        val repo = createRepository()

        sessionStatusFlow.value = SessionStatus.NotAuthenticated(isSignOut = false)
        externalScope.advanceUntilIdle()

        assertTrue(repo.isSessionResolved.value)
        assertFalse(repo.isCloudSessionExpired.value)
        assertTrue(repo.isAccountDeletedRemotely.value)
        assertTrue(storedUser == null)
        coVerify(exactly = 1) { realtimeSyncController.stopAndClearOnLogout() }
        coVerify(exactly = 1) { database.clearUserDataTables() }
        coVerify(exactly = 1) { settingsRepository.clearUserData() }
        coVerify(exactly = 1) { userDao.deleteAll() }
    }
}

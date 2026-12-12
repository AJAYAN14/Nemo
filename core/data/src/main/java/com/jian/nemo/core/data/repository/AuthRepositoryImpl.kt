package com.jian.nemo.core.data.repository

import com.jian.nemo.core.common.Result
import com.jian.nemo.core.common.error.AuthException
import com.jian.nemo.core.data.local.dao.UserDao
import com.jian.nemo.core.data.local.entity.UserEntity
import com.jian.nemo.core.domain.model.User
import com.jian.nemo.core.domain.repository.AuthRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import io.ktor.client.HttpClient
import io.ktor.client.statement.bodyAsText
import io.ktor.http.content.TextContent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.header
import io.ktor.http.contentType
import io.ktor.http.ContentType
import java.io.File
import javax.inject.Inject
import com.jian.nemo.core.common.di.ApplicationScope
import com.jian.nemo.core.domain.repository.AvatarStorageRepository
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.domain.repository.LibraryPreloadCache
import com.jian.nemo.core.domain.repository.UserScopedCacheCleaner
import com.jian.nemo.core.domain.sync.PreLogoutSyncResult
import com.jian.nemo.core.domain.sync.RealtimeSyncController

/**
 * AuthRepository implementation using Supabase (Auth + Storage).
 * Replaces former LeanCloud-based implementation.
 */
class AuthRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
    private val userDao: UserDao,
    private val database: com.jian.nemo.core.data.local.NemoDatabase,
    private val settingsRepository: com.jian.nemo.core.domain.repository.SettingsRepository,
    private val dataSeedService: com.jian.nemo.core.data.util.DataSeedService,
    private val realtimeSyncController: RealtimeSyncController,
    private val dictionarySyncManager: dagger.Lazy<DictionarySyncManager>,
    private val libraryPreloadCache: LibraryPreloadCache,
    private val userScopedCacheCleaners: Set<@JvmSuppressWildcards UserScopedCacheCleaner>,
    private val avatarStorageRepository: AvatarStorageRepository,
    @ApplicationScope private val externalScope: CoroutineScope
) : AuthRepository {

    private val authStateMutex = Mutex()
    private val avatarSyncMutex = Mutex()
    private val accountVerifyMutex = Mutex()

    private val _isSessionResolved = MutableStateFlow(false)
    override val isSessionResolved: StateFlow<Boolean> = _isSessionResolved.asStateFlow()

    private val _isCloudSessionExpired = MutableStateFlow(false)
    override val isCloudSessionExpired: StateFlow<Boolean> = _isCloudSessionExpired.asStateFlow()

    private val _isAccountDeletedRemotely = MutableStateFlow(false)
    override val isAccountDeletedRemotely: StateFlow<Boolean> = _isAccountDeletedRemotely.asStateFlow()

    internal var remoteAccountDeletionChecker: (suspend (String) -> Boolean?)? = null

    override fun consumeAccountDeletedNotice() {
        _isAccountDeletedRemotely.value = false
    }

    init {
        externalScope.launch {
            val initialCachedUser = try {
                userDao.getCurrentUserSnapshot()
            } catch (e: Exception) {
                null
            } finally {
                _isSessionResolved.value = true
            }
            if (initialCachedUser != null) {
                launch {
                    verifyAccountStillExists()
                }
            }

            supabase.auth.sessionStatus.collect { status ->
                when (status) {
                    is io.github.jan.supabase.auth.status.SessionStatus.Authenticated -> {
                        val userInfo = supabase.auth.currentUserOrNull()
                        if (userInfo != null) {
                            handleAuthenticatedUser(userInfo, ensureSeedAndDictCheck = true)
                        } else {
                            _isSessionResolved.value = true
                        }
                    }
                    is io.github.jan.supabase.auth.status.SessionStatus.NotAuthenticated -> {
                        val cached = authStateMutex.withLock {
                            val user = runCatching { userDao.getCurrentUserSnapshot() }.getOrNull()
                            _isCloudSessionExpired.value = user != null
                            _isSessionResolved.value = true
                            user
                        }
                        if (cached != null) {
                            launch {
                                verifyAccountStillExists()
                            }
                        }
                    }
                    else -> {
                        // Loading or transient states
                    }
                }
            }
        }
    }

    override suspend fun verifyAccountStillExists(): Boolean = accountVerifyMutex.withLock {
        val cached = runCatching { userDao.getCurrentUserSnapshot() }.getOrNull()
            ?: return@withLock true
        val isDeleted = checkAccountDeletedOnServer(cached.id)
        if (isDeleted == true) {
            handleRemoteAccountDeleted(cached.id)
            return@withLock false
        }
        true
    }

    private suspend fun checkAccountDeletedOnServer(userId: String): Boolean? {
        remoteAccountDeletionChecker?.let { checker ->
            return checker(userId)
        }
        return withTimeoutOrNull(ACCOUNT_VERIFY_TIMEOUT_MS) {
            try {
                val result = supabase.postgrest.rpc(
                    function = RPC_IS_ACCOUNT_DELETED,
                    parameters = buildJsonObject {
                        put("target_user_id", userId)
                    }
                )
                result.decodeAs<Boolean>()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }

    private suspend fun handleRemoteAccountDeleted(expectedUserId: String) {
        val cleared = authStateMutex.withLock {
            val currentCached = runCatching { userDao.getCurrentUserSnapshot() }.getOrNull()
            if (currentCached?.id != expectedUserId) {
                return@withLock false
            }
            _isCloudSessionExpired.value = false
            runCatching { supabase.auth.signOut() }
            clearLocalUserDataPreservingDictionary()
            runCatching { userDao.deleteAll() }
            _isSessionResolved.value = true
            true
        }
        if (cleared) {
            _isAccountDeletedRemotely.value = true
        }
    }

    override fun getUserFlow(): Flow<User?> = userDao.getCurrentUser()
        .map { entity ->
            entity?.toDomainModel(isNewUser = computeIsNewUserFromSession(entity.id))
        }
        .distinctUntilChanged()

    override suspend fun login(email: String, password: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            supabase.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            val userInfo = supabase.auth.currentUserOrNull() ?: throw IllegalStateException("No user after sign in")
            handleAuthenticatedUser(userInfo, ensureSeedAndDictCheck = true)
            Result.Success(userInfo.toDomainModel())
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    override suspend fun register(username: String, email: String, password: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            supabase.auth.signUpWith(Email) {
                this.email = email
                this.password = password
                data = buildJsonObject {
                    put("nickname", username)
                }
            }
            val userInfo = supabase.auth.currentUserOrNull() ?: throw IllegalStateException("No user after sign up")
            // Update nickname if not set (e.g. when email confirmation is required)
            if (userInfo.userMetadata?.get("nickname") == null) {
                supabase.auth.updateUser {
                    data = buildJsonObject {
                        put("nickname", username)
                    }
                }
            }
            val current = supabase.auth.currentUserOrNull() ?: userInfo
            handleAuthenticatedUser(current, ensureSeedAndDictCheck = true)
            val user = current.toDomainModel().copy(username = username)
            Result.Success(user)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    override suspend fun syncPendingChangesBeforeLogout(timeoutMs: Long): PreLogoutSyncResult =
        withContext(Dispatchers.IO) {
            realtimeSyncController.flushPendingBeforeLogout(timeoutMs)
        }

    override suspend fun logout(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            authStateMutex.withLock {
                val ownerId = userDao.getCurrentUserSnapshot()?.id
                    ?: supabase.auth.currentUserOrNull()?.id
                if (!ownerId.isNullOrBlank()) {
                    settingsRepository.setLastLocalDataOwnerUserId(ownerId)
                }
                _isCloudSessionExpired.value = false
                realtimeSyncController.stopForLogoutPreservingLocalData()

                try {
                    supabase.auth.signOut()
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                userDao.deleteAll()
                settingsRepository.clearUserAvatar()
            }

            Result.Success(Unit)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    override suspend fun getCurrentUser(): User? = withContext(Dispatchers.IO) {
        val cached = userDao.getCurrentUserSnapshot()
        if (cached != null) {
            return@withContext cached.toDomainModel()
        }
        try {
            // 等待 Supabase Auth 插件从存储中加载 Session
            supabase.auth.awaitInitialization()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        supabase.auth.currentUserOrNull()?.toDomainModel()
    }

    override suspend fun updateAvatar(file: File): Result<String> = withContext(Dispatchers.IO) {
        try {
            val userInfo = supabase.auth.currentUserOrNull() ?: throw IllegalStateException("User not logged in")
            val rawExt = file.extension.lowercase()
            val (ext, mimeType) = when (rawExt) {
                "avif" -> "avif" to ContentType("image", "avif")
                "webp" -> "webp" to ContentType("image", "webp")
                "png" -> "png" to ContentType.Image.PNG
                else -> "jpg" to ContentType.Image.JPEG
            }
            val path = "${userInfo.id}.$ext"
            val bytes = file.readBytes()
            val bucket = supabase.storage.from(AVATARS_BUCKET)
            bucket.upload(path, bytes) {
                upsert = true
                contentType = mimeType
            }
            val publicUrl = bucket.publicUrl(path)
            val timestamp = System.currentTimeMillis()
            val versionedUrl = "$publicUrl?t=$timestamp"
            runCatching {
                avatarStorageRepository.seedRemoteAvatarMirror(versionedUrl, file.absolutePath)
            }
            updateUserAvatarUrl(versionedUrl)

            val obsoletePaths = AvatarImageCompressor.SUPPORTED_EXTENSIONS
                .filter { it != ext }
                .map { "${userInfo.id}.$it" }
            if (obsoletePaths.isNotEmpty()) {
                runCatching { bucket.delete(obsoletePaths) }
            }

            Result.Success(versionedUrl)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    override suspend fun updateUserAvatarUrl(url: String?): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val userInfo = supabase.auth.currentUserOrNull() ?: throw IllegalStateException("User not logged in")
            supabase.auth.updateUser {
                data = buildJsonObject {
                    put("avatar", url ?: "")
                }
            }
            userDao.updateUserAvatar(userInfo.id, url)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    override suspend fun saveLocalAvatarSelection(avatarPath: String?): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val userId = userDao.getCurrentUserSnapshot()?.id ?: supabase.auth.currentUserOrNull()?.id
            if (avatarPath.isNullOrBlank()) {
                settingsRepository.clearUserAvatar()
                if (userId != null) {
                    userDao.updateUserAvatar(userId, null)
                }
            } else {
                settingsRepository.setUserAvatarPath(avatarPath)
                settingsRepository.setPendingAvatarSyncPath(avatarPath)
                if (userId != null) {
                    userDao.updateUserAvatar(userId, avatarPath)
                }
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun syncPendingAvatarIfNeeded(): Result<Unit> = withContext(Dispatchers.IO) {
        avatarSyncMutex.withLock {
            val pendingPath = settingsRepository.getPendingAvatarSyncPath()
                ?: return@withContext Result.Success(Unit)
            if (supabase.auth.currentUserOrNull() == null) {
                return@withContext Result.Success(Unit)
            }

            val syncResult: Result<Unit> = if (pendingPath.startsWith("preset:")) {
                updateUserAvatarUrl(pendingPath)
            } else {
                val localFile = File(pendingPath)
                if (!localFile.exists() || localFile.length() <= 0L) {
                    if (settingsRepository.getPendingAvatarSyncPath() == pendingPath) {
                        settingsRepository.setPendingAvatarSyncPath(null)
                    }
                    return@withContext Result.Success(Unit)
                }
                when (val uploadResult = updateAvatar(localFile)) {
                    is Result.Success -> Result.Success(Unit)
                    is Result.Error -> Result.Error(uploadResult.exception)
                    is Result.Loading -> Result.Loading
                }
            }

            if (syncResult is Result.Success && settingsRepository.getPendingAvatarSyncPath() == pendingPath) {
                settingsRepository.setPendingAvatarSyncPath(null)
            }
            syncResult
        }
    }

    override suspend fun sendPasswordResetOtp(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Use OTP provider to strictly request a 6-digit code (Email OTP)
            supabase.auth.signInWith(OTP) {
                this.email = email
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    override suspend fun verifyPasswordResetOtp(email: String, token: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            supabase.auth.verifyEmailOtp(
                type = io.github.jan.supabase.auth.OtpType.Email.EMAIL,
                email = email,
                token = token
            )
            val userInfo = supabase.auth.currentUserOrNull() ?: throw IllegalStateException("No user after verification")
            handleAuthenticatedUser(userInfo, ensureSeedAndDictCheck = true)
            Result.Success(Unit)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    override suspend fun requestPasswordReset(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        // Deprecated in favor of sendPasswordResetOtp for mobile
        sendPasswordResetOtp(email)
    }

    override suspend fun updateUsername(newUsername: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val userInfo = supabase.auth.currentUserOrNull() ?: throw IllegalStateException("User not logged in")
            supabase.auth.updateUser {
                data = buildJsonObject {
                    put("nickname", newUsername)
                }
            }
            saveUserToLocal(supabase.auth.currentUserOrNull() ?: userInfo)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    override suspend fun updateEmail(newEmail: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Update email request triggers an OTP to be sent to the new email
            supabase.auth.updateUser { this.email = newEmail }
            // Note: Unlike sign up, update user might not immediately change email until verified.
            // We just return success indicating OTP sent.
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    override suspend fun verifyEmailChangeOtp(email: String, token: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            supabase.auth.verifyEmailOtp(
                type = io.github.jan.supabase.auth.OtpType.Email.EMAIL_CHANGE,
                email = email,
                token = token
            )
            // After verification, the email is actually updated in Supabase.
            // We should refresh local user info.
            val userInfo = supabase.auth.currentUserOrNull() ?: throw IllegalStateException("No user after verification")
            saveUserToLocal(userInfo)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    override suspend fun updatePassword(newPassword: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            supabase.auth.updateUser { this.password = newPassword }
            // No need to save user local for password change usually, but good to refresh
            saveUserToLocal(supabase.auth.currentUserOrNull()!!)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    override suspend fun deleteAccount(password: String?): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val userInfo = supabase.auth.currentUserOrNull() ?: throw IllegalStateException("User not logged in")
            val email = userInfo.email ?: throw IllegalStateException("User email is null")
            // Re-verify password if provided
            if (!password.isNullOrEmpty()) {
                supabase.auth.signInWith(Email) {
                    this.email = email
                    this.password = password
                }
            }
            // Call Edge Function to perform physical deletion on server side
            try {
                supabase.functions.invoke("delete-user")
            } catch (e: Exception) {
                // If cloud function fails, we abort the local deletion to keep states consistent,
                // or we could proceed if we want to allow 'local only' deletion as fallback.
                // Here we choose to strict mode: server must succeed.
                throw AuthException("服务器删除失败: ${e.message}", cause = e)
            }

            // If server deletion succeeded (or we decide to ignore server error),
            // clean up local state.
            authStateMutex.withLock {
                _isCloudSessionExpired.value = false
                runCatching { supabase.auth.signOut() }
                clearLocalUserDataPreservingDictionary()
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.toAuthException())
        }
    }

    private suspend fun clearLocalUserDataPreservingDictionary() {
        realtimeSyncController.stopAndClearOnLogout()
        database.clearUserDataTables()
        settingsRepository.clearUserData()
        userScopedCacheCleaners.forEach { cleaner ->
            runCatching { cleaner.clearUserScopedCache() }
        }
        libraryPreloadCache.refreshStudyStates()
    }

    private suspend fun handleAuthenticatedUser(
        userInfo: UserInfo,
        ensureSeedAndDictCheck: Boolean
    ) {
        var shouldNotifySync = false
        var forceFullReconcile = false

        authStateMutex.withLock {
            val existingUser = userDao.getCurrentUserSnapshot()
            val persistedOwnerId = settingsRepository.getLastLocalDataOwnerUserId()
            val effectiveOwnerId = existingUser?.id ?: persistedOwnerId
            val isAccountSwitch = effectiveOwnerId != null && effectiveOwnerId != userInfo.id
            val wasExpired = _isCloudSessionExpired.value
            val isSameUserReauth = existingUser != null && existingUser.id == userInfo.id && wasExpired
            val isSameUserReloginAfterLogout = existingUser == null && persistedOwnerId == userInfo.id

            if (isAccountSwitch) {
                clearLocalUserDataPreservingDictionary()
            }

            saveUserToLocal(userInfo)
            settingsRepository.setLastLocalDataOwnerUserId(userInfo.id)
            _isCloudSessionExpired.value = false
            _isSessionResolved.value = true

            shouldNotifySync = isAccountSwitch || isSameUserReauth || isSameUserReloginAfterLogout || existingUser == null
            forceFullReconcile = isSameUserReauth || isSameUserReloginAfterLogout
        }

        if (shouldNotifySync) {
            realtimeSyncController.onAuthenticatedSession(
                userId = userInfo.id,
                forceFullReconcile = forceFullReconcile
            )
        }
        if (ensureSeedAndDictCheck) {
            externalScope.launch(Dispatchers.IO) {
                val syncManager = dictionarySyncManager.get()
                if (!syncManager.isDictionaryReady() || shouldNotifySync) {
                    syncManager.performDictionarySync(forceIncremental = true)
                }
                syncPendingAvatarIfNeeded()
            }
        }
    }


    private suspend fun saveUserToLocal(userInfo: UserInfo) {
        val nickname = userInfo.userMetadata?.stringOrNull("nickname")?.takeIf { it.isNotEmpty() }
            ?: userInfo.userMetadata?.stringOrNull("full_name")?.takeIf { it.isNotEmpty() }
            ?: userInfo.userMetadata?.stringOrNull("name")?.takeIf { it.isNotEmpty() }
            ?: userInfo.email?.substringBefore('@').orEmpty()

        val pendingAvatar = settingsRepository.getPendingAvatarSyncPath()?.takeIf { it.isNotBlank() }
        val avatar = upgradeGoogleAvatarUrl(
            pendingAvatar
                ?: userInfo.userMetadata?.stringOrNull("avatar")?.takeIf { it.isNotEmpty() }
                ?: userInfo.userMetadata?.stringOrNull("avatar_url")?.takeIf { it.isNotEmpty() }
                ?: userInfo.userMetadata?.stringOrNull("picture")?.takeIf { it.isNotEmpty() }
        )
            
        val session = supabase.auth.currentSessionOrNull()
        val hasGoogleLinked = userInfo.identities?.any { it.provider == "google" } == true
        val isOnlyGoogleIdentity = userInfo.identities?.size == 1 && hasGoogleLinked
        val userEntity = UserEntity(
            id = userInfo.id,
            username = nickname,
            email = userInfo.email ?: "",
            sessionToken = session?.accessToken ?: "",
            avatar = avatar,
            hasGoogleLinked = hasGoogleLinked,
            isOnlyGoogleIdentity = isOnlyGoogleIdentity
        )
        userDao.insert(userEntity)
    }

    private fun Exception.toAuthException(): Exception {
        return when {
            this is AuthException -> this
            message?.contains("rate limit", ignoreCase = true) == true ->
                AuthException(
                    message = "邮件发送过于频繁，请稍后再试。若为开发环境，可在 Supabase 控制台关闭「确认邮箱」以避免此限制。",
                    code = -1,
                    cause = this
                )
            message?.contains("Bearer token", ignoreCase = true) == true ->
                AuthException(
                    message = "登录状态已过期或网络异常，请重新登录后再尝试此操作。",
                    code = 401,
                    cause = this
                )
            else -> AuthException(
                message = message ?: "Authentication failed",
                code = -1,
                cause = this
            )
        }
    }

    private fun UserInfo.toDomainModel(): User {
        val nickname = userMetadata?.stringOrNull("nickname")?.takeIf { it.isNotEmpty() }
            ?: userMetadata?.stringOrNull("full_name")?.takeIf { it.isNotEmpty() }
            ?: userMetadata?.stringOrNull("name")?.takeIf { it.isNotEmpty() }
            ?: email?.substringBefore('@').orEmpty()
            
        val avatarUrl = upgradeGoogleAvatarUrl(
            userMetadata?.stringOrNull("avatar")?.takeIf { it.isNotEmpty() }
                ?: userMetadata?.stringOrNull("avatar_url")?.takeIf { it.isNotEmpty() }
                ?: userMetadata?.stringOrNull("picture")?.takeIf { it.isNotEmpty() }
        )
            
        val session = supabase.auth.currentSessionOrNull()
        val hasGoogleLinked = identities?.any { it.provider == "google" } == true
        val isOnlyGoogleIdentity = identities?.size == 1 && hasGoogleLinked
        
        // 判断是否为新用户 (创建时间在两分钟以内)
        val createdAtInstant = createdAt
        val isNewUser = createdAtInstant != null && 
            (kotlinx.datetime.Clock.System.now() - createdAtInstant).inWholeSeconds < 120

        return User(
            id = id,
            username = nickname,
            email = email,
            avatarUrl = avatarUrl,
            sessionToken = session?.accessToken ?: "",
            hasGoogleLinked = hasGoogleLinked,
            isOnlyGoogleIdentity = isOnlyGoogleIdentity,
            isNewUser = isNewUser
        )
    }

    private fun computeIsNewUserFromSession(userId: String): Boolean {
        val current = supabase.auth.currentUserOrNull() ?: return false
        if (current.id != userId) return false
        val createdAtInstant = current.createdAt ?: return false
        return (kotlinx.datetime.Clock.System.now() - createdAtInstant).inWholeSeconds < 120
    }

    private fun com.jian.nemo.core.data.local.entity.UserEntity.toDomainModel(
        isNewUser: Boolean = false
    ): User {
        return User(
            id = id,
            username = username,
            email = email,
            avatarUrl = upgradeGoogleAvatarUrl(avatar),
            sessionToken = sessionToken,
            hasGoogleLinked = hasGoogleLinked,
            isOnlyGoogleIdentity = isOnlyGoogleIdentity,
            isNewUser = isNewUser
        )
    }

    companion object {
        private const val AVATARS_BUCKET = "avatars"
        private const val RPC_IS_ACCOUNT_DELETED = "is_account_deleted"
        /** 启动时 Session 解析的最大等待时间（毫秒）。超过此时间将从本地缓存降级恢复。 */
        private const val SESSION_RESOLVE_TIMEOUT_MS = 5000L
        private const val ACCOUNT_VERIFY_TIMEOUT_MS = 4000L
    }
}

private fun JsonObject.stringOrNull(key: String): String? =
    get(key)?.jsonPrimitive?.contentOrNull

private val GOOGLE_AVATAR_EQUALS_SIZE_REGEX = Regex("=s(\\d+)(-[^&/?#]+)?")
private val GOOGLE_AVATAR_QUERY_SIZE_REGEX = Regex("([?&]sz=)(\\d+)")
private val GOOGLE_AVATAR_PATH_SIZE_REGEX = Regex("/s(\\d+)(-c)?/")
private const val GOOGLE_AVATAR_MIN_SIZE_PX = 512

private fun upgradeGoogleAvatarUrl(url: String?): String? {
    if (url.isNullOrBlank()) return url
    if (!url.contains("googleusercontent.com", ignoreCase = true)) return url

    var upgraded = GOOGLE_AVATAR_EQUALS_SIZE_REGEX.replace(url) { match ->
        val currentSize = match.groupValues[1].toIntOrNull() ?: 0
        if (currentSize >= GOOGLE_AVATAR_MIN_SIZE_PX) {
            match.value
        } else {
            "=s$GOOGLE_AVATAR_MIN_SIZE_PX${match.groupValues[2]}"
        }
    }
    if (upgraded != url) return upgraded

    upgraded = GOOGLE_AVATAR_QUERY_SIZE_REGEX.replace(url) { match ->
        val currentSize = match.groupValues[2].toIntOrNull() ?: 0
        if (currentSize >= GOOGLE_AVATAR_MIN_SIZE_PX) {
            match.value
        } else {
            "${match.groupValues[1]}$GOOGLE_AVATAR_MIN_SIZE_PX"
        }
    }
    if (upgraded != url) return upgraded

    return GOOGLE_AVATAR_PATH_SIZE_REGEX.replace(url) { match ->
        val currentSize = match.groupValues[1].toIntOrNull() ?: 0
        if (currentSize >= GOOGLE_AVATAR_MIN_SIZE_PX) {
            match.value
        } else {
            "/s$GOOGLE_AVATAR_MIN_SIZE_PX${match.groupValues[2]}/"
        }
    }
}

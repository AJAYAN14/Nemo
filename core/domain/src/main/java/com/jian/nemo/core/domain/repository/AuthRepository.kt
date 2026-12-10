package com.jian.nemo.core.domain.repository

import com.jian.nemo.core.common.Result
import com.jian.nemo.core.domain.model.User
import com.jian.nemo.core.domain.sync.PreLogoutSyncResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * 用户认证 Repository 接口
 */
interface AuthRepository {
    /** Supabase session 状态是否已确定（已完成从存储加载） */
    val isSessionResolved: StateFlow<Boolean>

    /** 云端会话是否已失效（本地保留用户资料与学习进度，需重新登录恢复云同步） */
    val isCloudSessionExpired: StateFlow<Boolean>

    /** 账号在其他设备被注销后触发的待展示提示状态 */
    val isAccountDeletedRemotely: StateFlow<Boolean>
        get() = MutableStateFlow(false)

    /** 消费远端注销提示状态 */
    fun consumeAccountDeletedNotice() = Unit

    /** 校验本地缓存账号在云端是否仍然存在；返回 false 表示已确认注销并完成本地清理 */
    suspend fun verifyAccountStillExists(): Boolean = true

    /** 获取当前用户流 */
    fun getUserFlow(): Flow<User?>

    /** 登录 */
    suspend fun login(email: String, password: String): Result<User>

    /** 注册 */
    suspend fun register(username: String, email: String, password: String): Result<User>

    /** 登出前冲刷未同步变更 */
    suspend fun syncPendingChangesBeforeLogout(timeoutMs: Long = 5_000L): PreLogoutSyncResult =
        PreLogoutSyncResult.Ready

    /** 登出 */
    suspend fun logout(): Result<Unit>

    /** 获取当前用户 */
    suspend fun getCurrentUser(): User?

    /** 上传头像 */
    suspend fun updateAvatar(file: File): Result<String>

    /** 更新用户头像URL (用于清除或设置URL) */
    suspend fun updateUserAvatarUrl(url: String?): Result<Unit>

    /** 仅本地持久化头像选择并标记待后台同步（不发起网络请求） */
    suspend fun saveLocalAvatarSelection(avatarPath: String?): Result<Unit>

    /** 在网络可用且已登录时，静默补传本地待同步头像至云端 */
    suspend fun syncPendingAvatarIfNeeded(): Result<Unit>

    /** 请求重置密码邮件 */
    suspend fun requestPasswordReset(email: String): Result<Unit>

    /** 请求重置密码邮件 (OTP) */
    suspend fun sendPasswordResetOtp(email: String): Result<Unit>

    /** 验证重置密码 OTP */
    suspend fun verifyPasswordResetOtp(email: String, token: String): Result<Unit>

    /** 更新用户名 (映射为 Supabase 用户元数据 nickname) */
    suspend fun updateUsername(newUsername: String): Result<Unit>

    /** 更新用户邮箱 (发送 OTP) */
    suspend fun updateEmail(newEmail: String): Result<Unit>

    /** 验证更新邮箱 OTP */
    suspend fun verifyEmailChangeOtp(email: String, token: String): Result<Unit>


    /** 更新密码 */
    suspend fun updatePassword(newPassword: String): Result<Unit>

    /** 注销/销毁账户 */
    suspend fun deleteAccount(password: String? = null): Result<Unit>
}

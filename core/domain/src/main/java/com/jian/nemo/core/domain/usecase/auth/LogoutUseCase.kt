package com.jian.nemo.core.domain.usecase.auth

import com.jian.nemo.core.common.Result
import com.jian.nemo.core.domain.repository.AuthRepository
import com.jian.nemo.core.domain.repository.SettingsRepository
import com.jian.nemo.core.domain.sync.PreLogoutSyncResult
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend fun syncBeforeLogout(timeoutMs: Long = 5_000L): PreLogoutSyncResult {
        return authRepository.syncPendingChangesBeforeLogout(timeoutMs)
    }

    suspend operator fun invoke(): Result<Unit> {
        settingsRepository.clearUserAvatar()
        return authRepository.logout()
    }
}

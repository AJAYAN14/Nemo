package com.jian.nemo.core.domain.usecase.auth

import com.jian.nemo.core.common.Result
import com.jian.nemo.core.common.di.Inject
import com.jian.nemo.core.domain.repository.AuthRepository
import com.jian.nemo.core.domain.repository.SettingsRepository

class UpdateUserProfileUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend fun updateUsername(newUsername: String): Result<Unit> {
        return authRepository.updateUsername(newUsername)
    }

    suspend fun updateEmail(newEmail: String): Result<Unit> {
        return authRepository.updateEmail(newEmail)
    }

    suspend fun uploadAvatar(filePath: String, bytes: ByteArray): Result<String> {
        val result = authRepository.updateAvatar(filePath, bytes)
        if (result is Result.Success) {
            settingsRepository.setUserAvatarPath(filePath)
        }
        return result
    }

    suspend fun clearAvatar(): Result<Unit> {
        settingsRepository.clearUserAvatar()
        return authRepository.updateUserAvatarUrl(null)
    }

    suspend fun updateUserAvatarUrl(url: String): Result<Unit> {
        val result = authRepository.updateUserAvatarUrl(url)
        if (result is Result.Success) {
            settingsRepository.setUserAvatarPath(url)
        }
        return result
    }
}

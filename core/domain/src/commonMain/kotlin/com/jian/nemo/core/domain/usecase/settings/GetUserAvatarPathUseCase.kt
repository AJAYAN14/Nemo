package com.jian.nemo.core.domain.usecase.settings

import com.jian.nemo.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import com.jian.nemo.core.common.di.Inject

class GetUserAvatarPathUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    operator fun invoke(): Flow<String> {
        return settingsRepository.userAvatarPathFlow
    }
}

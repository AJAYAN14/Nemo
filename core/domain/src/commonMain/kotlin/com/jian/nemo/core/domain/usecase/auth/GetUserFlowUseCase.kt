package com.jian.nemo.core.domain.usecase.auth

import com.jian.nemo.core.domain.model.User
import com.jian.nemo.core.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import com.jian.nemo.core.common.di.Inject

class GetUserFlowUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Flow<User?> {
        return authRepository.getUserFlow()
    }
}

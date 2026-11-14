package com.jian.nemo.core.domain.usecase.auth

import com.jian.nemo.core.common.Result
import com.jian.nemo.core.domain.repository.AuthRepository
import com.jian.nemo.core.common.di.Inject

class DeleteAccountUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(password: String? = null): Result<Unit> {
        return authRepository.deleteAccount(password)
    }
}

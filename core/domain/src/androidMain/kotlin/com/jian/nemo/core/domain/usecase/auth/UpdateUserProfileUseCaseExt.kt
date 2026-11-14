package com.jian.nemo.core.domain.usecase.auth

import com.jian.nemo.core.common.Result
import java.io.File

suspend fun UpdateUserProfileUseCase.uploadAvatar(file: File): Result<String> {
    return uploadAvatar(file.absolutePath, file.readBytes())
}

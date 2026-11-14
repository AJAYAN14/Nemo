package com.jian.nemo.feature.user

import com.jian.nemo.core.domain.model.User
import com.jian.nemo.core.domain.repository.SettingIconStyle

enum class UserDialogType {
    NONE,
    RESET_PASSWORD,
    UPDATE_USERNAME,
    UPDATE_EMAIL,
    DELETE_ACCOUNT,
    LOGOUT_CONFIRM,
    UPDATE_AVATAR
}

data class AuthUiState(
    val isLoggedIn: Boolean = false,
    val user: User? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val avatarPath: String = "",
    val isAuthChecked: Boolean = false,
    val settingIconStyle: SettingIconStyle = SettingIconStyle.SOFT_TRANSLUCENT,

    // Form States
    val email: String = "",
    val username: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val isLoginMode: Boolean = true,
    val isFormAttempted: Boolean = false,

    // Dialog State
    val activeDialog: UserDialogType = UserDialogType.NONE
) {
    val emailError: Boolean get() = isFormAttempted && (email.isBlank() || !email.contains("@"))
    val passwordError: Boolean get() = isFormAttempted && (if (isLoginMode) password.isBlank() else password.length < 8)
    val usernameError: Boolean get() = false
    val confirmPasswordError: Boolean get() = isFormAttempted && !isLoginMode && confirmPassword != password
}

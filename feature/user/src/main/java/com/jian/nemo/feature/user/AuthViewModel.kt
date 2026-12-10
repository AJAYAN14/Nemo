package com.jian.nemo.feature.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jian.nemo.core.common.Result
import com.jian.nemo.core.domain.model.AvatarStorageFailure
import com.jian.nemo.core.domain.model.AvatarStorageResult
import com.jian.nemo.core.domain.model.User
import com.jian.nemo.core.domain.repository.AvatarStorageRepository
import com.jian.nemo.core.domain.repository.SettingsRepository
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.io.File
import javax.inject.Inject

import com.jian.nemo.core.domain.usecase.auth.*
import com.jian.nemo.core.domain.usecase.settings.GetUserAvatarPathUseCase
import com.jian.nemo.core.domain.sync.PreLogoutSyncResult
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val updateUserProfileUseCase: UpdateUserProfileUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val getUserFlowUseCase: GetUserFlowUseCase,
    private val settingsRepository: SettingsRepository,
    private val getUserAvatarPathUseCase: GetUserAvatarPathUseCase,
    private val authRepository: AuthRepository,
    private val avatarStorageRepository: AvatarStorageRepository,
    val supabaseClient: io.github.jan.supabase.SupabaseClient,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context
) : ViewModel() {
    
    // 用于隔离登录/注册期间产生的全局状态扰动，防止过早跳转
    private var isAuthActionInProgress = false
    private var pendingCameraFilePath: String? = null

    private val _uiState = MutableStateFlow(
        AuthUiState(
            isLoading = true,
            isCloudSessionExpired = authRepository.isCloudSessionExpired.value
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            getUserAvatarPathUseCase().collect { path ->
                _uiState.update { it.copy(avatarPath = path) }
            }
        }

        viewModelScope.launch {
            settingsRepository.settingIconStyleFlow.collect { style ->
                _uiState.update { it.copy(settingIconStyle = style) }
            }
        }



        viewModelScope.launch {
            authRepository.isAccountDeletedRemotely.collect { deletedRemotely ->
                _uiState.update { state ->
                    if (deletedRemotely) {
                        state.copy(
                            isAccountDeletedRemotely = true,
                            isCloudSessionExpired = false,
                            activeDialog = UserDialogType.NONE,
                            pendingLogoutUnsyncedCount = null
                        )
                    } else {
                        state.copy(isAccountDeletedRemotely = false)
                    }
                }
            }
        }

        // 原子合并用户资料、会话解析状态与云端会话过期标记，防止重登进入登录页时出现短暂的假已登录撕裂态
        viewModelScope.launch {
            combine(
                getUserFlowUseCase(),
                authRepository.isSessionResolved,
                authRepository.isCloudSessionExpired
            ) { user, resolved, expired ->
                Triple(user, resolved, expired)
            }.collect { (user, resolved, expired) ->
                if (isAuthActionInProgress) return@collect
                val fetchedUrl = user?.avatarUrl
                if (fetchedUrl != null && _uiState.value.avatarPath != fetchedUrl) {
                    settingsRepository.setUserAvatarPath(fetchedUrl)
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoggedIn = user != null,
                        user = user,
                        isAuthChecked = it.isAuthChecked || resolved,
                        isCloudSessionExpired = expired
                    )
                }
            }
        }


    }


    // --- UI Interactions ---

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(email = value) }
    }

    fun onUsernameChanged(value: String) {
        _uiState.update { it.copy(username = value) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value) }
    }

    fun onConfirmPasswordChanged(value: String) {
        _uiState.update { it.copy(confirmPassword = value) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun toggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    }

    fun toggleLoginMode() {
        _uiState.update { it.copy(isLoginMode = !it.isLoginMode, error = null, isFormAttempted = false) }
    }

    fun showDialog(dialogType: UserDialogType) {
        _uiState.update {
            it.copy(
                activeDialog = dialogType,
                pendingLogoutUnsyncedCount = null
            )
        }
    }

    fun dismissDialog() {
        if (_uiState.value.isAvatarProcessing || _uiState.value.isLoading) return
        _uiState.update {
            it.copy(
                activeDialog = UserDialogType.NONE,
                pendingCameraLaunchUri = null,
                pendingLogoutUnsyncedCount = null
            )
        }
    }

    fun onLoginClicked() {
        val state = _uiState.value
        _uiState.update { it.copy(isFormAttempted = true) }
        if (state.email.isNotBlank() && state.email.contains("@") && state.password.isNotBlank()) {
            login(state.email, state.password)
        }
    }

    fun onRegisterClicked(onPasswordMismatch: () -> Unit) {
        val state = _uiState.value
        _uiState.update { it.copy(isFormAttempted = true) }
        val finalUsername = state.username.trim().ifBlank { state.email.substringBefore('@') }.take(16)
        if (state.email.isNotBlank() && state.email.contains("@") && 
            state.password.length >= 8 && state.password == state.confirmPassword) {
            register(finalUsername, state.email, state.password)
        } else if (state.password != state.confirmPassword) {
            onPasswordMismatch()
        }
    }

    fun onGalleryAvatarSelected(uriString: String, deferCloudUpload: Boolean = false) {
        if (_uiState.value.isAvatarProcessing) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAvatarProcessing = true,
                    avatarError = null,
                    error = null,
                    successMessage = null
                )
            }
            try {
                when (val storageResult = avatarStorageRepository.saveAvatarFromUri(uriString)) {
                    is AvatarStorageResult.Success -> {
                        if (deferCloudUpload) {
                            persistLocalAvatarOnly(storageResult.filePath)
                        } else {
                            uploadPersistedAvatar(File(storageResult.filePath))
                        }
                    }
                    is AvatarStorageResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isAvatarProcessing = false,
                                avatarError = storageResult.reason
                            )
                        }
                    }
                }
            } finally {
                _uiState.update { it.copy(isAvatarProcessing = false) }
            }
        }
    }

    fun onGalleryPickerUnavailable() {
        _uiState.update { it.copy(avatarError = AvatarStorageFailure.PickerUnavailable) }
    }

    fun onCameraCaptureRequested() {
        if (_uiState.value.isAvatarProcessing) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAvatarProcessing = true,
                    avatarError = null,
                    error = null,
                    successMessage = null
                )
            }
            try {
                pendingCameraFilePath?.let { stalePath ->
                    pendingCameraFilePath = null
                    avatarStorageRepository.cleanupTempCapture(stalePath)
                }
                when (val prepared = avatarStorageRepository.prepareCameraCaptureTarget()) {
                    is Result.Success -> {
                        pendingCameraFilePath = prepared.data.filePath
                        _uiState.update {
                            it.copy(
                                isAvatarProcessing = false,
                                pendingCameraLaunchUri = prepared.data.contentUri
                            )
                        }
                    }
                    is Result.Error -> {
                        _uiState.update {
                            it.copy(
                                isAvatarProcessing = false,
                                avatarError = AvatarStorageFailure.SaveFailed(prepared.exception.message)
                            )
                        }
                    }
                    else -> {
                        _uiState.update { it.copy(isAvatarProcessing = false) }
                    }
                }
            } finally {
                _uiState.update { it.copy(isAvatarProcessing = false) }
            }
        }
    }

    fun onCameraLaunchConsumed() {
        _uiState.update { it.copy(pendingCameraLaunchUri = null) }
    }

    fun onCameraLaunchFailed() {
        val stalePath = pendingCameraFilePath
        pendingCameraFilePath = null
        _uiState.update {
            it.copy(
                isAvatarProcessing = false,
                pendingCameraLaunchUri = null,
                avatarError = AvatarStorageFailure.CameraUnavailable
            )
        }
        if (stalePath != null) {
            viewModelScope.launch {
                avatarStorageRepository.cleanupTempCapture(stalePath)
            }
        }
    }

    fun onCameraCaptureResult(success: Boolean, deferCloudUpload: Boolean = false) {
        val tempPath = pendingCameraFilePath ?: return
        pendingCameraFilePath = null
        if (!success) {
            viewModelScope.launch {
                avatarStorageRepository.cleanupTempCapture(tempPath)
            }
            return
        }
        if (_uiState.value.isAvatarProcessing) {
            viewModelScope.launch {
                avatarStorageRepository.cleanupTempCapture(tempPath)
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAvatarProcessing = true,
                    avatarError = null,
                    error = null,
                    successMessage = null
                )
            }
            try {
                when (val storageResult = avatarStorageRepository.finalizeCameraCapture(tempPath)) {
                    is AvatarStorageResult.Success -> {
                        if (deferCloudUpload) {
                            persistLocalAvatarOnly(storageResult.filePath)
                        } else {
                            uploadPersistedAvatar(File(storageResult.filePath))
                        }
                    }
                    is AvatarStorageResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isAvatarProcessing = false,
                                avatarError = storageResult.reason
                            )
                        }
                    }
                }
            } finally {
                _uiState.update { it.copy(isAvatarProcessing = false) }
            }
        }
    }

    fun onOnboardingPresetAvatarSelected(presetPath: String) {
        _uiState.update {
            it.copy(
                activeDialog = UserDialogType.NONE,
                user = it.user?.copy(avatarUrl = presetPath),
                avatarPath = presetPath,
                avatarError = null,
                error = null
            )
        }
        viewModelScope.launch {
            authRepository.saveLocalAvatarSelection(presetPath)
        }
    }

    private suspend fun persistLocalAvatarOnly(localPath: String) {
        authRepository.saveLocalAvatarSelection(localPath)
        _uiState.update {
            it.copy(
                isAvatarProcessing = false,
                activeDialog = UserDialogType.NONE,
                user = it.user?.copy(avatarUrl = localPath),
                avatarPath = localPath,
                avatarError = null,
                error = null
            )
        }
    }

    fun onPresetAvatarSelected(presetPath: String) {
        if (_uiState.value.isAvatarProcessing) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAvatarProcessing = true,
                    avatarError = null,
                    error = null,
                    successMessage = null
                )
            }
            try {
                when (val result = updateUserProfileUseCase.updateUserAvatarUrl(presetPath)) {
                    is Result.Success -> {
                        val updatedUser = _uiState.value.user?.copy(avatarUrl = presetPath)
                        _uiState.update {
                            it.copy(
                                isAvatarProcessing = false,
                                activeDialog = UserDialogType.NONE,
                                user = updatedUser,
                                successMessage = context.getString(R.string.user_auth_msg_avatar_update_success),
                                avatarPath = presetPath
                            )
                        }
                    }
                    is Result.Error -> {
                        _uiState.update {
                            it.copy(
                                isAvatarProcessing = false,
                                error = result.exception.message ?: context.getString(R.string.user_auth_err_avatar_update_failed)
                            )
                        }
                    }
                    else -> {}
                }
            } finally {
                _uiState.update { it.copy(isAvatarProcessing = false) }
            }
        }
    }

    fun onRemoveAvatarRequested() {
        if (_uiState.value.isAvatarProcessing) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAvatarProcessing = true,
                    avatarError = null,
                    error = null,
                    successMessage = null
                )
            }
            try {
                when (val result = updateUserProfileUseCase.clearAvatar()) {
                    is Result.Success -> {
                        val updatedUser = _uiState.value.user?.copy(avatarUrl = null)
                        _uiState.update {
                            it.copy(
                                isAvatarProcessing = false,
                                activeDialog = UserDialogType.NONE,
                                user = updatedUser,
                                avatarPath = "",
                                successMessage = context.getString(R.string.user_auth_msg_avatar_update_success)
                            )
                        }
                    }
                    is Result.Error -> {
                        _uiState.update {
                            it.copy(
                                isAvatarProcessing = false,
                                error = result.exception.message ?: context.getString(R.string.user_auth_err_avatar_update_failed)
                            )
                        }
                    }
                    else -> {}
                }
            } finally {
                _uiState.update { it.copy(isAvatarProcessing = false) }
            }
        }
    }

    fun clearAvatarError() {
        _uiState.update { it.copy(avatarError = null) }
    }

    private suspend fun uploadPersistedAvatar(file: File) {
        when (val result = updateUserProfileUseCase.uploadAvatar(file)) {
            is Result.Success -> {
                val updatedUser = _uiState.value.user?.copy(avatarUrl = result.data)
                _uiState.update {
                    it.copy(
                        isAvatarProcessing = false,
                        activeDialog = UserDialogType.NONE,
                        user = updatedUser,
                        successMessage = context.getString(R.string.user_auth_msg_avatar_upload_success),
                        avatarPath = file.absolutePath
                    )
                }
            }
            is Result.Error -> {
                _uiState.update {
                    it.copy(
                        isAvatarProcessing = false,
                        error = result.exception.message ?: context.getString(R.string.user_auth_err_avatar_upload_failed)
                    )
                }
            }
            else -> {}
        }
    }



    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null,
                    successMessage = null
                )
            }
            isAuthActionInProgress = true
            try {
                when (val result = loginUseCase(email, password)) {
                    is Result.Success -> {
                        // 登录成功后，如果云端有 avatarUrl，写回本地 Settings
                        val fetchedAvatarUrl = result.data.avatarUrl
                        if (!fetchedAvatarUrl.isNullOrEmpty()) {
                            settingsRepository.setUserAvatarPath(fetchedAvatarUrl)
                        }

                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isLoggedIn = true,
                                isCloudSessionExpired = false,
                                user = result.data
                            )
                        }
                    }
                    is Result.Error -> {
                        handleAuthError(result.exception, context.getString(R.string.user_auth_err_login_failed))
                    }
                    else -> {}
                }
            } finally {
                isAuthActionInProgress = false
            }
        }
    }

    fun register(username: String, email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            isAuthActionInProgress = true
            try {
                when (val result = registerUseCase(username, email, password)) {
                    is Result.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isLoggedIn = true,
                                isCloudSessionExpired = false,
                                user = result.data
                            )
                        }
                    }
                    is Result.Error -> {
                        handleAuthError(result.exception, context.getString(R.string.user_auth_err_register_failed))
                    }
                    else -> {}
                }
            } finally {
                isAuthActionInProgress = false
            }
        }
    }

    fun requestLogout(onComplete: () -> Unit = {}) {
        if (isAuthActionInProgress) return
        viewModelScope.launch {
            isAuthActionInProgress = true
            try {
                _uiState.update { it.copy(isLoading = true, pendingLogoutUnsyncedCount = null) }
                when (val syncResult = logoutUseCase.syncBeforeLogout()) {
                    is PreLogoutSyncResult.Ready -> {
                        logoutUseCase()
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isLoggedIn = false,
                                isCloudSessionExpired = false,
                                user = null,
                                avatarPath = "",
                                activeDialog = UserDialogType.NONE,
                                pendingLogoutUnsyncedCount = null
                            )
                        }
                        onComplete()
                    }
                    is PreLogoutSyncResult.PendingFailed -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                activeDialog = UserDialogType.LOGOUT_CONFIRM,
                                pendingLogoutUnsyncedCount = syncResult.pendingCount
                            )
                        }
                    }
                }
            } finally {
                isAuthActionInProgress = false
            }
        }
    }

    fun logout(onComplete: () -> Unit = {}) {
        if (isAuthActionInProgress) return
        viewModelScope.launch {
            isAuthActionInProgress = true
            try {
                _uiState.update { it.copy(isLoading = true, pendingLogoutUnsyncedCount = null) }
                logoutUseCase()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoggedIn = false,
                        isCloudSessionExpired = false,
                        user = null,
                        avatarPath = "",
                        activeDialog = UserDialogType.NONE,
                        pendingLogoutUnsyncedCount = null
                    )
                }
                onComplete()
            } finally {
                isAuthActionInProgress = false
            }
        }
    }

    // New OTP-based password reset flows
    fun sendPasswordResetOtp(email: String, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when(val result = authRepository.sendPasswordResetOtp(email)) {
                is Result.Success -> {
                    _uiState.update { it.copy(isLoading = false, successMessage = context.getString(R.string.user_auth_msg_otp_sent)) }
                    onSuccess()
                }
                is Result.Error -> {
                    val msg = result.exception.message ?: context.getString(R.string.user_auth_err_send_otp_failed)
                    _uiState.update { it.copy(isLoading = false, error = msg) }
                    onError(msg)
                }
                else -> {}
            }
        }
    }

    fun verifyPasswordResetOtp(email: String, token: String, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when(val result = authRepository.verifyPasswordResetOtp(email, token)) {
                is Result.Success -> {
                    // Logic handled in repo (login), we just update UI
                    _uiState.update { it.copy(isLoading = false, successMessage = context.getString(R.string.user_auth_msg_otp_verified)) }
                    onSuccess()
                }
                is Result.Error -> {
                     val msg = result.exception.message ?: context.getString(R.string.user_auth_err_verify_failed)
                    _uiState.update { it.copy(isLoading = false, error = msg) }
                    onError(msg)
                }
                 else -> {}
            }
        }
    }

    fun completePasswordReset(password: String, onSuccess: () -> Unit, onError: (String) -> Unit = {}) {
         viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
             when(val result = authRepository.updatePassword(password)) {
                 is Result.Success -> {
                     _uiState.update { it.copy(isLoading = false, successMessage = context.getString(R.string.user_auth_msg_reset_pwd_success)) }
                     onSuccess()
                 }
                 is Result.Error -> {
                      val msg = result.exception.message ?: context.getString(R.string.user_auth_err_reset_pwd_failed)
                     _uiState.update { it.copy(isLoading = false, error = msg) }
                     onError(msg)
                 }
                 else -> {}
             }
        }
    }

    fun updateUsername(newUsername: String, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
        val cleanUsername = newUsername.trim().take(16)
        if (cleanUsername.isEmpty()) {
            onError(context.getString(R.string.user_auth_err_empty_username))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, successMessage = null) }
            when (val result = updateUserProfileUseCase.updateUsername(cleanUsername)) {
                is Result.Success -> {
                    val updatedUser = _uiState.value.user?.copy(username = cleanUsername)
                    _uiState.update {
                        it.copy(isLoading = false, user = updatedUser, successMessage = context.getString(R.string.user_auth_msg_update_username_success))
                    }
                    onSuccess()
                }
                is Result.Error -> {
                    val msg = result.exception.message ?: context.getString(R.string.user_auth_err_update_failed)
                    _uiState.update { it.copy(isLoading = false, error = msg) }
                    onError(msg)
                }
                else -> {}
            }
        }
    }

    fun completeProfileSetup(
        nickname: String,
        password: String?,
        dailyGoal: Int? = null,
        grammarDailyGoal: Int? = null,
        learningDayResetHour: Int? = null,
        isRandomNewContentEnabled: Boolean? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            // 1. 更新密码 (如果填写了)
            if (!password.isNullOrBlank()) {
                val passResult = authRepository.updatePassword(password)
                if (passResult is Result.Error) {
                    val msg = passResult.exception.message ?: context.getString(R.string.user_auth_err_set_pwd_failed)
                    _uiState.update { it.copy(isLoading = false, error = msg) }
                    onError(msg)
                    return@launch
                }
            }

            // 2. 更新昵称 (如果有修改)
            val cleanNickname = nickname.trim().take(16)
            val currentUsername = _uiState.value.user?.username
            if (cleanNickname.isNotBlank() && cleanNickname != currentUsername) {
                val nameResult = updateUserProfileUseCase.updateUsername(cleanNickname)
                if (nameResult is Result.Error) {
                    val msg = nameResult.exception.message ?: context.getString(R.string.user_auth_err_set_nickname_failed)
                    _uiState.update { it.copy(isLoading = false, error = msg) }
                    onError(msg)
                    return@launch
                }
            }

            // 3. 尝试同步引导期间留在本地的头像；若网络不稳定则静默保留，待网络稳定自动补传
            authRepository.syncPendingAvatarIfNeeded()

            // 4. 保存新用户引导的学习偏好配置
            dailyGoal?.let { settingsRepository.setDailyGoal(it) }
            grammarDailyGoal?.let { settingsRepository.setGrammarDailyGoal(it) }
            learningDayResetHour?.let { settingsRepository.setLearningDayResetHour(it) }
            isRandomNewContentEnabled?.let { settingsRepository.setRandomNewContentEnabled(it) }
            
            _uiState.update { it.copy(isLoading = false) }
            onSuccess()
        }
    }

    fun updateEmail(newEmail: String, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, successMessage = null) }
            when (val result = authRepository.updateEmail(newEmail)) {
                is Result.Success -> {
                    // OTP sent
                    _uiState.update {
                        it.copy(isLoading = false, successMessage = context.getString(R.string.user_auth_msg_email_otp_sent))
                    }
                    onSuccess()
                }
                is Result.Error -> {
                    val msg = result.exception.message ?: context.getString(R.string.user_auth_err_send_otp_failed)
                    _uiState.update { it.copy(isLoading = false, error = msg) }
                    onError(msg)
                }
                else -> {}
            }
        }
    }

    fun verifyEmailUpdate(email: String, code: String, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, successMessage = null) }
            when (val result = authRepository.verifyEmailChangeOtp(email, code)) {
                is Result.Success -> {
                    _uiState.update {
                        it.copy(isLoading = false, successMessage = context.getString(R.string.user_auth_msg_email_updated))
                    }
                    onSuccess()
                }
                is Result.Error -> {
                    val msg = result.exception.message ?: context.getString(R.string.user_auth_err_verify_failed)
                     _uiState.update { it.copy(isLoading = false, error = msg) }
                    onError(msg)
                }
                else -> {}
            }
        }
    }

    fun deleteAccount(password: String? = null, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
        if (isAuthActionInProgress) return
        viewModelScope.launch {
            isAuthActionInProgress = true
            try {
                _uiState.update { it.copy(isLoading = true, error = null, successMessage = null) }
                when (val result = deleteAccountUseCase(password)) {
                    is Result.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isLoggedIn = false,
                                isCloudSessionExpired = false,
                                user = null,
                                successMessage = context.getString(R.string.user_auth_msg_account_deleted),
                                avatarPath = "",
                                activeDialog = UserDialogType.NONE,
                                pendingLogoutUnsyncedCount = null
                            )
                        }
                        onSuccess()
                    }
                    is Result.Error -> {
                        val msg = result.exception.message ?: context.getString(R.string.user_auth_err_action_failed)
                        _uiState.update { it.copy(isLoading = false, error = msg) }
                        onError(msg)
                    }
                    else -> {}
                }
            } finally {
                isAuthActionInProgress = false
            }
        }
    }



    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun consumeAccountDeletedNotice() {
        authRepository.consumeAccountDeletedNotice()
        _uiState.update { it.copy(isAccountDeletedRemotely = false) }
    }

    private fun handleAuthError(exception: Throwable, defaultMessage: String) {
        val message = if (exception is com.jian.nemo.core.common.error.AuthException) {
            context.getString(R.string.user_auth_err_code_format, exception.code, exception.message ?: defaultMessage)
        } else {
            exception.message ?: defaultMessage
        }
        _uiState.update { it.copy(isLoading = false, error = message) }
    }
}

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
    val isCloudSessionExpired: Boolean = false,
    val isAccountDeletedRemotely: Boolean = false,
    val user: User? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val avatarPath: String = "",
    val isAuthChecked: Boolean = false,
    val settingIconStyle: SettingIconStyle = SettingIconStyle.VIBRANT_SOLID,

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
    val activeDialog: UserDialogType = UserDialogType.NONE,
    val pendingLogoutUnsyncedCount: Int? = null,

    // Avatar Processing State
    val isAvatarProcessing: Boolean = false,
    val pendingCameraLaunchUri: String? = null,
    val avatarError: AvatarStorageFailure? = null
) {
    val emailError: Boolean get() = isFormAttempted && (email.isBlank() || !email.contains("@"))
    val passwordError: Boolean get() = isFormAttempted && (if (isLoginMode) password.isBlank() else password.length < 8)
    val usernameError: Boolean get() = false
    val confirmPasswordError: Boolean get() = isFormAttempted && !isLoginMode && confirmPassword != password
}


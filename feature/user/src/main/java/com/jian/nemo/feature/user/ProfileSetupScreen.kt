package com.jian.nemo.feature.user

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jian.nemo.core.ui.component.avatar.AvatarEditDialog
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import com.jian.nemo.core.ui.util.toUserMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSetupScreen(
    onSetupComplete: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var nickname by remember { mutableStateOf(uiState.user?.username ?: "") }
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var snackbarType by remember { mutableStateOf(NemoSnackbarType.ERROR) }

    val displayedAvatarPath = uiState.avatarPath.takeIf { it.isNotEmpty() } ?: uiState.user?.avatarUrl

    LaunchedEffect(uiState.user?.username) {
        if (nickname.isEmpty() && !uiState.user?.username.isNullOrEmpty()) {
            nickname = uiState.user?.username ?: ""
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarMessage = error
            snackbarType = NemoSnackbarType.ERROR
            snackbarVisible = true
            viewModel.clearError()
        }
    }
    LaunchedEffect(uiState.avatarError) {
        uiState.avatarError?.let { failure ->
            snackbarMessage = failure.toUserMessage(context)
            snackbarType = NemoSnackbarType.ERROR
            snackbarVisible = true
            viewModel.clearAvatarError()
        }
    }
    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let { message ->
            snackbarMessage = message
            snackbarType = NemoSnackbarType.SUCCESS
            snackbarVisible = true
            viewModel.clearSuccessMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        com.jian.nemo.feature.user.component.ProfileSetupContent(
            nickname = nickname,
            onNicknameChange = { nickname = it },
            avatarPath = displayedAvatarPath,
            isGoogleOnlyUser = uiState.user?.isOnlyGoogleIdentity == true,
            password = password,
            onPasswordChange = { password = it },
            isPasswordVisible = isPasswordVisible,
            onTogglePasswordVisibility = { isPasswordVisible = !isPasswordVisible },
            isLoading = uiState.isLoading,
            onSkip = onSetupComplete,
            onStartClick = { result ->
                viewModel.completeProfileSetup(
                    nickname = nickname,
                    password = password.takeIf { it.isNotBlank() },
                    dailyGoal = result.dailyGoal,
                    grammarDailyGoal = result.grammarDailyGoal,
                    learningDayResetHour = result.learningDayResetHour,
                    isRandomNewContentEnabled = result.isRandomNewContentEnabled,
                    onSuccess = onSetupComplete
                )
            },
            onAvatarClick = { viewModel.showDialog(UserDialogType.UPDATE_AVATAR) },
            onPresetAvatarSelected = { presetPath ->
                viewModel.onOnboardingPresetAvatarSelected(presetPath)
            }
        )

        NemoSnackbar(
            visible = snackbarVisible,
            message = snackbarMessage,
            icon = if (snackbarType == NemoSnackbarType.SUCCESS) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
            type = snackbarType,
            autoDismissMs = 2500L,
            onDismiss = { snackbarVisible = false },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
                .zIndex(20f)
        )
    }

    if (uiState.activeDialog == UserDialogType.UPDATE_AVATAR) {
        AvatarEditDialog(
            currentAvatarPath = displayedAvatarPath,
            username = nickname.takeIf { it.isNotBlank() } ?: stringResource(R.string.user_profile_setup_default_username),
            isProcessing = uiState.isAvatarProcessing,
            pendingCameraLaunchUri = uiState.pendingCameraLaunchUri,
            onDismiss = { viewModel.dismissDialog() },
            onGalleryImageSelected = { uriString ->
                viewModel.onGalleryAvatarSelected(uriString, deferCloudUpload = true)
            },
            onGalleryPickerUnavailable = {
                viewModel.onGalleryPickerUnavailable()
            },
            onCameraCaptureClick = {
                viewModel.onCameraCaptureRequested()
            },
            onCameraLaunchConsumed = {
                viewModel.onCameraLaunchConsumed()
            },
            onCameraLaunchFailed = {
                viewModel.onCameraLaunchFailed()
            },
            onCameraCaptureResult = { success ->
                viewModel.onCameraCaptureResult(success, deferCloudUpload = true)
            },
            onPresetSelected = { presetPath ->
                viewModel.onOnboardingPresetAvatarSelected(presetPath)
            },
            onRemoveAvatar = {
                viewModel.onRemoveAvatarRequested()
            },
            showPresetOption = false
        )
    }
}

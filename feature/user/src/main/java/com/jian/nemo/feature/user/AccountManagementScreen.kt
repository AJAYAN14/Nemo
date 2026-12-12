package com.jian.nemo.feature.user

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jian.nemo.core.designsystem.R as DesignR
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.component.AvatarImage
import com.jian.nemo.core.ui.component.avatar.AvatarEditDialog
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import com.jian.nemo.core.ui.component.liquid.ColoredLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import com.jian.nemo.core.ui.modifier.softCardShadow
import com.jian.nemo.core.ui.util.toUserMessage
import com.jian.nemo.feature.user.component.*
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

private const val ANIMATION_DURATION = 200
private const val PRESS_SCALE = 0.97f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountManagementScreen(
    onNavigateBack: () -> Unit,
    onLogoutSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
    isEmbedded: Boolean = false,
    onNavigateToReLogin: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val useDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val avatarPath = uiState.avatarPath
    val context = LocalContext.current
    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var snackbarType by remember { mutableStateOf(NemoSnackbarType.INFO) }

    val showSnackbar: (String, NemoSnackbarType) -> Unit = { msg, type ->
        snackbarMessage = msg
        snackbarType = type
        snackbarVisible = true
    }

    AccountManagementEffects(
        uiState = uiState,
        viewModel = viewModel,
        onShowSnackbar = showSnackbar,
        onLogoutSuccess = onLogoutSuccess
    )

    val backgroundColor = MaterialTheme.colorScheme.screenBackground
    val cardBg = MaterialTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    CompositionLocalProvider(LocalSettingIconStyle provides uiState.settingIconStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
                    .background(backgroundColor)
                    .verticalScroll(scrollState)
                    .padding(
                        top = statusBarTop + 60.dp + 16.dp,
                        bottom = navBarBottom + if (isEmbedded) 104.dp else 24.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 700.dp)
                ) {
                    ProfileHeaderSection(
                        uiState = uiState,
                        avatarPath = avatarPath,
                        onEditAvatar = {
                            if (uiState.isCloudSessionExpired) {
                                showSnackbar(
                                    context.getString(R.string.user_account_err_relogin_required),
                                    NemoSnackbarType.WARNING
                                )
                            } else {
                                viewModel.showDialog(UserDialogType.UPDATE_AVATAR)
                            }
                        }
                    )

                    if (uiState.isCloudSessionExpired) {
                        SessionExpiredBannerCard(
                            useDarkTheme = useDarkTheme,
                            onReLogin = onNavigateToReLogin,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    AccountManagementSettingsGroups(
                        uiState = uiState,
                        cardBg = cardBg,
                        useDarkTheme = useDarkTheme,
                        viewModel = viewModel,
                        onRequireReLoginToast = {
                            showSnackbar(
                                context.getString(R.string.user_account_err_relogin_required),
                                NemoSnackbarType.WARNING
                            )
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                backgroundColor.copy(alpha = 0.95f),
                                backgroundColor.copy(alpha = 0.75f),
                                backgroundColor.copy(alpha = 0.35f),
                                backgroundColor.copy(alpha = 0f)
                            )
                        )
                    )
                    .padding(bottom = 8.dp)
            ) {
                CommonHeader(
                    title = stringResource(R.string.user_account_title_screen),
                    onBack = onNavigateBack,
                    backgroundColor = Color.Transparent,
                    backdrop = backdrop,
                    backButtonSize = 48.dp,
                    showBackButton = !isEmbedded
                )
            }

            NemoSnackbar(
                visible = snackbarVisible,
                message = snackbarMessage,
                icon = when (snackbarType) {
                    NemoSnackbarType.INFO -> Icons.Rounded.Info
                    NemoSnackbarType.SUCCESS -> Icons.Rounded.CheckCircle
                    NemoSnackbarType.WARNING -> Icons.Rounded.Warning
                    NemoSnackbarType.ERROR -> Icons.Rounded.Error
                },
                type = snackbarType,
                autoDismissMs = 2500L,
                onDismiss = { snackbarVisible = false },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = statusBarTop + 60.dp)
                    .zIndex(20f)
            )
        }

        AccountManagementDialogs(
            uiState = uiState,
            avatarPath = avatarPath,
            useDarkTheme = useDarkTheme,
            viewModel = viewModel,
            onLogoutSuccess = onLogoutSuccess,
            onNavigateToReLogin = onNavigateToReLogin
        )
    }
}

/**
 * 平板端 Home 界面点击头像触发的居中悬浮账户管理卡片弹窗
 */
@Composable
fun AccountManagementModalDialog(
    onDismiss: () -> Unit,
    onLogoutSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
    onNavigateToReLogin: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val haptic = LocalHapticFeedback.current
    val useDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val avatarPath = uiState.avatarPath
    val backgroundColor = MaterialTheme.colorScheme.screenBackground
    val cardBg = MaterialTheme.colorScheme.surface
    val context = LocalContext.current
    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var snackbarType by remember { mutableStateOf(NemoSnackbarType.INFO) }

    val showSnackbar: (String, NemoSnackbarType) -> Unit = { msg, type ->
        snackbarMessage = msg
        snackbarType = type
        snackbarVisible = true
    }

    AccountManagementEffects(
        uiState = uiState,
        viewModel = viewModel,
        onShowSnackbar = showSnackbar,
        onLogoutSuccess = {
            onDismiss()
            onLogoutSuccess()
        }
    )

    CompositionLocalProvider(LocalSettingIconStyle provides uiState.settingIconStyle) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedRectangle(28.dp),
                color = backgroundColor,
                shadowElevation = 16.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (useDarkTheme) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)
                ),
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(0.92f)
                    .heightIn(max = 680.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 顶部栏：居中邮箱 + 右侧关闭按钮
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 60.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)
                    ) {
                        Text(
                            text = uiState.user?.email ?: stringResource(R.string.user_account_label_not_logged_in),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.Center)
                        )
                        FrostedLiquidGlassButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            },
                            shape = CircleShape,
                            hasLens = true,
                            contentPadding = PaddingValues(0.dp),
                            isInteractive = true,
                            modifier = Modifier
                                .size(48.dp)
                                .align(Alignment.CenterEnd)
                        ) {
                            Icon(
                                painter = painterResource(id = DesignR.drawable.ic_google_close_rounded_bold),
                                contentDescription = stringResource(com.jian.nemo.core.ui.R.string.core_common_btn_close),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // 居中头像与编辑角标
                        Box(
                            contentAlignment = Alignment.BottomEnd,
                            modifier = Modifier.clickable {
                                if (uiState.isCloudSessionExpired) {
                                    showSnackbar(
                                        context.getString(R.string.user_account_err_relogin_required),
                                        NemoSnackbarType.WARNING
                                    )
                                } else {
                                    viewModel.showDialog(UserDialogType.UPDATE_AVATAR)
                                }
                            }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = cardBg,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                                modifier = Modifier.size(84.dp)
                            ) {
                                Box(modifier = Modifier.padding(4.dp)) {
                                    AvatarImage(
                                        username = uiState.user?.username ?: stringResource(R.string.user_account_default_username),
                                        avatarPath = avatarPath.takeIf { it.isNotEmpty() },
                                        size = 76.dp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(26.dp)
                                    .border(2.dp, backgroundColor, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = stringResource(R.string.user_account_desc_edit_avatar),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = uiState.user?.username ?: stringResource(R.string.user_account_default_username),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (uiState.user?.isOnlyGoogleIdentity == true) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = GoogleIcon,
                                    contentDescription = stringResource(R.string.user_account_desc_google_account),
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        if (uiState.isCloudSessionExpired) {
                            SessionExpiredBannerCard(
                                useDarkTheme = useDarkTheme,
                                onReLogin = {
                                    onDismiss()
                                    onNavigateToReLogin()
                                }
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        AccountManagementSettingsGroups(
                            uiState = uiState,
                            cardBg = cardBg,
                            useDarkTheme = useDarkTheme,
                            viewModel = viewModel,
                            onRequireReLoginToast = {
                                showSnackbar(
                                    context.getString(R.string.user_account_err_relogin_required),
                                    NemoSnackbarType.WARNING
                                )
                            }
                        )
                    }
                }

                NemoSnackbar(
                    visible = snackbarVisible,
                    message = snackbarMessage,
                    icon = when (snackbarType) {
                        NemoSnackbarType.INFO -> Icons.Rounded.Info
                        NemoSnackbarType.SUCCESS -> Icons.Rounded.CheckCircle
                        NemoSnackbarType.WARNING -> Icons.Rounded.Warning
                        NemoSnackbarType.ERROR -> Icons.Rounded.Error
                    },
                    type = snackbarType,
                    autoDismissMs = 2500L,
                    onDismiss = { snackbarVisible = false },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 60.dp)
                        .zIndex(20f)
                )
                }
            }
        }

        AccountManagementDialogs(
            uiState = uiState,
            avatarPath = avatarPath,
            useDarkTheme = useDarkTheme,
            viewModel = viewModel,
            onLogoutSuccess = {
                onDismiss()
                onLogoutSuccess()
            },
            onNavigateToReLogin = {
                onDismiss()
                onNavigateToReLogin()
            }
        )
    }
}

@Composable
private fun AccountManagementEffects(
    uiState: AuthUiState,
    viewModel: AuthViewModel,
    onShowSnackbar: (String, NemoSnackbarType) -> Unit,
    onLogoutSuccess: () -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            onShowSnackbar(error, NemoSnackbarType.ERROR)
            viewModel.clearError()
        }
    }
    LaunchedEffect(uiState.avatarError) {
        uiState.avatarError?.let { failure ->
            onShowSnackbar(failure.toUserMessage(context), NemoSnackbarType.ERROR)
            viewModel.clearAvatarError()
        }
    }
    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let { message ->
            onShowSnackbar(message, NemoSnackbarType.SUCCESS)
            viewModel.clearSuccessMessage()
        }
    }
    LaunchedEffect(uiState.isLoggedIn, uiState.isLoading, uiState.isAuthChecked) {
        if (uiState.isAuthChecked && !uiState.isLoggedIn && !uiState.isLoading) {
            onLogoutSuccess()
        }
    }
}

@Composable
private fun AccountManagementSettingsGroups(
    uiState: AuthUiState,
    cardBg: Color,
    useDarkTheme: Boolean,
    viewModel: AuthViewModel,
    onRequireReLoginToast: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PremiumSettingsGroup(
            title = stringResource(R.string.user_account_title_profile_section),
            cardBg = cardBg
        ) {
            PremiumSettingsItem(
                icon = Icons.Rounded.Badge,
                iconTint = if (useDarkTheme) SystemColors.BlueDark else SystemColors.Blue,
                title = stringResource(R.string.user_account_btn_change_username),
                onClick = {
                    if (uiState.isCloudSessionExpired) onRequireReLoginToast()
                    else viewModel.showDialog(UserDialogType.UPDATE_USERNAME)
                }
            )
            if (uiState.user?.isOnlyGoogleIdentity != true) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 68.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                    thickness = 0.5.dp
                )
                PremiumSettingsItem(
                    icon = Icons.Rounded.Mail,
                    iconTint = if (useDarkTheme) SystemColors.GreenDark else SystemColors.Green,
                    title = stringResource(R.string.user_account_btn_change_email),
                    onClick = {
                        if (uiState.isCloudSessionExpired) onRequireReLoginToast()
                        else viewModel.showDialog(UserDialogType.UPDATE_EMAIL)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        PremiumSettingsGroup(
            title = stringResource(R.string.user_account_title_security_section),
            cardBg = cardBg
        ) {
            PremiumSettingsItem(
                icon = Icons.Rounded.LockReset,
                iconTint = if (useDarkTheme) SystemColors.OrangeDark else SystemColors.Orange,
                title = stringResource(R.string.user_account_btn_reset_password),
                onClick = {
                    if (uiState.isCloudSessionExpired) onRequireReLoginToast()
                    else viewModel.showDialog(UserDialogType.RESET_PASSWORD)
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        PremiumSettingsGroup(
            title = stringResource(R.string.user_account_title_danger_section),
            cardBg = cardBg
        ) {
            PremiumSettingsItem(
                icon = Icons.Rounded.DeleteForever,
                iconTint = if (useDarkTheme) SystemColors.RedDark else SystemColors.Red,
                title = stringResource(R.string.user_account_btn_delete_account),
                titleColor = MaterialTheme.colorScheme.error,
                onClick = {
                    if (uiState.isCloudSessionExpired) onRequireReLoginToast()
                    else viewModel.showDialog(UserDialogType.DELETE_ACCOUNT)
                }
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        LiquidButton(
            onClick = { viewModel.showDialog(UserDialogType.LOGOUT_CONFIRM) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            backgroundColor = if (useDarkTheme) SystemColors.RedDark else SystemColors.Red,
            shape = Capsule()
        ) {
            Text(
                text = stringResource(R.string.user_account_btn_logout),
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun AccountManagementDialogs(
    uiState: AuthUiState,
    avatarPath: String,
    useDarkTheme: Boolean,
    viewModel: AuthViewModel,
    onLogoutSuccess: () -> Unit = {},
    onNavigateToReLogin: () -> Unit = {}
) {
    when (uiState.activeDialog) {
        UserDialogType.RESET_PASSWORD -> {
            AccountResetPasswordDialog(
                userEmail = uiState.user?.email ?: "",
                onDismiss = { viewModel.dismissDialog() },
                onSendOtp = { email, onSuccess, onError -> viewModel.sendPasswordResetOtp(email, onSuccess, onError) },
                onVerifyOtp = { email, token, onSuccess, onError -> viewModel.verifyPasswordResetOtp(email, token, onSuccess, onError) },
                onResetPassword = { password, onSuccess, onError -> viewModel.completePasswordReset(password, onSuccess, onError) },
                useDarkTheme = useDarkTheme
            )
        }
        UserDialogType.UPDATE_USERNAME -> {
            AccountUpdateUsernameDialog(
                currentUsername = uiState.user?.username ?: "",
                onDismiss = { viewModel.dismissDialog() },
                onUpdateUsername = { newUsername, onSuccess, onError ->
                    viewModel.updateUsername(newUsername = newUsername, onSuccess = onSuccess, onError = onError)
                },
                useDarkTheme = useDarkTheme
            )
        }
        UserDialogType.UPDATE_EMAIL -> {
            AccountUpdateEmailDialog(
                currentEmail = uiState.user?.email ?: "",
                onDismiss = { viewModel.dismissDialog() },
                onUpdateEmail = { newEmail, onSuccess, onError -> viewModel.updateEmail(newEmail, onSuccess, onError) },
                onVerifyEmailUpdate = { email, code, onSuccess, onError -> viewModel.verifyEmailUpdate(email, code, onSuccess = { viewModel.dismissDialog(); onSuccess() }, onError = onError) },
                useDarkTheme = useDarkTheme
            )
        }
        UserDialogType.UPDATE_AVATAR -> {
            AvatarEditDialog(
                currentAvatarPath = avatarPath.takeIf { it.isNotEmpty() },
                username = uiState.user?.username ?: stringResource(R.string.user_account_default_username),
                isProcessing = uiState.isAvatarProcessing,
                pendingCameraLaunchUri = uiState.pendingCameraLaunchUri,
                onDismiss = { viewModel.dismissDialog() },
                onGalleryImageSelected = { uriString ->
                    viewModel.onGalleryAvatarSelected(uriString)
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
                    viewModel.onCameraCaptureResult(success)
                },
                onPresetSelected = { presetPath ->
                    viewModel.onPresetAvatarSelected(presetPath)
                },
                onRemoveAvatar = {
                    viewModel.onRemoveAvatarRequested()
                }
            )
        }
        UserDialogType.DELETE_ACCOUNT -> {
            DeleteAccountDialog(
                isOnlyGoogleIdentity = uiState.user?.isOnlyGoogleIdentity == true,
                userEmail = uiState.user?.email ?: "",
                onDismiss = { viewModel.dismissDialog() },
                onConfirmDelete = { password ->
                    viewModel.deleteAccount(
                        password = password,
                        onSuccess = {
                            viewModel.dismissDialog()
                            onLogoutSuccess()
                        },
                        onError = { }
                    )
                },
                useDarkTheme = useDarkTheme
            )
        }
        UserDialogType.LOGOUT_CONFIRM -> {
            LogoutWarningDialog(
                isLoading = uiState.isLoading,
                onDismiss = { if (!uiState.isLoading) viewModel.dismissDialog() },
                onConfirmLogout = {
                    viewModel.requestLogout(onComplete = onLogoutSuccess)
                },
                pendingUnsyncedCount = uiState.pendingLogoutUnsyncedCount,
                onForceLogout = {
                    viewModel.logout(onComplete = onLogoutSuccess)
                },
                isCloudSessionExpired = uiState.isCloudSessionExpired,
                onReLoginInstead = {
                    viewModel.dismissDialog()
                    onNavigateToReLogin()
                },
                useDarkTheme = useDarkTheme
            )
        }
        else -> {}
    }
}

@Composable
fun ProfileHeaderSection(
    uiState: AuthUiState,
    avatarPath: String,
    onEditAvatar: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.BottomEnd,
            modifier = Modifier.clickable { onEditAvatar() }
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)),
                modifier = Modifier.size(80.dp)
            ) {
                Box(modifier = Modifier.padding(4.dp)) {
                    AvatarImage(
                        username = uiState.user?.username ?: stringResource(R.string.user_account_default_username),
                        avatarPath = avatarPath.takeIf { it.isNotEmpty() },
                        size = 72.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(24.dp)
                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.user_account_desc_edit_avatar),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(20.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = uiState.user?.username ?: stringResource(R.string.user_account_label_not_logged_in),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .basicMarquee(iterations = Int.MAX_VALUE)
                )

                if (uiState.user?.isOnlyGoogleIdentity == true) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = GoogleIcon,
                        contentDescription = stringResource(R.string.user_account_desc_google_account),
                        tint = Color.Unspecified,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = uiState.user?.email ?: stringResource(R.string.user_account_label_not_logged_in),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 4.dp),
                maxLines = 1
            )
        }
    }
}

@Composable
fun PremiumSettingsGroup(
    title: String,
    cardBg: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.1.sp
            ),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        val useDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

        Card(
            shape = RoundedRectangle(24.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .softCardShadow(borderRadius = 24.dp, isDark = useDarkTheme)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
fun PremiumSettingsItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitle: String? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val iconStyle = LocalSettingIconStyle.current
    val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
    val containerBgColor = if (isSoftTranslucent) iconTint.copy(alpha = 0.15f) else iconTint
    val actualTint = if (isSoftTranslucent) iconTint else Color.White

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) PRESS_SCALE else 1f,
        label = "settingsItemScale",
        animationSpec = tween(ANIMATION_DURATION)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(containerBgColor, RoundedRectangle(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = actualTint,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                ),
                color = titleColor
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (trailingContent != null) {
            trailingContent()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun SessionExpiredBannerCard(
    useDarkTheme: Boolean,
    onReLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val warningColor = if (useDarkTheme) SystemColors.OrangeDark else SystemColors.Orange
    val actionColor = if (useDarkTheme) SystemColors.BlueDark else SystemColors.Blue
    val iconStyle = LocalSettingIconStyle.current
    val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
    val iconContainerBg = if (isSoftTranslucent) warningColor.copy(alpha = 0.15f) else warningColor
    val iconTint = if (isSoftTranslucent) warningColor else Color.White

    Card(
        shape = RoundedRectangle(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, warningColor.copy(alpha = if (useDarkTheme) 0.35f else 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .softCardShadow(borderRadius = 24.dp, isDark = useDarkTheme)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(iconContainerBg, RoundedRectangle(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.user_account_session_expired_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.user_account_session_expired_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }

            ColoredLiquidGlassButton(
                onClick = onReLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                tint = actionColor,
                backdrop = null,
                shape = Capsule()
            ) {
                Text(
                    text = stringResource(R.string.user_account_btn_relogin),
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}

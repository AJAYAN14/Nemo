package com.jian.nemo.feature.user

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.SystemColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.core.ui.modifier.softCardShadow
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCard
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCardDark
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.UserPalette
import com.jian.nemo.feature.user.component.*
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.jan.supabase.compose.auth.composeAuth
import io.github.jan.supabase.compose.auth.composable.rememberSignInWithGoogle
import io.github.jan.supabase.compose.auth.composable.NativeSignInResult

/**
 * 页面展示阶段枚举（两段式流转：欢迎封面 -> 登录/注册表单）
 */
enum class AuthStage {
    WELCOME,
    LOGIN,
    REGISTER
}

/**
 * 全新纯 Jetpack Compose (JC) 登录与注册主界面
 * 无论处于欢迎封面还是登录/注册表单，内容统一放到底部（Bottom-Pinned，贴底对齐）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onNavigateToRegister: () -> Unit = {},
    onLoginSuccess: (isNewUser: Boolean) -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var stage by remember { mutableStateOf(AuthStage.WELCOME) }
    var hasAppliedReauthDefaults by remember { mutableStateOf(false) }
    var loginFailedAttempts by remember { mutableIntStateOf(0) }

    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var snackbarType by remember { mutableStateOf(NemoSnackbarType.INFO) }

    // Google 快捷登录鉴权通道
    val googleSignInState = viewModel.supabaseClient.composeAuth.rememberSignInWithGoogle(
        onResult = { result ->
            when (result) {
                is NativeSignInResult.Success -> {
                    snackbarMessage = context.getString(R.string.user_login_msg_google_success)
                    snackbarType = NemoSnackbarType.INFO
                    snackbarVisible = true
                }
                is NativeSignInResult.Error -> {
                    snackbarMessage = context.getString(R.string.user_login_err_google_failed, result.message)
                    snackbarType = NemoSnackbarType.ERROR
                    snackbarVisible = true
                }
                is NativeSignInResult.NetworkError -> {
                    snackbarMessage = context.getString(R.string.user_login_err_network, result.message)
                    snackbarType = NemoSnackbarType.ERROR
                    snackbarVisible = true
                }
                is NativeSignInResult.ClosedByUser -> {
                    snackbarMessage = context.getString(R.string.user_login_msg_google_canceled)
                    snackbarType = NemoSnackbarType.INFO
                    snackbarVisible = true
                }
                else -> Unit
            }
        },
        fallback = {
            snackbarMessage = context.getString(R.string.user_login_msg_google_unsupported)
            snackbarType = NemoSnackbarType.WARNING
            snackbarVisible = true
        }
    )

    // 监听登录成功（必须同时具备有效云端会话，避免假登录状态误触发自动跳转）
    LaunchedEffect(uiState.isLoggedIn, uiState.isCloudSessionExpired) {
        if (uiState.isLoggedIn && !uiState.isCloudSessionExpired) {
            loginFailedAttempts = 0
            onLoginSuccess(uiState.user?.isNewUser == true)
        }
    }

    LaunchedEffect(uiState.isCloudSessionExpired, uiState.user?.email) {
        if (uiState.isCloudSessionExpired && !hasAppliedReauthDefaults) {
            hasAppliedReauthDefaults = true
            stage = AuthStage.LOGIN
            if (!uiState.isLoginMode) {
                viewModel.toggleLoginMode()
            }
            if (uiState.email.isBlank()) {
                uiState.user?.email?.takeIf { it.isNotBlank() }?.let { viewModel.onEmailChanged(it) }
            }
        }
    }

    // 错误与成功提示
    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            if (stage == AuthStage.LOGIN) {
                loginFailedAttempts++
            }
            snackbarMessage = error
            snackbarType = NemoSnackbarType.ERROR
            snackbarVisible = true
            viewModel.clearError()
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

    LaunchedEffect(uiState.isAccountDeletedRemotely) {
        if (uiState.isAccountDeletedRemotely) {
            snackbarMessage = context.getString(R.string.user_login_msg_account_deleted_remotely)
            snackbarType = NemoSnackbarType.WARNING
            snackbarVisible = true
            viewModel.consumeAccountDeletedNotice()
        }
    }

    LoginScreenContent(
        uiState = uiState,
        stage = stage,
        onStageChange = { stage = it },
        snackbarVisible = snackbarVisible,
        snackbarMessage = snackbarMessage,
        snackbarType = snackbarType,
        onShowSnackbar = { msg, type ->
            snackbarMessage = msg
            snackbarType = type
            snackbarVisible = true
        },
        onDismissSnackbar = { snackbarVisible = false },
        onNavigateBack = onNavigateBack,
        onToggleLoginMode = viewModel::toggleLoginMode,
        onEmailChange = viewModel::onEmailChanged,
        onPasswordChange = viewModel::onPasswordChanged,
        onConfirmPasswordChange = viewModel::onConfirmPasswordChanged,
        onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
        onToggleConfirmPasswordVisibility = viewModel::toggleConfirmPasswordVisibility,
        onLoginClick = viewModel::onLoginClicked,
        onRegisterSubmit = viewModel::register,
        onGoogleSignInClick = { googleSignInState.startFlow() },
        onShowResetPasswordDialog = { viewModel.showDialog(UserDialogType.RESET_PASSWORD) },
        onDismissDialog = viewModel::dismissDialog,
        onSendPasswordResetOtp = viewModel::sendPasswordResetOtp,
        onVerifyPasswordResetOtp = viewModel::verifyPasswordResetOtp,
        onCompletePasswordReset = viewModel::completePasswordReset,
        loginFailedAttempts = loginFailedAttempts
    )
}

@Composable
private fun LoginScreenContent(
    uiState: AuthUiState,
    stage: AuthStage,
    onStageChange: (AuthStage) -> Unit,
    snackbarVisible: Boolean,
    snackbarMessage: String,
    snackbarType: NemoSnackbarType,
    onShowSnackbar: (String, NemoSnackbarType) -> Unit,
    onDismissSnackbar: () -> Unit,
    onNavigateBack: (() -> Unit)?,
    onToggleLoginMode: () -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onToggleConfirmPasswordVisibility: () -> Unit,
    onLoginClick: () -> Unit,
    onRegisterSubmit: (String, String, String) -> Unit,
    onGoogleSignInClick: () -> Unit,
    onShowResetPasswordDialog: () -> Unit,
    onDismissDialog: () -> Unit,
    onSendPasswordResetOtp: (String, () -> Unit, (String) -> Unit) -> Unit,
    onVerifyPasswordResetOtp: (String, String, () -> Unit, (String) -> Unit) -> Unit,
    onCompletePasswordReset: (String, () -> Unit, (String) -> Unit) -> Unit,
    loginFailedAttempts: Int
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val backdrop = rememberLayerBackdrop()

    var focusedField by remember { mutableStateOf<FocusedAuthField?>(null) }
    var formBottomInWindowPx by remember { mutableFloatStateOf(0f) }
    var inputsBottomInWindowPx by remember { mutableFloatStateOf(0f) }
    var showRegisterCaptchaDialog by remember { mutableStateOf(false) }
    var showLoginCaptchaDialog by remember { mutableStateOf(false) }

    LaunchedEffect(stage) {
        if (stage == AuthStage.WELCOME) {
            focusedField = null
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    // 焦点管理
    val emailFocusRequester = remember { FocusRequester() }
    val passwordFocusRequester = remember { FocusRequester() }
    val registerConfirmPasswordRequester = remember { FocusRequester() }

    val pageBgColor = if (isDark) UserPalette.AuthBgDark else UserPalette.AuthBgLight
    val titleTextColor = if (isDark) Color.White else UserPalette.TextSlate900
    val descTextColor = if (isDark) Color.White.copy(alpha = 0.60f) else UserPalette.TextSlate500
    val secondaryBtnText = if (isDark) Color.White.copy(alpha = 0.90f) else UserPalette.TextSlate900
    val capsuleText = if (isDark) UserPalette.CapsuleTextDark else UserPalette.CapsuleTextLight
    val backBtnTint = Color.Black

    val handleBackNavigation: () -> Unit = {
        when {
            uiState.isCloudSessionExpired && onNavigateBack != null && stage == AuthStage.REGISTER -> {
                onStageChange(AuthStage.LOGIN)
                if (!uiState.isLoginMode) onToggleLoginMode()
            }
            uiState.isCloudSessionExpired && onNavigateBack != null -> {
                onNavigateBack()
            }
            stage != AuthStage.WELCOME -> {
                onStageChange(AuthStage.WELCOME)
            }
            else -> {
                onNavigateBack?.invoke()
            }
        }
    }

    // 表单模式下拦截系统返回键
    BackHandler(enabled = stage != AuthStage.WELCOME && !(uiState.isCloudSessionExpired && onNavigateBack != null && stage == AuthStage.LOGIN)) {
        handleBackNavigation()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBgColor)
    ) {
        val screenHeight = maxHeight
        val isTablet = maxWidth >= 600.dp
        val density = LocalDensity.current
        val imeBottomDp = with(density) { WindowInsets.ime.getBottom(density).toDp() }
        val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
        val imeCoveredDp = (imeBottomDp - navBarBottomDp).coerceAtLeast(0.dp)
        val isAnyDialogOpen = uiState.activeDialog != UserDialogType.NONE ||
            showRegisterCaptchaDialog ||
            showLoginCaptchaDialog

        var wasImeVisible by remember { mutableStateOf(false) }
        LaunchedEffect(imeCoveredDp) {
            if (imeCoveredDp > 0.dp) {
                wasImeVisible = true
            } else if (wasImeVisible) {
                wasImeVisible = false
                focusManager.clearFocus()
                focusedField = null
            }
        }

        // 实时测量可见输入框组底边到表单底部的距离，一次性把全部可见输入框（2 个或 3 个）整体顶在键盘上方 16dp 处
        val measuredClearanceDp = if (formBottomInWindowPx > 0f && inputsBottomInWindowPx > 0f) {
            with(density) { (formBottomInWindowPx - inputsBottomInWindowPx).coerceAtLeast(0f).toDp() }
        } else {
            206.dp
        }
        val animatedClearanceDp by animateDpAsState(
            targetValue = measuredClearanceDp,
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
            label = "AuthInputsClearance"
        )
        // WindowInsets.ime 本身跟随系统输入法逐帧动画，不再套 animateDpAsState 避免二次延迟拖影
        val imeLiftDp = if (stage != AuthStage.WELCOME && imeCoveredDp > 0.dp && !isAnyDialogOpen) {
            (imeCoveredDp + 16.dp - animatedClearanceDp).coerceAtLeast(0.dp)
        } else {
            0.dp
        }

        // 固定顶部假名天幕布局尺寸，仅用 GPU translationY 随表单高度和键盘抬升同步位移，避免逐帧触发 WebView resize
        val fixedWaveHeight = if (isTablet) (screenHeight * 0.58f).coerceAtLeast(220.dp) else screenHeight * 0.70f
        val minWaveHeight = if (isTablet) 180.dp else 300.dp
        val targetVisibleWaveHeight = when (stage) {
            AuthStage.WELCOME -> fixedWaveHeight
            AuthStage.LOGIN -> (screenHeight - if (uiState.isCloudSessionExpired) 375.dp else 310.dp).coerceAtLeast(minWaveHeight)
            AuthStage.REGISTER -> (screenHeight - 330.dp).coerceAtLeast(minWaveHeight)
        }
        val targetWaveShift = (fixedWaveHeight - targetVisibleWaveHeight).coerceAtLeast(0.dp)
        val waveShift by animateDpAsState(
            targetValue = targetWaveShift,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            label = "WaveShiftAnimation"
        )
        val totalWaveShift = (waveShift + imeLiftDp * 0.65f).coerceAtMost(fixedWaveHeight * 0.75f)

        // 1. 底层：假名天幕（绑定 backdrop 透镜采样源）
        KanaWaveBackground(
            isDark = isDark,
            modifier = Modifier
                .fillMaxWidth()
                .height(fixedWaveHeight)
                .graphicsLayer { translationY = -totalWaveShift.toPx() }
                .align(Alignment.TopCenter)
                .layerBackdrop(backdrop)
        )

        // 2. 顶部操作栏：液态玻璃返回按钮随表单页进入/返回平滑浮现与收起
        AnimatedVisibility(
            visible = stage != AuthStage.WELCOME || (uiState.isCloudSessionExpired && onNavigateBack != null),
            enter = fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 60)) +
                scaleIn(
                    initialScale = 0.85f,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                ),
            exit = fadeOut(animationSpec = tween(durationMillis = 140)) +
                scaleOut(
                    targetScale = 0.85f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                ),
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .align(Alignment.TopStart)
                .zIndex(10f)
        ) {
            FrostedLiquidGlassButton(
                onClick = handleBackNavigation,
                backdrop = backdrop,
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = com.jian.nemo.core.designsystem.R.drawable.ic_arrow_back_rounded_wght700),
                        contentDescription = if (uiState.isCloudSessionExpired && onNavigateBack != null && stage != AuthStage.REGISTER) {
                            stringResource(R.string.user_login_desc_back)
                        } else if (stage != AuthStage.WELCOME) {
                            stringResource(R.string.user_auth_desc_back_to_welcome)
                        } else {
                            stringResource(R.string.user_login_desc_back)
                        },
                        tint = backBtnTint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        // 3. 核心主内容区：统一彻底放到底部（Bottom-Pinned，贴底对齐）
        // 彻底移除外层全局 .imePadding()，由可见输入框组底边驱动 1:1 键盘跟手抬升，一次性顶出全部输入框，下方按钮自然隐于键盘后
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部弹性占位：将下方的一切内容稳稳推到屏幕最底部！
            Spacer(modifier = Modifier.weight(1f))

            // 外层采用水平共享轴（Shared Axis X）在「欢迎封面」与「表单页」间切换；登录与注册在表单页内部共享骨架纵向形变
            val isWelcomeStage = stage == AuthStage.WELCOME
            AnimatedContent(
                targetState = isWelcomeStage,
                contentAlignment = Alignment.BottomCenter,
                transitionSpec = {
                    val enterTransition = fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 80)) +
                        slideInHorizontally(animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)) {
                            if (targetState) -it / 6 else it / 6
                        }
                    val exitTransition = fadeOut(animationSpec = tween(durationMillis = 100)) +
                        slideOutHorizontally(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)) {
                            if (targetState) it / 6 else -it / 6
                        }
                    (enterTransition togetherWith exitTransition).using(SizeTransform(clip = false))
                },
                label = "AuthStageAnimation",
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
            ) { showWelcome ->
                if (showWelcome) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp)
                            .padding(bottom = 24.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.user_auth_title_welcome),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleTextColor,
                            lineHeight = 40.sp,
                            letterSpacing = (-0.5).sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = stringResource(R.string.user_auth_label_welcome_desc),
                            fontSize = 14.sp,
                            color = descTextColor,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(28.dp))

                        val welcomePrimaryBg = if (isDark) UserPalette.PrimaryGlassTintDark else UserPalette.PrimaryGlassTintLight
                        val welcomeSecondaryBg = if (isDark) NemoSurfaceCardDark else NemoSurfaceCard
                        LiquidButton(
                            onClick = {
                                onStageChange(AuthStage.LOGIN)
                                if (!uiState.isLoginMode) onToggleLoginMode()
                            },
                            backgroundColor = welcomePrimaryBg,
                            shape = RoundedRectangle(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.user_auth_btn_login),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LiquidButton(
                            onClick = {
                                onStageChange(AuthStage.REGISTER)
                                if (uiState.isLoginMode) onToggleLoginMode()
                            },
                            backgroundColor = welcomeSecondaryBg,
                            shape = RoundedRectangle(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.user_auth_btn_register),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = secondaryBtnText
                                )
                            }
                        }
                    }
                } else {
                    val isRegister = stage == AuthStage.REGISTER
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                formBottomInWindowPx = coords.positionInWindow().y + coords.size.height
                            }
                            .padding(horizontal = 28.dp)
                            .padding(bottom = 24.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedContent(
                                targetState = isRegister,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(180, delayMillis = 70)) togetherWith
                                        fadeOut(animationSpec = tween(90))
                                },
                                label = "AuthHeaderTitle",
                                modifier = Modifier.weight(1f)
                            ) { registerMode ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = stringResource(
                                            if (registerMode) R.string.user_auth_title_register else R.string.user_auth_title_login
                                        ),
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = titleTextColor,
                                        letterSpacing = (-0.5).sp
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = stringResource(
                                            if (registerMode) R.string.user_auth_label_register_desc else R.string.user_auth_label_login_desc
                                        ),
                                        fontSize = 13.sp,
                                        color = descTextColor
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            FrostedLiquidGlassButton(
                                onClick = {
                                    if (isRegister) {
                                        onStageChange(AuthStage.LOGIN)
                                        if (!uiState.isLoginMode) onToggleLoginMode()
                                    } else {
                                        onStageChange(AuthStage.REGISTER)
                                        if (uiState.isLoginMode) onToggleLoginMode()
                                    }
                                },
                                backdrop = backdrop,
                                shape = Capsule(),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                AnimatedContent(
                                    targetState = isRegister,
                                    transitionSpec = {
                                        fadeIn(animationSpec = tween(180, delayMillis = 70)) togetherWith
                                            fadeOut(animationSpec = tween(90))
                                    },
                                    label = "AuthSwitchCapsuleLabel"
                                ) { registerMode ->
                                    Text(
                                        text = stringResource(
                                            if (registerMode) R.string.user_auth_btn_to_login else R.string.user_auth_btn_to_register
                                        ),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = capsuleText
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        AnimatedVisibility(
                            visible = uiState.isCloudSessionExpired && !isRegister,
                            enter = expandVertically(
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                expandFrom = Alignment.Top
                            ) + fadeIn(animationSpec = tween(180, delayMillis = 60)),
                            exit = shrinkVertically(
                                animationSpec = tween(200, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Top
                            ) + fadeOut(animationSpec = tween(100))
                        ) {
                            val warningColor = if (isDark) SystemColors.OrangeDark else SystemColors.Orange
                            Surface(
                                shape = RoundedRectangle(16.dp),
                                color = warningColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                                border = BorderStroke(1.dp, warningColor.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = warningColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.user_login_reauth_banner_title),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = titleTextColor
                                        )
                                        Text(
                                            text = stringResource(R.string.user_login_reauth_banner_desc),
                                            fontSize = 12.sp,
                                            color = descTextColor,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }

                        AppAuthForm(
                            isRegister = isRegister,
                            email = uiState.email,
                            password = uiState.password,
                            confirmPassword = uiState.confirmPassword,
                            isPasswordVisible = uiState.isPasswordVisible,
                            isConfirmPasswordVisible = uiState.isConfirmPasswordVisible,
                            isDark = isDark,
                            onEmailChange = onEmailChange,
                            onPasswordChange = onPasswordChange,
                            onConfirmPasswordChange = onConfirmPasswordChange,
                            onTogglePasswordVisibility = onTogglePasswordVisibility,
                            onToggleConfirmPasswordVisibility = onToggleConfirmPasswordVisibility,
                            onSubmit = {
                                if (isRegister) {
                                    if (uiState.email.isBlank() || !uiState.email.contains("@")) {
                                        onShowSnackbar(
                                            context.getString(R.string.user_login_err_invalid_email),
                                            NemoSnackbarType.WARNING
                                        )
                                        return@AppAuthForm
                                    }
                                    if (uiState.password.length < 8) {
                                        onShowSnackbar(
                                            context.getString(R.string.user_register_err_password_length),
                                            NemoSnackbarType.WARNING
                                        )
                                        return@AppAuthForm
                                    }
                                    if (uiState.password != uiState.confirmPassword) {
                                        onShowSnackbar(
                                            context.getString(R.string.user_register_err_passwords_mismatch),
                                            NemoSnackbarType.WARNING
                                        )
                                        return@AppAuthForm
                                    }
                                    showRegisterCaptchaDialog = true
                                } else {
                                    if (uiState.email.isBlank() || !uiState.email.contains("@")) {
                                        onShowSnackbar(
                                            context.getString(R.string.user_login_err_invalid_email),
                                            NemoSnackbarType.WARNING
                                        )
                                        return@AppAuthForm
                                    }
                                    if (loginFailedAttempts >= 3) {
                                        showLoginCaptchaDialog = true
                                    } else {
                                        onLoginClick()
                                    }
                                }
                            },
                            onForgotPasswordClick = onShowResetPasswordDialog,
                            onGoogleLoginClick = onGoogleSignInClick,
                            isLoading = uiState.isLoading,
                            emailFocusRequester = emailFocusRequester,
                            passwordFocusRequester = passwordFocusRequester,
                            confirmPasswordFocusRequester = registerConfirmPasswordRequester,
                            emailError = uiState.emailError,
                            passwordError = uiState.passwordError,
                            confirmPasswordError = uiState.confirmPasswordError,
                            onFocusFieldChange = { focusedField = it },
                            onInputsBottomChanged = { inputsBottomInWindowPx = it },
                            backdrop = backdrop
                        )
                    }
                }
            }

            // 底部实时跟手避让 Spacer（一次性顶出全部可见输入框，按钮自然隐于键盘后）
            Spacer(modifier = Modifier.height(imeLiftDp))
        }

        val statusBarHeight = with(LocalDensity.current) {
            WindowInsets.statusBars.getTop(this).toDp()
        }
        val snackbarIcon = when (snackbarType) {
            NemoSnackbarType.INFO -> Icons.Rounded.Info
            NemoSnackbarType.SUCCESS -> Icons.Rounded.CheckCircle
            NemoSnackbarType.WARNING -> Icons.Rounded.Warning
            NemoSnackbarType.ERROR -> Icons.Rounded.Error
        }
        NemoSnackbar(
            visible = snackbarVisible,
            message = snackbarMessage,
            icon = snackbarIcon,
            type = snackbarType,
            autoDismissMs = 2500L,
            onDismiss = onDismissSnackbar,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = statusBarHeight + 68.dp)
                .zIndex(20f)
        )
    }

    // 找回密码重置弹窗
    if (uiState.activeDialog == UserDialogType.RESET_PASSWORD) {
        AccountResetPasswordDialog(
            userEmail = uiState.email,
            onDismiss = onDismissDialog,
            onSendOtp = onSendPasswordResetOtp,
            onVerifyOtp = onVerifyPasswordResetOtp,
            onResetPassword = { newPassword, onSuccess, onError ->
                onCompletePasswordReset(
                    newPassword,
                    {
                        onSuccess()
                        onDismissDialog()
                    },
                    onError
                )
            }
        )
    }

    // 注册安全验证码弹窗
    if (showRegisterCaptchaDialog) {
        RegisterCaptchaDialog(
            onDismissRequest = { showRegisterCaptchaDialog = false },
            onSuccess = {
                showRegisterCaptchaDialog = false
                val finalUsername = uiState.email.substringBefore('@')
                onRegisterSubmit(finalUsername, uiState.email, uiState.password)
            },
            isDark = isDark,
            title = stringResource(R.string.user_captcha_title_security_verify),
            description = stringResource(R.string.user_captcha_desc_register),
            confirmText = stringResource(R.string.user_captcha_btn_confirm_register)
        )
    }

    // 登录输错 3 次安全验证码弹窗
    if (showLoginCaptchaDialog) {
        RegisterCaptchaDialog(
            onDismissRequest = { showLoginCaptchaDialog = false },
            onSuccess = {
                showLoginCaptchaDialog = false
                onLoginClick()
            },
            isDark = isDark,
            title = stringResource(R.string.user_captcha_title_security_verify),
            description = stringResource(R.string.user_captcha_desc_login),
            confirmText = stringResource(R.string.user_captcha_btn_confirm_login)
        )
    }
}

@Preview(name = "注册页通知深色预览", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun RegisterNotificationDarkPreview() {
    NemoTheme(darkTheme = true) {
        LoginScreenContent(
            uiState = AuthUiState(isLoginMode = false),
            stage = AuthStage.REGISTER,
            onStageChange = {},
            snackbarVisible = true,
            snackbarMessage = stringResource(R.string.user_login_err_invalid_email),
            snackbarType = NemoSnackbarType.WARNING,
            onShowSnackbar = { _, _ -> },
            onDismissSnackbar = {},
            onNavigateBack = {},
            onToggleLoginMode = {},
            onEmailChange = {},
            onPasswordChange = {},
            onConfirmPasswordChange = {},
            onTogglePasswordVisibility = {},
            onToggleConfirmPasswordVisibility = {},
            onLoginClick = {},
            onRegisterSubmit = { _, _, _ -> },
            onGoogleSignInClick = {},
            onShowResetPasswordDialog = {},
            onDismissDialog = {},
            onSendPasswordResetOtp = { _, _, _ -> },
            onVerifyPasswordResetOtp = { _, _, _, _ -> },
            onCompletePasswordReset = { _, _, _ -> },
            loginFailedAttempts = 0
        )
    }
}

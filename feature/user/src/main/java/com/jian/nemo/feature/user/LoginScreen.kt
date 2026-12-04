package com.jian.nemo.feature.user

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.ui.component.liquid.ColoredLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.modifier.softCardShadow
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
    val isDark = isSystemInDarkTheme()
    val backdrop = rememberLayerBackdrop()

    var stage by remember { mutableStateOf(AuthStage.WELCOME) }
    var hasAppliedReauthDefaults by remember { mutableStateOf(false) }
    var focusedField by remember { mutableStateOf<FocusedAuthField?>(null) }
    var showRegisterCaptchaDialog by remember { mutableStateOf(false) }
    var loginFailedAttempts by remember { mutableIntStateOf(0) }
    var showLoginCaptchaDialog by remember { mutableStateOf(false) }

    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var snackbarType by remember { mutableStateOf(NemoSnackbarType.INFO) }

    LaunchedEffect(stage) {
        focusedField = null
    }

    // 焦点管理
    val emailFocusRequester = remember { FocusRequester() }
    val passwordFocusRequester = remember { FocusRequester() }
    val registerUsernameRequester = remember { FocusRequester() }
    val registerPasswordRequester = remember { FocusRequester() }
    val registerConfirmPasswordRequester = remember { FocusRequester() }

    // 主题色彩体系（严格对齐 app.tsx 规范）
    val pageBgColor = if (isDark) UserPalette.AuthBgDark else UserPalette.AuthBgLight
    val titleTextColor = if (isDark) Color.White else UserPalette.TextSlate900
    val descTextColor = if (isDark) Color.White.copy(alpha = 0.60f) else UserPalette.TextSlate500

    val primaryBtnBg = if (isDark) UserPalette.PrimaryBtnBgDark else UserPalette.TextSlate900
    val primaryBtnText = if (isDark) UserPalette.AuthBgDark else Color.White

    val secondaryBtnBg = if (isDark) Color.White.copy(alpha = 0.08f) else UserPalette.TextSlate900.copy(alpha = 0.06f)
    val secondaryBtnText = if (isDark) Color.White.copy(alpha = 0.90f) else UserPalette.TextSlate900

    val capsuleBg = if (isDark) Color.White.copy(alpha = 0.10f) else UserPalette.TextSlate900.copy(alpha = 0.08f)
    val capsuleText = if (isDark) UserPalette.CapsuleTextDark else UserPalette.CapsuleTextLight

    val backBtnBg = if (isDark) Color.White.copy(alpha = 0.10f) else UserPalette.TextSlate900.copy(alpha = 0.08f)
    val backBtnTint = if (isDark) Color.White else UserPalette.TextSlate900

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

    val handleBackNavigation: () -> Unit = {
        when {
            uiState.isCloudSessionExpired && onNavigateBack != null && stage == AuthStage.REGISTER -> {
                stage = AuthStage.LOGIN
                if (!uiState.isLoginMode) viewModel.toggleLoginMode()
            }
            uiState.isCloudSessionExpired && onNavigateBack != null -> {
                onNavigateBack()
            }
            stage != AuthStage.WELCOME -> {
                stage = AuthStage.WELCOME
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
        val imeInsets = WindowInsets.ime
        val imeBottomDp = with(density) { imeInsets.getBottom(density).toDp() }

        // 仅在输入框获得焦点且软键盘弹出时，按当前选中输入框计算精确最小抬升量
        val targetLift = if (imeBottomDp > 0.dp) {
            when (focusedField) {
                FocusedAuthField.LOGIN_EMAIL -> (imeBottomDp + 16.dp - 280.dp).coerceAtLeast(0.dp)
                FocusedAuthField.LOGIN_PASSWORD -> (imeBottomDp + 16.dp - 212.dp).coerceAtLeast(0.dp)
                FocusedAuthField.REGISTER_USERNAME -> 0.dp
                FocusedAuthField.REGISTER_EMAIL -> 0.dp
                FocusedAuthField.REGISTER_PASSWORD -> (imeBottomDp + 16.dp - 266.dp).coerceAtLeast(0.dp)
                FocusedAuthField.REGISTER_CONFIRM_PASSWORD -> (imeBottomDp + 16.dp - 200.dp).coerceAtLeast(0.dp)
                null -> 0.dp
            }
        } else {
            0.dp
        }

        val animatedLift by animateDpAsState(
            targetValue = targetLift,
            animationSpec = tween(durationMillis = 250),
            label = "ImeFocusedLift"
        )

        // 顶部假名天幕随底部表单内容高度动态自适应延伸，彻底消除中间空白断层
        val minWaveHeight = if (isTablet) 180.dp else 300.dp
        val targetWaveHeight = when (stage) {
            AuthStage.WELCOME -> if (isTablet) (screenHeight * 0.58f).coerceAtLeast(220.dp) else screenHeight * 0.70f
            AuthStage.LOGIN -> (screenHeight - if (uiState.isCloudSessionExpired) 375.dp else 310.dp).coerceAtLeast(minWaveHeight)
            AuthStage.REGISTER -> (screenHeight - 390.dp).coerceAtLeast(minWaveHeight)
        }
        val waveHeight by animateDpAsState(
            targetValue = targetWaveHeight,
            animationSpec = tween(durationMillis = 400),
            label = "WaveHeightAnimation"
        )

        // 1. 底层：纯 Jetpack Compose Canvas 原生假名天幕（绑定 backdrop 透镜采样源）
        KanaWaveBackground(
            isDark = isDark,
            modifier = Modifier
                .fillMaxWidth()
                .height(waveHeight)
                .align(Alignment.TopCenter)
                .layerBackdrop(backdrop)
        )

        // 2. 顶部操作栏：实验室磨砂带底色液态玻璃返回按钮（48dp 外径 + 30dp 图标，注入 backdrop 透镜折射，置顶 zIndex(10f)）
        if (stage != AuthStage.WELCOME || (uiState.isCloudSessionExpired && onNavigateBack != null)) {
            Box(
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
                            painter = painterResource(id = com.jian.nemo.core.designsystem.R.drawable.ic_arrow_back_ios_wght700),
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
        }

        // 3. 核心主内容区：统一彻底放到底部（Bottom-Pinned，贴底对齐）
        // 彻底移除外层全局 .imePadding()，由当前激活输入框焦点驱动最小抬升，下方按钮自然隐于键盘后！
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部弹性占位：将下方的一切内容稳稳推到屏幕最底部！
            Spacer(modifier = Modifier.weight(1f))

            // 动态切换核心内容区域（欢迎封面 vs 登录表单 vs 注册表单）
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) + slideInVertically(animationSpec = tween(300)) { it / 10 } togetherWith
                    fadeOut(animationSpec = tween(200)) + slideOutVertically(animationSpec = tween(200)) { -it / 10 }
                },
                label = "AuthStageAnimation",
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
            ) { currentStage ->
                when (currentStage) {
                    AuthStage.WELCOME -> {
                        // 【欢迎封面视图】：标语与按钮放到底部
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

                            // 主操作大按钮：有颜色选用「彩色液态玻璃按钮」
                            val welcomePrimaryTint = if (isDark) UserPalette.PrimaryGlassTintDark else UserPalette.PrimaryGlassTintLight
                            ColoredLiquidGlassButton(
                                onClick = {
                                    stage = AuthStage.LOGIN
                                    if (!uiState.isLoginMode) viewModel.toggleLoginMode()
                                },
                                backdrop = backdrop,
                                tint = welcomePrimaryTint,
                                shape = RoundedRectangle(16.dp),
                                contentPadding = PaddingValues(0.dp),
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

                            // 次操作按钮：没颜色选用「带底色磨砂液态玻璃按钮」
                            FrostedLiquidGlassButton(
                                onClick = {
                                    stage = AuthStage.REGISTER
                                    if (uiState.isLoginMode) viewModel.toggleLoginMode()
                                },
                                backdrop = backdrop,
                                shape = RoundedRectangle(16.dp),
                                contentPadding = PaddingValues(0.dp),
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
                    }

                    AuthStage.LOGIN -> {
                        // 【登录表单视图】：彻底放到底部，包含横向双按钮【忘记密码】与【立即登录 >】
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp)
                                .padding(bottom = 24.dp)
                        ) {
                            // 标题栏：左侧主副标题，右侧红框区域【去注册 >】切换胶囊（用户明确要求：去注册按钮是蓝色的）
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.user_auth_title_login),
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = titleTextColor,
                                        letterSpacing = (-0.5).sp
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = stringResource(R.string.user_auth_label_login_desc),
                                        fontSize = 13.sp,
                                        color = descTextColor
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                // 用户红框标注区域：【去注册】切换胶囊（带底色磨砂液态玻璃，仅保留文字）
                                FrostedLiquidGlassButton(
                                    onClick = {
                                        stage = AuthStage.REGISTER
                                        if (uiState.isLoginMode) viewModel.toggleLoginMode()
                                    },
                                    backdrop = backdrop,
                                    shape = Capsule(),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.user_auth_btn_to_register),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = capsuleText
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            if (uiState.isCloudSessionExpired) {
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

                            AppLoginForm(
                                email = uiState.email,
                                password = uiState.password,
                                isPasswordVisible = uiState.isPasswordVisible,
                                isDark = isDark,
                                onEmailChange = viewModel::onEmailChanged,
                                onPasswordChange = viewModel::onPasswordChanged,
                                onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
                                onLogin = {
                                    if (uiState.email.isBlank() || !uiState.email.contains("@")) {
                                        snackbarMessage = context.getString(R.string.user_login_err_invalid_email)
                                        snackbarType = NemoSnackbarType.WARNING
                                        snackbarVisible = true
                                        return@AppLoginForm
                                    }
                                    if (loginFailedAttempts >= 3) {
                                        showLoginCaptchaDialog = true
                                    } else {
                                        viewModel.onLoginClicked()
                                    }
                                },
                                isLoading = uiState.isLoading,
                                emailFocusRequester = emailFocusRequester,
                                passwordFocusRequester = passwordFocusRequester,
                                onForgotPasswordClick = {
                                    viewModel.showDialog(UserDialogType.RESET_PASSWORD)
                                },
                                emailError = uiState.emailError,
                                passwordError = uiState.passwordError,
                                onGoogleLoginClick = {
                                    googleSignInState.startFlow()
                                },
                                onFocusFieldChange = { focusedField = it },
                                backdrop = backdrop
                            )
                        }
                    }

                    AuthStage.REGISTER -> {
                        // 【注册表单视图】：彻底放到底部，包含四个输入框与全宽【立即注册 >】
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp)
                                .padding(bottom = 24.dp)
                        ) {
                            // 标题栏：左侧主副标题，右侧【去登录 >】切换胶囊（同款蓝色彩色液态玻璃）
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.user_auth_title_register),
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = titleTextColor,
                                        letterSpacing = (-0.5).sp
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = stringResource(R.string.user_auth_label_register_desc),
                                        fontSize = 13.sp,
                                        color = descTextColor
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                // 标题右侧：【去登录】切换胶囊（同款带底色磨砂液态玻璃，仅保留文字）
                                FrostedLiquidGlassButton(
                                    onClick = {
                                        stage = AuthStage.LOGIN
                                        if (!uiState.isLoginMode) viewModel.toggleLoginMode()
                                    },
                                    backdrop = backdrop,
                                    shape = Capsule(),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.user_auth_btn_to_login),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = capsuleText
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            AppRegisterForm(
                                username = uiState.username,
                                email = uiState.email,
                                password = uiState.password,
                                confirmPassword = uiState.confirmPassword,
                                isPasswordVisible = uiState.isPasswordVisible,
                                isConfirmPasswordVisible = uiState.isConfirmPasswordVisible,
                                isDark = isDark,
                                onUsernameChange = viewModel::onUsernameChanged,
                                onEmailChange = viewModel::onEmailChanged,
                                onPasswordChange = viewModel::onPasswordChanged,
                                onConfirmPasswordChange = viewModel::onConfirmPasswordChanged,
                                onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
                                onToggleConfirmPasswordVisibility = viewModel::toggleConfirmPasswordVisibility,
                                onRegister = {
                                    if (uiState.email.isBlank() || !uiState.email.contains("@")) {
                                        snackbarMessage = context.getString(R.string.user_login_err_invalid_email)
                                        snackbarType = NemoSnackbarType.WARNING
                                        snackbarVisible = true
                                        return@AppRegisterForm
                                    }
                                    if (uiState.password.length < 8) {
                                        snackbarMessage = context.getString(R.string.user_register_err_password_length)
                                        snackbarType = NemoSnackbarType.WARNING
                                        snackbarVisible = true
                                        return@AppRegisterForm
                                    }
                                    if (uiState.password != uiState.confirmPassword) {
                                        snackbarMessage = context.getString(R.string.user_register_err_passwords_mismatch)
                                        snackbarType = NemoSnackbarType.WARNING
                                        snackbarVisible = true
                                        return@AppRegisterForm
                                    }
                                    showRegisterCaptchaDialog = true
                                },
                                isLoading = uiState.isLoading,
                                usernameFocusRequester = registerUsernameRequester,
                                passwordFocusRequester = registerPasswordRequester,
                                confirmPasswordFocusRequester = registerConfirmPasswordRequester,
                                usernameError = uiState.usernameError,
                                emailError = uiState.emailError,
                                passwordError = uiState.passwordError,
                                confirmPasswordError = uiState.confirmPasswordError,
                                onGoogleLoginClick = {
                                    googleSignInState.startFlow()
                                },
                                onFocusFieldChange = { focusedField = it },
                                backdrop = backdrop
                            )
                        }
                    }
                }
            }

            // 底部平滑自适应安全抬升 Spacer（保证当前选中输入框在键盘上方，而绝不顶起整块区域）
            Spacer(modifier = Modifier.height(animatedLift))
        }

        val statusBarHeight = with(LocalDensity.current) {
            WindowInsets.statusBars.getTop(this).toDp()
        }
        NemoSnackbar(
            visible = snackbarVisible,
            message = snackbarMessage,
            type = snackbarType,
            autoDismissMs = 2500L,
            onDismiss = { snackbarVisible = false },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = statusBarHeight + 8.dp)
        )
    }

    // 找回密码重置弹窗
    if (uiState.activeDialog == UserDialogType.RESET_PASSWORD) {
        AccountResetPasswordDialog(
            userEmail = uiState.email,
            onDismiss = { viewModel.dismissDialog() },
            onSendOtp = { resetEmail, onSuccess, onError ->
                viewModel.sendPasswordResetOtp(resetEmail, onSuccess, onError)
            },
            onVerifyOtp = { resetEmail, token, onSuccess, onError ->
                viewModel.verifyPasswordResetOtp(resetEmail, token, onSuccess, onError)
            },
            onResetPassword = { newPassword, onSuccess, onError ->
                viewModel.completePasswordReset(
                    password = newPassword,
                    onSuccess = {
                        onSuccess()
                        viewModel.dismissDialog()
                    },
                    onError = onError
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
                val finalUsername = uiState.username.ifBlank { uiState.email.substringBefore('@') }
                viewModel.register(finalUsername, uiState.email, uiState.password)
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
                viewModel.onLoginClicked()
            },
            isDark = isDark,
            title = stringResource(R.string.user_captcha_title_security_verify),
            description = stringResource(R.string.user_captcha_desc_login),
            confirmText = stringResource(R.string.user_captcha_btn_confirm_login)
        )
    }
}

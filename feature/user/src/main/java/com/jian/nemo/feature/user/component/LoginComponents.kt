package com.jian.nemo.feature.user.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.ui.component.animation.NemoChasingDotsLoader
import com.jian.nemo.core.ui.component.NemoTextFieldDefaults
import com.jian.nemo.core.ui.component.liquid.ColoredLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.core.ui.modifier.softCardShadow
import com.kyant.backdrop.Backdrop
import com.jian.nemo.core.designsystem.theme.NemoDanger
import com.jian.nemo.core.designsystem.theme.NemoDangerDark
import com.jian.nemo.core.designsystem.theme.NemoPrimary
import com.jian.nemo.core.designsystem.theme.NemoPrimaryDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCard
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCardDark
import com.jian.nemo.core.designsystem.theme.UserPalette
import androidx.compose.ui.res.stringResource
import com.jian.nemo.feature.user.R

/**
 * 当前获得输入焦点的表单输入框类型枚举
 */
enum class FocusedAuthField {
    LOGIN_EMAIL,
    LOGIN_PASSWORD,
    REGISTER_USERNAME,
    REGISTER_EMAIL,
    REGISTER_PASSWORD,
    REGISTER_CONFIRM_PASSWORD
}

/**
 * Material 3 (MD3) 官方标准输入框组件（带 14dp 圆角与项目弥散软阴影）
 */
@Composable
fun AppStyleTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null,
    onTrailingIconClick: (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    isError: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val isFocused by interactionSource.collectIsFocusedAsState()
    val accentColor = if (isDark) NemoPrimaryDark else NemoPrimary
    val errorColor = if (isDark) NemoDangerDark else NemoDanger
    val textColor = MaterialTheme.colorScheme.onSurface
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val iconColor = MaterialTheme.colorScheme.onSurfaceVariant
    val leadingIconTint by animateColorAsState(
        targetValue = when {
            isError -> errorColor
            isFocused -> accentColor
            else -> iconColor
        },
        animationSpec = tween(durationMillis = 160),
        label = "AuthFieldIconTint"
    )

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .softCardShadow(borderRadius = 14.dp, isDark = isDark),
        enabled = enabled,
        singleLine = true,
        isError = isError,
        interactionSource = interactionSource,
        shape = RoundedRectangle(14.dp),
        textStyle = TextStyle(
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = textColor
        ),
        placeholder = {
            Text(
                text = placeholder,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = placeholderColor
            )
        },
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = leadingIconTint,
                modifier = Modifier.size(19.dp)
            )
        },
        trailingIcon = if (trailingIcon != null) {
            {
                IconButton(
                    onClick = { onTrailingIconClick?.invoke() },
                    enabled = enabled,
                    modifier = Modifier.focusProperties { canFocus = false }
                ) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        } else null,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        colors = NemoTextFieldDefaults.colors(
            isDark = isDark,
            focusedBorderColor = accentColor,
            errorBorderColor = errorColor
        )
    )
}

/**
 * 共享认证表单组件：在登录与注册间原地平滑形变，复用邮箱、密码、主按钮、分隔线与 Google 快捷入口
 */
@Composable
fun AppAuthForm(
    isRegister: Boolean,
    email: String,
    password: String,
    confirmPassword: String,
    isPasswordVisible: Boolean,
    isConfirmPasswordVisible: Boolean,
    isDark: Boolean,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onToggleConfirmPasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onGoogleLoginClick: () -> Unit,
    isLoading: Boolean,
    emailFocusRequester: FocusRequester,
    passwordFocusRequester: FocusRequester,
    confirmPasswordFocusRequester: FocusRequester,
    emailError: Boolean = false,
    passwordError: Boolean = false,
    confirmPasswordError: Boolean = false,
    onFocusFieldChange: (FocusedAuthField?) -> Unit = {},
    onInputsBottomChanged: (Float) -> Unit = {},
    backdrop: Backdrop? = null
) {
    val focusManager = LocalFocusManager.current
    val emailInteractionSource = remember { MutableInteractionSource() }
    val passwordInteractionSource = remember { MutableInteractionSource() }
    val confirmInteractionSource = remember { MutableInteractionSource() }
    val isEmailFocused by emailInteractionSource.collectIsFocusedAsState()
    val isPasswordFocused by passwordInteractionSource.collectIsFocusedAsState()
    val isConfirmFocused by confirmInteractionSource.collectIsFocusedAsState()

    LaunchedEffect(isEmailFocused, isPasswordFocused, isConfirmFocused, isRegister) {
        val activeField = when {
            isEmailFocused -> if (isRegister) FocusedAuthField.REGISTER_EMAIL else FocusedAuthField.LOGIN_EMAIL
            isPasswordFocused -> if (isRegister) FocusedAuthField.REGISTER_PASSWORD else FocusedAuthField.LOGIN_PASSWORD
            isRegister && isConfirmFocused -> FocusedAuthField.REGISTER_CONFIRM_PASSWORD
            else -> null
        }
        onFocusFieldChange(activeField)
    }

    val primaryBtnBg = if (isDark) UserPalette.PrimaryGlassTintDark else UserPalette.PrimaryGlassTintLight
    val secondaryBtnBg = if (isDark) NemoSurfaceCardDark else NemoSurfaceCard
    val secondaryBtnText = if (isDark) Color.White.copy(alpha = 0.90f) else UserPalette.TextSlate800
    val googleBtnText = if (isDark) Color.White else UserPalette.TextSlate800
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.10f) else UserPalette.FieldBorderSlate
    val dividerTextColor = if (isDark) Color.White.copy(alpha = 0.35f) else UserPalette.SlatePlaceholder

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    onInputsBottomChanged(coords.positionInWindow().y + coords.size.height)
                }
        ) {
            AppStyleTextField(
                value = email,
                onValueChange = onEmailChange,
                placeholder = stringResource(R.string.user_auth_placeholder_email),
                leadingIcon = Icons.Rounded.Mail,
                isDark = isDark,
                isError = emailError,
                enabled = !isLoading,
                interactionSource = emailInteractionSource,
                modifier = Modifier.focusRequester(emailFocusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { passwordFocusRequester.requestFocus() }
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            AppStyleTextField(
                value = password,
                onValueChange = onPasswordChange,
                placeholder = stringResource(
                    if (isRegister) R.string.user_register_placeholder_password else R.string.user_auth_placeholder_password
                ),
                leadingIcon = Icons.Rounded.Lock,
                trailingIcon = if (isPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                onTrailingIconClick = onTogglePasswordVisibility,
                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                isDark = isDark,
                isError = passwordError,
                enabled = !isLoading,
                interactionSource = passwordInteractionSource,
                modifier = Modifier.focusRequester(passwordFocusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = if (isRegister) ImeAction.Next else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onNext = {
                        if (isRegister) confirmPasswordFocusRequester.requestFocus()
                    },
                    onDone = {
                        if (!isRegister) {
                            focusManager.clearFocus()
                            onSubmit()
                        }
                    }
                )
            )

            AnimatedVisibility(
                visible = isRegister,
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = tween(durationMillis = 200, delayMillis = 60)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(animationSpec = tween(durationMillis = 120))
            ) {
                Box(modifier = Modifier.padding(top = 14.dp)) {
                    AppStyleTextField(
                        value = confirmPassword,
                        onValueChange = onConfirmPasswordChange,
                        placeholder = stringResource(R.string.user_register_placeholder_confirm_password),
                        leadingIcon = Icons.Rounded.Lock,
                        trailingIcon = if (isConfirmPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        onTrailingIconClick = onToggleConfirmPasswordVisibility,
                        visualTransformation = if (isConfirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        isDark = isDark,
                        isError = confirmPasswordError,
                        enabled = !isLoading,
                        interactionSource = confirmInteractionSource,
                        modifier = Modifier.focusRequester(confirmPasswordFocusRequester),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                onSubmit()
                            }
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val forgotBtnWidth = ((maxWidth - 12.dp) * (1f / 2.35f)).coerceAtLeast(100.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = !isRegister,
                    enter = expandHorizontally(
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                        expandFrom = Alignment.Start
                    ) + fadeIn(animationSpec = tween(durationMillis = 180, delayMillis = 80)),
                    exit = shrinkHorizontally(
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        shrinkTowards = Alignment.Start
                    ) + fadeOut(animationSpec = tween(durationMillis = 110))
                ) {
                    Row(modifier = Modifier.width(forgotBtnWidth + 12.dp)) {
                        LiquidButton(
                            onClick = { if (!isLoading) onForgotPasswordClick() },
                            backgroundColor = secondaryBtnBg,
                            enabled = !isLoading,
                            isInteractive = !isLoading,
                            shape = RoundedRectangle(15.dp),
                            modifier = Modifier
                                .width(forgotBtnWidth)
                                .height(52.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.user_auth_btn_forgot_password),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = secondaryBtnText,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                }

                LiquidButton(
                    onClick = { if (!isLoading) onSubmit() },
                    backgroundColor = primaryBtnBg,
                    enabled = !isLoading,
                    isInteractive = !isLoading,
                    shape = RoundedRectangle(15.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLoading) {
                            NemoChasingDotsLoader(size = 22.dp, color = Color.White)
                        } else {
                            AnimatedContent(
                                targetState = isRegister,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(180, delayMillis = 70)) togetherWith
                                        fadeOut(animationSpec = tween(90))
                                },
                                label = "AuthSubmitLabel"
                            ) { registerMode ->
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (registerMode) R.string.user_auth_btn_register_submit else R.string.user_auth_btn_login_submit
                                        ),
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
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = dividerColor,
                thickness = 1.dp
            )
            Text(
                text = stringResource(R.string.user_auth_label_divider_or),
                modifier = Modifier.padding(horizontal = 14.dp),
                color = dividerTextColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = dividerColor,
                thickness = 1.dp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        LiquidButton(
            onClick = { if (!isLoading) onGoogleLoginClick() },
            backgroundColor = secondaryBtnBg,
            enabled = !isLoading,
            isInteractive = !isLoading,
            shape = RoundedRectangle(15.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = GoogleIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = Color.Unspecified
                )
                Spacer(modifier = Modifier.width(10.dp))
                AnimatedContent(
                    targetState = isRegister,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(180, delayMillis = 70)) togetherWith
                            fadeOut(animationSpec = tween(90))
                    },
                    label = "GoogleAuthLabel"
                ) { registerMode ->
                    Text(
                        text = stringResource(
                            if (registerMode) R.string.user_register_btn_google else R.string.user_auth_btn_google_login
                        ),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = googleBtnText
                    )
                }
            }
        }
    }
}

/**
 * 登录表单内容：邮箱、密码、横向双按钮（忘记密码 + 立即登录）、Google登录
 * 全部按钮均注入弥散软阴影
 */
@Composable
fun AppLoginForm(
    email: String,
    password: String,
    isPasswordVisible: Boolean,
    isDark: Boolean,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onLogin: () -> Unit,
    isLoading: Boolean,
    emailFocusRequester: FocusRequester,
    passwordFocusRequester: FocusRequester,
    onForgotPasswordClick: () -> Unit,
    emailError: Boolean = false,
    passwordError: Boolean = false,
    onGoogleLoginClick: () -> Unit,
    onFocusFieldChange: (FocusedAuthField?) -> Unit = {},
    backdrop: Backdrop? = null
) {
    val primaryGlassTint = if (isDark) UserPalette.PrimaryGlassTintDark else UserPalette.PrimaryGlassTintLight

    val secondaryBtnText = if (isDark) Color.White.copy(alpha = 0.90f) else UserPalette.TextSlate800
    val googleBtnText = if (isDark) Color.White else UserPalette.TextSlate800

    val dividerColor = if (isDark) Color.White.copy(alpha = 0.10f) else UserPalette.FieldBorderSlate
    val dividerTextColor = if (isDark) Color.White.copy(alpha = 0.35f) else UserPalette.SlatePlaceholder

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 电子邮箱输入框（MD3 标准组件 + 弥散阴影）
        AppStyleTextField(
            value = email,
            onValueChange = onEmailChange,
            placeholder = stringResource(R.string.user_auth_placeholder_email),
            leadingIcon = Icons.Rounded.Mail,
            isDark = isDark,
            isError = emailError,
            enabled = !isLoading,
            modifier = Modifier
                .focusRequester(emailFocusRequester)
                .onFocusChanged { if (it.isFocused) onFocusFieldChange(FocusedAuthField.LOGIN_EMAIL) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            )
        )

        // 2. 密码输入框（MD3 标准组件 + 弥散阴影）
        AppStyleTextField(
            value = password,
            onValueChange = onPasswordChange,
            placeholder = stringResource(R.string.user_auth_placeholder_password),
            leadingIcon = Icons.Rounded.Lock,
            trailingIcon = if (isPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            onTrailingIconClick = onTogglePasswordVisibility,
            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            isDark = isDark,
            isError = passwordError,
            enabled = !isLoading,
            modifier = Modifier
                .focusRequester(passwordFocusRequester)
                .onFocusChanged { if (it.isFocused) onFocusFieldChange(FocusedAuthField.LOGIN_PASSWORD) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onLogin() }
            )
        )

        Spacer(modifier = Modifier.height(2.dp))

        // 3. 核心横向双按钮：左侧带底色磨砂液态玻璃「忘记密码」，右侧彩色液态玻璃「立即登录 >」
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧：没颜色选用「带底色磨砂液态玻璃按钮」
            FrostedLiquidGlassButton(
                onClick = { if (!isLoading) onForgotPasswordClick() },
                backdrop = backdrop,
                isInteractive = !isLoading,
                shape = RoundedRectangle(15.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.user_auth_btn_forgot_password),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryBtnText
                    )
                }
            }

            // 右侧：有颜色选用「彩色液态玻璃主按钮」
            ColoredLiquidGlassButton(
                onClick = { if (!isLoading) onLogin() },
                backdrop = backdrop,
                tint = primaryGlassTint,
                isInteractive = !isLoading,
                shape = RoundedRectangle(15.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1.35f)
                    .height(52.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLoading) {
                        NemoChasingDotsLoader(size = 22.dp, color = Color.White)
                    } else {
                        Text(
                            text = stringResource(R.string.user_auth_btn_login_submit),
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
            }
        }

        // 4. 分隔线「或」
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = dividerColor,
                thickness = 1.dp
            )
            Text(
                text = stringResource(R.string.user_auth_label_divider_or),
                modifier = Modifier.padding(horizontal = 14.dp),
                color = dividerTextColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = dividerColor,
                thickness = 1.dp
            )
        }

        val googleBtnBg = if (isDark) NemoSurfaceCardDark else NemoSurfaceCard
        LiquidButton(
            onClick = { if (!isLoading) onGoogleLoginClick() },
            backgroundColor = googleBtnBg,
            enabled = !isLoading,
            isInteractive = !isLoading,
            shape = RoundedRectangle(15.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = GoogleIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = Color.Unspecified
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.user_auth_btn_google_login),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = googleBtnText
                )
            }
        }
    }
}

/**
 * 注册表单内容：昵称、邮箱、密码、确认密码、全宽【立即注册 >】、Google快捷注册
 * 全部按钮均注入弥散软阴影
 */
@Composable
fun AppRegisterForm(
    username: String,
    email: String,
    password: String,
    confirmPassword: String,
    isPasswordVisible: Boolean,
    isConfirmPasswordVisible: Boolean,
    isDark: Boolean,
    onUsernameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onToggleConfirmPasswordVisibility: () -> Unit,
    onRegister: () -> Unit,
    isLoading: Boolean,
    usernameFocusRequester: FocusRequester,
    passwordFocusRequester: FocusRequester,
    confirmPasswordFocusRequester: FocusRequester,
    usernameError: Boolean = false,
    emailError: Boolean = false,
    passwordError: Boolean = false,
    confirmPasswordError: Boolean = false,
    onGoogleLoginClick: () -> Unit,
    onFocusFieldChange: (FocusedAuthField?) -> Unit = {},
    backdrop: Backdrop? = null
) {
    val registerPrimaryBg = if (isDark) UserPalette.PrimaryGlassTintDark else UserPalette.PrimaryGlassTintLight
    val registerGoogleBtnBg = if (isDark) NemoSurfaceCardDark else NemoSurfaceCard
    val googleBtnText = if (isDark) Color.White else UserPalette.TextSlate800

    val dividerColor = if (isDark) Color.White.copy(alpha = 0.10f) else UserPalette.FieldBorderSlate
    val dividerTextColor = if (isDark) Color.White.copy(alpha = 0.35f) else UserPalette.SlatePlaceholder

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 电子邮箱地址
        AppStyleTextField(
            value = email,
            onValueChange = onEmailChange,
            placeholder = stringResource(R.string.user_auth_placeholder_email),
            leadingIcon = Icons.Rounded.Mail,
            isDark = isDark,
            isError = emailError,
            enabled = !isLoading,
            modifier = Modifier.onFocusChanged { if (it.isFocused) onFocusFieldChange(FocusedAuthField.REGISTER_EMAIL) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            )
        )

        // 2. 设置密码
        AppStyleTextField(
            value = password,
            onValueChange = onPasswordChange,
            placeholder = stringResource(R.string.user_register_placeholder_password),
            leadingIcon = Icons.Rounded.Lock,
            trailingIcon = if (isPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            onTrailingIconClick = onTogglePasswordVisibility,
            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            isDark = isDark,
            isError = passwordError,
            enabled = !isLoading,
            modifier = Modifier
                .focusRequester(passwordFocusRequester)
                .onFocusChanged { if (it.isFocused) onFocusFieldChange(FocusedAuthField.REGISTER_PASSWORD) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            )
        )

        // 4. 确认密码
        AppStyleTextField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            placeholder = stringResource(R.string.user_register_placeholder_confirm_password),
            leadingIcon = Icons.Rounded.Lock,
            trailingIcon = if (isConfirmPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            onTrailingIconClick = onToggleConfirmPasswordVisibility,
            visualTransformation = if (isConfirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            isDark = isDark,
            isError = confirmPasswordError,
            enabled = !isLoading,
            modifier = Modifier
                .focusRequester(confirmPasswordFocusRequester)
                .onFocusChanged { if (it.isFocused) onFocusFieldChange(FocusedAuthField.REGISTER_CONFIRM_PASSWORD) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onRegister() }
            )
        )

        Spacer(modifier = Modifier.height(2.dp))

        LiquidButton(
            onClick = { if (!isLoading) onRegister() },
            backgroundColor = registerPrimaryBg,
            enabled = !isLoading,
            isInteractive = !isLoading,
            shape = RoundedRectangle(15.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLoading) {
                    NemoChasingDotsLoader(size = 22.dp, color = Color.White)
                } else {
                    Text(
                        text = stringResource(R.string.user_auth_btn_register_submit),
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
        }

        // 6. 分隔线「或」
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = dividerColor,
                thickness = 1.dp
            )
            Text(
                text = stringResource(R.string.user_auth_label_divider_or),
                modifier = Modifier.padding(horizontal = 14.dp),
                color = dividerTextColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = dividerColor,
                thickness = 1.dp
            )
        }

        LiquidButton(
            onClick = { if (!isLoading) onGoogleLoginClick() },
            backgroundColor = registerGoogleBtnBg,
            enabled = !isLoading,
            isInteractive = !isLoading,
            shape = RoundedRectangle(15.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = GoogleIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = Color.Unspecified
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.user_register_btn_google),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = googleBtnText
                )
            }
        }
    }
}

/**
 * 登录表单与注册表单组件
 */
@Composable
fun LoginForm(
    email: String,
    password: String,
    isPasswordVisible: Boolean,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onLogin: () -> Unit,
    isLoading: Boolean,
    emailFocusRequester: FocusRequester,
    passwordFocusRequester: FocusRequester,
    onForgotPasswordClick: () -> Unit,
    emailError: Boolean = false,
    passwordError: Boolean = false,
    onGoogleLoginClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    AppLoginForm(
        email = email,
        password = password,
        isPasswordVisible = isPasswordVisible,
        isDark = isDark,
        onEmailChange = onEmailChange,
        onPasswordChange = onPasswordChange,
        onTogglePasswordVisibility = onTogglePasswordVisibility,
        onLogin = onLogin,
        isLoading = isLoading,
        emailFocusRequester = emailFocusRequester,
        passwordFocusRequester = passwordFocusRequester,
        onForgotPasswordClick = onForgotPasswordClick,
        emailError = emailError,
        passwordError = passwordError,
        onGoogleLoginClick = onGoogleLoginClick
    )
}

@Composable
fun RegisterForm(
    username: String,
    email: String,
    password: String,
    confirmPassword: String,
    isPasswordVisible: Boolean,
    isConfirmPasswordVisible: Boolean,
    onUsernameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onToggleConfirmPasswordVisibility: () -> Unit,
    onRegister: () -> Unit,
    isLoading: Boolean,
    usernameFocusRequester: FocusRequester,
    passwordFocusRequester: FocusRequester,
    confirmPasswordFocusRequester: FocusRequester,
    usernameError: Boolean = false,
    emailError: Boolean = false,
    passwordError: Boolean = false,
    confirmPasswordError: Boolean = false
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    AppRegisterForm(
        username = username,
        email = email,
        password = password,
        confirmPassword = confirmPassword,
        isPasswordVisible = isPasswordVisible,
        isConfirmPasswordVisible = isConfirmPasswordVisible,
        isDark = isDark,
        onUsernameChange = onUsernameChange,
        onEmailChange = onEmailChange,
        onPasswordChange = onPasswordChange,
        onConfirmPasswordChange = onConfirmPasswordChange,
        onTogglePasswordVisibility = onTogglePasswordVisibility,
        onToggleConfirmPasswordVisibility = onToggleConfirmPasswordVisibility,
        onRegister = onRegister,
        isLoading = isLoading,
        usernameFocusRequester = usernameFocusRequester,
        passwordFocusRequester = passwordFocusRequester,
        confirmPasswordFocusRequester = confirmPasswordFocusRequester,
        usernameError = usernameError,
        emailError = emailError,
        passwordError = passwordError,
        confirmPasswordError = confirmPasswordError,
        onGoogleLoginClick = {}
    )
}

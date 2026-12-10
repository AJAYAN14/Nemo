package com.jian.nemo.core.ui.component.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jian.nemo.core.designsystem.theme.NemoPrimary
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.UiPalette
import com.jian.nemo.core.ui.R
import kotlinx.coroutines.delay

/**
 * Nemo 自定义 Snackbar 类型
 */
enum class NemoSnackbarType {
    /** 默认信息提示 (蓝色) */
    INFO,
    /** 成功提示 (绿色) */
    SUCCESS,
    /** 警告提示 (橙色) */
    WARNING,
    /** 错误提示 (红色) */
    ERROR
}

/**
 * 全局浮动轻提示组件。
 *
 * 支持多语义类型色彩映射、进入与退出动效、自动延时关闭及全局点击交互。
 *
 * @param visible 是否显示
 * @param message 消息内容
 * @param actionText 操作按钮文本 (可选)
 * @param icon 图标 (可选)
 * @param type Snackbar 类型，决定颜色
 * @param autoDismissMs 自动消失时间 (毫秒)，null 表示不自动消失，默认 5000ms
 * @param onDismiss 自动消失时的回调，用于更新外部状态
 * @param onClick 点击回调 (整个 Snackbar 可点击)
 * @param modifier Modifier
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun NemoSnackbar(
    visible: Boolean,
    message: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    icon: ImageVector? = null,
    type: NemoSnackbarType = NemoSnackbarType.INFO,
    cornerRadius: Dp = 16.dp,
    autoDismissMs: Long? = 5000L,
    onDismiss: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5

    // 根据类型和主题决定渐变色
    val gradientColors = getGradientColors(type, isDarkTheme)

    // 自动消失定时器
    if (visible && autoDismissMs != null && onDismiss != null) {
        LaunchedEffect(visible) {
            delay(autoDismissMs)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(130)),
        exit = fadeOut(animationSpec = tween(180)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .then(rememberJellyPopupGraphicsLayerModifier())
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .shadow(8.dp, RoundedRectangle(cornerRadius))
                .clip(RoundedRectangle(cornerRadius))
                .background(Brush.horizontalGradient(gradientColors))
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            onClick = onClick,
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (actionText != null) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * 根据类型和主题获取渐变色
 */
private fun getGradientColors(type: NemoSnackbarType, isDarkTheme: Boolean): List<Color> {
    return when (type) {
        NemoSnackbarType.INFO -> {
            if (isDarkTheme) {
                listOf(UiPalette.NotifyInfoGradStartDark, UiPalette.NotifyInfoGradEndDark)
            } else {
                listOf(NemoPrimary, UiPalette.NotifyInfoGradEndLight)
            }
        }
        NemoSnackbarType.SUCCESS -> {
            if (isDarkTheme) {
                listOf(UiPalette.NotifySuccessGradStartDark, UiPalette.NotifySuccessGradEndDark)
            } else {
                listOf(UiPalette.NotifySuccessGradStartLight, UiPalette.NotifySuccessGradEndLight)
            }
        }
        NemoSnackbarType.WARNING -> {
            if (isDarkTheme) {
                listOf(UiPalette.NotifyWarnGradStartDark, UiPalette.NotifyWarnGradEndDark)
            } else {
                listOf(UiPalette.NotifyWarnGradStartLight, UiPalette.NotifyWarnGradEndLight)
            }
        }
        NemoSnackbarType.ERROR -> {
            if (isDarkTheme) {
                listOf(UiPalette.NotifyErrorGradStartDark, UiPalette.NotifyErrorGradEndDark)
            } else {
                listOf(UiPalette.NotifyErrorGradStartLight, UiPalette.NotifyErrorGradEndLight)
            }
        }
    }
}

/**
 * 共享果冻弹出/轻盈收起图形层修饰器：位移与横纵缩放采用错相欠阻尼弹簧形成挤压拉伸质感
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
internal fun AnimatedVisibilityScope.rememberJellyPopupGraphicsLayerModifier(): Modifier {
    val offsetYDp by transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) {
                spring(dampingRatio = 0.56f, stiffness = 380f)
            } else {
                tween(durationMillis = 180, easing = FastOutLinearInEasing)
            }
        },
        label = "JellyNotifyOffsetY"
    ) { state ->
        when (state) {
            EnterExitState.PreEnter -> -64f
            EnterExitState.Visible -> 0f
            EnterExitState.PostExit -> -42f
        }
    }
    val scaleX by transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) {
                spring(dampingRatio = 0.46f, stiffness = 480f)
            } else {
                tween(durationMillis = 180, easing = FastOutLinearInEasing)
            }
        },
        label = "JellyNotifyScaleX"
    ) { state ->
        when (state) {
            EnterExitState.PreEnter -> 0.76f
            EnterExitState.Visible -> 1f
            EnterExitState.PostExit -> 0.86f
        }
    }
    val scaleY by transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) {
                spring(dampingRatio = 0.44f, stiffness = 330f)
            } else {
                tween(durationMillis = 180, easing = FastOutLinearInEasing)
            }
        },
        label = "JellyNotifyScaleY"
    ) { state ->
        when (state) {
            EnterExitState.PreEnter -> 0.68f
            EnterExitState.Visible -> 1f
            EnterExitState.PostExit -> 0.86f
        }
    }
    return Modifier.graphicsLayer {
        translationY = offsetYDp * density
        this.scaleX = scaleX
        this.scaleY = scaleY
        transformOrigin = TransformOrigin(0.5f, 0f)
    }
}

@Preview(name = "NemoSnackbar - 深色模式", showBackground = true)
@Composable
private fun NemoSnackbarDarkPreview() {
    NemoTheme(darkTheme = true) {
        NemoSnackbarPreviewContent()
    }
}

@Preview(name = "NemoSnackbar - 浅色模式", showBackground = true)
@Composable
private fun NemoSnackbarLightPreview() {
    NemoTheme(darkTheme = false) {
        NemoSnackbarPreviewContent()
    }
}

@Composable
private fun NemoSnackbarPreviewContent() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NemoSnackbar(
                visible = true,
                message = stringResource(R.string.core_ui_update_title),
                icon = Icons.Rounded.Info,
                type = NemoSnackbarType.INFO,
                autoDismissMs = null
            )
            NemoSnackbar(
                visible = true,
                message = stringResource(R.string.core_ui_update_status_downloaded),
                icon = Icons.Rounded.CheckCircle,
                type = NemoSnackbarType.SUCCESS,
                autoDismissMs = null
            )
            NemoSnackbar(
                visible = true,
                message = stringResource(R.string.core_ui_dialog_google_tts_title),
                icon = Icons.Rounded.Warning,
                type = NemoSnackbarType.WARNING,
                autoDismissMs = null
            )
            NemoSnackbar(
                visible = true,
                message = stringResource(R.string.core_ui_avatar_edit_hint_empty),
                icon = Icons.Rounded.Error,
                type = NemoSnackbarType.ERROR,
                autoDismissMs = null
            )
        }
    }
}

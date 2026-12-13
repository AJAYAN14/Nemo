package com.jian.nemo.feature.learning.presentation.components.common

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.ui.animation.LocalThemeRevealController
import com.jian.nemo.core.ui.component.common.AnimatedMenuCloseIcon as CoreAnimatedMenuCloseIcon
import com.jian.nemo.core.ui.component.common.LocalLiquidMenuAnchorBounds
import com.jian.nemo.core.ui.component.common.LocalLiquidMenuMotionState
import com.jian.nemo.core.ui.component.common.NemoLiquidMenuButton
import com.jian.nemo.core.ui.component.common.NemoNativeLiquidMenuTrigger
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.menu.records.GlassMenuItemRecord
import com.jian.nemo.core.ui.component.liquid.menu.rememberLiquidMenuMotionState
import com.jian.nemo.feature.learning.R
import com.kyant.backdrop.Backdrop

/**
 * 全局共享的活跃原生学习菜单项清单
 */
internal val ActiveNativeLearnMenuItems = mutableStateOf<List<GlassMenuItemRecord>>(emptyList())

/**
 * 全局共享的活跃原生学习菜单选项动作分发回调
 */
internal val ActiveNativeLearnMenuActionHandler = mutableStateOf<((String) -> Unit)?>(null)

/**
 * 全局共享的活跃原生学习菜单选项长按动作分发回调
 */
internal val ActiveNativeLearnMenuLongActionHandler = mutableStateOf<((String) -> Unit)?>(null)

/**
 * 全局共享的原生学习菜单展开状态
 */
internal val ActiveNativeLearnMenuOpenState = mutableStateOf(false)

/**
 * 菜单触发按钮在根坐标系中的中心位置
 */
internal val ActiveNativeLearnMenuAnchorCenter = mutableStateOf<Offset?>(null)

/**
 * 具有连续平滑弹性形变动效的菜单/关闭图标（圆润三横 <-> ✕）
 */
@Composable
fun AnimatedMenuCloseIcon(
    isExpanded: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 22.dp
) {
    CoreAnimatedMenuCloseIcon(
        isExpanded = isExpanded,
        modifier = modifier,
        color = color,
        size = size
    )
}

/**
 * 学习界面顶部操作菜单触发按钮（底层对接原生 NemoGlassMenuView 引擎）
 */
@Composable
fun LearnHeaderMoreMenuButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isExpanded: Boolean = false,
    backdrop: Backdrop? = null,
    buttonSize: Dp = 48.dp,
    content: (@Composable () -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val items = ActiveNativeLearnMenuItems.value
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val iconColor = MaterialTheme.colorScheme.onSurface
    if (items.isNotEmpty()) {
        val useComposeResting = backdrop != null && content == null
        NemoNativeLiquidMenuTrigger(
            items = items,
            modifier = modifier.onGloballyPositioned { coords ->
                ActiveNativeLearnMenuAnchorCenter.value = coords.boundsInRoot().center
            },
            buttonSize = buttonSize,
            colorScheme = if (isDarkTheme) "dark" else "light",
            restingInOverlay = !useComposeResting,
            iconColor = iconColor.toArgb(),
            onSelect = { item, _ ->
                ActiveNativeLearnMenuActionHandler.value?.invoke(item.id)
            },
            onLongSelect = { item, _ ->
                ActiveNativeLearnMenuLongActionHandler.value?.invoke(item.id)
            },
            onOpenChange = { open ->
                ActiveNativeLearnMenuOpenState.value = open
                if (open != isExpanded) {
                    onClick()
                }
            },
            contentWithOpen = if (useComposeResting) {
                { openMenu ->
                    FrostedLiquidGlassButton(
                        onClick = openMenu,
                        shape = CircleShape,
                        backdrop = backdrop,
                        hasLens = true,
                        chromaticAberration = false,
                        contentPadding = PaddingValues(0.dp),
                        isInteractive = true,
                        enableStylusEnhancement = true,
                        modifier = Modifier.size(buttonSize)
                    ) {
                        Canvas(modifier = Modifier.size(buttonSize)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dotRadius = 3.6.dp.toPx()
                            val spacing = 8.5.dp.toPx()
                            drawCircle(color = iconColor, radius = dotRadius, center = Offset(cx - spacing, cy))
                            drawCircle(color = iconColor, radius = dotRadius, center = Offset(cx, cy))
                            drawCircle(color = iconColor, radius = dotRadius, center = Offset(cx + spacing, cy))
                        }
                    }
                }
            } else {
                null
            },
            content = content
        )
    } else {
        NemoLiquidMenuButton(
            isExpanded = isExpanded,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            modifier = modifier,
            backdrop = backdrop,
            buttonSize = buttonSize,
            content = content
        )
    }
}

/**
 * 构建原生液态菜单项结构
 */
internal fun buildLearnMenuNativeItems(
    context: Context,
    remainingCount: Int,
    hasRatingGuide: Boolean,
    hasAutoAudio: Boolean,
    isAutoAudioEnabled: Boolean,
    hasDelay: Boolean,
    isShowAnswerDelayEnabled: Boolean,
    showAnswerDelayDurationLabel: String,
    hasAutoReveal: Boolean,
    isAutoRevealAnswerEnabled: Boolean,
    autoRevealAnswerDurationLabel: String,
    showAnswerDelaySeconds: Int = 1,
    hasDelayDurationSubmenu: Boolean = false,
    autoRevealAnswerSeconds: Int = 5,
    hasAutoRevealDurationSubmenu: Boolean = false,
    hasWhiteboard: Boolean,
    isWhiteboardEnabled: Boolean,
    isDarkMode: Boolean?
): List<GlassMenuItemRecord> {
    val list = mutableListOf<GlassMenuItemRecord>()

    if (hasRatingGuide) {
        list.add(
            GlassMenuItemRecord(
                id = "rating_guide",
                title = context.getString(R.string.learn_menu_item_rating_guide),
                icon = "info",
                iconColor = SystemColors.Green.toArgb()
            )
        )
    }

    if (remainingCount > 0) {
        list.add(
            GlassMenuItemRecord(
                id = "bury",
                title = context.getString(R.string.learn_menu_item_bury),
                icon = "calendar",
                iconColor = SystemColors.Blue.toArgb()
            )
        )
        list.add(
            GlassMenuItemRecord(
                id = "suspend",
                title = context.getString(R.string.learn_menu_item_suspend),
                icon = "trash",
                destructive = true,
                iconColor = SystemColors.Orange.toArgb()
            )
        )
        list.add(
            GlassMenuItemRecord(
                id = "report_error",
                title = context.getString(R.string.learn_menu_item_report_error),
                icon = "report",
                iconColor = SystemColors.Red.toArgb()
            )
        )
    }

    if (hasRatingGuide || remainingCount > 0) {
        list.add(GlassMenuItemRecord(separator = true))
    }

    if (hasAutoAudio) {
        list.add(
            GlassMenuItemRecord(
                id = "auto_audio",
                title = context.getString(R.string.learn_menu_toggle_auto_audio),
                icon = "volume",
                checked = isAutoAudioEnabled,
                keepOpen = true,
                iconColor = SystemColors.Teal.toArgb()
            )
        )
    }

    if (hasDelay) {
        val delaySubtitle = if (isShowAnswerDelayEnabled) {
            context.getString(R.string.learn_menu_subtitle_current_duration, showAnswerDelayDurationLabel)
        } else {
            context.getString(R.string.learn_menu_status_disabled)
        }
        list.add(
            GlassMenuItemRecord(
                id = "delay",
                title = context.getString(R.string.learn_menu_toggle_delay),
                subtitle = delaySubtitle,
                icon = "clock",
                checked = isShowAnswerDelayEnabled,
                keepOpen = true,
                iconColor = SystemColors.Purple.toArgb()
            )
        )
        if (isShowAnswerDelayEnabled && hasDelayDurationSubmenu) {
            list.add(
                GlassMenuItemRecord(
                    id = "delay_duration_menu",
                    title = context.getString(R.string.learn_menu_item_delay_duration, showAnswerDelayDurationLabel),
                    compact = true,
                    children = listOf(1, 2, 3, 5, 10).map { sec ->
                        GlassMenuItemRecord(
                            id = "delay_sec_$sec",
                            title = "${sec}s",
                            checked = showAnswerDelaySeconds == sec
                        )
                    }
                )
            )
        }
    }

    if (hasAutoReveal) {
        val autoRevealSubtitle = if (isAutoRevealAnswerEnabled) {
            context.getString(R.string.learn_menu_subtitle_current_duration, autoRevealAnswerDurationLabel)
        } else {
            context.getString(R.string.learn_menu_status_disabled)
        }
        list.add(
            GlassMenuItemRecord(
                id = "auto_reveal",
                title = context.getString(R.string.learn_menu_toggle_auto_reveal),
                subtitle = autoRevealSubtitle,
                icon = "flip",
                checked = isAutoRevealAnswerEnabled,
                keepOpen = true,
                iconColor = SystemColors.Indigo.toArgb()
            )
        )
        if (isAutoRevealAnswerEnabled && hasAutoRevealDurationSubmenu) {
            list.add(
                GlassMenuItemRecord(
                    id = "auto_reveal_duration_menu",
                    title = context.getString(R.string.learn_menu_item_auto_reveal_duration, autoRevealAnswerDurationLabel),
                    compact = true,
                    children = listOf(1, 2, 3, 5, 10).map { sec ->
                        GlassMenuItemRecord(
                            id = "auto_reveal_sec_$sec",
                            title = "${sec}s",
                            checked = autoRevealAnswerSeconds == sec
                        )
                    }
                )
            )
        }
    }

    if (hasWhiteboard) {
        list.add(
            GlassMenuItemRecord(
                id = "whiteboard",
                title = context.getString(R.string.learn_menu_title_whiteboard),
                icon = "pencil",
                checked = isWhiteboardEnabled,
                keepOpen = true,
                iconColor = SystemColors.Blue.toArgb()
            )
        )
    }

    val hasPreferences = hasAutoAudio || hasDelay || hasAutoReveal || hasWhiteboard
    if (hasPreferences) {
        list.add(GlassMenuItemRecord(separator = true))
    }

    list.add(
        GlassMenuItemRecord(
            id = "heading_display_mode",
            title = context.getString(R.string.learn_menu_section_display_mode),
            heading = true
        )
    )

    list.add(
        GlassMenuItemRecord(
            id = "theme_system",
            title = context.getString(R.string.learn_menu_theme_system),
            icon = "grid",
            checked = isDarkMode == null,
            iconColor = SystemColors.Gray.toArgb()
        )
    )

    list.add(
        GlassMenuItemRecord(
            id = "theme_dark",
            title = context.getString(R.string.learn_menu_theme_dark),
            icon = "moon",
            checked = isDarkMode == true,
            iconColor = SystemColors.Indigo.toArgb()
        )
    )

    list.add(
        GlassMenuItemRecord(
            id = "theme_light",
            title = context.getString(R.string.learn_menu_theme_light),
            icon = "sun",
            checked = isDarkMode == false,
            iconColor = SystemColors.Orange.toArgb()
        )
    )

    return list
}

/**
 * 学习界面液态玻璃悬浮操作菜单浮层
 */
@Composable
fun LearnHeaderMoreMenuOverlay(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    remainingCount: Int,
    onSuspend: () -> Unit,
    onBury: () -> Unit,
    onReportError: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    anchorBounds: Rect? = null,
    blurRadius: Dp = 12.dp,
    refractionHeightRatio: Float = 0.10f,
    refractionAmountRatio: Float = 0.20f,
    onShowRatingGuide: (() -> Unit)? = null,
    isAutoAudioEnabled: Boolean = false,
    onToggleAutoAudio: ((Boolean) -> Unit)? = null,
    isShowAnswerDelayEnabled: Boolean = false,
    onToggleShowAnswerDelay: ((Boolean) -> Unit)? = null,
    showAnswerDelayDurationLabel: String = "1.0s",
    showAnswerDelaySeconds: Int = 1,
    onSelectShowAnswerDelaySeconds: ((Int) -> Unit)? = null,
    isAutoRevealAnswerEnabled: Boolean = false,
    onToggleAutoRevealAnswer: ((Boolean) -> Unit)? = null,
    autoRevealAnswerDurationLabel: String = "5.0s",
    autoRevealAnswerSeconds: Int = 5,
    onSelectAutoRevealAnswerSeconds: ((Int) -> Unit)? = null,
    isWhiteboardEnabled: Boolean = false,
    onToggleWhiteboard: ((Boolean) -> Unit)? = null,
    isDarkMode: Boolean? = null,
    onCycleDarkMode: () -> Unit = {},
    onSelectDarkMode: ((Boolean?) -> Unit)? = null
) {
    val context = LocalContext.current
    val revealController = LocalThemeRevealController.current
    val isEffectiveDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isSystemDark = isSystemInDarkTheme()
    val hasDelay = onToggleShowAnswerDelay != null || onSelectShowAnswerDelaySeconds != null
    val hasAutoReveal = onToggleAutoRevealAnswer != null || onSelectAutoRevealAnswerSeconds != null

    val nativeItems = remember(
        remainingCount, onShowRatingGuide, isAutoAudioEnabled, onToggleAutoAudio,
        hasDelay, isShowAnswerDelayEnabled, showAnswerDelayDurationLabel,
        showAnswerDelaySeconds, onSelectShowAnswerDelaySeconds,
        hasAutoReveal, isAutoRevealAnswerEnabled, autoRevealAnswerDurationLabel,
        autoRevealAnswerSeconds, onSelectAutoRevealAnswerSeconds,
        isWhiteboardEnabled, onToggleWhiteboard, isDarkMode
    ) {
        buildLearnMenuNativeItems(
            context = context,
            remainingCount = remainingCount,
            hasRatingGuide = onShowRatingGuide != null,
            hasAutoAudio = onToggleAutoAudio != null,
            isAutoAudioEnabled = isAutoAudioEnabled,
            hasDelay = hasDelay,
            isShowAnswerDelayEnabled = isShowAnswerDelayEnabled,
            showAnswerDelayDurationLabel = showAnswerDelayDurationLabel,
            hasAutoReveal = hasAutoReveal,
            isAutoRevealAnswerEnabled = isAutoRevealAnswerEnabled,
            autoRevealAnswerDurationLabel = autoRevealAnswerDurationLabel,
            showAnswerDelaySeconds = showAnswerDelaySeconds,
            hasDelayDurationSubmenu = onSelectShowAnswerDelaySeconds != null,
            autoRevealAnswerSeconds = autoRevealAnswerSeconds,
            hasAutoRevealDurationSubmenu = onSelectAutoRevealAnswerSeconds != null,
            hasWhiteboard = onToggleWhiteboard != null,
            isWhiteboardEnabled = isWhiteboardEnabled,
            isDarkMode = isDarkMode
        )
    }

    SideEffect {
        ActiveNativeLearnMenuItems.value = nativeItems
        ActiveNativeLearnMenuActionHandler.value = { id ->
            when {
                id == "rating_guide" -> onShowRatingGuide?.invoke()
                id == "bury" -> onBury()
                id == "suspend" -> onSuspend()
                id == "report_error" -> onReportError()
                id == "auto_audio" -> onToggleAutoAudio?.invoke(!isAutoAudioEnabled)
                id == "delay" -> onToggleShowAnswerDelay?.invoke(!isShowAnswerDelayEnabled)
                id.startsWith("delay_sec_") -> {
                    id.removePrefix("delay_sec_").toIntOrNull()?.let { onSelectShowAnswerDelaySeconds?.invoke(it) }
                }
                id == "auto_reveal" -> onToggleAutoRevealAnswer?.invoke(!isAutoRevealAnswerEnabled)
                id.startsWith("auto_reveal_sec_") -> {
                    id.removePrefix("auto_reveal_sec_").toIntOrNull()?.let { onSelectAutoRevealAnswerSeconds?.invoke(it) }
                }
                id == "whiteboard" -> onToggleWhiteboard?.invoke(!isWhiteboardEnabled)
                id == "theme_system" -> {
                    val action = {
                        if (onSelectDarkMode != null) onSelectDarkMode(null) else onCycleDarkMode()
                    }
                    if (revealController != null && isDarkMode != null && isSystemDark != isEffectiveDark) {
                        revealController.triggerReveal(ActiveNativeLearnMenuAnchorCenter.value, action)
                    } else {
                        action()
                    }
                }
                id == "theme_dark" -> {
                    val action = {
                        if (onSelectDarkMode != null) onSelectDarkMode(true) else onCycleDarkMode()
                    }
                    if (revealController != null && isDarkMode != true && !isEffectiveDark) {
                        revealController.triggerReveal(ActiveNativeLearnMenuAnchorCenter.value, action)
                    } else {
                        action()
                    }
                }
                id == "theme_light" -> {
                    val action = {
                        if (onSelectDarkMode != null) onSelectDarkMode(false) else onCycleDarkMode()
                    }
                    if (revealController != null && isDarkMode != false && isEffectiveDark) {
                        revealController.triggerReveal(ActiveNativeLearnMenuAnchorCenter.value, action)
                    } else {
                        action()
                    }
                }
            }
        }
        ActiveNativeLearnMenuLongActionHandler.value = null
    }

    DisposableEffect(Unit) {
        onDispose {
            ActiveNativeLearnMenuAnchorCenter.value = null
        }
    }
}

/**
 * 聚合组件
 */
@Composable
fun LearnHeaderMoreMenu(
    remainingCount: Int,
    onSuspend: () -> Unit,
    onBury: () -> Unit,
    onReportError: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    onShowRatingGuide: (() -> Unit)? = null,
    isAutoAudioEnabled: Boolean = false,
    onToggleAutoAudio: ((Boolean) -> Unit)? = null,
    isShowAnswerDelayEnabled: Boolean = false,
    onToggleShowAnswerDelay: ((Boolean) -> Unit)? = null,
    showAnswerDelayDurationLabel: String = "1.0s",
    showAnswerDelaySeconds: Int = 1,
    onSelectShowAnswerDelaySeconds: ((Int) -> Unit)? = null,
    isAutoRevealAnswerEnabled: Boolean = false,
    onToggleAutoRevealAnswer: ((Boolean) -> Unit)? = null,
    autoRevealAnswerDurationLabel: String = "5.0s",
    autoRevealAnswerSeconds: Int = 5,
    onSelectAutoRevealAnswerSeconds: ((Int) -> Unit)? = null,
    isWhiteboardEnabled: Boolean = false,
    onToggleWhiteboard: ((Boolean) -> Unit)? = null,
    isDarkMode: Boolean? = null,
    onCycleDarkMode: () -> Unit = {},
    onSelectDarkMode: ((Boolean?) -> Unit)? = null,
    isMenuExpanded: Boolean = false,
    onToggleMenu: ((Boolean) -> Unit)? = null
) {
    var internalExpanded by remember { mutableStateOf(false) }
    val expanded = if (onToggleMenu != null) isMenuExpanded else internalExpanded
    val setExpanded: (Boolean) -> Unit = { expandedValue ->
        internalExpanded = expandedValue
        onToggleMenu?.invoke(expandedValue)
    }

    val anchorBoundsState = remember { mutableStateOf<Rect?>(null) }
    val motionState = rememberLiquidMenuMotionState()

    CompositionLocalProvider(
        LocalLiquidMenuAnchorBounds provides anchorBoundsState,
        LocalLiquidMenuMotionState provides motionState
    ) {
        LearnHeaderMoreMenuOverlay(
            isVisible = expanded,
            onDismiss = { setExpanded(false) },
            remainingCount = remainingCount,
            onSuspend = onSuspend,
            onBury = onBury,
            onReportError = onReportError,
            backdrop = backdrop,
            anchorBounds = anchorBoundsState.value,
            onShowRatingGuide = onShowRatingGuide,
            isAutoAudioEnabled = isAutoAudioEnabled,
            onToggleAutoAudio = onToggleAutoAudio,
            isShowAnswerDelayEnabled = isShowAnswerDelayEnabled,
            onToggleShowAnswerDelay = onToggleShowAnswerDelay,
            showAnswerDelayDurationLabel = showAnswerDelayDurationLabel,
            showAnswerDelaySeconds = showAnswerDelaySeconds,
            onSelectShowAnswerDelaySeconds = onSelectShowAnswerDelaySeconds,
            isAutoRevealAnswerEnabled = isAutoRevealAnswerEnabled,
            onToggleAutoRevealAnswer = onToggleAutoRevealAnswer,
            autoRevealAnswerDurationLabel = autoRevealAnswerDurationLabel,
            autoRevealAnswerSeconds = autoRevealAnswerSeconds,
            onSelectAutoRevealAnswerSeconds = onSelectAutoRevealAnswerSeconds,
            isWhiteboardEnabled = isWhiteboardEnabled,
            onToggleWhiteboard = onToggleWhiteboard,
            isDarkMode = isDarkMode,
            onCycleDarkMode = onCycleDarkMode,
            onSelectDarkMode = onSelectDarkMode
        )

        LearnHeaderMoreMenuButton(
            onClick = { setExpanded(!expanded) },
            isExpanded = expanded,
            modifier = modifier,
            backdrop = backdrop
        )
    }
}

package com.jian.nemo.feature.learning.presentation.ai.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.BentoColors
import com.jian.nemo.core.designsystem.theme.NemoNeutrals
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.feature.learning.R
import kotlin.math.roundToInt

data class TextToolbarMenuState(
    val isVisible: Boolean = false,
    val rect: Rect = Rect.Zero,
    val onCopyRequested: (() -> Unit)? = null,
    val onPasteRequested: (() -> Unit)? = null,
    val onCutRequested: (() -> Unit)? = null,
    val onSelectAllRequested: (() -> Unit)? = null
)

/**
 * 自定义 Compose 文本选择悬浮工具栏。
 * 通过状态驱动替代系统原生 ActionMode，支持自定义图标、主题样式、智能避让定位与交互动效。
 */
class CustomTextToolbar(
    private val getSelectedText: () -> String = { "" },
    private val onCopyCompleted: () -> Unit = {},
    private val onSpeakRequested: ((String) -> Unit)? = null,
    private val onTranslateRequested: ((String) -> Unit)? = null
) : TextToolbar {

    var menuState by mutableStateOf(TextToolbarMenuState())
        private set

    override var status: TextToolbarStatus = TextToolbarStatus.Hidden
        private set

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        menuState = TextToolbarMenuState(
            isVisible = true,
            rect = rect,
            onCopyRequested = onCopyRequested,
            onPasteRequested = onPasteRequested,
            onCutRequested = onCutRequested,
            onSelectAllRequested = onSelectAllRequested
        )
        status = TextToolbarStatus.Shown
    }

    override fun hide() {
        if (menuState.isVisible) {
            menuState = menuState.copy(isVisible = false)
        }
        status = TextToolbarStatus.Hidden
    }

    fun performCut() {
        menuState.onCutRequested?.invoke()
        hide()
    }

    fun performCopy() {
        menuState.onCopyRequested?.invoke()
        onCopyCompleted()
        hide()
    }

    fun performPaste() {
        menuState.onPasteRequested?.invoke()
        hide()
    }

    fun performSelectAll() {
        menuState.onSelectAllRequested?.invoke()
    }

    fun performSpeak() {
        val text = getSelectedText()
        if (text.isNotBlank()) {
            onSpeakRequested?.invoke(text)
        }
        hide()
    }

    fun performTranslate() {
        val text = getSelectedText()
        if (text.isNotBlank()) {
            onTranslateRequested?.invoke(text)
        }
        hide()
    }

    val hasSpeakAction: Boolean get() = onSpeakRequested != null
    val hasTranslateAction: Boolean get() = onTranslateRequested != null
}

private data class ToolbarActionSpec(
    val icon: ImageVector,
    val labelResId: Int,
    val isAccent: Boolean,
    val onClick: () -> Unit
)

/**
 * 渲染自定义文本选择悬浮胶囊菜单。
 *
 * @param toolbar 绑定的 [CustomTextToolbar] 实例
 * @param topSafePaddingDp 顶部安全边距，避免菜单遮挡顶部导航栏
 */
@Composable
fun FloatingTextToolbarPopup(
    toolbar: CustomTextToolbar,
    topSafePaddingDp: Dp = 72.dp
) {
    val menuState = toolbar.menuState
    val transitionState = remember { MutableTransitionState(false) }

    LaunchedEffect(menuState.isVisible) {
        transitionState.targetState = menuState.isVisible
    }

    if (!transitionState.currentState && !transitionState.targetState) {
        return
    }

    val density = LocalDensity.current
    val gapPx = with(density) { 12.dp.roundToPx() }
    val horizontalMarginPx = with(density) { 16.dp.roundToPx() }
    val bottomMarginPx = with(density) { 16.dp.roundToPx() }
    val topSafePx = with(density) { topSafePaddingDp.roundToPx() }

    val positionProvider = remember(menuState.rect, gapPx, horizontalMarginPx, bottomMarginPx, topSafePx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val selRect = menuState.rect
                val centerX = ((selRect.left + selRect.right) / 2f).roundToInt()
                val maxX = (windowSize.width - popupContentSize.width - horizontalMarginPx)
                    .coerceAtLeast(horizontalMarginPx)
                val x = (centerX - popupContentSize.width / 2).coerceIn(horizontalMarginPx, maxX)

                val aboveY = selRect.top.roundToInt() - popupContentSize.height - gapPx
                val belowY = selRect.bottom.roundToInt() + gapPx
                val maxY = (windowSize.height - popupContentSize.height - bottomMarginPx)
                    .coerceAtLeast(topSafePx)
                val y = (if (aboveY >= topSafePx) aboveY else belowY).coerceIn(topSafePx, maxY)

                return IntOffset(x, y)
            }
        }
    }

    val basicActions = buildList {
        if (menuState.onCutRequested != null) {
            add(
                ToolbarActionSpec(
                    icon = Icons.Rounded.ContentCut,
                    labelResId = R.string.learning_ai_reading_btn_cut,
                    isAccent = false,
                    onClick = toolbar::performCut
                )
            )
        }
        if (menuState.onCopyRequested != null) {
            add(
                ToolbarActionSpec(
                    icon = Icons.Rounded.ContentCopy,
                    labelResId = R.string.learning_ai_reading_btn_copy,
                    isAccent = false,
                    onClick = toolbar::performCopy
                )
            )
        }
        if (menuState.onPasteRequested != null) {
            add(
                ToolbarActionSpec(
                    icon = Icons.Rounded.ContentPaste,
                    labelResId = R.string.learning_ai_reading_btn_paste,
                    isAccent = false,
                    onClick = toolbar::performPaste
                )
            )
        }
        if (menuState.onSelectAllRequested != null) {
            add(
                ToolbarActionSpec(
                    icon = Icons.Rounded.SelectAll,
                    labelResId = R.string.learning_ai_reading_btn_select_all,
                    isAccent = false,
                    onClick = toolbar::performSelectAll
                )
            )
        }
    }

    val learningActions = buildList {
        if (toolbar.hasSpeakAction) {
            add(
                ToolbarActionSpec(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    labelResId = R.string.learning_ai_reading_btn_speak,
                    isAccent = true,
                    onClick = toolbar::performSpeak
                )
            )
        }
        if (toolbar.hasTranslateAction) {
            add(
                ToolbarActionSpec(
                    icon = Icons.Rounded.Translate,
                    labelResId = R.string.learning_ai_reading_btn_translate,
                    isAccent = true,
                    onClick = toolbar::performTranslate
                )
            )
        }
    }

    if (basicActions.isEmpty() && learningActions.isEmpty()) {
        return
    }

    Popup(
        popupPositionProvider = positionProvider,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        AnimatedVisibility(
            visibleState = transitionState,
            enter = scaleIn(
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                initialScale = 0.88f,
                transformOrigin = TransformOrigin(0.5f, 0.85f)
            ) + fadeIn(animationSpec = tween(durationMillis = 140)),
            exit = scaleOut(
                animationSpec = tween(durationMillis = 110),
                targetScale = 0.92f,
                transformOrigin = TransformOrigin(0.5f, 0.85f)
            ) + fadeOut(animationSpec = tween(durationMillis = 110))
        ) {
            FloatingTextToolbarCard(
                basicActions = basicActions,
                learningActions = learningActions
            )
        }
    }
}

@Composable
private fun FloatingTextToolbarCard(
    basicActions: List<ToolbarActionSpec>,
    learningActions: List<ToolbarActionSpec>
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val containerColor = if (isDark) colorScheme.surfaceContainerHigh else Color.White
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.28f) else NemoNeutrals.Gray200
    val dividerColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.24f) else NemoNeutrals.Gray100
    val normalContentColor = if (isDark) colorScheme.onSurface else BentoColors.TextMain
    val accentContentColor = if (isDark) colorScheme.primary else BentoColors.Primary

    Surface(
        shape = RoundedRectangle(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 12.dp,
        modifier = Modifier.padding(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            basicActions.forEach { action ->
                ToolbarActionItem(
                    spec = action,
                    contentColor = normalContentColor,
                    pressedBgColor = if (isDark) colorScheme.surfaceContainerHighest else NemoNeutrals.Gray100
                )
            }

            if (basicActions.isNotEmpty() && learningActions.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(18.dp)
                        .background(dividerColor)
                )
            }

            learningActions.forEach { action ->
                ToolbarActionItem(
                    spec = action,
                    contentColor = accentContentColor,
                    pressedBgColor = if (isDark) colorScheme.primary.copy(alpha = 0.14f) else BentoColors.PrimaryLight
                )
            }
        }
    }
}

@Composable
private fun ToolbarActionItem(
    spec: ToolbarActionSpec,
    contentColor: Color,
    pressedBgColor: Color
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "ToolbarItemScale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedRectangle(11.dp))
            .background(if (isPressed) pressedBgColor else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    spec.onClick()
                }
            )
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Icon(
            imageVector = spec.icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = stringResource(spec.labelResId),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (spec.isAccent) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 13.sp
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Preview(name = "FloatingTextToolbar Light", showBackground = true)
@Composable
private fun FloatingTextToolbarLightPreview() {
    NemoTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(20.dp)
        ) {
            FloatingTextToolbarCard(
                basicActions = listOf(
                    ToolbarActionSpec(Icons.Rounded.ContentCopy, R.string.learning_ai_reading_btn_copy, false) {},
                    ToolbarActionSpec(Icons.Rounded.SelectAll, R.string.learning_ai_reading_btn_select_all, false) {}
                ),
                learningActions = listOf(
                    ToolbarActionSpec(Icons.AutoMirrored.Rounded.VolumeUp, R.string.learning_ai_reading_btn_speak, true) {},
                    ToolbarActionSpec(Icons.Rounded.Translate, R.string.learning_ai_reading_btn_translate, true) {}
                )
            )
        }
    }
}

@Preview(name = "FloatingTextToolbar Dark", showBackground = true)
@Composable
private fun FloatingTextToolbarDarkPreview() {
    NemoTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(20.dp)
        ) {
            FloatingTextToolbarCard(
                basicActions = listOf(
                    ToolbarActionSpec(Icons.Rounded.ContentCopy, R.string.learning_ai_reading_btn_copy, false) {},
                    ToolbarActionSpec(Icons.Rounded.SelectAll, R.string.learning_ai_reading_btn_select_all, false) {}
                ),
                learningActions = listOf(
                    ToolbarActionSpec(Icons.AutoMirrored.Rounded.VolumeUp, R.string.learning_ai_reading_btn_speak, true) {},
                    ToolbarActionSpec(Icons.Rounded.Translate, R.string.learning_ai_reading_btn_translate, true) {}
                )
            )
        }
    }
}

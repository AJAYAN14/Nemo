package com.jian.nemo.core.ui.component.liquid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.theme.UiPalette
import com.jian.nemo.core.ui.component.liquid.utils.DampedDragAnimation
import com.jian.nemo.core.ui.component.liquid.utils.DampedDragMotionSpec
import com.jian.nemo.core.ui.component.liquid.utils.InteractiveHighlight
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

@Composable
fun LiquidBottomTabs(
    selectedTabIndex: () -> Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    enableBackdrop: Boolean = true,
    isDarkTheme: Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
    accentColor: Color = if (isDarkTheme) UiPalette.LiquidLightAccent else UiPalette.LiquidBrandBlue,
    onInteractionChanged: ((Boolean) -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val isLightTheme = !isDarkTheme
    val containerColor =
        if (isLightTheme) UiPalette.Ios27GlassFaceLiftLight.copy(alpha = 0.14f)
        else UiPalette.Ios27GlassSurfaceDark

    val tabsBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(
        modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8f.dp.toPx()) / tabsCount
        }

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val saturationWidth = (constraints.maxWidth * 0.55f).coerceAtLeast(1f)
                val fraction = (offsetAnimation.value / saturationWidth).fastCoerceIn(-1f, 1f)
                with(density) {
                    11f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var currentIndex by remember(selectedTabIndex) {
            mutableIntStateOf(selectedTabIndex())
        }
        val dampedDragAnimation = remember(animationScope, tabWidth, isLtr) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedTabIndex().toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 78f / 56f,
                onDragStarted = {},
                onDragStopped = {
                    val targetIndex = targetValue.fastRoundToInt().coerceIn(0, tabsCount - 1)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(
                            0f,
                            spring(dampingRatio = 0.82f, stiffness = 240f, visibilityThreshold = 0.5f)
                        )
                    }
                },
                onDrag = { _, dragAmount ->
                    updateValue(
                        (targetValue + dragAmount.x / tabWidth * if (isLtr) 1f else -1f)
                            .fastCoerceIn(0f, (tabsCount - 1).toFloat()),
                        isDragging = true
                    )
                    animationScope.launch {
                        val saturationWidth = (constraints.maxWidth * 0.55f).coerceAtLeast(1f)
                        offsetAnimation.snapTo(
                            (offsetAnimation.value + dragAmount.x).coerceIn(-saturationWidth, saturationWidth)
                        )
                    }
                },
                motionSpec = DampedDragMotionSpec(
                    valueAnimationSpec = spring(dampingRatio = 0.76f, stiffness = 380f, visibilityThreshold = 0.001f),
                    dragFollowAnimationSpec = spring(dampingRatio = 0.84f, stiffness = 750f, visibilityThreshold = 0.001f),
                    velocityAnimationSpec = spring(dampingRatio = 0.30f, stiffness = 160f, visibilityThreshold = 0.002f),
                    velocityVisibilityThreshold = 0.002f,
                    pressProgressEnterSpec = spring(dampingRatio = 0.90f, stiffness = 1200f, visibilityThreshold = 0.001f),
                    pressProgressExitSpec = spring(dampingRatio = 0.80f, stiffness = 380f, visibilityThreshold = 0.001f),
                    scaleXAnimationSpec = spring(dampingRatio = 0.46f, stiffness = 360f, visibilityThreshold = 0.001f),
                    scaleYAnimationSpec = spring(dampingRatio = 0.50f, stiffness = 460f, visibilityThreshold = 0.001f),
                    minPressHoldMs = 220L,
                    extraStepHoldMs = 30L,
                    useUnsignedStrain = true,
                    strainGain = 0.24f
                )
            )
        }
        LaunchedEffect(selectedTabIndex) {
            snapshotFlow { selectedTabIndex() }
                .collectLatest { index ->
                    currentIndex = index
                }
        }
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    dampedDragAnimation.animateToValue(index.toFloat())
                    onTabSelected(index)
                }
        }
        LaunchedEffect(dampedDragAnimation, onInteractionChanged) {
            val callback = onInteractionChanged ?: return@LaunchedEffect
            try {
                snapshotFlow { dampedDragAnimation.isActive }
                    .distinctUntilChanged()
                    .collect { callback(it) }
            } finally {
                callback(false)
            }
        }

        val interactiveHighlight = remember(animationScope) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        if (isLtr) (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                        else size.width - (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset,
                        size.height / 2f
                    )
                }
            )
        }

        val fallbackPanelColor =
            if (isLightTheme) UiPalette.Ios27GlassFallbackBgLight
            else UiPalette.Ios27GlassFallbackBgDark

        var hoveredTabIndex by remember { mutableIntStateOf(-1) }
        val hoverAlpha by animateFloatAsState(
            targetValue = if (hoveredTabIndex in 0 until tabsCount && hoveredTabIndex != currentIndex) 1f else 0f,
            animationSpec = tween(durationMillis = 120),
            label = "liquidBottomTabsHover"
        )

        val hoverGesture = Modifier.pointerInput(tabsCount, tabWidth, isLtr) {
            val paddingPx = 4f.dp.toPx()
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val hoverStylus = event.changes.firstOrNull {
                        !it.pressed && (it.type == PointerType.Stylus || it.type == PointerType.Eraser)
                    }
                    when (event.type) {
                        PointerEventType.Enter, PointerEventType.Move -> {
                            if (hoverStylus != null && tabWidth > 0f) {
                                val rawIndex = ((hoverStylus.position.x - paddingPx) / tabWidth)
                                    .toInt()
                                    .coerceIn(0, tabsCount - 1)
                                hoveredTabIndex = if (isLtr) rawIndex else (tabsCount - 1) - rawIndex
                            } else if (event.changes.any { it.pressed }) {
                                hoveredTabIndex = -1
                            }
                        }
                        PointerEventType.Exit -> {
                            hoveredTabIndex = -1
                        }
                    }
                }
            }
        }

        val barGesture = Modifier.pointerInput(tabsCount, tabWidth, isLtr, dampedDragAnimation) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                hoveredTabIndex = -1
                val isStylus = down.type == PointerType.Stylus || down.type == PointerType.Eraser
                dampedDragAnimation.press()
                val blobHalf = constraints.maxWidth / (tabsCount * 2f)
                val paddingPx = 4f.dp.toPx()
                val saturationWidth = (constraints.maxWidth * 0.55f).coerceAtLeast(1f)
                val pressValue = ((down.position.x - paddingPx - blobHalf) / tabWidth)
                    .fastCoerceIn(0f, (tabsCount - 1).toFloat())
                val mappedPressValue = if (isLtr) pressValue else (tabsCount - 1f) - pressValue
                dampedDragAnimation.updateValue(mappedPressValue, isDragging = false)
                var prevX = down.position.x
                var hasDragged = false
                var lastMappedValue = mappedPressValue
                val touchSlopPx = (if (isStylus) 12f else 3f).dp.toPx()
                while (true) {
                    val event = awaitPointerEvent()
                    val c = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!c.pressed) break
                    val deltaX = c.position.x - prevX
                    prevX = c.position.x
                    if (!hasDragged && abs(c.position.x - down.position.x) > touchSlopPx) {
                        hasDragged = true
                    }
                    if (hasDragged) {
                        val value = ((c.position.x - paddingPx - blobHalf) / tabWidth)
                            .fastCoerceIn(0f, (tabsCount - 1).toFloat())
                        lastMappedValue = if (isLtr) value else (tabsCount - 1f) - value
                        dampedDragAnimation.updateValue(
                            lastMappedValue,
                            isDragging = true
                        )
                        if (deltaX != 0f) {
                            animationScope.launch {
                                offsetAnimation.snapTo(
                                    (offsetAnimation.value + deltaX).coerceIn(-saturationWidth, saturationWidth)
                                )
                            }
                        }
                    }
                    c.consume()
                }
                animationScope.launch {
                    offsetAnimation.animateTo(
                        0f,
                        spring(dampingRatio = 0.82f, stiffness = 240f, visibilityThreshold = 0.5f)
                    )
                }
                val endIndex = (if (hasDragged) lastMappedValue else mappedPressValue)
                    .fastRoundToInt()
                    .coerceIn(0, tabsCount - 1)
                if (endIndex != currentIndex) {
                    currentIndex = endIndex
                } else if (hasDragged || abs(dampedDragAnimation.value - endIndex.toFloat()) > 0.01f) {
                    dampedDragAnimation.animateToValue(endIndex.toFloat())
                } else {
                    dampedDragAnimation.release()
                }
                down.consume()
            }
        }

        val panelModifier = Modifier
            .graphicsLayer {
                translationX = panelOffset
            }
            .let { mod ->
                if (enableBackdrop) {
                    mod.drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            if (!isLightTheme) {
                                colorControls(brightness = -0.04f, contrast = 0.88f)
                            }
                            blur(2f.dp.toPx())
                            lens(
                                12f.dp.toPx(),
                                24f.dp.toPx(),
                                saturation = 1.4f
                            )
                        },
                        highlight = { null },
                        shadow = {
                            if (isLightTheme) {
                                Shadow(
                                    radius = 16f.dp,
                                    offset = DpOffset(0.dp, 6.dp),
                                    color = UiPalette.ShadowDark.copy(alpha = 0.12f)
                                )
                            } else {
                                null
                            }
                        },
                        layerBlock = {
                            val progress = dampedDragAnimation.pressProgress
                            val scale = lerp(1f, 1f + 16f.dp.toPx() / size.width, progress)
                            scaleX = scale
                            scaleY = scale
                        },
                        onDrawSurface = { drawRect(containerColor) }
                    )
                } else {
                    mod
                        .clip(Capsule())
                        .background(fallbackPanelColor)
                }
            }
            .ios27RimOptics(
                shape = Capsule(),
                isDark = isDarkTheme,
                isProminent = false
            )
            .then(interactiveHighlight.modifier)
            .then(interactiveHighlight.gestureModifier)
            .then(hoverGesture)
            .then(barGesture)
            .height(64f.dp)
            .fillMaxWidth()
            .padding(4f.dp)

        if (hoverAlpha > 0f && hoveredTabIndex in 0 until tabsCount) {
            val hoverTargetOffsetX = if (isLtr) {
                hoveredTabIndex * tabWidth + panelOffset
            } else {
                (tabsCount - 1 - hoveredTabIndex) * tabWidth + panelOffset
            }
            Box(
                Modifier
                    .padding(horizontal = 4f.dp)
                    .graphicsLayer {
                        translationX = hoverTargetOffsetX
                    }
                    .clip(Capsule())
                    .background(
                        (if (isLightTheme) Color.Black else Color.White)
                            .copy(alpha = (if (isLightTheme) 0.05f else 0.08f) * hoverAlpha)
                    )
                    .height(56f.dp)
                    .width(with(density) { tabWidth.toDp() })
            )
        }

        CompositionLocalProvider(
            LocalContentColor provides (if (isDarkTheme) Color.White else Color.Black)
        ) {
            Row(
                panelModifier,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }

        if (enableBackdrop) {
            CompositionLocalProvider(
                LocalLiquidBottomTabScale provides {
                    lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
                },
                LocalContentColor provides accentColor
            ) {
                Row(
                    Modifier
                        .clearAndSetSemantics {}
                        .alpha(0f)
                        .layerBackdrop(tabsBackdrop)
                        .graphicsLayer {
                            translationX = panelOffset
                        }
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                vibrancy()
                                blur(8f.dp.toPx())
                                lens(
                                    24f.dp.toPx() * progress,
                                    24f.dp.toPx() * progress
                                )
                            },
                            highlight = { null },
                            shadow = { null },
                            onDrawSurface = {
                                val progress = dampedDragAnimation.pressProgress
                                drawRect(containerColor)
                                drawRect(
                                    if (isLightTheme) Color.Black.copy(alpha = 0.10f)
                                    else UiPalette.PureWhite.copy(alpha = 0.10f),
                                    alpha = 1f - progress
                                )
                            }
                        )
                        .then(interactiveHighlight.modifier)
                        .height(56f.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 4f.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }

        Box(
            Modifier
                .padding(horizontal = 4f.dp)
                .graphicsLayer {
                    translationX =
                        if (isLtr) dampedDragAnimation.value * tabWidth + panelOffset
                        else size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                }
                .let { mod ->
                    if (enableBackdrop) {
                        mod.drawBackdrop(
                            backdrop = rememberCombinedBackdrop(
                                backdrop,
                                tabsBackdrop
                            ),
                            shape = { Capsule() },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                lens(
                                    10f.dp.toPx() * progress,
                                    14f.dp.toPx() * progress,
                                    chromaticAberration = true
                                )
                            },
                            highlight = {
                                val progress = dampedDragAnimation.pressProgress
                                if (isLightTheme && progress > 0f) {
                                    Highlight.Default.copy(alpha = 0.45f * progress)
                                } else {
                                    null
                                }
                            },
                            shadow = {
                                val progress = dampedDragAnimation.pressProgress
                                if (isLightTheme && progress > 0f) Shadow(alpha = progress) else null
                            },
                            innerShadow = {
                                val progress = dampedDragAnimation.pressProgress
                                if (progress > 0f) {
                                    InnerShadow(
                                        radius = 8f.dp * progress,
                                        alpha = progress
                                    )
                                } else {
                                    null
                                }
                            },
                            layerBlock = {
                                val strain = dampedDragAnimation.velocity.fastCoerceIn(-0.45f, 1.0f)
                                scaleX = dampedDragAnimation.scaleX * (1f + strain * 0.26f)
                                scaleY = dampedDragAnimation.scaleY * (1f - strain * 0.16f)
                            },
                            onDrawSurface = {
                                val progress = dampedDragAnimation.pressProgress
                                if (progress > 0f) {
                                    drawRect(Color.Black.copy(alpha = 0.03f * progress))
                                }
                            }
                        )
                    } else {
                        mod
                            .clip(Capsule())
                            .background(
                                if (isLightTheme) Color.Black.copy(alpha = 0.13f)
                                else UiPalette.PureWhite.copy(alpha = 0.10f)
                            )
                    }
                }
                .height(56f.dp)
                .fillMaxWidth(1f / tabsCount)
        )
    }
}

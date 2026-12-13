package com.jian.nemo.core.ui.component.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.ui.component.liquid.rememberGlasmioBackdropAdapter
import com.kyant.backdrop.Backdrop
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.glass.progressiveBlurBackdrop
import io.github.neoruaa.glasmio.glass.render.Backdrop as GlasmioBackdrop

/**
 * 顶部渐进模糊背景层。
 *
 * 在支持 Backdrop 的设备上渲染两遍可分离高斯渐进模糊并叠加轻度背景渐变，
 * 在低版本系统或无采样源时回退为四阶垂直渐变遮罩。
 */
@Composable
fun TopProgressiveBlurLayer(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.screenBackground,
    maxBlurRadius: Dp = 10.dp,
    tintTopAlpha: Float = 0.42f,
    alpha: () -> Float = { 1f },
) {
    ProgressiveBlurEdgeLayer(
        backdrop = backdrop,
        modifier = modifier,
        backgroundColor = backgroundColor,
        maxBlurRadius = maxBlurRadius,
        tintEdgeAlpha = tintTopAlpha,
        bottomEdge = false,
        alpha = alpha,
    )
}

@Composable
fun TopProgressiveBlurLayer(
    glasmioBackdrop: GlasmioBackdrop?,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.screenBackground,
    maxBlurRadius: Dp = 10.dp,
    tintTopAlpha: Float = 0.42f,
    alpha: () -> Float = { 1f },
) {
    ProgressiveBlurGlasmioEdgeLayer(
        glasmioBackdrop = glasmioBackdrop,
        modifier = modifier,
        backgroundColor = backgroundColor,
        maxBlurRadius = maxBlurRadius,
        tintEdgeAlpha = tintTopAlpha,
        bottomEdge = false,
        alpha = alpha,
    )
}

/**
 * 底部渐进模糊背景层。
 *
 * 在支持 Backdrop 的设备上渲染反向两遍可分离高斯渐进模糊并叠加轻度底部渐变，
 * 在低版本系统或无采样源时回退为底部垂直渐变遮罩。
 */
@Composable
fun BottomProgressiveBlurLayer(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.screenBackground,
    maxBlurRadius: Dp = 10.dp,
    tintBottomAlpha: Float = 0.48f,
    alpha: () -> Float = { 1f },
) {
    ProgressiveBlurEdgeLayer(
        backdrop = backdrop,
        modifier = modifier,
        backgroundColor = backgroundColor,
        maxBlurRadius = maxBlurRadius,
        tintEdgeAlpha = tintBottomAlpha,
        bottomEdge = true,
        alpha = alpha,
    )
}

@Composable
private fun ProgressiveBlurEdgeLayer(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    maxBlurRadius: Dp,
    tintEdgeAlpha: Float,
    bottomEdge: Boolean,
    alpha: () -> Float,
) {
    val usesBackdrop = LocalGlassAppearance.current.usesBackdrop && backdrop != null
    val glasmioBackdrop = if (usesBackdrop) {
        rememberGlasmioBackdropAdapter(
            legacyBackdrop = backdrop,
            fallbackBackground = backgroundColor,
        )
    } else {
        null
    }
    ProgressiveBlurGlasmioEdgeLayer(
        glasmioBackdrop = glasmioBackdrop,
        modifier = modifier,
        backgroundColor = backgroundColor,
        maxBlurRadius = maxBlurRadius,
        tintEdgeAlpha = tintEdgeAlpha,
        bottomEdge = bottomEdge,
        alpha = alpha,
    )
}

@Composable
private fun ProgressiveBlurGlasmioEdgeLayer(
    glasmioBackdrop: GlasmioBackdrop?,
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    maxBlurRadius: Dp,
    tintEdgeAlpha: Float,
    bottomEdge: Boolean,
    alpha: () -> Float,
) {
    val usesBackdrop = LocalGlassAppearance.current.usesBackdrop && glasmioBackdrop != null
    val overlayBrush = remember(backgroundColor, usesBackdrop, tintEdgeAlpha, bottomEdge) {
        val rawColors = if (usesBackdrop) {
            val edgeAlpha = tintEdgeAlpha.coerceIn(0f, 1f)
            listOf(
                backgroundColor.copy(alpha = edgeAlpha),
                backgroundColor.copy(alpha = edgeAlpha * 0.55f),
                backgroundColor.copy(alpha = edgeAlpha * 0.15f),
                backgroundColor.copy(alpha = 0f),
            )
        } else {
            listOf(
                backgroundColor.copy(alpha = 0.95f),
                backgroundColor.copy(alpha = 0.75f),
                backgroundColor.copy(alpha = 0.35f),
                backgroundColor.copy(alpha = 0f),
            )
        }
        Brush.verticalGradient(colors = if (bottomEdge) rawColors.asReversed() else rawColors)
    }

    if (usesBackdrop) {
        Box(
            modifier = modifier
                .progressiveBlurBackdrop(
                    backdrop = glasmioBackdrop,
                    active = true,
                    alpha = alpha,
                    maxRadius = maxBlurRadius,
                    bottomEdge = bottomEdge,
                )
                .graphicsLayer {
                    this.alpha = alpha().coerceIn(0f, 1f)
                }
                .background(overlayBrush)
        )
    } else {
        Box(
            modifier = modifier
                .graphicsLayer {
                    this.alpha = alpha().coerceIn(0f, 1f)
                }
                .background(overlayBrush)
        )
    }
}

/**
 * 带顶部渐进模糊背景的悬浮顶栏容器。
 */
@Composable
fun TopProgressiveBlurContainer(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.screenBackground,
    maxBlurRadius: Dp = 10.dp,
    tintTopAlpha: Float = 0.42f,
    bottomPadding: Dp = 16.dp,
    alpha: () -> Float = { 1f },
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        TopProgressiveBlurLayer(
            backdrop = backdrop,
            backgroundColor = backgroundColor,
            maxBlurRadius = maxBlurRadius,
            tintTopAlpha = tintTopAlpha,
            alpha = alpha,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = bottomPadding),
            content = content,
        )
    }
}

/**
 * 带底部渐进模糊背景的悬浮底栏容器。
 */
@Composable
fun BottomProgressiveBlurContainer(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.screenBackground,
    maxBlurRadius: Dp = 10.dp,
    tintBottomAlpha: Float = 0.48f,
    alpha: () -> Float = { 1f },
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        BottomProgressiveBlurLayer(
            backdrop = backdrop,
            backgroundColor = backgroundColor,
            maxBlurRadius = maxBlurRadius,
            tintBottomAlpha = tintBottomAlpha,
            alpha = alpha,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

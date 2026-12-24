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

/**
 * 顶部纯实色渐隐遮罩层（无模糊与折射）。
 */
@Composable
fun TopProgressiveBlurLayer(
    backdrop: Any? = null,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.screenBackground,
    maxBlurRadius: Dp = 0.dp,
    tintTopAlpha: Float = 0.96f,
    alpha: () -> Float = { 1f },
) {
    SolidFadeEdgeLayer(
        modifier = modifier,
        backgroundColor = backgroundColor,
        peakAlpha = tintTopAlpha,
        bottomEdge = false,
        alpha = alpha,
    )
}

/**
 * 底部纯实色渐隐遮罩层（无模糊与折射）。
 */
@Composable
fun BottomProgressiveBlurLayer(
    backdrop: Any? = null,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.screenBackground,
    maxBlurRadius: Dp = 0.dp,
    tintBottomAlpha: Float = 0.96f,
    alpha: () -> Float = { 1f },
) {
    SolidFadeEdgeLayer(
        modifier = modifier,
        backgroundColor = backgroundColor,
        peakAlpha = tintBottomAlpha,
        bottomEdge = true,
        alpha = alpha,
    )
}

@Composable
private fun SolidFadeEdgeLayer(
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    peakAlpha: Float,
    bottomEdge: Boolean,
    alpha: () -> Float,
) {
    val clampedPeak = peakAlpha.coerceIn(0f, 1f)
    val overlayBrush = remember(backgroundColor, clampedPeak, bottomEdge) {
        val colors = listOf(
            backgroundColor.copy(alpha = clampedPeak),
            backgroundColor.copy(alpha = clampedPeak * 0.94f),
            backgroundColor.copy(alpha = clampedPeak * 0.66f),
            backgroundColor.copy(alpha = 0f),
        )
        Brush.verticalGradient(colors = if (bottomEdge) colors.asReversed() else colors)
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha().coerceIn(0f, 1f)
            }
            .background(overlayBrush),
    )
}

/**
 * 带顶部纯实色渐隐背景的顶栏容器。
 */
@Composable
fun TopProgressiveBlurContainer(
    backdrop: Any? = null,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.screenBackground,
    maxBlurRadius: Dp = 0.dp,
    tintTopAlpha: Float = 0.96f,
    bottomPadding: Dp = 12.dp,
    alpha: () -> Float = { 1f },
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        SolidFadeEdgeLayer(
            backgroundColor = backgroundColor,
            peakAlpha = tintTopAlpha,
            bottomEdge = false,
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
 * 带底部纯实色渐隐背景的底栏容器。
 */
@Composable
fun BottomProgressiveBlurContainer(
    backdrop: Any? = null,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.screenBackground,
    maxBlurRadius: Dp = 0.dp,
    tintBottomAlpha: Float = 0.96f,
    alpha: () -> Float = { 1f },
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        SolidFadeEdgeLayer(
            backgroundColor = backgroundColor,
            peakAlpha = tintBottomAlpha,
            bottomEdge = true,
            alpha = alpha,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

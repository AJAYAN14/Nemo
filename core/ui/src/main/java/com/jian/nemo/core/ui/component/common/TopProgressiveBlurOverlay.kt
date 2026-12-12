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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.ui.component.liquid.rememberGlasmioBackdropAdapter
import com.kyant.backdrop.Backdrop
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.glass.progressiveBlurBackdrop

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
) {
    val usesBackdrop = LocalGlassAppearance.current.usesBackdrop && backdrop != null
    val overlayBrush = remember(backgroundColor, usesBackdrop, tintTopAlpha) {
        if (usesBackdrop) {
            val topAlpha = tintTopAlpha.coerceIn(0f, 1f)
            Brush.verticalGradient(
                colors = listOf(
                    backgroundColor.copy(alpha = topAlpha),
                    backgroundColor.copy(alpha = topAlpha * 0.55f),
                    backgroundColor.copy(alpha = topAlpha * 0.15f),
                    backgroundColor.copy(alpha = 0f),
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    backgroundColor.copy(alpha = 0.95f),
                    backgroundColor.copy(alpha = 0.75f),
                    backgroundColor.copy(alpha = 0.35f),
                    backgroundColor.copy(alpha = 0f),
                )
            )
        }
    }

    if (usesBackdrop) {
        val glasmioBackdrop = rememberGlasmioBackdropAdapter(
            legacyBackdrop = backdrop,
            fallbackBackground = backgroundColor,
        )
        Box(
            modifier = modifier
                .progressiveBlurBackdrop(
                    backdrop = glasmioBackdrop,
                    active = true,
                    alpha = { 1f },
                    maxRadius = maxBlurRadius,
                )
                .background(overlayBrush)
        )
    } else {
        Box(modifier = modifier.background(overlayBrush))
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
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        TopProgressiveBlurLayer(
            backdrop = backdrop,
            backgroundColor = backgroundColor,
            maxBlurRadius = maxBlurRadius,
            tintTopAlpha = tintTopAlpha,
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

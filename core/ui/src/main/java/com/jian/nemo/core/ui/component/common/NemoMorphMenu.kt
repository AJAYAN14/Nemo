package com.jian.nemo.core.ui.component.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 具有连续平滑弹性形变动效的菜单/关闭图标（圆润三横 <-> ✕）
 */
@Composable
fun AnimatedMenuCloseIcon(
    isExpanded: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 22.dp,
) {
    val progress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 380f,
        ),
        label = "menuCloseMorph",
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = 2.4.dp.toPx()
        val cap = StrokeCap.Round

        val lineWidth = w * 0.70f
        val left = (w - lineWidth) / 2f
        val right = left + lineWidth
        val centerY = h / 2f

        val spacing = h * 0.22f
        val topY = centerY - spacing
        val bottomY = centerY + spacing

        val centerAlpha = (1f - progress * 2.5f).coerceIn(0f, 1f)
        val centerWidth = lineWidth * (1f - progress).coerceIn(0f, 1f)
        if (centerAlpha > 0f && centerWidth > 0f) {
            val cLeft = (w - centerWidth) / 2f
            val cRight = cLeft + centerWidth
            drawLine(
                color = color.copy(alpha = centerAlpha),
                start = Offset(cLeft, centerY),
                end = Offset(cRight, centerY),
                strokeWidth = strokeWidth,
                cap = cap,
            )
        }

        val currentTopY = (1f - progress) * topY + progress * centerY
        rotate(degrees = progress * 45f, pivot = Offset(w / 2f, currentTopY)) {
            drawLine(
                color = color,
                start = Offset(left, currentTopY),
                end = Offset(right, currentTopY),
                strokeWidth = strokeWidth,
                cap = cap,
            )
        }

        val currentBottomY = (1f - progress) * bottomY + progress * centerY
        rotate(degrees = -progress * 45f, pivot = Offset(w / 2f, currentBottomY)) {
            drawLine(
                color = color,
                start = Offset(left, currentBottomY),
                end = Offset(right, currentBottomY),
                strokeWidth = strokeWidth,
                cap = cap,
            )
        }
    }
}

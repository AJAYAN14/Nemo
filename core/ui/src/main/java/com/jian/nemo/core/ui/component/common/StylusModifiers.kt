package com.jian.nemo.core.ui.component.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal fun Modifier.stylusHoverOverlay(
    shape: Shape,
    hoverProgress: Float,
    isDarkTheme: Boolean,
): Modifier {
    if (hoverProgress <= 0f) return this
    val overlayColor = Color.White.copy(alpha = (if (isDarkTheme) 0.10f else 0.24f) * hoverProgress)
    val borderColor = if (isDarkTheme) {
        Color.White.copy(alpha = 0.26f * hoverProgress)
    } else {
        Color.Black.copy(alpha = 0.12f * hoverProgress)
    }
    return drawWithCache {
        val strokeWidthPx = 1.dp.toPx()
        val insetSize = Size(
            width = (size.width - strokeWidthPx).coerceAtLeast(0f),
            height = (size.height - strokeWidthPx).coerceAtLeast(0f),
        )
        val fillOutline = shape.createOutline(size, layoutDirection, this)
        val borderOutline = shape.createOutline(insetSize, layoutDirection, this)
        val halfStroke = strokeWidthPx / 2f
        val borderStroke = Stroke(width = strokeWidthPx)
        onDrawWithContent {
            drawContent()
            drawOutline(outline = fillOutline, color = overlayColor)
            translate(left = halfStroke, top = halfStroke) {
                drawOutline(outline = borderOutline, color = borderColor, style = borderStroke)
            }
        }
    }
}

@Composable
internal fun Modifier.stylusButtonEnhancement(
    enabled: Boolean,
    onHoverChange: (Boolean) -> Unit,
    onStylusTap: () -> Unit,
    marginDp: Dp = 16.dp,
): Modifier {
    if (!enabled) return this
    val latestOnHoverChange by rememberUpdatedState(onHoverChange)
    val latestOnStylusTap by rememberUpdatedState(onStylusTap)
    return pointerInput(enabled, marginDp) {
        val marginPx = marginDp.toPx()
        val slopPx = 16.dp.toPx()
        val slopToleranceSq = slopPx * slopPx
        var activePointerId: PointerId? = null
        var startPos = Offset.Zero
        var lastPos = Offset.Zero

        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                if (activePointerId == null) {
                    val hoverStylus = event.changes.firstOrNull {
                        !it.pressed && (it.type == PointerType.Stylus || it.type == PointerType.Eraser)
                    }
                    when (event.type) {
                        PointerEventType.Enter, PointerEventType.Move -> {
                            if (hoverStylus != null) {
                                latestOnHoverChange(true)
                            } else if (event.changes.any { it.pressed }) {
                                latestOnHoverChange(false)
                            }
                        }
                        PointerEventType.Exit -> {
                            latestOnHoverChange(false)
                        }
                    }

                    val stylusDown = event.changes.firstOrNull {
                        it.changedToDownIgnoreConsumed() &&
                            (it.type == PointerType.Stylus || it.type == PointerType.Eraser)
                    } ?: continue

                    activePointerId = stylusDown.id
                    startPos = stylusDown.position
                    lastPos = startPos
                    latestOnHoverChange(false)
                } else {
                    val change = event.changes.firstOrNull { it.id == activePointerId }
                    if (change == null || change.isConsumed) {
                        activePointerId = null
                        continue
                    }
                    lastPos = change.position
                    if (!change.pressed) {
                        activePointerId = null
                        val dx = lastPos.x - startPos.x
                        val dy = lastPos.y - startPos.y
                        val insideExpandedBounds = lastPos.x >= -marginPx &&
                            lastPos.x <= size.width + marginPx &&
                            lastPos.y >= -marginPx &&
                            lastPos.y <= size.height + marginPx
                        if (insideExpandedBounds || (dx * dx + dy * dy) <= slopToleranceSq) {
                            change.consume()
                            latestOnStylusTap()
                        }
                    }
                }
            }
        }
    }
}

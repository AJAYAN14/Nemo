package com.jian.nemo.core.ui.component.liquid

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.screenBackground
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

import android.graphics.RuntimeShader
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp.Companion.Hairline
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.jian.nemo.core.designsystem.shape.RoundedRectangularShape
import org.intellij.lang.annotations.Language
import kotlin.math.roundToInt

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import com.jian.nemo.core.designsystem.theme.UiPalette
import com.jian.nemo.core.ui.modifier.softShadow

/**
 * 通用纯色液态按钮 (Unified Solid Color Liquid Button)
 * 完美融合物理弹簧形变、按压缩放、触摸滑动拉伸与立体物理内高光效果。
 * 内置项目通用 softCardShadow 极简高质感弥散阴影，支持通过 [shape] 动态配置形状。
 *
 * @param onClick 点击事件回调。
 * @param modifier 外部布局修饰符。
 * @param backgroundColor 按钮容器底色。
 * @param shape 按钮轮廓几何形状。
 * @param border 可选外描边样式。
 * @param elevation 阴影高度。
 * @param useSoftShadow 是否启用项目统一的软弥散阴影。
 * @param highlight 是否启用立体物理内高光。
 * @param isInteractive 是否启用物理形变与手势交互。
 * @param enableStylusEnhancement 是否启用电容笔轻点防滑移容差与悬停高亮反馈。
 * @param enabled 是否启用按钮交互。
 * @param clipToShape 是否按形状裁切内容。
 * @param contentAlignment 内容对齐方式。
 * @param content 按钮内部子组件插槽。
 */
@Composable
fun LiquidButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = UiPalette.LiquidBrandBlue,
    shape: Shape = CircleShape,
    border: BorderStroke? = null,
    elevation: Dp = 6.dp,
    useSoftShadow: Boolean = true,
    highlight: Boolean = true,
    isInteractive: Boolean = true,
    enableStylusEnhancement: Boolean = true,
    enabled: Boolean = true,
    clipToShape: Boolean = true,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val debouncedOnClick = rememberDebouncedOnClick(onClick = onClick)
    val animationScope = rememberCoroutineScope()
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isInteractiveEffective = enabled && isInteractive
    val stylusHoverEffective = isInteractiveEffective && enableStylusEnhancement
    var isStylusHovered by remember(stylusHoverEffective) { mutableStateOf(false) }
    val hoverProgress by animateFloatAsState(
        targetValue = if (stylusHoverEffective && isStylusHovered) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "liquidButtonStylusHover"
    )

    val interactiveHighlight = remember(isInteractiveEffective, animationScope, shape) {
        if (isInteractiveEffective) {
            InteractiveHighlight(animationScope = animationScope, shape = shape)
        } else {
            null
        }
    }

    val useAgslHighlight = highlight &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        backgroundColor != Color.Unspecified &&
        backgroundColor.alpha > 0.01f

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = if (enabled) 1f else 0.55f
                if (interactiveHighlight != null && size.width > 0f && size.height > 0f) {
                    val width = size.width
                    val height = size.height

                    val progress = interactiveHighlight.pressProgress
                    val scale = lerp(1f, 1f + 4f.dp.toPx() / height, progress)

                    val maxOffset = size.minDimension
                    val maxDimension = size.maxDimension
                    val initialDerivative = 0.05f
                    val offset = interactiveHighlight.offset
                    if (maxOffset > 0f) {
                        translationX = maxOffset * tanh(initialDerivative * offset.x / maxOffset)
                        translationY = maxOffset * tanh(initialDerivative * offset.y / maxOffset)
                    }

                    val maxDragScale = 4f.dp.toPx() / height
                    val offsetAngle = atan2(offset.y, offset.x)
                    scaleX =
                        scale +
                                maxDragScale * abs(cos(offsetAngle) * offset.x / maxDimension) *
                                (width / height).fastCoerceAtMost(1f)
                    scaleY =
                        scale +
                                maxDragScale * abs(sin(offsetAngle) * offset.y / maxDimension) *
                                (height / width).fastCoerceAtMost(1f)
                }
            }
            .then(
                if (elevation > 0.dp) {
                    if (useSoftShadow) {
                        val shadowColor = if (isDarkTheme) UiPalette.ShadowDark else UiPalette.ShadowLight
                        val shadowRadius = resolveSoftShadowBorderRadius(shape)
                        val blurRadius = (elevation * (16f / 6f)).coerceIn(4.dp, 28.dp)
                        val offsetY = (elevation * (2f / 6f)).coerceIn(1.dp, 6.dp)
                        Modifier.softShadow(
                            color = shadowColor,
                            borderRadius = shadowRadius,
                            blurRadius = blurRadius,
                            offsetY = offsetY
                        )
                    } else {
                        Modifier.shadow(elevation, shape)
                    }
                } else {
                    Modifier
                }
            )
            .then(
                if (useAgslHighlight) {
                    Modifier.liquidHighlightBehind(
                        shape = shape,
                        baseColor = backgroundColor
                    )
                } else {
                    val surfaceModifier = if (shape != CircleShape && shape != RectangleShape) {
                        Modifier.vectorShapeSurface(
                            backgroundColor = backgroundColor,
                            border = null,
                            shape = shape
                        )
                    } else {
                        Modifier.background(color = backgroundColor, shape = shape)
                    }
                    if (highlight) {
                        surfaceModifier.liquidHighlightBehind(
                            shape = shape,
                            baseColor = backgroundColor
                        )
                    } else {
                        surfaceModifier
                    }
                }
            )
            .then(
                if (interactiveHighlight != null) {
                    Modifier
                        .then(interactiveHighlight.modifier)
                        .then(interactiveHighlight.gestureModifier)
                } else {
                    Modifier
                }
            )
            .then(
                if (border != null) {
                    Modifier.vectorShapeBorder(border = border, shape = shape)
                } else {
                    Modifier
                }
            )
            .stylusButtonEnhancement(
                enabled = enabled && enableStylusEnhancement,
                onHoverChange = { isStylusHovered = stylusHoverEffective && it },
                onStylusTap = debouncedOnClick
            )
            .then(
                if (hoverProgress > 0f) {
                    Modifier.stylusHoverOverlay(shape = shape, hoverProgress = hoverProgress, isDarkTheme = isDarkTheme)
                } else {
                    Modifier
                }
            )
            .then(
                if (clipToShape) {
                    Modifier.clip(shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = if (isInteractiveEffective) null else LocalIndication.current,
                role = Role.Button,
                onClick = debouncedOnClick
            ),
        contentAlignment = contentAlignment,
        content = content
    )
}

private fun resolveSoftShadowBorderRadius(shape: Shape): Dp = when (shape) {
    CircleShape -> 999.dp
    RectangleShape -> 0.dp
    is Capsule -> 999.dp
    is RoundedRectangle -> shape.cornerRadius
    else -> 22.dp
}

internal fun Modifier.stylusHoverOverlay(
    shape: Shape,
    hoverProgress: Float,
    isDarkTheme: Boolean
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
            height = (size.height - strokeWidthPx).coerceAtLeast(0f)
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
    marginDp: Dp = 16.dp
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

/**
 * 纯色果冻液态按钮 (Pure Solid Color Liquid Button - 快捷调用的胶囊/长条模式)
 * 内部调用通用的 [LiquidButton]，默认为 48dp 高度的长条/胶囊/圆角按钮布局。
 */
@Composable
fun PureLiquidButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = UiPalette.LiquidBrandBlue,
    shape: Shape = CircleShape,
    highlight: Boolean = true,
    isInteractive: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    LiquidButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        backgroundColor = backgroundColor,
        shape = shape,
        highlight = highlight,
        isInteractive = isInteractive,
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

/**
 * 纯色正圆形液态按钮 / 图标按钮 (Pure Solid Color Circular Liquid Icon Button - 快捷调用的正圆模式)
 * 内部调用通用的 [LiquidButton]，专用于正圆形按钮/图标按钮/FAB。
 */
@Composable
fun PureLiquidIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = UiPalette.LiquidPurple,
    size: Dp = 56.dp,
    highlight: Boolean = true,
    isInteractive: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidButton(
        onClick = onClick,
        modifier = modifier.size(size),
        backgroundColor = backgroundColor,
        shape = CircleShape,
        highlight = highlight,
        isInteractive = isInteractive,
        contentAlignment = Alignment.Center,
        content = content
    )
}

private data class BorderMaskKey(
    val shape: Shape,
    val widthPx: Int,
    val heightPx: Int,
    val strokeWidthBits: Int,
    val layoutDirection: LayoutDirection,
    val densityBits: Int
)

private object BorderMaskCache {
    private val cache = object : LruCache<BorderMaskKey, ImageBitmap>(8 * 1024) {
        override fun sizeOf(key: BorderMaskKey, value: ImageBitmap): Int =
            ((value.width.toLong() * value.height.toLong() * 4L) / 1024L).coerceAtLeast(1L).toInt()
    }

    fun getOrCreate(
        shape: Shape,
        widthPx: Int,
        heightPx: Int,
        strokeWidthPx: Float,
        layoutDirection: LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): ImageBitmap {
        val key = BorderMaskKey(
            shape = shape,
            widthPx = widthPx,
            heightPx = heightPx,
            strokeWidthBits = strokeWidthPx.toRawBits(),
            layoutDirection = layoutDirection,
            densityBits = density.density.toRawBits()
        )
        cache.get(key)?.let { return it }

        val bitmap = ImageBitmap(widthPx, heightPx, ImageBitmapConfig.Argb8888)
        val canvas = Canvas(bitmap)
        val drawScope = CanvasDrawScope()
        val halfStroke = strokeWidthPx / 2f
        val insetSize = Size(
            width = (widthPx - strokeWidthPx).coerceAtLeast(0f),
            height = (heightPx - strokeWidthPx).coerceAtLeast(0f)
        )
        val outline = shape.createOutline(insetSize, layoutDirection, density)
        drawScope.draw(
            density = density,
            layoutDirection = layoutDirection,
            canvas = canvas,
            size = Size(widthPx.toFloat(), heightPx.toFloat())
        ) {
            translate(left = halfStroke, top = halfStroke) {
                drawOutline(
                    outline = outline,
                    color = Color.White,
                    style = Stroke(width = strokeWidthPx)
                )
            }
        }
        bitmap.prepareToDraw()
        cache.put(key, bitmap)
        return bitmap
    }
}

private data class FillMaskKey(
    val shape: Shape,
    val widthPx: Int,
    val heightPx: Int,
    val layoutDirection: LayoutDirection,
    val densityBits: Int
)

private object FillMaskCache {
    private val cache = object : LruCache<FillMaskKey, ImageBitmap>(4 * 1024) {
        override fun sizeOf(key: FillMaskKey, value: ImageBitmap): Int =
            ((value.width.toLong() * value.height.toLong() * 4L) / 1024L).coerceAtLeast(1L).toInt()
    }

    fun getOrCreate(
        shape: Shape,
        widthPx: Int,
        heightPx: Int,
        layoutDirection: LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): ImageBitmap {
        val key = FillMaskKey(
            shape = shape,
            widthPx = widthPx,
            heightPx = heightPx,
            layoutDirection = layoutDirection,
            densityBits = density.density.toRawBits()
        )
        cache.get(key)?.let { return it }

        val bitmap = ImageBitmap(widthPx, heightPx, ImageBitmapConfig.Argb8888)
        val canvas = Canvas(bitmap)
        val drawScope = CanvasDrawScope()
        val fullSize = Size(widthPx.toFloat(), heightPx.toFloat())
        val fillOutline = shape.createOutline(fullSize, layoutDirection, density)

        drawScope.draw(
            density = density,
            layoutDirection = layoutDirection,
            canvas = canvas,
            size = fullSize
        ) {
            drawOutline(outline = fillOutline, color = Color.White)
        }
        bitmap.prepareToDraw()
        cache.put(key, bitmap)
        return bitmap
    }
}

fun resolveShapeBorderMask(
    shape: Shape,
    widthPx: Int,
    heightPx: Int,
    strokeWidthPx: Float,
    layoutDirection: LayoutDirection,
    density: androidx.compose.ui.unit.Density
): ImageBitmap = BorderMaskCache.getOrCreate(
    shape = shape,
    widthPx = widthPx,
    heightPx = heightPx,
    strokeWidthPx = strokeWidthPx,
    layoutDirection = layoutDirection,
    density = density
)

fun resolveShapeFillMask(
    shape: Shape,
    widthPx: Int,
    heightPx: Int,
    layoutDirection: LayoutDirection,
    density: androidx.compose.ui.unit.Density
): ImageBitmap = FillMaskCache.getOrCreate(
    shape = shape,
    widthPx = widthPx,
    heightPx = heightPx,
    layoutDirection = layoutDirection,
    density = density
)

/**
 * 合并矢量形状的背景填充与描边，按几何尺寸复用纯白形状蒙版并通过硬件着色器着色，消除按色值重复光栅化开销。
 */
fun Modifier.vectorShapeSurface(
    backgroundColor: Color,
    border: BorderStroke?,
    shape: Shape
): Modifier = drawWithCache {
    val widthPx = size.width.roundToInt()
    val heightPx = size.height.roundToInt()
    val strokeWidthPx = if (border == null) 0f else if (border.width == Hairline) 1f else border.width.toPx()
    val solidBorderBrush = border?.brush as? SolidColor

    if (
        shape != CircleShape &&
        shape != RectangleShape &&
        widthPx in 1..480 &&
        heightPx in 1..480 &&
        (border == null || solidBorderBrush != null)
    ) {
        val fillMask = if (backgroundColor != Color.Transparent && backgroundColor.alpha > 0f) {
            FillMaskCache.getOrCreate(
                shape = shape,
                widthPx = widthPx,
                heightPx = heightPx,
                layoutDirection = layoutDirection,
                density = this
            )
        } else null
        val fillColorFilter = if (fillMask != null) ColorFilter.tint(backgroundColor) else null

        val borderColor = solidBorderBrush?.value
        val borderMask = if (borderColor != null && borderColor.alpha > 0f && strokeWidthPx > 0f) {
            BorderMaskCache.getOrCreate(
                shape = shape,
                widthPx = widthPx,
                heightPx = heightPx,
                strokeWidthPx = strokeWidthPx,
                layoutDirection = layoutDirection,
                density = this
            )
        } else null
        val borderColorFilter = if (borderMask != null && borderColor != null) ColorFilter.tint(borderColor) else null

        val dstSize = IntSize(widthPx, heightPx)
        onDrawBehind {
            if (fillMask != null && fillColorFilter != null) {
                drawImage(image = fillMask, dstSize = dstSize, colorFilter = fillColorFilter)
            }
            if (borderMask != null && borderColorFilter != null) {
                drawImage(image = borderMask, dstSize = dstSize, colorFilter = borderColorFilter)
            }
        }
    } else {
        val fillOutline = shape.createOutline(size, layoutDirection, this)
        val strokeOutline = if (border != null && strokeWidthPx > 0f) {
            val insetSize = Size(
                width = (size.width - strokeWidthPx).coerceAtLeast(0f),
                height = (size.height - strokeWidthPx).coerceAtLeast(0f)
            )
            shape.createOutline(insetSize, layoutDirection, this)
        } else null
        val halfStroke = strokeWidthPx / 2f
        val stroke = if (strokeOutline != null) Stroke(width = strokeWidthPx) else null
        onDrawBehind {
            if (backgroundColor != Color.Transparent) {
                drawOutline(outline = fillOutline, color = backgroundColor)
            }
            if (strokeOutline != null && border != null && stroke != null) {
                translate(left = halfStroke, top = halfStroke) {
                    drawOutline(outline = strokeOutline, brush = border.brush, style = stroke)
                }
            }
        }
    }
}

/**
 * 基于几何尺寸复用的纯白边框蒙版与硬件着色描边修饰符。
 */
fun Modifier.vectorShapeBorder(
    border: BorderStroke,
    shape: Shape
): Modifier = drawWithCache {
    val strokeWidthPx = if (border.width == Hairline) 1f else border.width.toPx()
    val widthPx = size.width.roundToInt()
    val heightPx = size.height.roundToInt()
    val solidBrush = border.brush as? SolidColor

    if (solidBrush != null && strokeWidthPx > 0f && widthPx in 1..1024 && heightPx in 1..1024) {
        val cachedBitmap = BorderMaskCache.getOrCreate(
            shape = shape,
            widthPx = widthPx,
            heightPx = heightPx,
            strokeWidthPx = strokeWidthPx,
            layoutDirection = layoutDirection,
            density = this
        )
        val borderColorFilter = ColorFilter.tint(solidBrush.value)
        val dstSize = IntSize(widthPx, heightPx)
        onDrawWithContent {
            drawContent()
            drawImage(
                image = cachedBitmap,
                dstSize = dstSize,
                colorFilter = borderColorFilter
            )
        }
    } else {
        val halfStroke = strokeWidthPx / 2f
        val insetSize = Size(
            width = (size.width - strokeWidthPx).coerceAtLeast(0f),
            height = (size.height - strokeWidthPx).coerceAtLeast(0f)
        )
        val outline = shape.createOutline(insetSize, layoutDirection, this)
        val stroke = Stroke(width = strokeWidthPx)
        onDrawWithContent {
            drawContent()
            if (strokeWidthPx > 0f) {
                translate(left = halfStroke, top = halfStroke) {
                    drawOutline(
                        outline = outline,
                        brush = border.brush,
                        style = stroke
                    )
                }
            }
        }
    }
}

@Language("AGSL")
private const val LiquidButtonBevelShaderString = """
uniform float2 uSize;
uniform float4 uCorners;
layout(color) uniform half4 uColor;

float radiusAt(float2 p, float4 r) {
    if (p.x < 0.0) {
        return p.y < 0.0 ? r.x : r.w;
    } else {
        return p.y < 0.0 ? r.y : r.z;
    }
}

float sdRoundRect(float2 p, float2 halfSize, float r) {
    float2 q = abs(p) - halfSize + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float sdBody(float2 p, float2 halfSize, float4 radii) {
    return sdRoundRect(p, halfSize, radiusAt(p, radii));
}

float bevelHeight(float2 p, float2 halfSize, float4 radii, float bevel) {
    float t = pow(clamp(-sdBody(p, halfSize, radii) / max(bevel, 1e-3), 0.0, 1.0), 1.0 / 1.4);
    return sqrt(max(0.0, 1.0 - (1.0 - t) * (1.0 - t)));
}

half4 main(float2 coord) {
    float unit = max(min(uSize.x, uSize.y) / 120.0, 1e-3);
    float2 halfSize = (uSize * 0.5) / unit;
    float4 radii = uCorners / unit;
    float2 local = (coord - uSize * 0.5) / unit;

    float dist = sdBody(local, halfSize, radii);
    float minCorner = min(min(radii.x, radii.y), min(radii.z, radii.w));
    float isPill = step(min(halfSize.x, halfSize.y) - 0.5, minCorner);
    float bevel = mix(min(20.0, max(minCorner * 0.9, 4.0)), 20.0, isPill);

    // 中心区域 100% 保持原色，不做任何处理
    if (-dist >= bevel) {
        return half4(half3(uColor.rgb * uColor.a), uColor.a);
    }

    float e = 1.1;
    float h = bevelHeight(local, halfSize, radii, bevel);
    float hxSample = bevelHeight(local + float2(e, 0.0), halfSize, radii, bevel);
    float hySample = bevelHeight(local + float2(0.0, e), halfSize, radii, bevel);
    float2 grad = float2(hxSample - h, hySample - h) / e;
    float3 normal = normalize(float3(-grad * 26.0, 1.0));
    float depth = clamp(1.0 - h, 0.0, 1.0);
    float edgeFade = 1.0 - smoothstep(bevel * 0.35, bevel, -dist);

    float dx = sdBody(local + float2(e, 0.0), halfSize, radii) - dist;
    float dy = sdBody(local + float2(0.0, e), halfSize, radii) - dist;
    float2 dir = normalize(float2(dx, dy) + float2(1e-6, 1e-6));

    float3 glass = float3(uColor.rgb);
    float luma = dot(glass, float3(0.2126, 0.7152, 0.0722));
    float lightColorDamp = smoothstep(0.65, 0.96, luma);

    float up = clamp(-dir.y, 0.0, 1.0);
    float right = clamp(dir.x, 0.0, 1.0);
    float left = clamp(-dir.x, 0.0, 1.0);
    float down = clamp(dir.y, 0.0, 1.0);

    // 1. 顶部主光与四周柔和内边缘高光（平滑带宽，避免圆弧斜边走样）
    float devicePxInUnits = 1.0 / unit;
    float rimW = max(devicePxInUnits * 2.0, 1.8);
    float rimCenter = -rimW * 1.15;
    float rimLine = 1.0 - smoothstep(0.0, rimW * 1.45, abs(dist - rimCenter));
    float topArc = up * up * 0.85 + (left + right) * 0.22 * (0.4 + 0.6 * up) + down * down * 0.16;
    float3 pureHighlight = mix(float3(1.0), min(glass + float3(0.42), float3(1.0)), 0.25);
    float highlightStrength = mix(0.42, 0.24, lightColorDamp);
    glass += pureHighlight * rimLine * topArc * highlightStrength;

    // 2. 边缘菲涅尔清透光泽
    float fresnel = pow(clamp(1.0 - normal.z, 0.0, 1.0), 3.6) * edgeFade;
    float3 sheenCol = mix(glass * 0.35 + float3(0.65), float3(1.0), 0.55);
    float sheenDir = up * 0.72 + (left + right) * 0.26 + down * 0.18;
    glass += sheenCol * fresnel * sheenDir * mix(0.18, 0.08, lightColorDamp);

    // 3. 底部柔和同色系内透光
    float bounceBand = smoothstep(0.45, 0.95, depth) * down * edgeFade;
    float3 bounceCol = mix(min(glass * 1.35 + float3(0.18), float3(1.0)), float3(1.0), 0.35);
    glass = mix(glass, bounceCol, bounceBand * mix(0.20, 0.06, lightColorDamp));

    glass = clamp(glass, 0.0, 1.0);
    return half4(half3(glass * float(uColor.a)), uColor.a);
}"""

/**
 * 纯色液态按钮 3D 倒角连续光影修饰符。
 *
 * 在 Android 13+ (API 33+) 通过 AGSL RuntimeShader 基于圆角矩形 SDF 构造连续倒角高度场、
 * 3D 表面法线、中心原色保留区、顶部清澈边缘高光、菲涅尔通透光泽与底部柔和内透光；
 * 低版本自动降级为轻柔顶部微弧内高光。
 *
 * @param shape 轮廓几何形状。
 * @param strokeWidth 低版本降级高光边缘描边宽度。
 * @param enabled 是否启用立体光影。
 * @param baseColor 按钮主底色，未指定时自动回退至降级描边模式。
 */
fun Modifier.liquidHighlight(
    shape: Shape,
    strokeWidth: Dp = 1.2.dp,
    enabled: Boolean = true,
    baseColor: Color = Color.Unspecified
): Modifier = if (enabled) this then LiquidHighlightElement(shape, strokeWidth, baseColor, drawBehindContent = false) else this

private fun Modifier.liquidHighlightBehind(
    shape: Shape,
    strokeWidth: Dp = 1.2.dp,
    baseColor: Color = Color.Unspecified
): Modifier = this then LiquidHighlightElement(shape, strokeWidth, baseColor, drawBehindContent = true)

private data class LiquidHighlightElement(
    val shape: Shape,
    val strokeWidth: Dp,
    val baseColor: Color,
    val drawBehindContent: Boolean = false
) : ModifierNodeElement<LiquidHighlightNode>() {

    override fun create(): LiquidHighlightNode = LiquidHighlightNode(shape, strokeWidth, baseColor, drawBehindContent)

    override fun update(node: LiquidHighlightNode) {
        node.update(shape, strokeWidth, baseColor, drawBehindContent)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "liquidHighlight"
        properties["shape"] = shape
        properties["strokeWidth"] = strokeWidth
        properties["baseColor"] = baseColor
        properties["drawBehindContent"] = drawBehindContent
    }
}

private class LiquidHighlightNode(
    var shape: Shape,
    var strokeWidth: Dp,
    var baseColor: Color,
    var drawBehindContent: Boolean
) : Modifier.Node(), DrawModifierNode {

    private val fallbackEdgeBrush = Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = 0.25f),
        0.6f to Color.White.copy(alpha = 0.05f),
        1.0f to Color.Transparent
    )

    private var cachedOutline: Outline? = null
    private var cachedClipPath: Path? = null
    private var cachedShader: Any? = null
    private var cachedShaderBrush: ShaderBrush? = null
    private var lastSize: Size = Size.Unspecified
    private var lastLayoutDirection: LayoutDirection? = null
    private var lastDensity: Float = Float.NaN
    private var lastBaseColor: Color = Color.Unspecified

    fun update(newShape: Shape, newStrokeWidth: Dp, newBaseColor: Color, newDrawBehindContent: Boolean) {
        var needsInvalidate = false

        if (shape != newShape) {
            shape = newShape
            cachedOutline = null
            cachedClipPath = null
            cachedShaderBrush = null
            needsInvalidate = true
        }

        if (strokeWidth != newStrokeWidth) {
            strokeWidth = newStrokeWidth
            needsInvalidate = true
        }

        if (baseColor != newBaseColor) {
            baseColor = newBaseColor
            cachedShaderBrush = null
            needsInvalidate = true
        }

        if (drawBehindContent != newDrawBehindContent) {
            drawBehindContent = newDrawBehindContent
            needsInvalidate = true
        }

        if (needsInvalidate) {
            invalidateDraw()
        }
    }

    private fun ContentDrawScope.resolveCornerRadii(): FloatArray {
        val maxRadius = size.minDimension / 2f
        if (shape == CircleShape) {
            return floatArrayOf(maxRadius, maxRadius, maxRadius, maxRadius)
        }
        if (shape == RectangleShape) {
            return floatArrayOf(0f, 0f, 0f, 0f)
        }
        if (shape is RoundedRectangularShape) {
            val corners = (shape as RoundedRectangularShape).corners(size, layoutDirection, this)
            return floatArrayOf(
                corners.topLeft.fastCoerceAtMost(maxRadius),
                corners.topRight.fastCoerceAtMost(maxRadius),
                corners.bottomRight.fastCoerceAtMost(maxRadius),
                corners.bottomLeft.fastCoerceAtMost(maxRadius)
            )
        }
        val cornerShape = shape as? CornerBasedShape ?: return floatArrayOf(maxRadius, maxRadius, maxRadius, maxRadius)
        val isLtr = layoutDirection == LayoutDirection.Ltr
        val topLeft = (if (isLtr) cornerShape.topStart else cornerShape.topEnd).toPx(size, this)
        val topRight = (if (isLtr) cornerShape.topEnd else cornerShape.topStart).toPx(size, this)
        val bottomRight = (if (isLtr) cornerShape.bottomEnd else cornerShape.bottomStart).toPx(size, this)
        val bottomLeft = (if (isLtr) cornerShape.bottomStart else cornerShape.bottomEnd).toPx(size, this)
        return floatArrayOf(
            topLeft.fastCoerceAtMost(maxRadius),
            topRight.fastCoerceAtMost(maxRadius),
            bottomRight.fastCoerceAtMost(maxRadius),
            bottomLeft.fastCoerceAtMost(maxRadius)
        )
    }

    override fun ContentDrawScope.draw() {
        val sizeChanged = cachedOutline == null ||
            size != lastSize ||
            layoutDirection != lastLayoutDirection ||
            density != lastDensity
        if (sizeChanged) {
            cachedOutline = shape.createOutline(size, layoutDirection, this)
            cachedClipPath = null
            cachedShaderBrush = null
            lastSize = size
            lastLayoutDirection = layoutDirection
            lastDensity = density
        }

        val outline = cachedOutline!!

        if (!drawBehindContent) {
            drawContent()
        }

        val useAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            baseColor != Color.Unspecified &&
            baseColor.alpha > 0.01f &&
            size.width > 1f &&
            size.height > 1f

        if (useAgsl) {
            if (cachedShaderBrush == null || lastBaseColor != baseColor) {
                val shader = (cachedShader as? RuntimeShader) ?: RuntimeShader(LiquidButtonBevelShaderString).also {
                    cachedShader = it
                }
                val corners = resolveCornerRadii()
                val srgbColor = baseColor.convert(ColorSpaces.Srgb)
                shader.setFloatUniform("uSize", size.width, size.height)
                shader.setFloatUniform("uCorners", corners)
                shader.setColorUniform(
                    "uColor",
                    android.graphics.Color.valueOf(srgbColor.red, srgbColor.green, srgbColor.blue, srgbColor.alpha)
                )
                cachedShaderBrush = ShaderBrush(shader)
                lastBaseColor = baseColor
            }
            drawOutline(
                outline = outline,
                brush = cachedShaderBrush!!
            )
        } else {
            val clipPath = cachedClipPath ?: when (outline) {
                is Outline.Generic -> outline.path
                is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
                is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
            }.also { cachedClipPath = it }
            clipPath(path = clipPath) {
                drawOutline(
                    outline = outline,
                    brush = fallbackEdgeBrush,
                    style = Stroke(width = strokeWidth.toPx() * 2f),
                    blendMode = BlendMode.Plus
                )
            }
        }

        if (drawBehindContent) {
            drawContent()
        }
    }
}

@Composable
private fun LiquidButtonShowcaseContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.screenBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LiquidButton(
            onClick = {},
            backgroundColor = UiPalette.LiquidBrandBlue,
            shape = Capsule(),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = "继续",
                color = UiPalette.PureWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }

        LiquidButton(
            onClick = {},
            backgroundColor = UiPalette.DialogBlackText,
            shape = Capsule(),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = "确认",
                color = UiPalette.PureWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }

        LiquidButton(
            onClick = {},
            backgroundColor = UiPalette.BonusOrange,
            shape = Capsule(),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = "开始",
                color = UiPalette.PureWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }

        LiquidButton(
            onClick = {},
            backgroundColor = UiPalette.PureWhite,
            shape = Capsule(),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = "取消",
                color = UiPalette.DialogBlackText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }

        LiquidButton(
            onClick = {},
            backgroundColor = UiPalette.LiquidBrandBlue,
            shape = RoundedRectangle(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = "立即开始",
                color = UiPalette.PureWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PureLiquidIconButton(
                onClick = {},
                backgroundColor = UiPalette.LiquidBrandBlue,
                size = 54.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = UiPalette.PureWhite
                )
            }
            PureLiquidIconButton(
                onClick = {},
                backgroundColor = UiPalette.DialogBlackText,
                size = 54.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = UiPalette.PureWhite
                )
            }
            PureLiquidIconButton(
                onClick = {},
                backgroundColor = UiPalette.PureWhite,
                size = 54.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = UiPalette.DialogBlackText
                )
            }
        }
    }
}

@Preview(name = "纯色液态立体按钮 · 浅色", showBackground = true, widthDp = 390)
@Composable
private fun LiquidButton3DLightPreview() {
    NemoTheme(darkTheme = false) {
        LiquidButtonShowcaseContent()
    }
}

@Preview(name = "纯色液态立体按钮 · 深色", showBackground = true, widthDp = 390)
@Composable
private fun LiquidButton3DDarkPreview() {
    NemoTheme(darkTheme = true) {
        LiquidButtonShowcaseContent()
    }
}

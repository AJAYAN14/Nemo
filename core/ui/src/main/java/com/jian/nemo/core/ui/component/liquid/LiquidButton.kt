package com.jian.nemo.core.ui.component.liquid

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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

import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp.Companion.Hairline
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import com.jian.nemo.core.designsystem.theme.UiPalette
import com.jian.nemo.core.ui.modifier.softCardShadow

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
    var isStylusHovered by remember(enabled, enableStylusEnhancement) { mutableStateOf(false) }
    val hoverProgress by animateFloatAsState(
        targetValue = if (enabled && enableStylusEnhancement && isStylusHovered) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "liquidButtonStylusHover"
    )

    val interactiveHighlight = remember(isInteractiveEffective, animationScope) {
        if (isInteractiveEffective) {
            InteractiveHighlight(animationScope = animationScope)
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                if (interactiveHighlight != null) {
                    val width = size.width
                    val height = size.height

                    val progress = interactiveHighlight.pressProgress
                    val scale = lerp(1f, 1f + 4f.dp.toPx() / size.height, progress)

                    val maxOffset = size.minDimension
                    val initialDerivative = 0.05f
                    val offset = interactiveHighlight.offset
                    translationX = maxOffset * tanh(initialDerivative * offset.x / maxOffset)
                    translationY = maxOffset * tanh(initialDerivative * offset.y / maxOffset)

                    val maxDragScale = 4f.dp.toPx() / size.height
                    val offsetAngle = atan2(offset.y, offset.x)
                    scaleX =
                        scale +
                                maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension) *
                                (width / height).fastCoerceAtMost(1f)
                    scaleY =
                        scale +
                                maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension) *
                                (height / width).fastCoerceAtMost(1f)
                }
                val shouldClip = clipToShape || (interactiveHighlight != null && interactiveHighlight.pressProgress > 0f)
                clip = shouldClip
                if (shouldClip) {
                    this.shape = shape
                }
            }
            .then(
                if (elevation > 0.dp) {
                    if (useSoftShadow) {
                        Modifier.softCardShadow(borderRadius = 22.dp, isDark = isDarkTheme)
                    } else {
                        Modifier.shadow(elevation, shape)
                    }
                } else {
                    Modifier
                }
            )
            .then(
                if (shape != CircleShape && shape != RectangleShape) {
                    Modifier.vectorShapeSurface(
                        backgroundColor = backgroundColor,
                        border = border,
                        shape = shape
                    )
                } else {
                    Modifier
                        .then(
                            if (border != null) {
                                Modifier.vectorShapeBorder(border = border, shape = shape)
                            } else {
                                Modifier
                            }
                        )
                        .background(color = backgroundColor, shape = shape)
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
            .stylusButtonEnhancement(
                enabled = enabled && enableStylusEnhancement,
                onHoverChange = { isStylusHovered = it },
                onStylusTap = debouncedOnClick
            )
            .then(
                if (hoverProgress > 0f) {
                    Modifier.stylusHoverOverlay(shape = shape, hoverProgress = hoverProgress, isDarkTheme = isDarkTheme)
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = if (isInteractiveEffective) null else LocalIndication.current,
                role = null,
                onClick = debouncedOnClick
            ),
        contentAlignment = contentAlignment,
        content = {
            if (highlight) {
                Spacer(
                    modifier = Modifier
                        .matchParentSize()
                        .liquidHighlight(shape = shape)
                )
            }
            content()
        }
    )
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
        val slopToleranceSq = 48f * 48f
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

                    stylusDown.consume()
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
        modifier = modifier
            .height(48.dp)
            .padding(horizontal = 24.dp),
        backgroundColor = backgroundColor,
        shape = shape,
        highlight = highlight,
        isInteractive = isInteractive,
        contentAlignment = Alignment.Center
    ) {
        Row(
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
    private val cache = LruCache<BorderMaskKey, ImageBitmap>(32)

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
    private val cache = LruCache<FillMaskKey, ImageBitmap>(32)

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

/**
 * 纯色液态按钮物理内高光修饰符。
 *
 * 基于 Modifier.Node 架构构建，通过内裁切将纤细渐变描边约束于几何轮廓内部，
 * 采用加色混合模式（Plus）呈现清晰通透的顶部受光微弧。
 *
 * @param shape 轮廓几何形状。
 * @param strokeWidth 高光边缘描边宽度。
 * @param enabled 是否启用内高光。
 */
fun Modifier.liquidHighlight(
    shape: Shape,
    strokeWidth: Dp = 1.2.dp,
    enabled: Boolean = true
): Modifier = if (enabled) this then LiquidHighlightElement(shape, strokeWidth) else this

private data class LiquidHighlightElement(
    val shape: Shape,
    val strokeWidth: Dp
) : ModifierNodeElement<LiquidHighlightNode>() {

    override fun create(): LiquidHighlightNode = LiquidHighlightNode(shape, strokeWidth)

    override fun update(node: LiquidHighlightNode) {
        node.update(shape, strokeWidth)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "liquidHighlight"
        properties["shape"] = shape
        properties["strokeWidth"] = strokeWidth
    }
}

private class LiquidHighlightNode(
    var shape: Shape,
    var strokeWidth: Dp
) : Modifier.Node(), DrawModifierNode {

    private val edgeGradientBrush = Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = 0.25f),
        0.6f to Color.White.copy(alpha = 0.05f),
        1.0f to Color.Transparent
    )

    private var cachedOutline: Outline? = null
    private var cachedClipPath: Path? = null
    private var lastSize: Size = Size.Unspecified
    private var lastLayoutDirection: LayoutDirection? = null

    fun update(newShape: Shape, newStrokeWidth: Dp) {
        var needsInvalidate = false

        if (shape != newShape) {
            shape = newShape
            cachedOutline = null
            cachedClipPath = null
            needsInvalidate = true
        }

        if (strokeWidth != newStrokeWidth) {
            strokeWidth = newStrokeWidth
            needsInvalidate = true
        }

        if (needsInvalidate) {
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        if (cachedOutline == null || size != lastSize || layoutDirection != lastLayoutDirection) {
            cachedOutline = shape.createOutline(size, layoutDirection, this)

            cachedClipPath = when (val outline = cachedOutline!!) {
                is Outline.Generic -> outline.path
                is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
                is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
            }

            lastSize = size
            lastLayoutDirection = layoutDirection
        }

        val outline = cachedOutline!!
        val clipPath = cachedClipPath!!

        drawContent()

        clipPath(path = clipPath) {
            drawOutline(
                outline = outline,
                brush = edgeGradientBrush,
                style = Stroke(width = strokeWidth.toPx() * 2f),
                blendMode = BlendMode.Plus
            )
        }
    }
}

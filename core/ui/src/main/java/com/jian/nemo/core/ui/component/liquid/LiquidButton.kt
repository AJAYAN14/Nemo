package com.jian.nemo.core.ui.component.liquid

import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.UiPalette
import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.glass.core.LocalGlassColors
import com.jian.nemo.glass.core.defaultGlassColors
import com.jian.nemo.glass.engine.GlassEmphasis
import com.jian.nemo.glass.engine.GlassSurface
import com.jian.nemo.glass.engine.InteractiveHighlight
import com.jian.nemo.glass.engine.applyGlassDragScale
import com.jian.nemo.glass.engine.render.backdrops.rememberCanvasBackdrop
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule as NemoGlassCapsule

private fun Shape.toNemoGlassButtonShape(): Shape = when (this) {
    is Capsule -> NemoGlassCapsule()
    is RoundedRectangle -> ContinuousRoundedRectangle(this.cornerRadius)
    else -> this
}

private fun Shape.toConcentricInsetShape(insetDp: Dp): Shape = when (this) {
    is Capsule -> NemoGlassCapsule()
    is RoundedRectangle -> ContinuousRoundedRectangle((this.cornerRadius - insetDp).coerceAtLeast(0.dp))
    else -> this
}

/**
 * 通用液态按钮 (Unified Liquid Button)
 * 基于 [GlassSurface] 原生 GPU 渲染管线实现：实色按钮启用 Prominent 强调材质与全分辨率 SDF 抗锯齿，
 * 半透明按钮启用 Regular 淡染色材质，全透明按钮保留无底物理按压反馈，禁用态自动切换为中性灰 Regular 材质。
 *
 * @param onClick 点击事件回调。
 * @param modifier 外部布局修饰符。
 * @param backgroundColor 按钮容器底色（支持实色、半透明与完全透明）。
 * @param shape 按钮轮廓几何形状。
 * @param border 可选外描边样式（在形变层内同心绘制，与按压缩放同步）。
 * @param elevation 阴影高度参数（保留用于调用兼容）。
 * @param useSoftShadow 是否启用软弥散阴影（保留用于调用兼容）。
 * @param highlight 是否启用立体高光（保留用于调用兼容）。
 * @param isInteractive 是否启用物理形变与手势交互。
 * @param enableStylusEnhancement 是否启用电容笔轻点防滑移容差与悬停高亮反馈。
 * @param enabled 是否启用按钮交互。
 * @param clipToShape 是否按形状裁切子内容（保留用于调用兼容）。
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
    val colorScheme = MaterialTheme.colorScheme
    val isDarkTheme = colorScheme.background.luminance() < 0.5f
    val isInteractiveEffective = enabled && isInteractive
    val stylusHoverEffective = isInteractiveEffective && enableStylusEnhancement
    var isStylusHovered by remember(stylusHoverEffective) { mutableStateOf(false) }
    val hoverProgress by animateFloatAsState(
        targetValue = if (stylusHoverEffective && isStylusHovered) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "liquidButtonStylusHover"
    )
    val glassShape = remember(shape) { shape.toNemoGlassButtonShape() }
    val borderInsetShape = remember(shape, border?.width) {
        border?.let { shape.toConcentricInsetShape(it.width * 0.5f) }
    }
    val resolvedSurfaceColor = if (backgroundColor == Color.Unspecified) {
        colorScheme.primary
    } else {
        backgroundColor
    }
    val surfaceAlpha = resolvedSurfaceColor.alpha
    val hoverDarkMode = if (surfaceAlpha >= 0.25f) {
        resolvedSurfaceColor.luminance() <= 0.72f
    } else {
        isDarkTheme
    }

    val concentricBorderModifier = if (border != null && borderInsetShape != null) {
        Modifier.drawWithCache {
            val borderStrokeWidthPx = border.width.toPx().coerceAtLeast(0f)
            val borderHalfStroke = borderStrokeWidthPx / 2f
            val borderOutline = if (borderStrokeWidthPx > 0f) {
                val borderInsetSize = Size(
                    width = (size.width - borderStrokeWidthPx).coerceAtLeast(0f),
                    height = (size.height - borderStrokeWidthPx).coerceAtLeast(0f)
                )
                borderInsetShape.createOutline(borderInsetSize, layoutDirection, this)
            } else null
            val borderStroke = if (borderOutline != null) Stroke(width = borderStrokeWidthPx) else null
            onDrawWithContent {
                drawContent()
                if (borderOutline != null && borderStroke != null) {
                    translate(left = borderHalfStroke, top = borderHalfStroke) {
                        drawOutline(
                            outline = borderOutline,
                            brush = border.brush,
                            style = borderStroke
                        )
                    }
                }
            }
        }
    } else {
        Modifier
    }

    if (surfaceAlpha <= 0.001f && enabled) {
        val animationScope = rememberCoroutineScope()
        val interactiveHighlight = remember(animationScope) {
            InteractiveHighlight(animationScope = animationScope)
        }
        Box(
            modifier = modifier
                .graphicsLayer {
                    if (isInteractiveEffective) {
                        applyGlassDragScale(
                            pressProgress = interactiveHighlight.pressProgress,
                            offset = interactiveHighlight.offset,
                            nativeButtonLift = true,
                            allowPressOvershoot = false
                        )
                    }
                }
                .then(concentricBorderModifier)
                .then(
                    if (hoverProgress > 0f) {
                        Modifier.stylusHoverOverlay(
                            shape = glassShape,
                            hoverProgress = hoverProgress,
                            isDarkTheme = hoverDarkMode
                        )
                    } else {
                        Modifier
                    }
                )
                .stylusButtonEnhancement(
                    enabled = stylusHoverEffective,
                    onHoverChange = { isStylusHovered = stylusHoverEffective && it },
                    onStylusTap = debouncedOnClick
                )
                .then(
                    if (isInteractive) {
                        Modifier
                            .clickable(
                                enabled = true,
                                interactionSource = null,
                                indication = null,
                                role = Role.Button,
                                onClick = debouncedOnClick
                            )
                            .then(interactiveHighlight.gestureModifier)
                    } else {
                        Modifier.clickable(
                            enabled = true,
                            interactionSource = null,
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = debouncedOnClick
                        )
                    }
                ),
            contentAlignment = contentAlignment,
            content = content
        )
        return
    }

    val canvasBackdrop = rememberCanvasBackdrop(colorScheme.screenBackground)
    val currentGlassColors = LocalGlassColors.current
    val alignedGlassColors = remember(currentGlassColors, isDarkTheme, colorScheme.primary) {
        if (currentGlassColors.isDark == isDarkTheme) {
            currentGlassColors
        } else {
            defaultGlassColors(isDark = isDarkTheme, accent = colorScheme.primary)
        }
    }
    val disabledContentColor = colorScheme.onSurface.copy(alpha = 0.28f)
    val buttonGlassColors = remember(alignedGlassColors, enabled, disabledContentColor) {
        if (enabled) alignedGlassColors else alignedGlassColors.copy(content = disabledContentColor)
    }
    val effectiveEmphasis = when {
        !enabled -> GlassEmphasis.Regular
        surfaceAlpha >= 0.85f -> GlassEmphasis.Prominent
        else -> GlassEmphasis.Regular
    }
    val effectiveSurfaceColor = resolvedSurfaceColor.takeIf { enabled }

    CompositionLocalProvider(LocalGlassColors provides buttonGlassColors) {
        GlassSurface(
            modifier = modifier
                .stylusButtonEnhancement(
                    enabled = stylusHoverEffective,
                    onHoverChange = { isStylusHovered = stylusHoverEffective && it },
                    onStylusTap = debouncedOnClick
                ),
            backdrop = canvasBackdrop,
            shape = glassShape,
            navigationSurfaceColor = effectiveSurfaceColor,
            emphasis = effectiveEmphasis,
            enabled = enabled,
            sampleBackdrop = true,
            adaptiveColorScheme = false,
            onClick = if (isInteractive) debouncedOnClick else null,
            contentAlignment = contentAlignment
        ) {
            if (border != null || hoverProgress > 0f || !isInteractive) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(concentricBorderModifier)
                        .then(
                            if (hoverProgress > 0f) {
                                Modifier.stylusHoverOverlay(
                                    shape = glassShape,
                                    hoverProgress = hoverProgress,
                                    isDarkTheme = hoverDarkMode
                                )
                            } else {
                                Modifier
                            }
                        )
                        .then(
                            if (!isInteractive) {
                                Modifier.clickable(
                                    enabled = enabled,
                                    interactionSource = null,
                                    indication = LocalIndication.current,
                                    role = Role.Button,
                                    onClick = debouncedOnClick
                                )
                            } else {
                                Modifier
                            }
                        )
                )
            }
            content()
        }
    }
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

@Composable
private fun LiquidButtonShowcaseContent() {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorScheme.screenBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LiquidButton(
            onClick = {},
            backgroundColor = colorScheme.primary,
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
            backgroundColor = colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
            shape = Capsule(),
            elevation = 2.dp,
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = "次要操作",
                color = colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }

        LiquidButton(
            onClick = {},
            backgroundColor = UiPalette.BonusOrange.copy(alpha = if (isDark) 0.22f else 0.14f),
            shape = Capsule(),
            elevation = 0.dp,
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = "半透明强调",
                color = UiPalette.BonusOrange,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }

        LiquidButton(
            onClick = {},
            backgroundColor = colorScheme.primary,
            enabled = false,
            shape = Capsule(),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = "禁用状态",
                color = UiPalette.PureWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }

        LiquidButton(
            onClick = {},
            backgroundColor = colorScheme.primary,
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

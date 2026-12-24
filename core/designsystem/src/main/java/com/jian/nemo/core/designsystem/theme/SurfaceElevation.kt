package com.jian.nemo.core.designsystem.theme

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

/**
 * G2 连续曲率圆角阶梯定义
 */
object NemoCorner {
    val Xs: Dp = 4.dp
    val Sm: Dp = 8.dp
    val Md: Dp = 16.dp
    val Lg: Dp = 20.dp
    val Xl: Dp = 24.dp
    val ListGroup: Dp = 26.dp
    val Xxl: Dp = 28.dp
    val HeroCard: Dp = 32.dp
    val Alert: Dp = 34.dp

    val Card: Dp = Lg
    val Block: Dp = Md
    val Control: Dp = 14.dp
    val Compact: Dp = 12.dp

    fun heroCardShape(): Shape = RoundedRectangle(HeroCard)
    fun listGroupShape(): Shape = RoundedRectangle(ListGroup)
    fun cardShape(): Shape = RoundedRectangle(Card)
    fun blockShape(): Shape = RoundedRectangle(Block)
    fun controlShape(): Shape = RoundedRectangle(Control)
    fun compactShape(): Shape = RoundedRectangle(Compact)
    fun alertShape(): Shape = RoundedRectangle(Alert)
}

/**
 * 四级实色表面层级，暗色模式下逐级抬升不回退
 */
enum class NemoSurfaceLevel {
    Page,
    Card,
    Block,
    Inset;

    val next: NemoSurfaceLevel
        get() = when (this) {
            Page -> Card
            Card -> Block
            Block, Inset -> Inset
        }

    fun colorOf(colorScheme: ColorScheme): Color {
        val dark = colorScheme.surface.luminance() < 0.5f
        return when (this) {
            Page -> colorScheme.background
            Card -> colorScheme.surface
            Block -> if (dark) colorScheme.surfaceContainerHigh else colorScheme.background
            Inset -> colorScheme.surfaceContainerHighest
        }
    }

    companion object {
        fun floatingOf(colorScheme: ColorScheme): NemoSurfaceLevel =
            if (colorScheme.surface.luminance() < 0.5f) Block else Card
    }
}

/**
 * 实色表面多层柔和投影层级
 */
enum class NemoElevationLevel {
    None,
    E1,
    E2,
    /** 悬浮底栏两层柔和投影 */
    Dock,

    /** 弹出菜单与弹窗单层宽投影 */
    Menu,

    /** 滑块圆钮与小型指示器阴影 */
    Mark,
}

private data class ShadowLayerSpec(
    val alpha: Float,
    val offsetYDp: Float,
    val blurRadiusDp: Float,
    val spreadDp: Float = 0f,
)

/**
 * 将 CSS blur 像素值换算为 Skia BlurMaskFilter 半径：
 * CSS blur = 2 * sigma，Skia ConvertRadiusToSigma(r) = 0.57735 * r + 0.5
 */
private fun cssBlurToSkiaRadius(cssBlur: Float): Float =
    if (cssBlur <= 1f) 0f else ((cssBlur / 2f - 0.5f) / 0.57735f).coerceAtLeast(0.5f)

private val E1LightLayers = listOf(
    ShadowLayerSpec(alpha = 0x0D / 255f, offsetYDp = 0.5f, blurRadiusDp = cssBlurToSkiaRadius(1f)),
    ShadowLayerSpec(alpha = 0x0A / 255f, offsetYDp = 2f, blurRadiusDp = cssBlurToSkiaRadius(6f)),
    ShadowLayerSpec(alpha = 0x17 / 255f, offsetYDp = 12f, blurRadiusDp = cssBlurToSkiaRadius(32f), spreadDp = -6f),
)

private val E1DarkLayers = listOf(
    ShadowLayerSpec(alpha = 0x80 / 255f, offsetYDp = 1f, blurRadiusDp = cssBlurToSkiaRadius(2f)),
    ShadowLayerSpec(alpha = 0x8C / 255f, offsetYDp = 10f, blurRadiusDp = cssBlurToSkiaRadius(28f), spreadDp = -6f),
)

private val E2LightLayers = listOf(
    ShadowLayerSpec(alpha = 0x0F / 255f, offsetYDp = 1f, blurRadiusDp = cssBlurToSkiaRadius(3f)),
    ShadowLayerSpec(alpha = 0x14 / 255f, offsetYDp = 10f, blurRadiusDp = cssBlurToSkiaRadius(24f)),
    ShadowLayerSpec(alpha = 0x38 / 255f, offsetYDp = 32f, blurRadiusDp = cssBlurToSkiaRadius(64f), spreadDp = -12f),
)

private val E2DarkLayers = listOf(
    ShadowLayerSpec(alpha = 0x80 / 255f, offsetYDp = 2f, blurRadiusDp = cssBlurToSkiaRadius(6f)),
    ShadowLayerSpec(alpha = 0xB3 / 255f, offsetYDp = 32f, blurRadiusDp = cssBlurToSkiaRadius(64f), spreadDp = -12f),
)

private val DockLightLayers = listOf(
    ShadowLayerSpec(alpha = 0.08f, offsetYDp = 8f, blurRadiusDp = 24f),
    ShadowLayerSpec(alpha = 0.04f, offsetYDp = 1f, blurRadiusDp = 3f),
)

private val DockDarkLayers = listOf(
    ShadowLayerSpec(alpha = 0.24f, offsetYDp = 8f, blurRadiusDp = 24f),
    ShadowLayerSpec(alpha = 0.12f, offsetYDp = 1f, blurRadiusDp = 3f),
)

private val MenuLightLayers = listOf(
    ShadowLayerSpec(alpha = 0.118f, offsetYDp = 8f, blurRadiusDp = 29f),
)

private val MenuDarkLayers = listOf(
    ShadowLayerSpec(alpha = 0.118f * 1.5f, offsetYDp = 8f, blurRadiusDp = 29f),
)

private val MarkLightLayers = listOf(
    ShadowLayerSpec(alpha = 0x14 / 255f, offsetYDp = 1f, blurRadiusDp = cssBlurToSkiaRadius(2f)),
    ShadowLayerSpec(alpha = 0x24 / 255f, offsetYDp = 4f, blurRadiusDp = cssBlurToSkiaRadius(10f)),
)

private val MarkDarkLayers = listOf(
    ShadowLayerSpec(alpha = 0x36 / 255f, offsetYDp = 1f, blurRadiusDp = cssBlurToSkiaRadius(2f)),
    ShadowLayerSpec(alpha = 0x5C / 255f, offsetYDp = 4f, blurRadiusDp = cssBlurToSkiaRadius(10f)),
)

private fun Outline.toPath(): Path = when (this) {
    is Outline.Generic -> path
    is Outline.Rounded -> Path().apply { addRoundRect(roundRect) }
    is Outline.Rectangle -> Path().apply { addRect(rect) }
}

/**
 * 绘制多层高斯柔和投影，支持等距扩缩（spread）且不扭曲圆角曲率。
 */
fun Modifier.nemoSurfaceShadow(
    shape: Shape,
    level: NemoElevationLevel = NemoElevationLevel.E1,
    isDark: Boolean? = null,
    enabled: Boolean = true,
): Modifier = composed {
    if (!enabled || level == NemoElevationLevel.None) return@composed this
    val dark = isDark ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val layers = remember(level, dark) {
        when (level) {
            NemoElevationLevel.None -> emptyList()
            NemoElevationLevel.E1 -> if (dark) E1DarkLayers else E1LightLayers
            NemoElevationLevel.E2 -> if (dark) E2DarkLayers else E2LightLayers
            NemoElevationLevel.Dock -> if (dark) DockDarkLayers else DockLightLayers
            NemoElevationLevel.Menu -> if (dark) MenuDarkLayers else MenuLightLayers
            NemoElevationLevel.Mark -> if (dark) MarkDarkLayers else MarkLightLayers
        }
    }
    val paint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
        }
    }
    this.drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val basePath = shape.createOutline(size, layoutDirection, this).toPath().asAndroidPath()
        drawIntoCanvas { canvas ->
            val nativeCanvas = canvas.nativeCanvas
            layers.forEach { layer ->
                val dyPx = layer.offsetYDp * density
                val radiusPx = layer.blurRadiusDp * density
                val spreadPx = layer.spreadDp * density
                paint.color = Color.Black.copy(alpha = layer.alpha).toArgb()
                paint.maskFilter = if (radiusPx > 0.5f) {
                    BlurMaskFilter(radiusPx, BlurMaskFilter.Blur.NORMAL)
                } else {
                    null
                }
                val drawPath = if (spreadPx == 0f) {
                    basePath
                } else {
                    val inflatedSize = Size(
                        width = (size.width + spreadPx * 2f).coerceAtLeast(1f),
                        height = (size.height + spreadPx * 2f).coerceAtLeast(1f),
                    )
                    shape.createOutline(inflatedSize, layoutDirection, this@drawBehind)
                        .toPath()
                        .asAndroidPath()
                }
                nativeCanvas.save()
                nativeCanvas.translate(-spreadPx, dyPx - spreadPx)
                nativeCanvas.drawPath(drawPath, paint)
                nativeCanvas.restore()
            }
            paint.maskFilter = null
        }
    }
}

/**
 * 深浅色自适应轮廓线。
 */
fun Modifier.nemoSurfaceBorder(
    shape: Shape,
    width: Dp = 0.5.dp,
    lightAlpha: Float = 0.16f,
    darkAlpha: Float = 0.45f,
): Modifier = composed {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val borderColor = if (isDark) {
        colorScheme.outline.copy(alpha = darkAlpha)
    } else {
        colorScheme.outline.copy(alpha = lightAlpha)
    }
    this.border(width = width, color = borderColor, shape = shape)
}

private const val ELASTIC_PRESS_GROWTH_RATIO = 0.25f
private const val ELASTIC_LIFT_SNAP = 0.975f
private const val ELASTIC_PULL_LIMIT = 7f / 32f
private const val ELASTIC_PULL_STRETCH = 0.5f
private val ElasticTrackStiffness = (2.0 * PI / 0.120).let { (it * it).toFloat() }

private fun elasticRubberBand(overshoot: Float, limit: Float): Float {
    if (limit <= 0f || overshoot == 0f) return 0f
    val pull = 1f - 1f / (abs(overshoot) * 0.55f / limit + 1f)
    return limit * pull * sign(overshoot)
}

/**
 * 弹性按压形变修饰符：
 * - 按下缩放增益：growth = min(0.25, maxGrowthDp / longestSideDp)
 * - 弹簧参数：stiffness = 311, dampingRatio = 0.593；拖拽跟随弹簧：duration = 120ms, bounce = 0
 * - 轻点保护：松手时若膨胀未达到 0.975，先完成抬起再回弹
 * - 拖拽橡皮筋跟随：限制在最短边 7/32 内，并施加 0.5 轴向拉伸
 */
fun Modifier.nemoElasticPress(
    enabled: Boolean = true,
    maxGrowthDp: Dp = 16.dp,
): Modifier = composed {
    if (!enabled) return@composed this
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val lift = remember { Animatable(0f) }
    val pullX = remember { Animatable(0f) }
    val pullY = remember { Animatable(0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val pressSpring = remember {
        spring<Float>(dampingRatio = 0.593f, stiffness = 311f)
    }
    val trackSpring = remember {
        spring<Float>(dampingRatio = 1f, stiffness = ElasticTrackStiffness)
    }

    val widthPx = boxSize.width.toFloat().coerceAtLeast(1f)
    val heightPx = boxSize.height.toFloat().coerceAtLeast(1f)
    val longestSideDp = with(density) { max(widthPx, heightPx).toDp().value }.coerceAtLeast(1f)
    val growth = min(ELASTIC_PRESS_GROWTH_RATIO, maxGrowthDp.value / longestSideDp)
    val swell = 1f + growth * lift.value
    val scaleXVal = swell * (1f + abs(pullX.value) / widthPx * ELASTIC_PULL_STRETCH)
    val scaleYVal = swell * (1f + abs(pullY.value) / heightPx * ELASTIC_PULL_STRETCH)

    this
        .onSizeChanged { boxSize = it }
        .graphicsLayer {
            scaleX = scaleXVal
            scaleY = scaleYVal
            translationX = pullX.value
            translationY = pullY.value
        }
        .pointerInput(enabled) {
            awaitPointerEventScope {
                var activePointerId: Long? = null
                var origin = Offset.Zero
                var releaseJob: Job? = null

                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (activePointerId == null) {
                        val down = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                            ?: continue
                        activePointerId = down.id.value
                        origin = down.position
                        releaseJob?.cancel()
                        scope.launch { lift.animateTo(1f, pressSpring) }
                    } else {
                        val change = event.changes.firstOrNull { it.id.value == activePointerId }
                            ?: continue
                        if (change.pressed) {
                            val shortest = min(size.width, size.height).toFloat()
                            val limit = shortest * ELASTIC_PULL_LIMIT
                            val delta = change.position - origin
                            val tx = elasticRubberBand(delta.x, limit)
                            val ty = elasticRubberBand(delta.y, limit)
                            scope.launch { pullX.animateTo(tx, trackSpring) }
                            scope.launch { pullY.animateTo(ty, trackSpring) }
                        } else {
                            activePointerId = null
                            scope.launch { pullX.animateTo(0f, pressSpring) }
                            scope.launch { pullY.animateTo(0f, pressSpring) }
                            releaseJob?.cancel()
                            releaseJob = scope.launch {
                                if (lift.value < ELASTIC_LIFT_SNAP) {
                                    lift.animateTo(1f, pressSpring)
                                }
                                lift.animateTo(0f, pressSpring)
                            }
                        }
                    }
                }
            }
        }
}

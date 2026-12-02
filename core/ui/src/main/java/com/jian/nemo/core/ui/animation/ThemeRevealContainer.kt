package com.jian.nemo.core.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.hypot

/**
 * 主题圆形扩散揭露动画控制器
 */
@Stable
class ThemeRevealController internal constructor(
    private val graphicsLayer: GraphicsLayer,
    private val scope: CoroutineScope
) {
    internal var overlayBitmap by mutableStateOf<ImageBitmap?>(null)
    internal var revealOrigin by mutableStateOf<Offset?>(null)
    internal var containerSize by mutableStateOf(IntSize.Zero)
    private var isAnimating by mutableStateOf(false)

    /**
     * 捕获当前主题画面快照并触发圆形扩散揭露动画
     *
     * @param origin 扩散起点（根坐标系坐标），传 null 时默认从屏幕中心扩散
     * @param onSwitchTheme 实际执行主题状态切换的回调
     */
    fun triggerReveal(
        origin: Offset? = null,
        onSwitchTheme: () -> Unit
    ) {
        if (isAnimating || containerSize == IntSize.Zero) {
            onSwitchTheme()
            return
        }
        isAnimating = true
        scope.launch {
            try {
                val snapshot = graphicsLayer.toImageBitmap()
                revealOrigin = origin ?: Offset(
                    x = containerSize.width / 2f,
                    y = containerSize.height / 2f
                )
                overlayBitmap = snapshot
                onSwitchTheme()
            } catch (_: Throwable) {
                overlayBitmap = null
                isAnimating = false
                onSwitchTheme()
            }
        }
    }

    internal fun onAnimationFinished() {
        overlayBitmap = null
        revealOrigin = null
        isAnimating = false
    }
}

val LocalThemeRevealController = compositionLocalOf<ThemeRevealController?> { null }

/**
 * 为全局主题切换提供圆形扩散揭露动画（Circular Reveal）的根容器
 */
@Composable
fun ThemeRevealContainer(
    modifier: Modifier = Modifier,
    durationMillis: Int = 450,
    content: @Composable () -> Unit
) {
    val graphicsLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val controller = remember(graphicsLayer, scope) {
        ThemeRevealController(graphicsLayer = graphicsLayer, scope = scope)
    }

    val radiusAnimatable = remember { Animatable(0f) }
    val activeBitmap = controller.overlayBitmap

    LaunchedEffect(activeBitmap) {
        if (activeBitmap != null) {
            val size = controller.containerSize
            val origin = controller.revealOrigin ?: Offset(size.width / 2f, size.height / 2f)
            val maxRadius = maxOf(
                hypot(origin.x, origin.y),
                hypot(size.width - origin.x, origin.y),
                hypot(origin.x, size.height - origin.y),
                hypot(size.width - origin.x, size.height - origin.y)
            )
            radiusAnimatable.snapTo(0f)
            radiusAnimatable.animateTo(
                targetValue = maxRadius,
                animationSpec = tween(
                    durationMillis = durationMillis,
                    easing = FastOutSlowInEasing
                )
            )
            controller.onAnimationFinished()
        }
    }

    CompositionLocalProvider(LocalThemeRevealController provides controller) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { controller.containerSize = it }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    }
            ) {
                content()
            }

            if (activeBitmap != null) {
                val origin = controller.revealOrigin ?: Offset(
                    controller.containerSize.width / 2f,
                    controller.containerSize.height / 2f
                )
                val currentRadius = radiusAnimatable.value

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val circlePath = Path().apply {
                        addOval(Rect(center = origin, radius = currentRadius))
                    }
                    clipPath(path = circlePath, clipOp = ClipOp.Difference) {
                        drawImage(activeBitmap)
                    }
                }
            }
        }
    }
}

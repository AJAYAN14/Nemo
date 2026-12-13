package com.jian.nemo.core.ui.animation

import android.content.Context
import android.provider.Settings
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot

/**
 * 主题圆形扩散揭露动画控制器
 */
@Stable
class ThemeRevealController internal constructor(
    private val graphicsLayer: GraphicsLayer,
    private val scope: CoroutineScope,
    private val isAnimatorEnabled: () -> Boolean,
    private val currentIsDarkTheme: () -> Boolean
) {
    internal var isCapturing by mutableStateOf(false)
    internal var overlayBitmap by mutableStateOf<ImageBitmap?>(null)
    internal var revealOrigin by mutableStateOf<Offset?>(null)
    internal var containerSize by mutableStateOf(IntSize.Zero)
    internal var pendingThemeChangeFrom by mutableStateOf<Boolean?>(null)
    internal var revealToken by mutableIntStateOf(0)

    private val isBusy: Boolean
        get() = isCapturing || overlayBitmap != null

    /**
     * 按需捕获当前画面单帧快照并触发圆形扩散揭露动画
     *
     * @param origin 扩散起点（根坐标系坐标），传 null 时默认从屏幕中心扩散
     * @param onSwitchTheme 实际执行主题状态切换的回调
     */
    fun triggerReveal(
        origin: Offset? = null,
        onSwitchTheme: () -> Unit
    ) {
        if (!isAnimatorEnabled() || isBusy || containerSize == IntSize.Zero) {
            onSwitchTheme()
            return
        }

        isCapturing = true
        scope.launch {
            try {
                // 等待下一帧执行 drawWithContent 中的按需录制完成
                withFrameNanos { }
                withFrameNanos { }
                val snapshot = graphicsLayer.toImageBitmap()
                revealOrigin = origin ?: Offset(
                    x = containerSize.width / 2f,
                    y = containerSize.height / 2f
                )
                pendingThemeChangeFrom = currentIsDarkTheme()
                overlayBitmap = snapshot
                revealToken++
                isCapturing = false
                onSwitchTheme()
            } catch (e: CancellationException) {
                reset()
                throw e
            } catch (_: Throwable) {
                reset()
                onSwitchTheme()
            }
        }
    }

    internal fun onAnimationFinished() {
        reset()
    }

    private fun reset() {
        isCapturing = false
        overlayBitmap = null
        revealOrigin = null
        pendingThemeChangeFrom = null
    }
}

val LocalThemeRevealController = compositionLocalOf<ThemeRevealController?> { null }

/**
 * 为全局主题切换提供圆形扩散揭露动画（Circular Reveal）的根容器
 */
@Composable
fun ThemeRevealContainer(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    durationMillis: Int = 450,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val graphicsLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val currentIsDarkThemeState = rememberUpdatedState(isDarkTheme)
    val controller = remember(graphicsLayer, scope, context) {
        ThemeRevealController(
            graphicsLayer = graphicsLayer,
            scope = scope,
            isAnimatorEnabled = { isSystemAnimatorEnabled(context) },
            currentIsDarkTheme = { currentIsDarkThemeState.value }
        )
    }

    val radiusAnimatable = remember { Animatable(0f) }

    LaunchedEffect(controller.revealToken) {
        val activeBitmap = controller.overlayBitmap ?: return@LaunchedEffect
        try {
            radiusAnimatable.snapTo(0f)
            val expectedFrom = controller.pendingThemeChangeFrom
            if (expectedFrom != null) {
                withTimeoutOrNull(350L) {
                    snapshotFlow { currentIsDarkThemeState.value }
                        .first { it != expectedFrom }
                }
                // 等待新主题完成首帧布局与绘制后再开始挖洞扩散
                withFrameNanos { }
                withFrameNanos { }
            }

            val size = controller.containerSize
            if (size.width != activeBitmap.width || size.height != activeBitmap.height) {
                return@LaunchedEffect
            }

            val origin = controller.revealOrigin ?: Offset(size.width / 2f, size.height / 2f)
            val maxRadius = maxOf(
                hypot(origin.x, origin.y),
                hypot(size.width - origin.x, origin.y),
                hypot(origin.x, size.height - origin.y),
                hypot(size.width - origin.x, size.height - origin.y)
            )
            radiusAnimatable.animateTo(
                targetValue = maxRadius,
                animationSpec = tween(
                    durationMillis = durationMillis,
                    easing = FastOutSlowInEasing
                )
            )
        } finally {
            controller.onAnimationFinished()
        }
    }

    CompositionLocalProvider(LocalThemeRevealController provides controller) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { newSize ->
                    controller.containerSize = newSize
                    val activeBitmap = controller.overlayBitmap
                    if (activeBitmap != null &&
                        (newSize.width != activeBitmap.width || newSize.height != activeBitmap.height)
                    ) {
                        controller.onAnimationFinished()
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        if (controller.isCapturing) {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        } else {
                            drawContent()
                        }
                    }
            ) {
                content()
            }

            val activeBitmap = controller.overlayBitmap
            if (activeBitmap != null) {
                val revealPath = remember { Path() }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent().changes.forEach { it.consume() }
                                }
                            }
                        }
                ) {
                    val currentRadius = radiusAnimatable.value
                    if (currentRadius > 0f) {
                        val origin = controller.revealOrigin ?: Offset(
                            size.width / 2f,
                            size.height / 2f
                        )
                        revealPath.rewind()
                        revealPath.addOval(Rect(center = origin, radius = currentRadius))
                        clipPath(path = revealPath, clipOp = ClipOp.Difference) {
                            drawImage(activeBitmap)
                        }
                    } else {
                        drawImage(activeBitmap)
                    }
                }
            }
        }
    }
}

private fun isSystemAnimatorEnabled(context: Context): Boolean {
    return try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    } catch (_: Throwable) {
        true
    }
}

package com.jian.nemo.core.ui.animation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val MAX_UNDERLYING_DIM_ALPHA = 0.12f
private const val PARALLAX_EXIT_FRACTION = 0.30f

/**
 * 二级子界面卡片转场容器：
 * - 转场期间附加圆角与立体阴影，就位后切回无裁剪矩形；
 * - 当作为底层页面向左视差退场/复位时，按位移进度实时叠加柔和压暗遮罩。
 */
@Composable
fun AnimatedVisibilityScope.SubScreenContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    elevation: Dp = 10.dp,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    content: @Composable BoxScope.() -> Unit
) {
    val cardShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val rootOffsetXState = remember { mutableFloatStateOf(0f) }
    val containerWidthState = remember { mutableFloatStateOf(0f) }

    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onPlaced { coordinates ->
                    rootOffsetXState.floatValue = coordinates.positionInRoot().x
                    containerWidthState.floatValue = coordinates.size.width.toFloat()
                }
                .graphicsLayer {
                    val isTransitioning = transition.currentState != transition.targetState
                    if (isTransitioning) {
                        this.shadowElevation = elevation.toPx()
                        this.shape = cardShape
                        this.clip = true
                    } else {
                        this.shadowElevation = 0f
                        this.shape = RectangleShape
                        this.clip = false
                    }
                }
                .then(
                    if (backgroundColor != Color.Transparent) {
                        Modifier.background(backgroundColor)
                    } else {
                        Modifier
                    }
                )
                .drawWithContent {
                    drawContent()
                    val isTransitioning = transition.currentState != transition.targetState
                    val offsetX = rootOffsetXState.floatValue
                    val width = containerWidthState.floatValue
                    if (isTransitioning && offsetX < -0.5f && width > 0f) {
                        val progress = (-offsetX / (width * PARALLAX_EXIT_FRACTION)).coerceIn(0f, 1f)
                        val dimAlpha = progress * MAX_UNDERLYING_DIM_ALPHA
                        if (dimAlpha > 0.001f) {
                            drawRect(Color.Black.copy(alpha = dimAlpha))
                        }
                    }
                },
            content = content
        )
    }
}

/**
 * 提供全局装饰性循环动画暂停状态，用于底部导航交互等高优先级手势期间减少无关后台重绘。
 */
val LocalDecorativeAnimationsPaused = staticCompositionLocalOf<State<Boolean>?> { null }

/**
 * 感知当前页面的转场就位状态：
 * 仅在页面完全滑入就位且处于静止展示态时返回 true，
 * 在推入与退出动画执行期间瞬时返回 false。
 */
@Composable
fun rememberIsTransitionSettled(): Boolean {
    val navScope = LocalNavAnimatedVisibilityScope.current ?: return true
    return navScope.transition.currentState == navScope.transition.targetState
}

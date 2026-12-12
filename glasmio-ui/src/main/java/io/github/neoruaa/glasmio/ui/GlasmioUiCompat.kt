package io.github.neoruaa.glasmio.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import io.github.neoruaa.glasmio.glass.NativeControlLensStyle

internal val MenuItemIconSize = 20.dp

object GlasmioTabBarDefaults {
    val Height = 44.dp
    val ContentPadding = 4.dp
    val IndicatorHeight = 36.dp
    val ActionWidth = 54.dp
}

internal interface IosSheetMaterialContext

internal val LocalIosSheetMaterialContext = compositionLocalOf<IosSheetMaterialContext?> { null }
internal val LocalGlasmioSidebarPressReset = staticCompositionLocalOf<Any?> { null }

internal fun Modifier.nativeControlLensGeometry(
    style: NativeControlLensStyle,
    horizontalProgress: () -> Float,
    verticalProgress: () -> Float = horizontalProgress,
): Modifier = layout { measurable, constraints ->
    val restingWidth = constraints.maxWidth
    val restingHeight = constraints.maxHeight
    val horizontal = horizontalProgress()
    val vertical = verticalProgress()
    val width = when (style) {
        NativeControlLensStyle.SwitchThumb -> restingWidth * (1f + (58f / 37f - 1f) * horizontal)
        NativeControlLensStyle.SliderThumb -> restingWidth * (1f + .55f * horizontal)
        NativeControlLensStyle.SegmentedIndicator -> restingWidth + 24.dp.toPx() * horizontal
        NativeControlLensStyle.TabBarIndicator -> restingWidth + 16.dp.toPx() * horizontal
    }.fastRoundToInt().coerceAtLeast(1)
    val height = when (style) {
        NativeControlLensStyle.SwitchThumb -> restingHeight * (1f + (38.333333f / 24f - 1f) * vertical)
        NativeControlLensStyle.SliderThumb -> restingHeight * (1f + .55f * vertical)
        NativeControlLensStyle.SegmentedIndicator,
        NativeControlLensStyle.TabBarIndicator -> restingHeight + 16.dp.toPx() * vertical
    }.fastRoundToInt().coerceAtLeast(1)
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(restingWidth, restingHeight) {
        placeable.place((restingWidth - width) / 2, (restingHeight - height) / 2)
    }
}

@Composable
internal fun Modifier.colorFilterCompat(
    colorFilterProvider: () -> ColorFilter?,
    alphaProvider: (() -> Float)? = null,
): Modifier {
    val layer = rememberGraphicsLayer()
    return drawWithContent {
        val filter = colorFilterProvider()
        val alpha = alphaProvider?.invoke()?.coerceIn(0f, 1f) ?: 1f
        if (filter != null || alpha < 1f) {
            layer.colorFilter = filter
            layer.alpha = alpha
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        } else {
            drawContent()
        }
    }
}

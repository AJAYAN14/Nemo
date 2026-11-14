package com.jian.nemo.core.designsystem.shape

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.kyant.backdrop.shape.RoundedRectangularShape as BackdropRoundedRectangularShape

@Immutable
sealed interface RoundedRectangularShape : BackdropRoundedRectangularShape {

    val style: RoundedCornerStyle?
        get() = null

    override fun corners(size: Size, layoutDirection: LayoutDirection, density: Density): Corners

    fun copy(style: RoundedCornerStyle): RoundedRectangularShape

    data class Corners(
        override val topLeft: Float,
        override val topRight: Float,
        override val bottomRight: Float,
        override val bottomLeft: Float
    ) : BackdropRoundedRectangularShape.Corners
}

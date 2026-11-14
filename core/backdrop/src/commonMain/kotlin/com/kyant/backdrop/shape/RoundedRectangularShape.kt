package com.kyant.backdrop.shape

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

@Immutable
interface RoundedRectangularShape : Shape {

    fun corners(size: Size, layoutDirection: LayoutDirection, density: Density): Corners

    interface Corners {
        val topLeft: Float
        val topRight: Float
        val bottomRight: Float
        val bottomLeft: Float
    }

    data class DefaultCorners(
        override val topLeft: Float,
        override val topRight: Float,
        override val bottomRight: Float,
        override val bottomLeft: Float
    ) : Corners
}

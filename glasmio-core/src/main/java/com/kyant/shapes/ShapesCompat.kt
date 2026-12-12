package com.kyant.shapes

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.fastCoerceIn

enum class RoundedCornerStyle {
    Circular,
    Continuous,
}

@Immutable
interface RoundedRectangularShape : Shape {
    val style: RoundedCornerStyle?
        get() = null

    fun corners(size: Size, layoutDirection: LayoutDirection, density: Density): Corners

    data class Corners(
        val topLeft: Float,
        val topRight: Float,
        val bottomRight: Float,
        val bottomLeft: Float,
    )
}

@Immutable
class Capsule(
    override val style: RoundedCornerStyle = RoundedCornerStyle.Continuous,
) : RoundedRectangularShape {

    override fun corners(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): RoundedRectangularShape.Corners {
        val radius = size.minDimension * 0.5f
        return RoundedRectangularShape.Corners(radius, radius, radius, radius)
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radius = size.minDimension * 0.5f
        return continuousRoundedRectOutline(size, radius, radius, radius, radius, style)
    }

    override fun equals(other: Any?): Boolean = other is Capsule && style == other.style
    override fun hashCode(): Int = style.hashCode()
    override fun toString(): String = "Capsule(style=$style)"
}

internal fun continuousRoundedRectOutline(
    size: Size,
    topLeft: Float,
    topRight: Float,
    bottomRight: Float,
    bottomLeft: Float,
    style: RoundedCornerStyle = RoundedCornerStyle.Continuous,
): Outline {
    val width = size.width
    val height = size.height
    val maxRadius = size.minDimension * 0.5f
    val tl = topLeft.fastCoerceIn(0f, maxRadius)
    val tr = topRight.fastCoerceIn(0f, maxRadius)
    val br = bottomRight.fastCoerceIn(0f, maxRadius)
    val bl = bottomLeft.fastCoerceIn(0f, maxRadius)
    return when {
        tl == 0f && tr == 0f && br == 0f && bl == 0f -> {
            Outline.Rectangle(Rect(0f, 0f, width, height))
        }
        style == RoundedCornerStyle.Circular ||
            (width == height && tl >= maxRadius && tr >= maxRadius && br >= maxRadius && bl >= maxRadius) -> {
            Outline.Rounded(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = width,
                    bottom = height,
                    topLeftCornerRadius = CornerRadius(tl),
                    topRightCornerRadius = CornerRadius(tr),
                    bottomRightCornerRadius = CornerRadius(br),
                    bottomLeftCornerRadius = CornerRadius(bl),
                ),
            )
        }
        else -> Outline.Generic(continuousPath(size, tl, tr, br, bl))
    }
}

private fun continuousPath(
    size: Size,
    topLeft: Float,
    topRight: Float,
    bottomRight: Float,
    bottomLeft: Float,
): Path {
    val width = size.width
    val height = size.height
    val path = Path()
    val cornerBuilder = ContinuousCurvatureRoundedRectangleCornerBuilder.Default
    val w = width.toDouble()
    val h = height.toDouble()

    if (topLeft > 0f) {
        val r = topLeft.toDouble()
        val tW = ((width * 0.5 - r) / r).fastCoerceIn(0.0, 1.0)
        val tH = ((height * 0.5 - r) / r).fastCoerceIn(0.0, 1.0)
        val p = cornerBuilder.getCornerBezierPoints(tW, tH)
        if (p.size >= 20) {
            path.moveTo((topLeft - p[18] * r).toFloat(), (topLeft - r + p[19] * r).toFloat())
            path.cubicTo(
                (topLeft - p[16] * r).toFloat(), (topLeft - r + p[17] * r).toFloat(),
                (topLeft - p[14] * r).toFloat(), (topLeft - r + p[15] * r).toFloat(),
                (topLeft - p[12] * r).toFloat(), (topLeft - r + p[13] * r).toFloat(),
            )
            path.cubicTo(
                (topLeft - p[10] * r).toFloat(), (topLeft - r + p[11] * r).toFloat(),
                (topLeft - p[8] * r).toFloat(), (topLeft - r + p[9] * r).toFloat(),
                (topLeft - p[6] * r).toFloat(), (topLeft - r + p[7] * r).toFloat(),
            )
            path.cubicTo(
                (topLeft - p[4] * r).toFloat(), (topLeft - r + p[5] * r).toFloat(),
                (topLeft - p[2] * r).toFloat(), (topLeft - r + p[3] * r).toFloat(),
                (topLeft - p[0] * r).toFloat(), (topLeft - r + p[1] * r).toFloat(),
            )
        } else {
            path.moveTo(0f, topLeft)
        }
    } else {
        path.moveTo(0f, 0f)
    }

    if (topRight > 0f) {
        val r = topRight.toDouble()
        val tW = ((width * 0.5 - r) / r).fastCoerceIn(0.0, 1.0)
        val tH = ((height * 0.5 - r) / r).fastCoerceIn(0.0, 1.0)
        val p = cornerBuilder.getCornerBezierPoints(tW, tH)
        if (p.size >= 20) {
            val x = w - r
            val y = 0.0
            path.lineTo((x + p[0] * r).toFloat(), (y + p[1] * r).toFloat())
            path.cubicTo(
                (x + p[2] * r).toFloat(), (y + p[3] * r).toFloat(),
                (x + p[4] * r).toFloat(), (y + p[5] * r).toFloat(),
                (x + p[6] * r).toFloat(), (y + p[7] * r).toFloat(),
            )
            path.cubicTo(
                (x + p[8] * r).toFloat(), (y + p[9] * r).toFloat(),
                (x + p[10] * r).toFloat(), (y + p[11] * r).toFloat(),
                (x + p[12] * r).toFloat(), (y + p[13] * r).toFloat(),
            )
            path.cubicTo(
                (x + p[14] * r).toFloat(), (y + p[15] * r).toFloat(),
                (x + p[16] * r).toFloat(), (y + p[17] * r).toFloat(),
                (x + p[18] * r).toFloat(), (y + p[19] * r).toFloat(),
            )
        } else {
            path.lineTo(width - topRight, 0f)
        }
    } else {
        path.lineTo(width, 0f)
    }

    if (bottomRight > 0f) {
        val r = bottomRight.toDouble()
        val tW = ((width * 0.5 - r) / r).fastCoerceIn(0.0, 1.0)
        val tH = ((height * 0.5 - r) / r).fastCoerceIn(0.0, 1.0)
        val p = cornerBuilder.getCornerBezierPoints(tW, tH)
        if (p.size >= 20) {
            val x = w - r
            val y = h
            path.lineTo((x + p[18] * r).toFloat(), (y - p[19] * r).toFloat())
            path.cubicTo(
                (x + p[16] * r).toFloat(), (y - p[17] * r).toFloat(),
                (x + p[14] * r).toFloat(), (y - p[15] * r).toFloat(),
                (x + p[12] * r).toFloat(), (y - p[13] * r).toFloat(),
            )
            path.cubicTo(
                (x + p[10] * r).toFloat(), (y - p[11] * r).toFloat(),
                (x + p[8] * r).toFloat(), (y - p[9] * r).toFloat(),
                (x + p[6] * r).toFloat(), (y - p[7] * r).toFloat(),
            )
            path.cubicTo(
                (x + p[4] * r).toFloat(), (y - p[5] * r).toFloat(),
                (x + p[2] * r).toFloat(), (y - p[3] * r).toFloat(),
                (x + p[0] * r).toFloat(), (y - p[1] * r).toFloat(),
            )
        } else {
            path.lineTo(width, height - bottomRight)
        }
    } else {
        path.lineTo(width, height)
    }

    if (bottomLeft > 0f) {
        val r = bottomLeft.toDouble()
        val tW = ((width * 0.5 - r) / r).fastCoerceIn(0.0, 1.0)
        val tH = ((height * 0.5 - r) / r).fastCoerceIn(0.0, 1.0)
        val p = cornerBuilder.getCornerBezierPoints(tW, tH)
        if (p.size >= 20) {
            val x = r
            val y = h
            path.lineTo((x - p[0] * r).toFloat(), (y - p[1] * r).toFloat())
            path.cubicTo(
                (x - p[2] * r).toFloat(), (y - p[3] * r).toFloat(),
                (x - p[4] * r).toFloat(), (y - p[5] * r).toFloat(),
                (x - p[6] * r).toFloat(), (y - p[7] * r).toFloat(),
            )
            path.cubicTo(
                (x - p[8] * r).toFloat(), (y - p[9] * r).toFloat(),
                (x - p[10] * r).toFloat(), (y - p[11] * r).toFloat(),
                (x - p[12] * r).toFloat(), (y - p[13] * r).toFloat(),
            )
            path.cubicTo(
                (x - p[14] * r).toFloat(), (y - p[15] * r).toFloat(),
                (x - p[16] * r).toFloat(), (y - p[17] * r).toFloat(),
                (x - p[18] * r).toFloat(), (y - p[19] * r).toFloat(),
            )
        } else {
            path.lineTo(bottomLeft, height)
        }
    } else {
        path.lineTo(0f, height)
    }

    path.close()
    return path
}

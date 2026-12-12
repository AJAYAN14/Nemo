package com.kyant.capsule

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathSegment as ComposePathSegment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.capsule.core.Point
import com.kyant.capsule.path.PathSegment
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.continuousRoundedRectOutline

enum class Continuity {
    Default,
    G1;

    fun createRoundedRectanglePathSegments(
        width: Double,
        height: Double,
        topLeft: Double,
        topRight: Double,
        bottomRight: Double,
        bottomLeft: Double,
    ): List<PathSegment> {
        val style = if (this == Default) RoundedCornerStyle.Continuous else RoundedCornerStyle.Circular
        val outline = continuousRoundedRectOutline(
            size = Size(width.toFloat(), height.toFloat()),
            topLeft = topLeft.toFloat(),
            topRight = topRight.toFloat(),
            bottomRight = bottomRight.toFloat(),
            bottomLeft = bottomLeft.toFloat(),
            style = style,
        )
        val path = when (outline) {
            is Outline.Generic -> outline.path
            is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
            is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
        }
        val iterator = path.iterator()
        val points = FloatArray(8)
        return buildList {
            fun pt(i: Int) = Point(points[i].toDouble(), points[i + 1].toDouble())
            var contourStart = Point.Zero
            var current = Point.Zero
            while (iterator.hasNext()) {
                when (iterator.next(points)) {
                    ComposePathSegment.Type.Move -> {
                        contourStart = pt(0)
                        current = contourStart
                    }
                    ComposePathSegment.Type.Line -> {
                        val next = pt(2)
                        add(PathSegment.Line(pt(0), next))
                        current = next
                    }
                    ComposePathSegment.Type.Cubic -> {
                        val next = pt(6)
                        add(PathSegment.Cubic(pt(0), pt(2), pt(4), next))
                        current = next
                    }
                    ComposePathSegment.Type.Close -> {
                        if (current != contourStart) {
                            add(PathSegment.Line(current, contourStart))
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}

@Immutable
class ContinuousRoundedRectangle(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
    val continuity: Continuity = Continuity.Default,
) : CornerBasedShape(topStart, topEnd, bottomEnd, bottomStart) {

    constructor(
        size: CornerSize,
        continuity: Continuity = Continuity.Default,
    ) : this(size, size, size, size, continuity)

    constructor(
        size: Dp,
        continuity: Continuity = Continuity.Default,
    ) : this(CornerSize(size), continuity)

    constructor(
        percent: Int,
        continuity: Continuity = Continuity.Default,
    ) : this(CornerSize(percent), continuity)

    constructor(
        topStart: Dp = 0.dp,
        topEnd: Dp = 0.dp,
        bottomEnd: Dp = 0.dp,
        bottomStart: Dp = 0.dp,
        continuity: Continuity = Continuity.Default,
    ) : this(
        CornerSize(topStart),
        CornerSize(topEnd),
        CornerSize(bottomEnd),
        CornerSize(bottomStart),
        continuity,
    )

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        val ltr = layoutDirection == LayoutDirection.Ltr
        val tl = if (ltr) topStart else topEnd
        val tr = if (ltr) topEnd else topStart
        val br = if (ltr) bottomEnd else bottomStart
        val bl = if (ltr) bottomStart else bottomEnd
        val style = if (continuity == Continuity.Default) {
            RoundedCornerStyle.Continuous
        } else {
            RoundedCornerStyle.Circular
        }
        return continuousRoundedRectOutline(size, tl, tr, br, bl, style)
    }

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ): ContinuousRoundedRectangle = ContinuousRoundedRectangle(
        topStart = topStart,
        topEnd = topEnd,
        bottomEnd = bottomEnd,
        bottomStart = bottomStart,
        continuity = continuity,
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ContinuousRoundedRectangle) return false
        return topStart == other.topStart &&
            topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd &&
            bottomStart == other.bottomStart &&
            continuity == other.continuity
    }

    override fun hashCode(): Int {
        var result = topStart.hashCode()
        result = 31 * result + topEnd.hashCode()
        result = 31 * result + bottomEnd.hashCode()
        result = 31 * result + bottomStart.hashCode()
        result = 31 * result + continuity.hashCode()
        return result
    }
}

package com.kyant.capsule.path

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import com.kyant.capsule.core.Point
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

sealed interface PathSegment {
    val from: Point
    val to: Point

    fun drawTo(path: Path)

    data class Line(override val from: Point, override val to: Point) : PathSegment {
        override fun drawTo(path: Path) {
            path.lineTo(to.x.toFloat(), to.y.toFloat())
        }
    }

    data class Cubic(val p0: Point, val p1: Point, val p2: Point, val p3: Point) : PathSegment {
        override val from: Point get() = p0
        override val to: Point get() = p3
        override fun drawTo(path: Path) {
            path.cubicTo(
                p1.x.toFloat(), p1.y.toFloat(),
                p2.x.toFloat(), p2.y.toFloat(),
                p3.x.toFloat(), p3.y.toFloat(),
            )
        }
    }

    data class Arc(
        val center: Point,
        val radius: Double,
        val startAngle: Double,
        val sweepAngle: Double,
    ) : PathSegment {
        override val from: Point
            get() = Point(center.x + radius * cos(startAngle), center.y + radius * sin(startAngle))
        override val to: Point
            get() = Point(
                center.x + radius * cos(startAngle + sweepAngle),
                center.y + radius * sin(startAngle + sweepAngle),
            )

        override fun drawTo(path: Path) {
            val r = radius.toFloat()
            val cx = center.x.toFloat()
            val cy = center.y.toFloat()
            path.arcTo(
                rect = Rect(cx - r, cy - r, cx + r, cy + r),
                startAngleDegrees = (startAngle * 180.0 / PI).toFloat(),
                sweepAngleDegrees = (sweepAngle * 180.0 / PI).toFloat(),
                forceMoveTo = false,
            )
        }
    }

    data class Circle(val center: Point, val radius: Double) : PathSegment {
        override val from: Point get() = Point(center.x + radius, center.y)
        override val to: Point get() = from
        override fun drawTo(path: Path) {
            val r = radius.toFloat()
            val cx = center.x.toFloat()
            val cy = center.y.toFloat()
            path.addOval(Rect(cx - r, cy - r, cx + r, cy + r))
        }
    }
}

fun List<PathSegment>.toPath(): Path {
    val path = Path()
    if (isEmpty()) return path
    var started = false
    for (segment in this) {
        when (segment) {
            is PathSegment.Circle -> {
                segment.drawTo(path)
                started = false
            }
            else -> {
                if (!started) {
                    path.moveTo(segment.from.x.toFloat(), segment.from.y.toFloat())
                    started = true
                }
                segment.drawTo(path)
            }
        }
    }
    if (started) path.close()
    return path
}

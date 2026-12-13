package com.kyant.capsule.core

data class Point(val x: Double, val y: Double) {
    operator fun plus(other: Point) = Point(x + other.x, y + other.y)
    operator fun minus(other: Point) = Point(x - other.x, y - other.y)
    operator fun times(scalar: Double) = Point(x * scalar, y * scalar)
    operator fun div(scalar: Double) = Point(x / scalar, y / scalar)
    operator fun unaryMinus() = Point(-x, -y)

    companion object {
        val Zero = Point(0.0, 0.0)
    }
}

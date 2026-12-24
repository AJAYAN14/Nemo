package com.jian.nemo.core.ui.component.common

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

internal data class HeaderSpring(val duration: Float, val bounce: Float) {
    val omega: Float = (2.0 * PI / duration).toFloat()
    val damping: Float = if (bounce >= 0f) 1f - bounce else 1f / (1f + bounce)
    val stiffness: Float = omega * omega

    fun toSpringSpec(visibilityThreshold: Float = 0.001f): SpringSpec<Float> = spring(
        dampingRatio = damping,
        stiffness = stiffness,
        visibilityThreshold = visibilityThreshold,
    )

    /**
     * 计算单位阶跃响应 x(t)（从 0 到 1，初速度为 0）。
     */
    fun unitStepAt(timeSec: Float): Float {
        if (timeSec <= 0f) return 0f
        val w = omega
        val z = damping
        val decay = exp(-z * w * timeSec)
        return if (z < 1f) {
            val wd = w * sqrt(1f - z * z)
            val c = cos(wd * timeSec)
            val s = sin(wd * timeSec)
            1f - decay * (c + (z * w / wd) * s)
        } else {
            1f - decay * (1f + w * timeSec)
        }
    }
}

@Immutable
internal data class HeaderPulseScale(
    val scaleX: Float,
    val scaleY: Float,
) {
    companion object {
        val Identity = HeaderPulseScale(1f, 1f)
    }
}

internal object HeaderMotionTokens {
    const val ABSENT_SCALE: Float = 1.2f
    const val SWAPPED_GLYPH_SCALE: Float = 0.2f
    const val PULSE_DURATION_MS: Int = 900
    const val PULSE_DURATION_SEC: Float = 0.9f
    const val PULSE_ACROSS_LAG_SEC: Float = 0.142f
    const val PULSE_DOWN_LAG_SEC: Float = 0.113f
    const val PULSE_SWELL: Float = 0.2f
}

internal object HeaderSprings {
    val presence = HeaderSpring(duration = 0.416f, bounce = 0.25f)
    val title = HeaderSpring(duration = 0.330f, bounce = 0f)
    val pulseUp = HeaderSpring(duration = 0.292f, bounce = 0.5f)
    val pulseDownAcross = HeaderSpring(duration = 0.416f, bounce = 0.5f)
    val pulseDownDown = HeaderSpring(duration = 0.416f, bounce = 0.416f)
    val geometry = HeaderSpring(duration = 0.36f, bounce = 0.2f)
    val interactive = HeaderSpring(duration = 0.2f, bounce = 0f)

    /**
     * 计算同槽位图标替换时的非对称容器膨胀脉冲缩放倍率。
     */
    fun pulseScaleAt(progress: Float): HeaderPulseScale {
        if (progress <= 0f || progress >= 1f) return HeaderPulseScale.Identity
        val timeSec = progress * HeaderMotionTokens.PULSE_DURATION_SEC
        val up = pulseUp.unitStepAt(timeSec)
        val downAcross = pulseDownAcross.unitStepAt(timeSec - HeaderMotionTokens.PULSE_ACROSS_LAG_SEC)
        val downDown = pulseDownDown.unitStepAt(timeSec - HeaderMotionTokens.PULSE_DOWN_LAG_SEC)
        return HeaderPulseScale(
            scaleX = 1f + HeaderMotionTokens.PULSE_SWELL * (up - downAcross),
            scaleY = 1f + HeaderMotionTokens.PULSE_SWELL * (up - downDown),
        )
    }
}

/**
 * 阻尼谐振子物理轨道，用于非玻璃顶栏的平滑过渡计算。
 */
internal class HeaderTrack(
    initial: Float,
    private val positionTolerance: Float = 0.001f,
    private val velocityTolerance: Float = 0.015f,
) {
    var value by mutableFloatStateOf(initial)
        private set
    var velocity = 0f
        private set
    var target = initial
    var spring = HeaderSprings.geometry
    var delay = 0f

    val settled: Boolean
        get() = abs(value - target) < positionTolerance &&
            abs(velocity) < velocityTolerance &&
            delay <= 0f

    fun snap(value: Float, velocity: Float = 0f) {
        this.value = value
        this.velocity = velocity
        this.target = value
        this.delay = 0f
    }

    fun advance(seconds: Float, reduceMotion: Boolean = false) {
        val dt = (seconds - delay.coerceAtLeast(0f)).coerceAtLeast(0f)
        delay = (delay - seconds).coerceAtLeast(0f)
        if (dt == 0f) return
        val w = spring.omega
        val z = if (reduceMotion) 1f else spring.damping
        val x = value - target
        val v = velocity
        val decay = exp(-z * w * dt)
        if (z < 1f) {
            val wd = w * sqrt(1f - z * z)
            val c = cos(wd * dt)
            val s = sin(wd * dt)
            value = target + decay * (x * c + (v + z * w * x) / wd * s)
            velocity = decay * (v * c - (z * w * v + w * w * x) / wd * s)
        } else {
            val b = v + w * x
            value = target + decay * (x + b * dt)
            velocity = decay * (v - w * b * dt)
        }
        if (settled) {
            value = target
            velocity = 0f
        }
    }
}

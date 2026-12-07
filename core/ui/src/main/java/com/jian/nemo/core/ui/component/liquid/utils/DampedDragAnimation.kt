package com.jian.nemo.core.ui.component.liquid.utils

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.tanh

data class DampedDragMotionSpec(
    val valueAnimationSpec: SpringSpec<Float>,
    val dragFollowAnimationSpec: SpringSpec<Float> = valueAnimationSpec,
    val velocityAnimationSpec: SpringSpec<Float>,
    val velocityVisibilityThreshold: Float,
    val pressProgressEnterSpec: SpringSpec<Float>,
    val pressProgressExitSpec: SpringSpec<Float>,
    val scaleXAnimationSpec: SpringSpec<Float>,
    val scaleYAnimationSpec: SpringSpec<Float>,
    val minPressHoldMs: Long = 0L,
    val extraStepHoldMs: Long = 0L,
    val useUnsignedStrain: Boolean = false,
    val strainGain: Float = 0.24f
) {
    companion object {
        fun default(visibilityThreshold: Float): DampedDragMotionSpec = DampedDragMotionSpec(
            valueAnimationSpec = spring(1f, 1000f, visibilityThreshold),
            dragFollowAnimationSpec = spring(1f, 1000f, visibilityThreshold),
            velocityAnimationSpec = spring(0.5f, 300f, visibilityThreshold * 10f),
            velocityVisibilityThreshold = 5f,
            pressProgressEnterSpec = spring(1f, 1000f, 0.001f),
            pressProgressExitSpec = spring(1f, 1000f, 0.001f),
            scaleXAnimationSpec = spring(0.6f, 250f, 0.001f),
            scaleYAnimationSpec = spring(0.7f, 250f, 0.001f)
        )
    }
}

class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    val initialValue: Float,
    val valueRange: ClosedRange<Float>,
    val visibilityThreshold: Float,
    val initialScale: Float,
    val pressedScale: Float,
    val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit,
    val onDragStopped: DampedDragAnimation.() -> Unit,
    val onDrag: DampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit,
    private val motionSpec: DampedDragMotionSpec = DampedDragMotionSpec.default(visibilityThreshold)
) {

    private val valueAnimationSpec = motionSpec.valueAnimationSpec
    private val dragFollowAnimationSpec = motionSpec.dragFollowAnimationSpec
    private val velocityAnimationSpec = motionSpec.velocityAnimationSpec
    private val pressProgressEnterSpec = motionSpec.pressProgressEnterSpec
    private val pressProgressExitSpec = motionSpec.pressProgressExitSpec
    private val scaleXAnimationSpec = motionSpec.scaleXAnimationSpec
    private val scaleYAnimationSpec = motionSpec.scaleYAnimationSpec

    private val valueAnimation =
        Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation =
        Animatable(0f, motionSpec.velocityVisibilityThreshold)
    private val pressProgressAnimation =
        Animatable(0f, 0.001f)
    private val scaleXAnimation =
        Animatable(initialScale, 0.001f)
    private val scaleYAnimation =
        Animatable(initialScale, 0.001f)

    private val mutatorMutex = MutatorMutex()

    private val velocityTracker = VelocityTracker()

    val value: Float get() = valueAnimation.value
    val progress: Float get() = (value - valueRange.start) / (valueRange.endInclusive - valueRange.start)
    val targetValue: Float get() = valueAnimation.targetValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val visiblePressProgress: Float get() = pressProgress.let { if (it < 0.02f) 0f else it }
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    private var dragJob: Job? = null
    private var velocityJob: Job? = null
    private var releaseJob: Job? = null
    private var isPressed = false
    private var pressStartTimeMs = 0L

    val isActive: Boolean
        get() = pressProgress > 0.001f ||
            valueAnimation.isRunning ||
            velocityAnimation.isRunning ||
            pressProgressAnimation.isRunning ||
            scaleXAnimation.isRunning ||
            scaleYAnimation.isRunning

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        inspectDragGestures(
            onDragStart = { down ->
                onDragStarted(down.position)
                press()
            },
            onDragEnd = {
                onDragStopped()
                release()
            },
            onDragCancel = {
                onDragStopped()
                release()
            }
        ) { change, dragAmount ->
            onDrag(size, dragAmount)
        }
    }

    fun press() {
        releaseJob?.cancel()
        releaseJob = null
        if (!isPressed) {
            isPressed = true
            pressStartTimeMs = SystemClock.uptimeMillis()
            velocityTracker.resetTracking()
        }
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressEnterSpec) }
            launch { scaleXAnimation.animateTo(pressedScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScale, scaleYAnimationSpec) }
        }
    }

    fun release() {
        releaseJob?.cancel()
        releaseJob = animationScope.launch {
            awaitFrame()
            if (motionSpec.minPressHoldMs > 0L) {
                val travelSteps = abs(valueAnimation.targetValue - value).coerceAtLeast(0f)
                val extraSteps = (travelSteps - 1f).coerceAtLeast(0f)
                val requiredHoldMs =
                    motionSpec.minPressHoldMs + (extraSteps * motionSpec.extraStepHoldMs).toLong()
                val elapsedMs = SystemClock.uptimeMillis() - pressStartTimeMs
                if (elapsedMs < requiredHoldMs) {
                    delay(requiredHoldMs - elapsedMs)
                }
            }
            if (value != targetValue || valueAnimation.isRunning) {
                val threshold = (valueRange.endInclusive - valueRange.start) * 0.03f
                snapshotFlow {
                    !valueAnimation.isRunning ||
                        (abs(valueAnimation.value - valueAnimation.targetValue) < threshold &&
                            (!motionSpec.useUnsignedStrain || abs(valueAnimation.velocity) < 1.8f))
                }
                    .filter { it }
                    .first()
            }
            isPressed = false
            launch { pressProgressAnimation.animateTo(0f, pressProgressExitSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
        }
    }

    fun dragToValue(value: Float) {
        val targetValue = value.coerceIn(valueRange)
        dragJob?.cancel()
        dragJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            valueAnimation.snapTo(targetValue)
        }
        updateVelocity(targetValue)
    }

    fun resetVelocity() {
        animationScope.launch {
            velocityAnimation.animateTo(0f, velocityAnimationSpec)
        }
    }

    fun updateValue(value: Float, isDragging: Boolean = false) {
        val targetValue = value.coerceIn(valueRange)
        val spec = if (isDragging) dragFollowAnimationSpec else valueAnimationSpec
        animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            valueAnimation.animateTo(targetValue, spec) {
                if (motionSpec.useUnsignedStrain) {
                    updateStrainFromVelocity(this.velocity)
                } else {
                    updateVelocity()
                }
            }
        }
    }

    fun snapToValue(value: Float) {
        val targetValue = value.coerceIn(valueRange)
        dragJob?.cancel()
        velocityJob?.cancel()
        releaseJob?.cancel()
        isPressed = false
        animationScope.launch {
            mutatorMutex.mutate {
                valueAnimation.snapTo(targetValue)
                velocityAnimation.snapTo(0f)
                pressProgressAnimation.snapTo(0f)
                scaleXAnimation.snapTo(initialScale)
                scaleYAnimation.snapTo(initialScale)
            }
        }
    }

    fun animateToValue(value: Float) {
        dragJob?.cancel()
        animationScope.launch {
            mutatorMutex.mutate {
                press()
                val targetValue = value.coerceIn(valueRange)
                launch {
                    valueAnimation.animateTo(targetValue, valueAnimationSpec) {
                        if (motionSpec.useUnsignedStrain) {
                            updateStrainFromVelocity(this.velocity)
                        }
                    }
                    if (motionSpec.useUnsignedStrain) {
                        resetVelocity()
                    }
                }
                if (!motionSpec.useUnsignedStrain && velocity != 0f) {
                    launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                }
                release()
            }
        }
    }

    private fun updateStrainFromVelocity(rawVelocity: Float) {
        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
        val normalizedSpeed = abs(rawVelocity) / span
        val targetStrain = if (normalizedSpeed < 0.05f) 0f else tanh(normalizedSpeed * motionSpec.strainGain)
        if (abs(targetStrain - velocityAnimation.targetValue) > 0.015f ||
            (targetStrain == 0f && velocityAnimation.targetValue != 0f)
        ) {
            animationScope.launch {
                velocityAnimation.animateTo(targetStrain, velocityAnimationSpec)
            }
        }
    }

    private fun updateVelocity(currentValue: Float = value) {
        velocityTracker.addPosition(
            System.currentTimeMillis(),
            Offset(currentValue, 0f)
        )
        val targetVelocity = velocityTracker.calculateVelocity().x / (valueRange.endInclusive - valueRange.start)
        animationScope.launch { velocityAnimation.animateTo(targetVelocity, velocityAnimationSpec) }
    }
}

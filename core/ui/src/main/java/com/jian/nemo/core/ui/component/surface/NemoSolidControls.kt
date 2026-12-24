package com.jian.nemo.core.ui.component.surface

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.shape.UnevenRoundedRectangle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 顶部栏动作分组视觉形态
 */
enum class NemoToolbarActionStyle {
    Merged,
    Standalone,
    Separated,
}

private val EaseOutBack = CubicBezierEasing(0.175f, 0.885f, 0.32f, 1.275f)
private val EaseOutBackFlipped = Easing { t -> 1f - EaseOutBack.transform(1f - t) }
private val EaseOutCubic = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1.0f)

private fun Outline.asComposePath(): Path = when (this) {
    is Outline.Generic -> path
    is Outline.Rounded -> Path().apply { addRoundRect(roundRect) }
    is Outline.Rectangle -> Path().apply { addRect(rect) }
}

/**
 * 纯实色物理开关：
 * - 轨道 52x32dp，边留白 4dp
 * - 滑块静止 24dp，中段拉伸 34x22dp（sin(pi * on)），按住抬起 40dp + (10, -2) * stretch
 * - 线性切换进度配合正反向 EaseOutBack 位移曲线，支持点击自动抬起维持与拖拽切换
 */
@Composable
fun NemoSolidToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val view = LocalView.current
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    val currentChecked by rememberUpdatedState(checked)
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)

    val toggleProgress = remember { Animatable(if (checked) 1f else 0f) }
    val pressProgress = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isForward by remember { mutableStateOf(checked) }
    var tapLiftJob by remember { mutableStateOf<Job?>(null) }

    fun triggerTapLift() {
        tapLiftJob?.cancel()
        tapLiftJob = scope.launch {
            pressProgress.animateTo(1f, tween(durationMillis = 150, easing = EaseOutCubic))
            delay(200L)
            pressProgress.animateTo(0f, tween(durationMillis = 150, easing = EaseOutCubic))
        }
    }

    LaunchedEffect(checked) {
        if (!isDragging) {
            val target = if (checked) 1f else 0f
            isForward = checked
            if (abs(toggleProgress.value - target) > 0.5f && enabled) {
                triggerTapLift()
            }
            toggleProgress.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 300, easing = LinearEasing),
            )
        }
    }

    val trackWidthDp = 52.dp
    val trackHeightDp = 32.dp
    val edgeInsetDp = 4.dp
    val totalWidthDp = trackWidthDp + edgeInsetDp * 2
    val totalHeightDp = 48.dp
    val travelPx = with(density) { (trackWidthDp - trackHeightDp).toPx() }

    val shadowPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
        }
    }

    Canvas(
        modifier = modifier
            .size(width = totalWidthDp, height = totalHeightDp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        tapLiftJob?.cancel()
                        scope.launch {
                            pressProgress.animateTo(1f, tween(durationMillis = 150, easing = EaseOutCubic))
                        }
                        val released = tryAwaitRelease()
                        if (released) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            currentOnCheckedChange(!currentChecked)
                            triggerTapLift()
                        } else {
                            scope.launch {
                                pressProgress.animateTo(0f, tween(durationMillis = 150, easing = EaseOutCubic))
                            }
                        }
                    },
                )
            }
            .pointerInput(enabled, isRtl, travelPx) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        tapLiftJob?.cancel()
                        isDragging = true
                        scope.launch {
                            pressProgress.animateTo(1f, tween(durationMillis = 150, easing = EaseOutCubic))
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        val nextChecked = toggleProgress.value >= 0.5f
                        scope.launch {
                            pressProgress.animateTo(0f, tween(durationMillis = 150, easing = EaseOutCubic))
                        }
                        if (nextChecked != currentChecked) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            currentOnCheckedChange(nextChecked)
                        } else {
                            isForward = currentChecked
                            scope.launch {
                                toggleProgress.animateTo(
                                    if (currentChecked) 1f else 0f,
                                    tween(durationMillis = 300, easing = LinearEasing),
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        isForward = currentChecked
                        scope.launch {
                            pressProgress.animateTo(0f, tween(durationMillis = 150, easing = EaseOutCubic))
                            toggleProgress.animateTo(
                                if (currentChecked) 1f else 0f,
                                tween(durationMillis = 300, easing = LinearEasing),
                            )
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        if (travelPx > 0f) {
                            val delta = (if (isRtl) -dragAmount else dragAmount) / travelPx
                            scope.launch {
                                toggleProgress.snapTo((toggleProgress.value + delta).coerceIn(0f, 1f))
                            }
                        }
                    },
                )
            },
    ) {
        val trackW = trackWidthDp.toPx()
        val trackH = trackHeightDp.toPx()
        val trackLeft = (size.width - trackW) / 2f
        val trackTop = (size.height - trackH) / 2f
        val trackCenterY = size.height / 2f

        val on = toggleProgress.value.coerceIn(0f, 1f)
        val lift = pressProgress.value.coerceIn(0f, 1f)
        val position = if (isDragging) {
            on
        } else if (isForward) {
            EaseOutBack.transform(on)
        } else {
            EaseOutBackFlipped.transform(on)
        }
        val stretch = sin(PI * on).toFloat()

        val trackColor = if (enabled) {
            lerp(colorScheme.surfaceContainerHighest, accentColor, on)
        } else {
            lerp(
                colorScheme.surfaceContainerHighest.copy(alpha = 0.12f),
                colorScheme.onSurface.copy(alpha = 0.12f),
                on,
            )
        }

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(trackLeft, trackTop),
            size = Size(trackW, trackH),
            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
        )

        val restW = lerpFloat(24.dp.toPx(), 34.dp.toPx(), stretch)
        val restH = lerpFloat(24.dp.toPx(), 22.dp.toPx(), stretch)
        val heldW = 40.dp.toPx() + 10.dp.toPx() * stretch
        val heldH = 40.dp.toPx() - 2.dp.toPx() * stretch
        val thumbW = lerpFloat(restW, heldW, lift)
        val thumbH = lerpFloat(restH, heldH, lift)

        val along = trackH / 2f + (trackW - trackH) * position
        val thumbCenterX = if (isRtl) trackLeft + trackW - along else trackLeft + along
        val thumbRect = Rect(
            left = thumbCenterX - thumbW / 2f,
            top = trackCenterY - thumbH / 2f,
            right = thumbCenterX + thumbW / 2f,
            bottom = trackCenterY + thumbH / 2f,
        )

        val baseThumbColor = if (enabled) {
            lerp(colorScheme.outline, colorScheme.onPrimary, on)
        } else {
            lerp(colorScheme.onSurface.copy(alpha = 0.38f), colorScheme.surface, on)
        }
        val thumbColor = lerp(baseThumbColor, Color.White, lift)

        if (lift > 0.01f) {
            val radiusPx = 6.dp.toPx()
            val dyPx = 2.dp.toPx()
            val path = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = thumbRect,
                        cornerRadius = CornerRadius(thumbH / 2f, thumbH / 2f),
                    ),
                )
            }
            drawIntoCanvas { canvas ->
                shadowPaint.color = Color.Black.copy(alpha = 0.20f * lift).toArgb()
                shadowPaint.maskFilter = BlurMaskFilter(radiusPx, BlurMaskFilter.Blur.NORMAL)
                canvas.nativeCanvas.save()
                canvas.nativeCanvas.translate(0f, dyPx)
                canvas.nativeCanvas.drawPath(path.asAndroidPath(), shadowPaint)
                canvas.nativeCanvas.restore()
                shadowPaint.maskFilter = null
            }
        }

        drawRoundRect(
            color = thumbColor,
            topLeft = thumbRect.topLeft,
            size = thumbRect.size,
            cornerRadius = CornerRadius(thumbH / 2f, thumbH / 2f),
        )
    }
}

/**
 * 断口实色滑块：
 * - 轨道高 16dp，外端圆角 8dp，断口端圆角 2dp，G2 连续曲率，断口间隙 6dp
 * - 竖条滑块高 44dp，静止宽 4dp，激活收缩至 2dp（100ms 过渡）
 * - 离散步进且提供 label 时，按压期间在滑块上方弹出数值气泡
 */
@Composable
fun NemoSolidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    onValueChangeFinished: (() -> Unit)? = null,
    label: String? = null,
) {
    val view = LocalView.current
    val colorScheme = MaterialTheme.colorScheme
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    val activation = remember { Animatable(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }

    val rangeSpan = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-6f)
    val normalized = ((value - valueRange.start) / rangeSpan).coerceIn(0f, 1f)
    val divisions = if (steps > 0) steps + 1 else null

    fun mapOffsetToValue(xPx: Float, thumbInsetPx: Float): Float {
        val extent = (trackWidthPx - thumbInsetPx * 2f).coerceAtLeast(1f)
        val raw = ((xPx - thumbInsetPx) / extent).coerceIn(0f, 1f)
        val directional = if (isRtl) 1f - raw else raw
        val snapped = if (divisions != null) {
            (directional * divisions).roundToInt().toFloat() / divisions
        } else {
            directional
        }
        return valueRange.start + snapped * rangeSpan
    }

    val density = LocalDensity.current
    val thumbInsetPx = with(density) { 2.dp.toPx() }
    val leftTrackShape = remember {
        UnevenRoundedRectangle(
            topStart = 8.dp,
            bottomStart = 8.dp,
            topEnd = 2.dp,
            bottomEnd = 2.dp,
        )
    }
    val rightTrackShape = remember {
        UnevenRoundedRectangle(
            topStart = 2.dp,
            bottomStart = 2.dp,
            topEnd = 8.dp,
            bottomEnd = 8.dp,
        )
    }
    val thumbShape = remember { Capsule() }
    val labelShape = remember { RoundedRectangle(16.dp) }
    val labelTextPaint = remember(density, colorScheme.inverseOnSurface) {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = colorScheme.inverseOnSurface.toArgb()
            textSize = with(density) { 14.sp.toPx() }
            isFakeBoldText = true
            textAlign = AndroidPaint.Align.CENTER
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .pointerInput(enabled, valueRange, steps, isRtl) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = { offset ->
                        scope.launch { activation.animateTo(1f, tween(100, easing = LinearEasing)) }
                        val next = mapOffsetToValue(offset.x, thumbInsetPx)
                        if (next != currentValue) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            currentOnValueChange(next)
                        }
                        tryAwaitRelease()
                        scope.launch { activation.animateTo(0f, tween(100, easing = LinearEasing)) }
                        currentOnFinished?.invoke()
                    },
                )
            }
            .pointerInput(enabled, valueRange, steps, isRtl) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        scope.launch { activation.animateTo(1f, tween(100, easing = LinearEasing)) }
                        val next = mapOffsetToValue(offset.x, thumbInsetPx)
                        if (next != currentValue) {
                            currentOnValueChange(next)
                        }
                    },
                    onDragEnd = {
                        scope.launch { activation.animateTo(0f, tween(100, easing = LinearEasing)) }
                        currentOnFinished?.invoke()
                    },
                    onDragCancel = {
                        scope.launch { activation.animateTo(0f, tween(100, easing = LinearEasing)) }
                        currentOnFinished?.invoke()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val next = mapOffsetToValue(change.position.x, thumbInsetPx)
                        if (next != currentValue) {
                            if (divisions != null) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            currentOnValueChange(next)
                        }
                    },
                )
            },
    ) {
        val trackH = 16.dp.toPx()
        val thumbH = 44.dp.toPx()
        val restW = 4.dp.toPx()
        val activeW = 2.dp.toPx()
        val gap = 6.dp.toPx()
        val tickR = 2.dp.toPx()

        val top = (size.height - trackH) / 2f
        val inset = restW / 2f
        val travel = (size.width - inset * 2f).coerceAtLeast(0f)
        val x = inset + travel * (if (isRtl) 1f - normalized else normalized)

        val activeTrackColor = if (enabled) activeColor else colorScheme.onSurface.copy(alpha = 0.38f)
        val inactiveTrackColor = if (enabled) {
            colorScheme.surfaceContainerHighest
        } else {
            colorScheme.onSurface.copy(alpha = 0.12f)
        }
        val leftColor = if (isRtl) inactiveTrackColor else activeTrackColor
        val rightColor = if (isRtl) activeTrackColor else inactiveTrackColor

        val thumbW = lerpFloat(restW, activeW, activation.value)
        val leftEnd = x - thumbW / 2f - gap
        val rightStart = x + thumbW / 2f + gap

        if (leftEnd > 0f) {
            val leftPath = leftTrackShape
                .createOutline(Size(leftEnd, trackH), LayoutDirection.Ltr, this)
                .asComposePath()
            translate(left = 0f, top = top) {
                drawPath(path = leftPath, color = leftColor)
            }
        }

        if (rightStart < size.width) {
            val rightPath = rightTrackShape
                .createOutline(Size(size.width - rightStart, trackH), LayoutDirection.Ltr, this)
                .asComposePath()
            translate(left = rightStart, top = top) {
                drawPath(path = rightPath, color = rightColor)
            }
        }

        if (divisions != null && divisions > 0) {
            val activeTick = if (enabled) colorScheme.onPrimary else colorScheme.inverseOnSurface
            val inactiveTick = if (enabled) colorScheme.onSurfaceVariant else colorScheme.onSurface
            for (i in 0..divisions) {
                val tickX = inset + travel * (i.toFloat() / divisions)
                if (tickX > leftEnd - tickR && tickX < rightStart + tickR) continue
                val isLeft = tickX < x
                drawCircle(
                    color = if (isLeft != isRtl) activeTick else inactiveTick,
                    radius = tickR,
                    center = Offset(tickX, size.height / 2f),
                )
            }
        }

        val thumbPath = thumbShape
            .createOutline(Size(thumbW, thumbH), LayoutDirection.Ltr, this)
            .asComposePath()
        translate(left = x - thumbW / 2f, top = (size.height - thumbH) / 2f) {
            drawPath(path = thumbPath, color = activeTrackColor)
        }

        if (divisions != null && !label.isNullOrEmpty() && activation.value > 0.01f) {
            val padH = 8.dp.toPx()
            val bubbleH = 32.dp.toPx()
            val bubbleGap = 10.dp.toPx()
            val textWidth = labelTextPaint.measureText(label)
            val bubbleW = textWidth + padH * 2f
            val bubbleLeft = x - bubbleW / 2f
            val bubbleTop = -bubbleGap - bubbleH
            val bubbleBottom = bubbleTop + bubbleH
            val scale = activation.value
            val bubblePath = labelShape
                .createOutline(Size(bubbleW, bubbleH), LayoutDirection.Ltr, this)
                .asComposePath()

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                native.save()
                native.translate(x, bubbleBottom)
                native.scale(scale, scale)
                native.translate(-x, -bubbleBottom)

                val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = colorScheme.inverseSurface.toArgb()
                    style = AndroidPaint.Style.FILL
                }
                native.save()
                native.translate(bubbleLeft, bubbleTop)
                native.drawPath(bubblePath.asAndroidPath(), bgPaint)
                native.restore()

                val fm = labelTextPaint.fontMetrics
                val baseline = bubbleTop + bubbleH / 2f - (fm.ascent + fm.descent) / 2f
                native.drawText(label, x, baseline, labelTextPaint)
                native.restore()
            }
        }
    }
}

/**
 * 纯实色分段控制器（泛型键值版）
 */
@Composable
fun <T> NemoSegmentedControl(
    items: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    containerColor: Color? = null,
    indicatorColor: Color? = null,
    selectedContentColor: Color? = null,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val selectedIndex = items.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    NemoSegmentedControl(
        items = items.map { it.second },
        selectedIndex = selectedIndex,
        onSelectedIndexChange = { index ->
            items.getOrNull(index)?.first?.let(onSelected)
        },
        modifier = modifier,
        height = height,
        containerColor = containerColor,
        indicatorColor = indicatorColor,
        selectedContentColor = selectedContentColor,
        unselectedContentColor = unselectedContentColor,
    )
}

/**
 * 物理常微分方程分段控制器：
 * - 4ms 子步长弹簧积分器（dp 逻辑单位）：followK=500/C=39, slideK=240.25/C=26.35, liftK=600/C=48
 * - 速度果冻拉伸与面积守恒：stretchK=162/C=7.6, stretchGain=1.2e-4, height = baseH / stretch^1.07
 * - 双层 ClipPath 逐像素着色，支持仅限滑块内起拖与未选中项按压透明衰减（k=169, c=26）
 */
@Composable
fun NemoSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    containerColor: Color? = null,
    indicatorColor: Color? = null,
    selectedContentColor: Color? = null,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    if (items.isEmpty()) return
    val view = LocalView.current
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val currentOnSelected by rememberUpdatedState(onSelectedIndexChange)

    val insetDp = 4f
    val thumbHeightDp = (height.value - insetDp * 2f).coerceAtLeast(24f)
    val ratio = thumbHeightDp / 28f
    val liftXDp = 12f * ratio
    val liftYDp = 8f * ratio
    val liftDistanceDp = 25f * ratio
    val reachDp = 12f
    val shadowBlurDp = 3f * ratio
    val shadowOffsetDp = 7f * ratio

    val isDarkTheme = colorScheme.background.luminance() < 0.5f
    val resolvedContainer = containerColor ?: colorScheme.surfaceContainerHigh
    val activeIndicator = indicatorColor ?: colorScheme.primary
    val restIndicator = if (isDarkTheme) activeIndicator else colorScheme.surface

    var totalWidthDp by remember { mutableFloatStateOf(0f) }
    val segmentWidthDp = ((totalWidthDp - insetDp * 2f) / items.size).coerceAtLeast(1f)

    fun centerOfDp(index: Int): Float {
        val c = insetDp + (index + 0.5f) * segmentWidthDp
        return if (isRtl) totalWidthDp - c else c
    }

    fun indexAtDp(xDp: Float): Int {
        val from = if (isRtl) totalWidthDp - xDp else xDp
        return ((from - insetDp) / segmentWidthDp).toInt().coerceIn(0, items.lastIndex)
    }

    var targetIndex by remember { mutableIntStateOf(safeIndex) }
    var isDragging by remember { mutableStateOf(false) }
    var isThumbPressed by remember { mutableStateOf(false) }
    var dragAccepted by remember { mutableStateOf(false) }
    var fingerDp by remember { mutableFloatStateOf(0f) }
    var grabOffsetDp by remember { mutableFloatStateOf(0f) }

    var xDp by remember { mutableFloatStateOf(0f) }
    var vxDp by remember { mutableFloatStateOf(0f) }
    var lift by remember { mutableFloatStateOf(0f) }
    var vLift by remember { mutableFloatStateOf(0f) }
    var stretch by remember { mutableFloatStateOf(1f) }
    var vStretch by remember { mutableFloatStateOf(0f) }
    var initialized by remember { mutableStateOf(false) }
    var simTrigger by remember { mutableIntStateOf(0) }

    val labelOpacities = remember(items.size) { List(items.size) { Animatable(1f) } }
    val dimSpring = remember { spring<Float>(dampingRatio = 1f, stiffness = 169f) }

    fun currentLensRectPx(): Rect {
        val clampedStretch = stretch.coerceIn(0.7f, 1.6f)
        val clampedLift = lift.coerceIn(0f, 1f)
        val lensWDp = (segmentWidthDp + 2f * liftXDp * clampedLift) * clampedStretch
        val lensHDp = (thumbHeightDp + 2f * liftYDp * clampedLift) /
            clampedStretch.pow(1.07f)
        val xPx = with(density) { xDp.dp.toPx() }
        val wPx = with(density) { lensWDp.dp.toPx() }
        val hPx = with(density) { lensHDp.dp.toPx() }
        val centerYPx = with(density) { height.toPx() / 2f }
        return Rect(
            left = xPx - wPx / 2f,
            top = centerYPx - hPx / 2f,
            right = xPx + wPx / 2f,
            bottom = centerYPx + hPx / 2f,
        )
    }

    LaunchedEffect(totalWidthDp) {
        if (totalWidthDp > 0f && !initialized) {
            xDp = centerOfDp(safeIndex)
            initialized = true
        } else if (totalWidthDp > 0f && !isDragging) {
            xDp = centerOfDp(targetIndex)
        }
    }

    LaunchedEffect(safeIndex) {
        if (!isDragging && safeIndex != targetIndex) {
            targetIndex = safeIndex
            simTrigger++
        }
    }

    LaunchedEffect(simTrigger, isDragging, isThumbPressed, targetIndex, totalWidthDp) {
        if (totalWidthDp <= 0f) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastNanos) / 1e9f).coerceIn(0f, 0.05f)
                }
                lastNanos = frameNanos

                val isHeld = isDragging || isThumbPressed
                val goal = if (isDragging) fingerDp else centerOfDp(targetIndex)
                val liftGoal = if (isHeld || abs(goal - xDp) > liftDistanceDp) 1f else 0f

                val steps = ceil(dt / 0.004f).toInt().coerceAtLeast(1)
                val h = dt / steps
                val k = if (isDragging) 500f else 240.25f
                val c = if (isDragging) 39f else 26.35f

                for (i in 0 until steps) {
                    vxDp += (k * (goal - xDp) - c * vxDp) * h
                    xDp += vxDp * h
                    vLift += (600f * (liftGoal - lift) - 48f * vLift) * h
                    lift += vLift * h
                    val stretching = 1f + 1.2e-4f * abs(vxDp) / ratio
                    vStretch += (162f * (stretching - stretch) - 7.6f * vStretch) * h
                    stretch += vStretch * h
                }
            }
            val isHeld = isDragging || isThumbPressed
            val goal = if (isDragging) fingerDp else centerOfDp(targetIndex)
            val liftGoal = if (isHeld || abs(goal - xDp) > liftDistanceDp) 1f else 0f
            val settled = !isHeld &&
                abs(goal - xDp) < 0.01f &&
                abs(vxDp) < 0.05f &&
                abs(liftGoal - lift) < 0.002f &&
                abs(vLift) < 0.01f &&
                abs(stretch - 1f) < 0.003f &&
                abs(vStretch) < 0.03f
            if (settled) {
                xDp = goal
                lift = liftGoal
                stretch = 1f
                vxDp = 0f
                vLift = 0f
                vStretch = 0f
                break
            }
        }
    }

    val shadowPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .onSizeChanged { totalWidthDp = with(density) { it.width.toDp().value } }
            .pointerInput(items.size, totalWidthDp, isRtl) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val downDp = with(density) { down.position.x.toDp().value }
                    val clampedStretch = stretch.coerceIn(0.7f, 1.6f)
                    val clampedLift = lift.coerceIn(0f, 1f)
                    val lensWDp = (segmentWidthDp + 2f * liftXDp * clampedLift) * clampedStretch
                    val hitThumb = initialized && abs(downDp - xDp) <= lensWDp / 2f
                    val tapped = indexAtDp(downDp)
                    if (hitThumb) {
                        isThumbPressed = true
                        simTrigger++
                    } else if (tapped != targetIndex && tapped in labelOpacities.indices) {
                        scope.launch { labelOpacities[tapped].animateTo(0.2f, dimSpring) }
                    }
                    try {
                        waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    } finally {
                        if (hitThumb) {
                            isThumbPressed = false
                            simTrigger++
                        }
                        if (tapped in labelOpacities.indices) {
                            scope.launch { labelOpacities[tapped].animateTo(1f, dimSpring) }
                        }
                    }
                }
            }
            .pointerInput(items.size, totalWidthDp, isRtl) {
                detectTapGestures { offset ->
                    val tapped = indexAtDp(with(density) { offset.x.toDp().value })
                    if (tapped != targetIndex) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        targetIndex = tapped
                        simTrigger++
                        currentOnSelected(tapped)
                    }
                }
            }
            .pointerInput(items.size, totalWidthDp, isRtl) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val startDp = with(density) { offset.x.toDp().value }
                        val clampedStretch = stretch.coerceIn(0.7f, 1.6f)
                        val clampedLift = lift.coerceIn(0f, 1f)
                        val lensWDp = (segmentWidthDp + 2f * liftXDp * clampedLift) * clampedStretch
                        if (abs(startDp - xDp) <= lensWDp / 2f) {
                            dragAccepted = true
                            isDragging = true
                            grabOffsetDp = startDp - xDp
                            fingerDp = xDp
                            simTrigger++
                        } else {
                            dragAccepted = false
                        }
                    },
                    onDragEnd = {
                        if (!dragAccepted) return@detectHorizontalDragGestures
                        dragAccepted = false
                        isDragging = false
                        val chosen = indexAtDp(fingerDp)
                        if (chosen != targetIndex) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            targetIndex = chosen
                            currentOnSelected(chosen)
                        }
                        simTrigger++
                    },
                    onDragCancel = {
                        if (!dragAccepted) return@detectHorizontalDragGestures
                        dragAccepted = false
                        isDragging = false
                        simTrigger++
                    },
                    onHorizontalDrag = { change, _ ->
                        if (!dragAccepted) return@detectHorizontalDragGestures
                        change.consume()
                        val posDp = with(density) { change.position.x.toDp().value }
                        val leftMost = centerOfDp(if (isRtl) items.lastIndex else 0)
                        val rightMost = centerOfDp(if (isRtl) 0 else items.lastIndex)
                        fingerDp = (posDp - grabOffsetDp).coerceIn(leftMost - reachDp, rightMost + reachDp)
                        val hoverIndex = indexAtDp(fingerDp)
                        if (hoverIndex != targetIndex) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            targetIndex = hoverIndex
                        }
                    },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(Capsule())
                .background(resolvedContainer),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (!initialized) {
                        drawContent()
                        return@drawWithContent
                    }
                    val rect = currentLensRectPx()
                    val clipP = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = rect,
                                cornerRadius = CornerRadius(rect.height / 2f, rect.height / 2f),
                            ),
                        )
                    }
                    clipPath(clipP, clipOp = ClipOp.Difference) {
                        this@drawWithContent.drawContent()
                    }
                },
        ) {
            SegmentedLabelsRow(
                items = items,
                insetDp = insetDp.dp,
                textColor = unselectedContentColor,
                fontWeight = FontWeight.Normal,
                opacities = labelOpacities,
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || !initialized) return@Canvas
            val rect = currentLensRectPx()
            val radiusPx = shadowBlurDp.dp.toPx()
            val dyPx = shadowOffsetDp.dp.toPx()
            val path = Path().apply {
                addRoundRect(RoundRect(rect = rect, cornerRadius = CornerRadius(rect.height / 2f, rect.height / 2f)))
            }
            drawIntoCanvas { canvas ->
                shadowPaint.color = Color.Black.copy(alpha = 0.06f).toArgb()
                shadowPaint.maskFilter = if (radiusPx > 0.5f) {
                    BlurMaskFilter(radiusPx, BlurMaskFilter.Blur.NORMAL)
                } else {
                    null
                }
                canvas.nativeCanvas.save()
                canvas.nativeCanvas.translate(0f, dyPx)
                canvas.nativeCanvas.drawPath(path.asAndroidPath(), shadowPaint)
                canvas.nativeCanvas.restore()
                shadowPaint.maskFilter = null
            }

            val indicatorProgress = if (isDarkTheme) 1f else lift.coerceIn(0f, 1f)
            val currentIndicatorColor = lerp(restIndicator, activeIndicator, indicatorProgress)
            drawRoundRect(
                color = currentIndicatorColor,
                topLeft = rect.topLeft,
                size = rect.size,
                cornerRadius = CornerRadius(rect.height / 2f, rect.height / 2f),
            )
        }

        val resolvedSelectedContentColor = selectedContentColor ?: if (isDarkTheme) {
            colorScheme.onPrimary
        } else {
            lerp(colorScheme.onSurface, colorScheme.onPrimary, lift.coerceIn(0f, 1f))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (!initialized) return@drawWithContent
                    val rect = currentLensRectPx()
                    val clipP = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = rect,
                                cornerRadius = CornerRadius(rect.height / 2f, rect.height / 2f),
                            ),
                        )
                    }
                    clipPath(clipP, clipOp = ClipOp.Intersect) {
                        this@drawWithContent.drawContent()
                    }
                },
        ) {
            SegmentedLabelsRow(
                items = items,
                insetDp = insetDp.dp,
                textColor = resolvedSelectedContentColor,
                fontWeight = FontWeight.Medium,
                opacities = null,
            )
        }
    }
}

@Composable
private fun SegmentedLabelsRow(
    items: List<String>,
    insetDp: Dp,
    textColor: Color,
    fontWeight: FontWeight,
    opacities: List<Animatable<Float, *>>?,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = insetDp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, label ->
            val itemAlpha = opacities?.getOrNull(index)?.value?.coerceIn(0f, 1f) ?: 1f
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .graphicsLayer { alpha = itemAlpha },
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalContentColor provides textColor) {
                    Text(
                        text = label,
                        fontSize = 15.sp,
                        fontWeight = fontWeight,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

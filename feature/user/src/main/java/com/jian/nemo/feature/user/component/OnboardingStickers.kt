package com.jian.nemo.feature.user.component

import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.MPlusRounded1c
import com.jian.nemo.core.designsystem.theme.OnboardingPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val SpringStampEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
internal val SpringSmoothEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
internal val VinylEaseOutEasing = CubicBezierEasing(0f, 0f, 0.58f, 1f)

enum class OnboardingStickerKind {
    WORD_5,
    WORD_10,
    WORD_20,
    WORD_30,
    WORD_50,
    GRAMMAR_5,
    GRAMMAR_10,
    GRAMMAR_15,
    GRAMMAR_20,
    GRAMMAR_25,
    TIME_0,
    TIME_2,
    TIME_4,
    TIME_5,
    TIME_6,
    SHUFFLE_ORDERED,
    SHUFFLE_RANDOM
}

@Composable
fun DieCutSticker(
    kind: OnboardingStickerKind,
    size: Dp = 160.dp,
    tiltDegrees: Float = -3.5f,
    isShuffleTap: Boolean = false,
    enterDelayMs: Long = 0L,
    enableIdleFloat: Boolean = true,
    floatPhaseOffsetMs: Int = 0,
    floatAmplitudeDp: Dp = 3.5.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isPreview = LocalInspectionMode.current
    val coroutineScope = rememberCoroutineScope()
    val stampLiftPx = with(density) { -14.dp.toPx() }
    val stampPressPx = with(density) { 3.dp.toPx() }
    val shuffleSwingPx = with(density) { 9.dp.toPx() }
    val shuffleSettlePx = with(density) { -3.dp.toPx() }
    val floatAmpPx = with(density) { floatAmplitudeDp.toPx() }

    val idleWave = if (enableIdleFloat && !isPreview) {
        val infiniteTransition = rememberInfiniteTransition(label = "StickerIdleFloat")
        infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
                initialStartOffset = StartOffset(floatPhaseOffsetMs, StartOffsetType.FastForward)
            ),
            label = "StickerIdleWave"
        ).value
    } else {
        0f
    }

    val alphaAnim = remember { Animatable(if (enterDelayMs > 0L) 0f else 1f) }
    val pressScaleAnim = remember { Animatable(1f) }
    val scaleXAnim = remember { Animatable(1f) }
    val scaleYAnim = remember { Animatable(1f) }
    val rotationAnim = remember { Animatable(tiltDegrees) }
    val translationXAnim = remember { Animatable(0f) }
    val translationYAnim = remember { Animatable(0f) }
    val sheenAnim = remember { Animatable(-1.20f) }
    var tapNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(kind, enterDelayMs) {
        if (enterDelayMs > 0L) {
            alphaAnim.snapTo(0f)
            delay(enterDelayMs)
        }
        alphaAnim.snapTo(0f)
        scaleXAnim.snapTo(1.22f)
        scaleYAnim.snapTo(1.22f)
        rotationAnim.snapTo(tiltDegrees - 9f)
        translationXAnim.snapTo(0f)
        translationYAnim.snapTo(stampLiftPx)
        sheenAnim.snapTo(-1.20f)

        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 480
                    0f at 0 using SpringStampEasing
                    1f at 264 using SpringStampEasing
                    1f at 480
                }
            )
        }
        launch {
            scaleXAnim.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 480
                    1.22f at 0 using SpringStampEasing
                    0.93f at 264 using SpringStampEasing
                    1f at 480
                }
            )
        }
        launch {
            scaleYAnim.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 480
                    1.22f at 0 using SpringStampEasing
                    0.93f at 264 using SpringStampEasing
                    1f at 480
                }
            )
        }
        launch {
            rotationAnim.animateTo(
                targetValue = tiltDegrees,
                animationSpec = keyframes {
                    durationMillis = 480
                    (tiltDegrees - 9f) at 0 using SpringStampEasing
                    (tiltDegrees + 2.5f) at 264 using SpringStampEasing
                    tiltDegrees at 480
                }
            )
        }
        launch {
            translationYAnim.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 480
                    stampLiftPx at 0 using SpringStampEasing
                    stampPressPx at 264 using SpringStampEasing
                    0f at 480
                }
            )
        }
        launch {
            delay(60L)
            sheenAnim.animateTo(
                targetValue = 1.65f,
                animationSpec = tween(durationMillis = 650, easing = VinylEaseOutEasing)
            )
        }
    }

    LaunchedEffect(tapNonce) {
        if (tapNonce == 0) return@LaunchedEffect
        sheenAnim.snapTo(-1.20f)
        launch {
            delay(60L)
            sheenAnim.animateTo(
                targetValue = 1.65f,
                animationSpec = tween(durationMillis = 650, easing = VinylEaseOutEasing)
            )
        }
        if (isShuffleTap) {
            launch {
                rotationAnim.animateTo(
                    targetValue = tiltDegrees,
                    animationSpec = keyframes {
                        durationMillis = 480
                        tiltDegrees at 0 using SpringStampEasing
                        (tiltDegrees - 11f) at 106 using SpringStampEasing
                        (tiltDegrees + 10f) at 230 using SpringStampEasing
                        (tiltDegrees - 4f) at 355 using SpringStampEasing
                        tiltDegrees at 480
                    }
                )
            }
            launch {
                translationXAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = keyframes {
                        durationMillis = 480
                        0f at 0 using SpringStampEasing
                        -shuffleSwingPx at 106 using SpringStampEasing
                        shuffleSwingPx at 230 using SpringStampEasing
                        shuffleSettlePx at 355 using SpringStampEasing
                        0f at 480
                    }
                )
            }
            launch {
                scaleXAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = keyframes {
                        durationMillis = 480
                        1f at 0 using SpringStampEasing
                        1.06f at 106 using SpringStampEasing
                        0.95f at 230 using SpringStampEasing
                        1.03f at 355 using SpringStampEasing
                        1f at 480
                    }
                )
            }
            launch {
                scaleYAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = keyframes {
                        durationMillis = 480
                        1f at 0 using SpringStampEasing
                        1.06f at 106 using SpringStampEasing
                        0.95f at 230 using SpringStampEasing
                        1.03f at 355 using SpringStampEasing
                        1f at 480
                    }
                )
            }
        } else {
            launch {
                rotationAnim.animateTo(
                    targetValue = tiltDegrees,
                    animationSpec = keyframes {
                        durationMillis = 460
                        tiltDegrees at 0 using SpringStampEasing
                        (tiltDegrees - 5f) at 115 using SpringStampEasing
                        (tiltDegrees + 4f) at 230 using SpringStampEasing
                        (tiltDegrees - 2f) at 345 using SpringStampEasing
                        tiltDegrees at 460
                    }
                )
            }
            launch {
                scaleXAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = keyframes {
                        durationMillis = 460
                        1f at 0 using SpringStampEasing
                        1.10f at 115 using SpringStampEasing
                        0.93f at 230 using SpringStampEasing
                        1.03f at 345 using SpringStampEasing
                        1f at 460
                    }
                )
            }
            launch {
                scaleYAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = keyframes {
                        durationMillis = 460
                        1f at 0 using SpringStampEasing
                        0.88f at 115 using SpringStampEasing
                        1.08f at 230 using SpringStampEasing
                        0.97f at 345 using SpringStampEasing
                        1f at 460
                    }
                )
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                alpha = alphaAnim.value
                scaleX = scaleXAnim.value * pressScaleAnim.value
                scaleY = scaleYAnim.value * pressScaleAnim.value
                rotationZ = rotationAnim.value + idleWave * 0.9f
                translationX = translationXAnim.value
                translationY = translationYAnim.value + idleWave * floatAmpPx
            }
            .pointerInput(onClick) {
                detectTapGestures(
                    onPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val pressJob = coroutineScope.launch {
                            pressScaleAnim.animateTo(
                                targetValue = 0.91f,
                                animationSpec = tween(durationMillis = 85, easing = VinylEaseOutEasing)
                            )
                        }
                        tryAwaitRelease()
                        pressJob.cancel()
                        coroutineScope.launch {
                            pressScaleAnim.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 220, easing = SpringStampEasing)
                            )
                        }
                    },
                    onTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tapNonce++
                        onClick?.invoke()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val scale = this.size.minDimension / 120f
            val silhouette = buildStickerSilhouettePath(kind, scale)
            drawDieCutSilhouetteAndShadow(silhouette, scale)
            drawStickerArtwork(kind, scale)
            drawVinylSheen(silhouette, sheenAnim.value)
        }
    }
}

@Composable
fun TagStickerPill(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    tiltDegrees: Float = -2f,
    maxWidth: Dp = Dp.Unspecified,
    modifier: Modifier = Modifier
) {
    val scaleAnim = remember { Animatable(1f) }

    LaunchedEffect(text) {
        scaleAnim.snapTo(1.08f)
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 300, easing = SpringStampEasing)
        )
    }

    val pillShape = if (maxWidth != Dp.Unspecified) RoundedRectangle(16.dp) else Capsule()

    Surface(
        shape = pillShape,
        color = backgroundColor,
        border = BorderStroke(2.5.dp, OnboardingPalette.StickerWhite),
        shadowElevation = 5.dp,
        modifier = modifier
            .then(if (maxWidth != Dp.Unspecified) Modifier.widthIn(max = maxWidth) else Modifier)
            .graphicsLayer {
                rotationZ = tiltDegrees
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = MPlusRounded1c,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
        )
    }
}

private fun DrawScope.drawDieCutSilhouetteAndShadow(silhouette: AndroidPath, s: Float) {
    val strokeW = 10.5f * s

    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas

        val shadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = OnboardingPalette.StickerShadow.toArgb()
            style = AndroidPaint.Style.FILL_AND_STROKE
            strokeWidth = strokeW
            strokeJoin = AndroidPaint.Join.ROUND
            strokeCap = AndroidPaint.Cap.ROUND
            maskFilter = BlurMaskFilter((9.5f * s).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        native.save()
        native.translate(0f, 6.5f * s)
        native.drawPath(silhouette, shadowPaint)
        native.restore()

        val borderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = OnboardingPalette.StickerWhite.toArgb()
            style = AndroidPaint.Style.FILL_AND_STROKE
            strokeWidth = strokeW
            strokeJoin = AndroidPaint.Join.ROUND
            strokeCap = AndroidPaint.Cap.ROUND
        }
        native.drawPath(silhouette, borderPaint)
    }
}

private fun DrawScope.drawVinylSheen(silhouette: AndroidPath, progress: Float) {
    if (progress <= -1.15f || progress >= 1.60f) return
    val w = size.width
    val h = size.height
    val bandWidth = w * 0.65f
    val centerX = progress * w
    val normalized = ((progress + 1.20f) / 2.85f).coerceIn(0f, 1f)
    val envelope = when {
        normalized < 0.2f -> normalized / 0.2f
        else -> (1f - (normalized - 0.2f) / 0.8f).coerceIn(0f, 1f)
    }
    val alphaPeak = envelope * 0.55f

    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        native.save()
        native.clipPath(silhouette)
        rotate(degrees = 18f, pivot = Offset(w / 2f, h / 2f)) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        OnboardingPalette.StickerWhite.copy(alpha = alphaPeak),
                        Color.Transparent
                    ),
                    startX = centerX - bandWidth / 2f,
                    endX = centerX + bandWidth / 2f
                ),
                topLeft = Offset(centerX - bandWidth / 2f, -h * 0.4f),
                size = Size(bandWidth, h * 1.8f)
            )
        }
        native.restore()
    }
}

private fun buildStickerSilhouettePath(kind: OnboardingStickerKind, s: Float): AndroidPath {
    val p = AndroidPath()
    when (kind) {
        OnboardingStickerKind.WORD_5 -> {
            p.addOval(RectF(38f * s, 83f * s, 82f * s, 97f * s), AndroidPath.Direction.CW)
            p.addRoundRect(RectF(56.5f * s, 48f * s, 63.5f * s, 90f * s), 3.5f * s, 3.5f * s, AndroidPath.Direction.CW)
            p.addPath(AndroidPath().apply {
                moveTo(60f * s, 58f * s)
                cubicTo(42f * s, 58f * s, 34f * s, 44f * s, 38f * s, 30f * s)
                cubicTo(52f * s, 30f * s, 60f * s, 40f * s, 60f * s, 58f * s)
                close()
            })
            p.addPath(AndroidPath().apply {
                moveTo(60f * s, 52f * s)
                cubicTo(76f * s, 52f * s, 84f * s, 40f * s, 82f * s, 26f * s)
                cubicTo(68f * s, 26f * s, 60f * s, 36f * s, 60f * s, 52f * s)
                close()
            })
        }

        OnboardingStickerKind.WORD_10 -> {
            p.addRoundRect(RectF(26f * s, 34f * s, 94f * s, 88f * s), 14f * s, 14f * s, AndroidPath.Direction.CW)
            p.addPath(createAndroidSparkPath(84f * s, 32f * s, 10f * s))
        }

        OnboardingStickerKind.WORD_20 -> {
            p.addPath(createAndroidStarPath(s))
        }

        OnboardingStickerKind.WORD_30 -> {
            p.addPath(AndroidPath().apply {
                moveTo(46f * s, 60f * s)
                lineTo(30f * s, 74f * s)
                lineTo(44f * s, 76f * s)
                close()
            })
            p.addPath(AndroidPath().apply {
                moveTo(74f * s, 60f * s)
                lineTo(90f * s, 74f * s)
                lineTo(76f * s, 76f * s)
                close()
            })
            p.addPath(AndroidPath().apply {
                moveTo(52f * s, 78f * s)
                lineTo(60f * s, 98f * s)
                lineTo(68f * s, 78f * s)
                close()
            })
            p.addPath(createAndroidRocketPath(s))
        }

        OnboardingStickerKind.WORD_50 -> {
            p.addPath(createAndroidFlamePath(s))
        }

        OnboardingStickerKind.GRAMMAR_5 -> {
            p.addRoundRect(RectF(26f * s, 30f * s, 94f * s, 90f * s), 14f * s, 14f * s, AndroidPath.Direction.CW)
        }

        OnboardingStickerKind.GRAMMAR_10 -> {
            p.addRoundRect(RectF(28f * s, 56f * s, 60f * s, 88f * s), 8f * s, 8f * s, AndroidPath.Direction.CW)
            p.addRoundRect(RectF(60f * s, 56f * s, 92f * s, 88f * s), 8f * s, 8f * s, AndroidPath.Direction.CW)
            p.addRoundRect(RectF(44f * s, 26f * s, 76f * s, 58f * s), 8f * s, 8f * s, AndroidPath.Direction.CW)
        }

        OnboardingStickerKind.GRAMMAR_15,
        OnboardingStickerKind.TIME_0,
        OnboardingStickerKind.TIME_2,
        OnboardingStickerKind.TIME_4,
        OnboardingStickerKind.TIME_5 -> {
            p.addCircle(60f * s, 60f * s, 34f * s, AndroidPath.Direction.CW)
        }

        OnboardingStickerKind.GRAMMAR_20 -> {
            p.addRoundRect(RectF(21f * s, 35f * s, 40f * s, 61f * s), 10f * s, 10f * s, AndroidPath.Direction.CW)
            p.addRoundRect(RectF(80f * s, 35f * s, 99f * s, 61f * s), 10f * s, 10f * s, AndroidPath.Direction.CW)
            p.addPath(AndroidPath().apply {
                moveTo(36f * s, 30f * s)
                lineTo(84f * s, 30f * s)
                lineTo(84f * s, 56f * s)
                cubicTo(84f * s, 72f * s, 73f * s, 82f * s, 60f * s, 82f * s)
                cubicTo(47f * s, 82f * s, 36f * s, 72f * s, 36f * s, 56f * s)
                close()
            })
            p.addRoundRect(RectF(54f * s, 80f * s, 66f * s, 92f * s), 3f * s, 3f * s, AndroidPath.Direction.CW)
            p.addRoundRect(RectF(42f * s, 90f * s, 78f * s, 98f * s), 4f * s, 4f * s, AndroidPath.Direction.CW)
        }

        OnboardingStickerKind.GRAMMAR_25 -> {
            p.addPath(createAndroidCrownPath(s))
            p.addRoundRect(RectF(28f * s, 80f * s, 92f * s, 90f * s), 5f * s, 5f * s, AndroidPath.Direction.CW)
            p.addCircle(60f * s, 28f * s, 5f * s, AndroidPath.Direction.CW)
        }

        OnboardingStickerKind.TIME_6 -> {
            p.addCircle(60f * s, 60f * s, 24f * s, AndroidPath.Direction.CW)
            val rays = listOf(
                RectF(56.5f * s, 20f * s, 63.5f * s, 100f * s),
                RectF(20f * s, 56.5f * s, 100f * s, 63.5f * s)
            )
            rays.forEach { p.addRoundRect(it, 3.5f * s, 3.5f * s, AndroidPath.Direction.CW) }
            val diag = AndroidPath().apply {
                addRoundRect(RectF(56.5f * s, 20f * s, 63.5f * s, 100f * s), 3.5f * s, 3.5f * s, AndroidPath.Direction.CW)
                addRoundRect(RectF(20f * s, 56.5f * s, 100f * s, 63.5f * s), 3.5f * s, 3.5f * s, AndroidPath.Direction.CW)
            }
            val m = Matrix().apply { postRotate(45f, 60f * s, 60f * s) }
            diag.transform(m)
            p.addPath(diag)
        }

        OnboardingStickerKind.SHUFFLE_ORDERED -> {
            p.addRoundRect(RectF(20f * s, 34f * s, 86f * s, 96f * s), 14f * s, 14f * s, AndroidPath.Direction.CW)
            p.addRoundRect(RectF(30f * s, 24f * s, 98f * s, 88f * s), 14f * s, 14f * s, AndroidPath.Direction.CW)
            p.addCircle(84f * s, 76f * s, 15f * s, AndroidPath.Direction.CW)
        }

        OnboardingStickerKind.SHUFFLE_RANDOM -> {
            val leftCard = AndroidPath().apply {
                addRoundRect(RectF(22f * s, 28f * s, 74f * s, 94f * s), 14f * s, 14f * s, AndroidPath.Direction.CW)
                transform(Matrix().apply { postRotate(-14f, 48f * s, 64f * s) })
            }
            val rightCard = AndroidPath().apply {
                addRoundRect(RectF(46f * s, 28f * s, 98f * s, 94f * s), 14f * s, 14f * s, AndroidPath.Direction.CW)
                transform(Matrix().apply { postRotate(14f, 72f * s, 64f * s) })
            }
            p.addPath(leftCard)
            p.addPath(rightCard)
            p.addRoundRect(RectF(32f * s, 24f * s, 88f * s, 94f * s), 15f * s, 15f * s, AndroidPath.Direction.CW)
            p.addPath(createAndroidSparkPath(94f * s, 30f * s, 8f * s))
        }
    }
    return p
}

private fun createAndroidSparkPath(cx: Float, cy: Float, r: Float): AndroidPath = AndroidPath().apply {
    moveTo(cx, cy - r)
    lineTo(cx + r * 0.3f, cy - r * 0.3f)
    lineTo(cx + r, cy)
    lineTo(cx + r * 0.3f, cy + r * 0.3f)
    lineTo(cx, cy + r)
    lineTo(cx - r * 0.3f, cy + r * 0.3f)
    lineTo(cx - r, cy)
    lineTo(cx - r * 0.3f, cy - r * 0.3f)
    close()
}

private fun createAndroidStarPath(s: Float): AndroidPath = AndroidPath().apply {
    moveTo(60f * s, 22f * s)
    lineTo(70f * s, 43f * s)
    lineTo(93f * s, 46f * s)
    lineTo(76f * s, 62f * s)
    lineTo(80f * s, 85f * s)
    lineTo(60f * s, 74f * s)
    lineTo(40f * s, 85f * s)
    lineTo(44f * s, 62f * s)
    lineTo(27f * s, 46f * s)
    lineTo(50f * s, 43f * s)
    close()
}

private fun createAndroidRocketPath(s: Float): AndroidPath = AndroidPath().apply {
    moveTo(60f * s, 18f * s)
    cubicTo(76f * s, 34f * s, 80f * s, 54f * s, 74f * s, 74f * s)
    lineTo(46f * s, 74f * s)
    cubicTo(40f * s, 54f * s, 44f * s, 34f * s, 60f * s, 18f * s)
    close()
}

private fun createAndroidFlamePath(s: Float): AndroidPath = AndroidPath().apply {
    moveTo(62f * s, 18f * s)
    cubicTo(78f * s, 32f * s, 88f * s, 50f * s, 84f * s, 72f * s)
    cubicTo(81f * s, 88f * s, 70f * s, 96f * s, 60f * s, 96f * s)
    cubicTo(46f * s, 96f * s, 34f * s, 84f * s, 36f * s, 66f * s)
    cubicTo(38f * s, 52f * s, 46f * s, 44f * s, 50f * s, 38f * s)
    cubicTo(50f * s, 48f * s, 56f * s, 50f * s, 58f * s, 46f * s)
    cubicTo(62f * s, 38f * s, 60f * s, 26f * s, 62f * s, 18f * s)
    close()
}

private fun createAndroidCrownPath(s: Float): AndroidPath = AndroidPath().apply {
    moveTo(26f * s, 78f * s)
    lineTo(34f * s, 40f * s)
    lineTo(52f * s, 56f * s)
    lineTo(60f * s, 32f * s)
    lineTo(68f * s, 56f * s)
    lineTo(86f * s, 40f * s)
    lineTo(94f * s, 78f * s)
    close()
}

private fun DrawScope.drawStickerArtwork(kind: OnboardingStickerKind, s: Float) {
    when (kind) {
        OnboardingStickerKind.WORD_5 -> {
            drawOval(OnboardingPalette.StickerWordPale, Offset(38f * s, 83f * s), Size(44f * s, 14f * s))
            drawLine(
                color = OnboardingPalette.AccentGrammar,
                start = Offset(60f * s, 88f * s),
                end = Offset(60f * s, 50f * s),
                strokeWidth = 7f * s,
                cap = StrokeCap.Round
            )
            val leftLeaf = Path().apply {
                moveTo(60f * s, 58f * s)
                cubicTo(42f * s, 58f * s, 34f * s, 44f * s, 38f * s, 30f * s)
                cubicTo(52f * s, 30f * s, 60f * s, 40f * s, 60f * s, 58f * s)
                close()
            }
            val rightLeaf = Path().apply {
                moveTo(60f * s, 52f * s)
                cubicTo(76f * s, 52f * s, 84f * s, 40f * s, 82f * s, 26f * s)
                cubicTo(68f * s, 26f * s, 60f * s, 36f * s, 60f * s, 52f * s)
                close()
            }
            drawPath(leftLeaf, OnboardingPalette.AccentWord)
            drawPath(rightLeaf, OnboardingPalette.StickerWordLight)
        }

        OnboardingStickerKind.WORD_10 -> {
            drawRoundRect(OnboardingPalette.AccentWord, Offset(26f * s, 34f * s), Size(68f * s, 54f * s), CornerRadius(14f * s, 14f * s))
            drawRoundRect(OnboardingPalette.StickerWordCream, Offset(34f * s, 42f * s), Size(52f * s, 38f * s), CornerRadius(9f * s, 9f * s))
            drawRoundRect(OnboardingPalette.AccentWord, Offset(44f * s, 52f * s), Size(32f * s, 6f * s), CornerRadius(3f * s, 3f * s))
            drawRoundRect(OnboardingPalette.StickerWordMid, Offset(44f * s, 64f * s), Size(22f * s, 6f * s), CornerRadius(3f * s, 3f * s))
            drawSpark(Offset(84f * s, 32f * s), 10f * s, OnboardingPalette.StickerWordSpark)
        }

        OnboardingStickerKind.WORD_20 -> {
            drawPath(createStarPath(s), OnboardingPalette.AccentWord)
            drawCircle(OnboardingPalette.StickerWordEye, 3.2f * s, Offset(52f * s, 56f * s))
            drawCircle(OnboardingPalette.StickerWordEye, 3.2f * s, Offset(68f * s, 56f * s))
            val smile = Path().apply {
                moveTo(55f * s, 64f * s)
                quadraticTo(60f * s, 69f * s, 65f * s, 64f * s)
            }
            drawPath(smile, OnboardingPalette.StickerWordEye, style = Stroke(2.6f * s, cap = StrokeCap.Round))
        }

        OnboardingStickerKind.WORD_30 -> {
            val leftFin = Path().apply {
                moveTo(46f * s, 60f * s)
                lineTo(30f * s, 74f * s)
                lineTo(44f * s, 76f * s)
                close()
            }
            val rightFin = Path().apply {
                moveTo(74f * s, 60f * s)
                lineTo(90f * s, 74f * s)
                lineTo(76f * s, 76f * s)
                close()
            }
            val tail = Path().apply {
                moveTo(52f * s, 78f * s)
                lineTo(60f * s, 98f * s)
                lineTo(68f * s, 78f * s)
                close()
            }
            drawPath(leftFin, OnboardingPalette.StickerWordDeep)
            drawPath(rightFin, OnboardingPalette.StickerWordDeep)
            drawPath(tail, OnboardingPalette.StickerWordGold)
            drawPath(createRocketBodyPath(s), OnboardingPalette.AccentWord)
            drawCircle(OnboardingPalette.StickerWordCream, 10f * s, Offset(60f * s, 48f * s))
        }

        OnboardingStickerKind.WORD_50 -> {
            drawPath(createFlameOuterPath(s), OnboardingPalette.StickerWordFlame)
            val inner = Path().apply {
                moveTo(60f * s, 52f * s)
                cubicTo(68f * s, 60f * s, 72f * s, 70f * s, 69f * s, 80f * s)
                cubicTo(67f * s, 87f * s, 63f * s, 90f * s, 60f * s, 90f * s)
                cubicTo(54f * s, 90f * s, 50f * s, 84f * s, 51f * s, 75f * s)
                cubicTo(52f * s, 66f * s, 56f * s, 60f * s, 60f * s, 52f * s)
                close()
            }
            drawPath(inner, OnboardingPalette.StickerWordGold)
        }

        OnboardingStickerKind.GRAMMAR_5 -> {
            drawRoundRect(OnboardingPalette.AccentGrammar, Offset(26f * s, 30f * s), Size(68f * s, 60f * s), CornerRadius(14f * s, 14f * s))
            drawLine(OnboardingPalette.StickerWhite, Offset(60f * s, 32f * s), Offset(60f * s, 88f * s), 4f * s, StrokeCap.Round)
            drawRoundRect(OnboardingPalette.StickerGrammarPale, Offset(35f * s, 44f * s), Size(16f * s, 5f * s), CornerRadius(2.5f * s, 2.5f * s))
            drawRoundRect(OnboardingPalette.StickerGrammarPale, Offset(35f * s, 56f * s), Size(16f * s, 5f * s), CornerRadius(2.5f * s, 2.5f * s))
            drawRoundRect(OnboardingPalette.StickerGrammarPale, Offset(69f * s, 44f * s), Size(16f * s, 5f * s), CornerRadius(2.5f * s, 2.5f * s))
            drawRoundRect(OnboardingPalette.StickerGrammarPale, Offset(69f * s, 56f * s), Size(12f * s, 5f * s), CornerRadius(2.5f * s, 2.5f * s))
        }

        OnboardingStickerKind.GRAMMAR_10 -> {
            drawRoundRect(OnboardingPalette.AccentGrammar, Offset(28f * s, 56f * s), Size(32f * s, 32f * s), CornerRadius(8f * s, 8f * s))
            drawRoundRect(OnboardingPalette.StickerGrammarLight, Offset(60f * s, 56f * s), Size(32f * s, 32f * s), CornerRadius(8f * s, 8f * s))
            drawRoundRect(OnboardingPalette.StickerGrammarDeep, Offset(44f * s, 26f * s), Size(32f * s, 32f * s), CornerRadius(8f * s, 8f * s))
            drawCircle(OnboardingPalette.StickerGrammarPale, 5f * s, Offset(60f * s, 42f * s))
        }

        OnboardingStickerKind.GRAMMAR_15 -> {
            drawCircle(OnboardingPalette.AccentGrammar, 34f * s, Offset(60f * s, 60f * s))
            val check = Path().apply {
                moveTo(44f * s, 62f * s)
                lineTo(55f * s, 73f * s)
                lineTo(78f * s, 48f * s)
            }
            drawPath(check, OnboardingPalette.StickerWhite, style = Stroke(8f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        OnboardingStickerKind.GRAMMAR_20 -> {
            val leftHandle = Path().apply {
                moveTo(36f * s, 38f * s)
                lineTo(24f * s, 38f * s)
                cubicTo(24f * s, 52f * s, 30f * s, 58f * s, 36f * s, 58f * s)
            }
            val rightHandle = Path().apply {
                moveTo(84f * s, 38f * s)
                lineTo(96f * s, 38f * s)
                cubicTo(96f * s, 52f * s, 90f * s, 58f * s, 84f * s, 58f * s)
            }
            drawPath(leftHandle, OnboardingPalette.AccentGrammar, style = Stroke(6f * s, cap = StrokeCap.Round))
            drawPath(rightHandle, OnboardingPalette.AccentGrammar, style = Stroke(6f * s, cap = StrokeCap.Round))
            val cup = Path().apply {
                moveTo(36f * s, 30f * s)
                lineTo(84f * s, 30f * s)
                lineTo(84f * s, 56f * s)
                cubicTo(84f * s, 72f * s, 73f * s, 82f * s, 60f * s, 82f * s)
                cubicTo(47f * s, 82f * s, 36f * s, 72f * s, 36f * s, 56f * s)
                close()
            }
            drawPath(cup, OnboardingPalette.AccentGrammar)
            drawRoundRect(OnboardingPalette.StickerGrammarDeep, Offset(54f * s, 80f * s), Size(12f * s, 12f * s), CornerRadius(3f * s, 3f * s))
            drawRoundRect(OnboardingPalette.AccentGrammar, Offset(42f * s, 90f * s), Size(36f * s, 8f * s), CornerRadius(4f * s, 4f * s))
        }

        OnboardingStickerKind.GRAMMAR_25 -> {
            drawPath(createCrownPath(s), OnboardingPalette.AccentGrammar)
            drawRoundRect(OnboardingPalette.StickerGrammarDeep, Offset(28f * s, 80f * s), Size(64f * s, 10f * s), CornerRadius(5f * s, 5f * s))
            drawCircle(OnboardingPalette.StickerWordSpark, 5f * s, Offset(60f * s, 28f * s))
        }

        OnboardingStickerKind.TIME_0 -> {
            drawCircle(OnboardingPalette.StickerTimeMidnight, 34f * s, Offset(60f * s, 60f * s))
            drawMoon(s, OnboardingPalette.StickerTimeMoon)
            drawCircle(OnboardingPalette.StickerTimeSky, 3f * s, Offset(76f * s, 44f * s))
            drawCircle(OnboardingPalette.StickerTimeSky, 2.2f * s, Offset(82f * s, 58f * s))
        }

        OnboardingStickerKind.TIME_2 -> {
            drawCircle(OnboardingPalette.StickerTimeLate, 34f * s, Offset(60f * s, 60f * s))
            drawMoon(s, OnboardingPalette.StickerTimeMint)
            drawSpark(Offset(76f * s, 47f * s), 7f * s, OnboardingPalette.StickerTimeMoon)
        }

        OnboardingStickerKind.TIME_4 -> {
            drawCircle(OnboardingPalette.AccentTime, 34f * s, Offset(60f * s, 60f * s))
            val sunHalf = Path().apply {
                moveTo(36f * s, 70f * s)
                cubicTo(40f * s, 56f * s, 50f * s, 48f * s, 60f * s, 48f * s)
                cubicTo(70f * s, 48f * s, 80f * s, 56f * s, 84f * s, 70f * s)
                close()
            }
            drawPath(sunHalf, OnboardingPalette.StickerTimeSun)
            drawRoundRect(OnboardingPalette.StickerTimeMist, Offset(30f * s, 70f * s), Size(60f * s, 8f * s), CornerRadius(4f * s, 4f * s))
            drawLine(OnboardingPalette.StickerTimeSun, Offset(60f * s, 32f * s), Offset(60f * s, 40f * s), 4.5f * s, StrokeCap.Round)
            drawLine(OnboardingPalette.StickerTimeSun, Offset(42f * s, 40f * s), Offset(47f * s, 45f * s), 4.5f * s, StrokeCap.Round)
            drawLine(OnboardingPalette.StickerTimeSun, Offset(78f * s, 40f * s), Offset(73f * s, 45f * s), 4.5f * s, StrokeCap.Round)
        }

        OnboardingStickerKind.TIME_5 -> {
            drawCircle(OnboardingPalette.StickerTimeDawn, 34f * s, Offset(60f * s, 60f * s))
            drawCircle(OnboardingPalette.StickerTimeMoon, 18f * s, Offset(60f * s, 66f * s))
            drawLine(OnboardingPalette.StickerTimeSky, Offset(28f * s, 74f * s), Offset(92f * s, 74f * s), 8f * s, StrokeCap.Round)
            drawCircle(OnboardingPalette.StickerWhite.copy(alpha = 0.9f), 8f * s, Offset(44f * s, 46f * s))
            drawCircle(OnboardingPalette.StickerWhite.copy(alpha = 0.9f), 10f * s, Offset(54f * s, 46f * s))
        }

        OnboardingStickerKind.TIME_6 -> {
            val rayColor = OnboardingPalette.AccentTime
            val rayW = 7f * s
            drawLine(rayColor, Offset(60f * s, 22f * s), Offset(60f * s, 30f * s), rayW, StrokeCap.Round)
            drawLine(rayColor, Offset(60f * s, 90f * s), Offset(60f * s, 98f * s), rayW, StrokeCap.Round)
            drawLine(rayColor, Offset(22f * s, 60f * s), Offset(30f * s, 60f * s), rayW, StrokeCap.Round)
            drawLine(rayColor, Offset(90f * s, 60f * s), Offset(98f * s, 60f * s), rayW, StrokeCap.Round)
            drawLine(rayColor, Offset(33f * s, 33f * s), Offset(39f * s, 39f * s), rayW, StrokeCap.Round)
            drawLine(rayColor, Offset(81f * s, 81f * s), Offset(87f * s, 87f * s), rayW, StrokeCap.Round)
            drawLine(rayColor, Offset(87f * s, 33f * s), Offset(81f * s, 39f * s), rayW, StrokeCap.Round)
            drawLine(rayColor, Offset(39f * s, 81f * s), Offset(33f * s, 87f * s), rayW, StrokeCap.Round)
            drawCircle(OnboardingPalette.StickerWordSpark, 22f * s, Offset(60f * s, 60f * s))
            drawCircle(OnboardingPalette.StickerTimeFace, 2.8f * s, Offset(53f * s, 58f * s))
            drawCircle(OnboardingPalette.StickerTimeFace, 2.8f * s, Offset(67f * s, 58f * s))
            val smile = Path().apply {
                moveTo(55f * s, 66f * s)
                quadraticTo(60f * s, 71f * s, 65f * s, 66f * s)
            }
            drawPath(smile, OnboardingPalette.StickerTimeFace, style = Stroke(2.6f * s, cap = StrokeCap.Round))
        }

        OnboardingStickerKind.SHUFFLE_ORDERED -> {
            drawRoundRect(OnboardingPalette.StickerShuffleLight, Offset(20f * s, 34f * s), Size(66f * s, 62f * s), CornerRadius(14f * s, 14f * s))
            drawRoundRect(OnboardingPalette.AccentShuffle, Offset(30f * s, 24f * s), Size(68f * s, 64f * s), CornerRadius(14f * s, 14f * s))
            drawRoundRect(OnboardingPalette.StickerWhite, Offset(42f * s, 38f * s), Size(26f * s, 7f * s), CornerRadius(3.5f * s, 3.5f * s))
            drawRoundRect(OnboardingPalette.StickerTimeSky, Offset(42f * s, 52f * s), Size(38f * s, 7f * s), CornerRadius(3.5f * s, 3.5f * s))
            drawRoundRect(OnboardingPalette.StickerTimeSky, Offset(42f * s, 66f * s), Size(22f * s, 7f * s), CornerRadius(3.5f * s, 3.5f * s))
            drawCircle(OnboardingPalette.StickerShuffleDeep, 15f * s, Offset(84f * s, 76f * s))
            val arrow = Path().apply {
                moveTo(78f * s, 76f * s)
                lineTo(90f * s, 76f * s)
                moveTo(85f * s, 71f * s)
                lineTo(90f * s, 76f * s)
                lineTo(85f * s, 81f * s)
            }
            drawPath(arrow, OnboardingPalette.StickerWhite, style = Stroke(3.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        OnboardingStickerKind.SHUFFLE_RANDOM -> {
            rotate(-14f, pivot = Offset(48f * s, 64f * s)) {
                drawRoundRect(OnboardingPalette.StickerShuffleLight, Offset(22f * s, 28f * s), Size(52f * s, 66f * s), CornerRadius(14f * s, 14f * s))
            }
            rotate(14f, pivot = Offset(72f * s, 64f * s)) {
                drawRoundRect(OnboardingPalette.StickerShuffleMid, Offset(46f * s, 28f * s), Size(52f * s, 66f * s), CornerRadius(14f * s, 14f * s))
            }
            drawRoundRect(OnboardingPalette.AccentShuffle, Offset(32f * s, 24f * s), Size(56f * s, 70f * s), CornerRadius(15f * s, 15f * s))
            val topArrow = Path().apply {
                moveTo(44f * s, 48f * s)
                lineTo(52f * s, 48f * s)
                lineTo(68f * s, 68f * s)
                lineTo(76f * s, 68f * s)
                moveTo(72f * s, 63f * s)
                lineTo(77f * s, 68f * s)
                lineTo(72f * s, 73f * s)
            }
            val bottomArrow = Path().apply {
                moveTo(44f * s, 68f * s)
                lineTo(52f * s, 68f * s)
                lineTo(68f * s, 48f * s)
                lineTo(76f * s, 48f * s)
                moveTo(72f * s, 43f * s)
                lineTo(77f * s, 48f * s)
                lineTo(72f * s, 53f * s)
            }
            drawPath(topArrow, OnboardingPalette.StickerWhite, style = Stroke(4.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(bottomArrow, OnboardingPalette.StickerTimeSky, style = Stroke(4.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawSpark(Offset(94f * s, 30f * s), 8f * s, OnboardingPalette.StickerWordSpark)
        }
    }
}

private fun DrawScope.drawSpark(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.3f, center.y - radius * 0.3f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.3f, center.y + radius * 0.3f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.3f, center.y + radius * 0.3f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.3f, center.y - radius * 0.3f)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawMoon(s: Float, color: Color) {
    val moon = Path().apply {
        moveTo(68f * s, 38f * s)
        cubicTo(56f * s, 40f * s, 48f * s, 50f * s, 48f * s, 62f * s)
        cubicTo(48f * s, 74f * s, 58f * s, 83f * s, 70f * s, 83f * s)
        cubicTo(56f * s, 87f * s, 40f * s, 77f * s, 38f * s, 62f * s)
        cubicTo(36f * s, 46f * s, 49f * s, 34f * s, 68f * s, 38f * s)
        close()
    }
    drawPath(moon, color)
}

private fun createStarPath(s: Float): Path = Path().apply {
    moveTo(60f * s, 22f * s)
    lineTo(70f * s, 43f * s)
    lineTo(93f * s, 46f * s)
    lineTo(76f * s, 62f * s)
    lineTo(80f * s, 85f * s)
    lineTo(60f * s, 74f * s)
    lineTo(40f * s, 85f * s)
    lineTo(44f * s, 62f * s)
    lineTo(27f * s, 46f * s)
    lineTo(50f * s, 43f * s)
    close()
}

private fun createRocketBodyPath(s: Float): Path = Path().apply {
    moveTo(60f * s, 18f * s)
    cubicTo(76f * s, 34f * s, 80f * s, 54f * s, 74f * s, 74f * s)
    lineTo(46f * s, 74f * s)
    cubicTo(40f * s, 54f * s, 44f * s, 34f * s, 60f * s, 18f * s)
    close()
}

private fun createFlameOuterPath(s: Float): Path = Path().apply {
    moveTo(62f * s, 18f * s)
    cubicTo(78f * s, 32f * s, 88f * s, 50f * s, 84f * s, 72f * s)
    cubicTo(81f * s, 88f * s, 70f * s, 96f * s, 60f * s, 96f * s)
    cubicTo(46f * s, 96f * s, 34f * s, 84f * s, 36f * s, 66f * s)
    cubicTo(38f * s, 52f * s, 46f * s, 44f * s, 50f * s, 38f * s)
    cubicTo(50f * s, 48f * s, 56f * s, 50f * s, 58f * s, 46f * s)
    cubicTo(62f * s, 38f * s, 60f * s, 26f * s, 62f * s, 18f * s)
    close()
}

private fun createCrownPath(s: Float): Path = Path().apply {
    moveTo(26f * s, 78f * s)
    lineTo(34f * s, 40f * s)
    lineTo(52f * s, 56f * s)
    lineTo(60f * s, 32f * s)
    lineTo(68f * s, 56f * s)
    lineTo(86f * s, 40f * s)
    lineTo(94f * s, 78f * s)
    close()
}

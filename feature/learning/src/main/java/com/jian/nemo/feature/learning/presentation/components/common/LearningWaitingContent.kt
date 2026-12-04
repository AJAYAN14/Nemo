package com.jian.nemo.feature.learning.presentation.components.common

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.R as DesignR
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.LearningPalette
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.feature.learning.R
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay

/**
 * 等待界面的纯色背景层
 * 可挂载在最外层容器，供顶部导航按钮进行 Backdrop 采样
 */
@Composable
fun WaitingBackground(
    backdrop: LayerBackdrop,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = MaterialTheme.colorScheme.primaryContainer,
    onControllerReady: ((triggerCenterBlast: () -> Unit) -> Unit)? = null
) {
    val backgroundColor = if (isDark) {
        LearningPalette.WaitingBgDark
    } else {
        LearningPalette.WaitingBgLight
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .layerBackdrop(backdrop)
            .background(backgroundColor)
    )
}

@Composable
fun WaitingContent(
    until: Long,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    onRest: (() -> Unit)? = null,
    completedCount: Int = 0,
    queueCount: Int = 0,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    backdrop: LayerBackdrop? = null,
    onTriggerCenterBlast: (() -> Unit)? = null,
    showBackground: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val localBackdrop = rememberLayerBackdrop()
    val chamberBackdrop = backdrop ?: localBackdrop

    val initialRemainingSeconds = remember(until) {
        val diff = (until - System.currentTimeMillis()) / 1000
        diff.coerceAtLeast(0L)
    }
    var remainingSeconds by remember(until) { mutableStateOf(initialRemainingSeconds) }

    LaunchedEffect(until) {
        while (true) {
            val now = System.currentTimeMillis()
            val diff = (until - now) / 1000
            if (diff <= 0) {
                remainingSeconds = 0L
                onContinue()
                break
            }
            remainingSeconds = diff
            delay(1000L)
        }
    }

    val hours = (remainingSeconds / 3600).coerceAtLeast(0L)
    val minutes = ((remainingSeconds % 3600) / 60).coerceAtLeast(0L)
    val seconds = (remainingSeconds % 60).coerceAtLeast(0L)
    val timeFormatted = if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp >= 600
    val isTabletLandscape = isTablet && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val timeFontSize = when {
        hours > 0 -> 38.sp
        isTablet -> 60.sp
        else -> 52.sp
    }

    val textPrimary = if (isDark) LearningPalette.WaitingTextPrimaryDark else LearningPalette.WaitingTextPrimaryLight
    val textSecondary = if (isDark) LearningPalette.WaitingTextSecondaryDark else LearningPalette.WaitingTextSecondaryLight
    val textMuted = if (isDark) LearningPalette.WaitingTextMutedDark else LearningPalette.WaitingTextMutedLight
    val cardBg = if (isDark) LearningPalette.WaitingCardBgDark else LearningPalette.WaitingCardBgLight
    val dividerColor = if (isDark) LearningPalette.WaitingDividerDark else LearningPalette.WaitingDividerLight
    val badgeBg = if (isDark) LearningPalette.TeaBadgeBgDark else LearningPalette.TeaBadgeBgLight
    val badgeTint = if (isDark) LearningPalette.TeaAmberDark else LearningPalette.TeaAmberLight
    val restBtnBg = if (isDark) LearningPalette.WaitingRestBtnDark else LearningPalette.WaitingRestBtnLight
    val restBtnText = if (isDark) LearningPalette.WaitingRestBtnTextDark else LearningPalette.WaitingRestBtnTextLight

    val learnAheadIcon = remember {
        ImageVector.Builder(
            name = "LearnAheadIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 4f)
                lineTo(15f, 12f)
                lineTo(5f, 20f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(19f, 5f)
                lineTo(19f, 19f)
            }
        }.build()
    }

    val coffeeRestIcon = remember(restBtnText) {
        ImageVector.Builder(
            name = "CoffeeRestIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(restBtnText),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 8f)
                horizontalLineTo(19f)
                arcTo(4f, 4f, 0f, false, true, 19f, 16f)
                horizontalLineTo(18f)
                moveTo(2f, 8f)
                horizontalLineTo(18f)
                verticalLineTo(17f)
                arcTo(4f, 4f, 0f, false, true, 14f, 21f)
                horizontalLineTo(6f)
                arcTo(4f, 4f, 0f, false, true, 2f, 17f)
                verticalLineTo(8f)
                close()
                moveTo(6f, 2f)
                lineTo(6f, 5f)
                moveTo(10f, 2f)
                lineTo(10f, 5f)
                moveTo(14f, 2f)
                lineTo(14f, 5f)
            }
        }.build()
    }

    @Composable
    fun CoolingStatusBadge() {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(badgeBg)
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(badgeTint)
                )
                Text(
                    text = stringResource(R.string.learn_cooldown_cooling_title),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = badgeTint
                )
            }
        }
    }

    @Composable
    fun QueueStatsCard() {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedRectangle(18.dp))
                .background(cardBg)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.learn_cooldown_learned_this_round),
                        fontSize = 11.sp,
                        color = textMuted
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.learn_cooldown_word_count, completedCount),
                        fontSize = if (isTablet) 19.sp else 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(dividerColor)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.learn_cooldown_to_consolidate),
                        fontSize = 11.sp,
                        color = textMuted
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.learn_cooldown_word_count, queueCount),
                        fontSize = if (isTablet) 19.sp else 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }

    @Composable
    fun ActionButtons() {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onContinue()
                },
                backgroundColor = MaterialTheme.colorScheme.primary,
                shape = RoundedRectangle(16.dp),
                elevation = 0.dp,
                useSoftShadow = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = learnAheadIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.learn_cooldown_btn_review_ahead),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            if (onRest != null) {
                LiquidButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRest()
                    },
                    backgroundColor = restBtnBg,
                    shape = RoundedRectangle(16.dp),
                    elevation = 0.dp,
                    useSoftShadow = false,
                    highlight = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = coffeeRestIcon,
                            contentDescription = null,
                            tint = restBtnText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.learn_cooldown_btn_take_rest),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = restBtnText
                        )
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (showBackground) {
            WaitingBackground(
                backdrop = chamberBackdrop,
                isDark = isDark
            )
        }

        if (isTabletLandscape) {
            Row(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 32.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(5f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TeaBreakIllustration(
                        isDark = isDark,
                        modifier = Modifier.size(width = 240.dp, height = 192.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    CoolingStatusBadge()
                    Spacer(modifier = Modifier.height(14.dp))
                    OdometerCountdownText(
                        timeFormatted = timeFormatted,
                        fontSize = timeFontSize,
                        color = textPrimary
                    )
                }

                Column(
                    modifier = Modifier.weight(7f),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.learn_cooldown_no_expired_cards),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            color = textPrimary
                        )
                        Text(
                            text = stringResource(R.string.learn_cooldown_desc),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Normal,
                            lineHeight = 22.sp,
                            color = textSecondary,
                            modifier = Modifier.widthIn(max = 360.dp)
                        )
                    }

                    QueueStatsCard()
                    ActionButtons()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .then(if (isTablet) Modifier.widthIn(max = 440.dp) else Modifier)
                    .fillMaxSize()
                    .padding(horizontal = if (showBackground) 24.dp else 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isTablet) 24.dp else 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TeaBreakIllustration(
                        isDark = isDark,
                        modifier = if (isTablet) Modifier.size(width = 240.dp, height = 192.dp) else Modifier.size(width = 220.dp, height = 176.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    CoolingStatusBadge()

                    Spacer(modifier = Modifier.height(12.dp))

                    OdometerCountdownText(
                        timeFormatted = timeFormatted,
                        fontSize = timeFontSize,
                        color = textPrimary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.learn_cooldown_no_expired_cards),
                        fontSize = if (isTablet) 22.sp else 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        color = textPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.learn_cooldown_desc),
                        fontSize = if (isTablet) 14.5.sp else 13.5.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = if (isTablet) 22.sp else 21.sp,
                        textAlign = TextAlign.Center,
                        color = textSecondary,
                        modifier = Modifier.widthIn(max = if (isTablet) 360.dp else 296.dp)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QueueStatsCard()
                    ActionButtons()
                }
            }
        }
    }
}

@Composable
private fun OdometerCountdownText(
    timeFormatted: String,
    fontSize: androidx.compose.ui.unit.TextUnit,
    color: Color,
    modifier: Modifier = Modifier
) {
    val digitFontFamily = remember {
        FontFamily(Font(DesignR.font.sf_text_medium, FontWeight.Medium))
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        timeFormatted.forEachIndexed { index, char ->
            if (char == ':') {
                Text(
                    text = ":",
                    fontSize = fontSize,
                    fontFamily = digitFontFamily,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-1).sp,
                    color = color,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            } else {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        (slideInVertically { height -> -height } + fadeIn()) togetherWith
                            (slideOutVertically { height -> height } + fadeOut()) using
                            SizeTransform(clip = false)
                    },
                    label = "WaitingOdometerDigit_$index"
                ) { digitChar ->
                    Text(
                        text = digitChar.toString(),
                        fontSize = fontSize,
                        fontFamily = digitFontFamily,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-1).sp,
                        color = color,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

/**
 * 原生矢量绘制的「窗边热茶」动态插画
 * 包含暖阳呼吸背景圆、陶瓷茶杯、清茶水面与三缕错开相位上升的热气
 */
@Composable
private fun TeaBreakIllustration(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "TeaBreakTransition")

    val sunScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SunScale"
    )

    val steamPhase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SteamPhase1"
    )

    val steamPhase2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, delayMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SteamPhase2"
    )

    val steamPhase3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, delayMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SteamPhase3"
    )

    val sunBg = if (isDark) LearningPalette.TeaSunBgDark else LearningPalette.TeaSunBgLight
    val sunDot = if (isDark) LearningPalette.TeaSunDotDark else LearningPalette.TeaSunDotLight
    val cupBody = if (isDark) LearningPalette.TeaCupBodyDark else LearningPalette.WaitingBgLight
    val cupStroke = if (isDark) LearningPalette.TeaCupStrokeDark else LearningPalette.TeaCupStrokeLight
    val saucer = if (isDark) LearningPalette.TeaSaucerDark else LearningPalette.TeaSaucerLight
    val teaLiquid = if (isDark) LearningPalette.TeaLiquidDark else LearningPalette.TeaLiquidLight
    val steamColor = if (isDark) LearningPalette.TeaSteamDark else LearningPalette.TeaSteamLight

    Canvas(modifier = modifier) {
        val sx = size.width / 220f
        val sy = size.height / 176f
        val scaleUnit = minOf(sx, sy)

        fun px(v: Float) = v * scaleUnit

        // 1. 暖阳背景圆与点缀小太阳
        drawCircle(
            color = sunBg,
            radius = px(64f * sunScale),
            center = Offset(px(110f), px(86f))
        )
        drawCircle(
            color = sunDot,
            radius = px(14f),
            center = Offset(px(152f), px(52f))
        )

        // 2. 三缕上升热气（在上升过程中平滑淡入后淡出）
        fun drawSteam(
            phase: Float,
            baseX: Float,
            startY: Float,
            endY: Float,
            swing: Float
        ) {
            val alpha = when {
                phase < 0.35f -> (phase / 0.35f) * 0.55f
                else -> ((1f - phase) / 0.65f) * 0.55f
            }.coerceIn(0f, 1f)
            val riseY = -phase * px(20f)
            val path = Path().apply {
                moveTo(px(baseX), px(startY))
                cubicTo(
                    px(baseX - swing), px((startY + endY) * 0.55f),
                    px(baseX + swing), px((startY + endY) * 0.45f),
                    px(baseX), px(endY)
                )
            }
            translate(top = riseY) {
                drawPath(
                    path = path,
                    color = steamColor.copy(alpha = alpha),
                    style = Stroke(width = px(2.5f), cap = StrokeCap.Round)
                )
            }
        }

        drawSteam(phase = steamPhase1, baseX = 92f, startY = 70f, endY = 44f, swing = 5f)
        drawSteam(phase = steamPhase2, baseX = 110f, startY = 66f, endY = 38f, swing = -5f)
        drawSteam(phase = steamPhase3, baseX = 128f, startY = 70f, endY = 46f, swing = 5f)

        // 3. 茶托盘
        drawOval(
            color = saucer,
            topLeft = Offset(px(56f), px(128f)),
            size = Size(px(108f), px(20f))
        )

        // 4. 茶杯把手
        val handlePath = Path().apply {
            moveTo(px(144f), px(92f))
            cubicTo(
                px(158f), px(92f),
                px(158f), px(118f),
                px(142f), px(118f)
            )
        }
        drawPath(
            path = handlePath,
            color = cupStroke,
            style = Stroke(width = px(5f), cap = StrokeCap.Round)
        )

        // 5. 茶杯主体
        val cupPath = Path().apply {
            moveTo(px(74f), px(84f))
            lineTo(px(146f), px(84f))
            lineTo(px(146f), px(112f))
            cubicTo(
                px(146f), px(127f),
                px(132f), px(137f),
                px(110f), px(137f)
            )
            cubicTo(
                px(88f), px(137f),
                px(74f), px(127f),
                px(74f), px(112f)
            )
            close()
        }
        drawPath(path = cupPath, color = cupBody)
        drawPath(
            path = cupPath,
            color = cupStroke,
            style = Stroke(width = px(2.5f), join = StrokeJoin.Round)
        )

        // 6. 杯口与清茶水面
        drawOval(
            color = cupBody,
            topLeft = Offset(px(74f), px(75f)),
            size = Size(px(72f), px(18f))
        )
        drawOval(
            color = cupStroke,
            topLeft = Offset(px(74f), px(75f)),
            size = Size(px(72f), px(18f)),
            style = Stroke(width = px(2.5f))
        )
        drawOval(
            color = teaLiquid,
            topLeft = Offset(px(80f), px(79f)),
            size = Size(px(60f), px(12f))
        )

        // 7. 茶汤小叶片点缀
        val leafPath = Path().apply {
            moveTo(px(104f), px(85f))
            cubicTo(
                px(106f), px(81f),
                px(112f), px(81f),
                px(115f), px(85f)
            )
            cubicTo(
                px(111f), px(87f),
                px(107f), px(87f),
                px(104f), px(85f)
            )
            close()
        }
        drawPath(path = leafPath, color = cupBody)
    }
}

@Composable
private fun WaitingPreviewScaffold(isDark: Boolean) {
    NemoTheme(darkTheme = isDark) {
        val backdrop = rememberLayerBackdrop()
        val until = remember { System.currentTimeMillis() + 1_182_000L }
        Box(modifier = Modifier.fillMaxSize()) {
            WaitingBackground(
                backdrop = backdrop,
                isDark = isDark
            )
            WaitingContent(
                until = until,
                onContinue = {},
                onRest = {},
                completedCount = 14,
                queueCount = 6,
                isDark = isDark,
                backdrop = backdrop,
                showBackground = false,
                modifier = Modifier.padding(top = 60.dp)
            )
            LearnHeader(
                learningMode = LearningMode.Word,
                completedCount = 14,
                dailyGoal = 20,
                totalCount = 6,
                onClose = {},
                canUndo = true,
                onUndo = {},
                queueNewCount = 0,
                queueLearningCount = 4,
                queueReviewCount = 2,
                queueRelearnCount = 0,
                backdrop = backdrop
            )
        }
    }
}

@Preview(name = "Phone Light", widthDp = 390, heightDp = 844)
@Composable
private fun WaitingContentPhoneLightPreview() {
    WaitingPreviewScaffold(isDark = false)
}

@Preview(
    name = "Phone Dark",
    widthDp = 390,
    heightDp = 844,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun WaitingContentPhoneDarkPreview() {
    WaitingPreviewScaffold(isDark = true)
}

@Preview(name = "Tablet Landscape", widthDp = 960, heightDp = 600)
@Composable
private fun WaitingContentTabletLandscapePreview() {
    WaitingPreviewScaffold(isDark = false)
}

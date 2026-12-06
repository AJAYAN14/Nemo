package com.jian.nemo.feature.test.components

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoDanger
import com.jian.nemo.core.designsystem.theme.NemoDangerDark
import com.jian.nemo.core.designsystem.theme.NemoKonfettiColors
import com.jian.nemo.core.designsystem.theme.NemoPrimary
import com.jian.nemo.core.designsystem.theme.NemoPrimaryDark
import com.jian.nemo.core.designsystem.theme.NemoSecondary
import com.jian.nemo.core.designsystem.theme.NemoSecondaryDark
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.NemoWarning
import com.jian.nemo.core.designsystem.theme.NemoWarningDark
import com.jian.nemo.core.designsystem.theme.TestResultPalette
import com.jian.nemo.core.domain.model.TestQuestion
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.feature.test.R
import kotlinx.coroutines.delay
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max

/**
 * 通用测试结果展示组件
 * @param correctAnswers 答对题目数
 * @param totalQuestions 总题目数
 * @param wrongAnswers 错题列表
 * @param startTimeMillis 测试开始时间戳（毫秒）
 * @param endTimeMillis 测试结束时间戳（毫秒）
 * @param actualWordCount 实际使用的单词数量（混合测试时使用）
 * @param actualGrammarCount 实际使用的语法数量（混合测试时使用）
 * @param todayTestCount 今日累计测试次数
 * @param todayAccuracy 今日累计平均正确率（0f - 1f）
 * @param onRetakeTest 重新测试回调
 * @param onExitTest 退出测试回调
 */
@SuppressLint("MissingPermission")
@Composable
fun TestResultComponent(
    correctAnswers: Int,
    totalQuestions: Int,
    wrongAnswers: List<TestQuestion>,
    startTimeMillis: Long,
    endTimeMillis: Long,
    actualWordCount: Int = 0,
    actualGrammarCount: Int = 0,
    todayTestCount: Int = 0,
    todayAccuracy: Float = 0f,
    onRetakeTest: () -> Unit,
    onExitTest: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val isInspection = LocalInspectionMode.current

    val accuracy = if (totalQuestions > 0) (correctAnswers * 100) / totalQuestions else 0
    val wrongAnswersCount = max(0, totalQuestions - correctAnswers)
    val timeElapsedMillis = max(0L, endTimeMillis - startTimeMillis)
    val timeElapsedSeconds = (timeElapsedMillis / 1000).toInt()
    val timeFormatted = String.format(
        Locale.getDefault(),
        "%02d:%02d",
        timeElapsedSeconds / 60,
        timeElapsedSeconds % 60
    )

    val windowBackground = if (isDark) colorScheme.background else Color.White
    val cardBackground = if (isDark) colorScheme.surface else Color.White
    val sideBorderColor = if (isDark) TestResultPalette.CardBorderSideDark else TestResultPalette.CardBorderSideLight
    val bottomBorderColor = if (isDark) TestResultPalette.CardBorderBottomDark else TestResultPalette.CardBorderBottomLight
    val primaryColor = if (isDark) NemoPrimaryDark else NemoPrimary
    val correctColor = if (isDark) NemoSecondaryDark else NemoSecondary
    val wrongColor = if (isDark) NemoDangerDark else NemoDanger
    val timeDotColor = if (isDark) NemoWarningDark else NemoWarning
    val accuracyColor = getAccuracyColor(accuracy)
    val textPrimary = colorScheme.onSurface
    val textSecondary = if (isDark) TestResultPalette.BadgeTextDark else TestResultPalette.BadgeTextLight
    val badgeBg = if (isDark) TestResultPalette.BadgeSurfaceDark else TestResultPalette.BadgeSurfaceLight

    val context = LocalContext.current
    var showConfetti by remember { mutableStateOf(false) }

    var targetProgress by remember { mutableFloatStateOf(if (isInspection) accuracy / 100f else 0f) }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "accuracy_progress"
    )
    val displayedAccuracy = if (isInspection) accuracy else (animatedProgress * 100).toInt()

    LaunchedEffect(accuracy, isInspection) {
        if (isInspection) return@LaunchedEffect
        targetProgress = accuracy / 100f

        if (accuracy > 0) {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            delay(900)
            if (vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(80)
                }
            }

            if (accuracy > 85) {
                delay(150)
                if (vibrator.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(80)
                    }
                }
                showConfetti = true
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(windowBackground)
    ) {
        val isTabletLandscape = maxWidth >= 680.dp && maxWidth > maxHeight
        val isTabletPortrait = maxWidth >= 600.dp && !isTabletLandscape

        if (isTabletLandscape) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                val viewportHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = viewportHeight)
                            .padding(horizontal = 36.dp, vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 920.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(36.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(0.42f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                DarumaMascotDisplay(
                                    actualAccuracy = accuracy,
                                    accuracyColor = accuracyColor,
                                    isDark = isDark,
                                    darumaSize = 172.dp
                                )
                                AccuracySummaryText(
                                    accuracy = displayedAccuracy,
                                    actualAccuracy = accuracy,
                                    totalQuestions = totalQuestions,
                                    wrongCount = wrongAnswersCount,
                                    accuracyColor = accuracyColor,
                                    badgeBg = badgeBg,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Column(
                                modifier = Modifier.weight(0.58f),
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                ResultMetricsSection(
                                    correctAnswers = correctAnswers,
                                    wrongAnswersCount = wrongAnswersCount,
                                    totalQuestions = totalQuestions,
                                    timeFormatted = timeFormatted,
                                    todayTestCount = todayTestCount,
                                    todayAccuracy = todayAccuracy,
                                    actualWordCount = actualWordCount,
                                    actualGrammarCount = actualGrammarCount,
                                    correctColor = correctColor,
                                    wrongColor = wrongColor,
                                    timeDotColor = timeDotColor,
                                    primaryColor = primaryColor,
                                    cardBackground = cardBackground,
                                    sideBorderColor = sideBorderColor,
                                    bottomBorderColor = bottomBorderColor,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    isDark = isDark
                                )

                                ResultActionButtons(
                                    cardBackground = cardBackground,
                                    sideBorderColor = sideBorderColor,
                                    primaryColor = primaryColor,
                                    textPrimary = textPrimary,
                                    onExitTest = onExitTest,
                                    onRetakeTest = onRetakeTest
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val contentMaxWidth = if (isTabletPortrait) 560.dp else 520.dp
            val darumaSize = if (isTabletPortrait) 152.dp else 134.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = contentMaxWidth),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        HeroSummaryHeader(
                            accuracy = displayedAccuracy,
                            actualAccuracy = accuracy,
                            totalQuestions = totalQuestions,
                            wrongCount = wrongAnswersCount,
                            accuracyColor = accuracyColor,
                            badgeBg = badgeBg,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            isDark = isDark,
                            darumaSize = darumaSize
                        )

                        ResultMetricsSection(
                            correctAnswers = correctAnswers,
                            wrongAnswersCount = wrongAnswersCount,
                            totalQuestions = totalQuestions,
                            timeFormatted = timeFormatted,
                            todayTestCount = todayTestCount,
                            todayAccuracy = todayAccuracy,
                            actualWordCount = actualWordCount,
                            actualGrammarCount = actualGrammarCount,
                            correctColor = correctColor,
                            wrongColor = wrongColor,
                            timeDotColor = timeDotColor,
                            primaryColor = primaryColor,
                            cardBackground = cardBackground,
                            sideBorderColor = sideBorderColor,
                            bottomBorderColor = bottomBorderColor,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            isDark = isDark
                        )
                    }
                }

                ResultActionButtons(
                    cardBackground = cardBackground,
                    sideBorderColor = sideBorderColor,
                    primaryColor = primaryColor,
                    textPrimary = textPrimary,
                    onExitTest = onExitTest,
                    onRetakeTest = onRetakeTest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = contentMaxWidth)
                        .padding(top = 8.dp, bottom = 20.dp)
                )
            }
        }

        if (!isInspection) {
            AnimatedVisibility(
                visible = showConfetti,
                enter = fadeIn(animationSpec = tween(500)),
                exit = fadeOut(animationSpec = tween(1500)),
                modifier = Modifier.fillMaxSize()
            ) {
                val party = Party(
                    speed = 0f,
                    maxSpeed = 30f,
                    damping = 0.9f,
                    spread = 360,
                    colors = NemoKonfettiColors,
                    emitter = Emitter(duration = 100, TimeUnit.MILLISECONDS).max(100),
                    position = Position.Relative(0.5, 0.3)
                )

                KonfettiView(
                    modifier = Modifier.fillMaxSize(),
                    parties = listOf(party)
                )
            }
        }
    }
}

@Composable
private fun ResultMetricsSection(
    correctAnswers: Int,
    wrongAnswersCount: Int,
    totalQuestions: Int,
    timeFormatted: String,
    todayTestCount: Int,
    todayAccuracy: Float,
    actualWordCount: Int,
    actualGrammarCount: Int,
    correctColor: Color,
    wrongColor: Color,
    timeDotColor: Color,
    primaryColor: Color,
    cardBackground: Color,
    sideBorderColor: Color,
    bottomBorderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    isDark: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HeavyOutlineMetricCard(
                label = stringResource(R.string.test_result_stat_correct_title),
                valueText = buildAnnotatedString {
                    withStyle(SpanStyle(color = correctColor, fontWeight = FontWeight.Bold, fontSize = 21.sp)) {
                        append(correctAnswers.toString())
                    }
                    withStyle(SpanStyle(color = textSecondary.copy(alpha = 0.6f), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)) {
                        append(" ")
                        append(stringResource(R.string.test_result_format_total_slash, totalQuestions))
                    }
                },
                dotColor = correctColor,
                cardBackground = cardBackground,
                sideBorderColor = sideBorderColor,
                bottomBorderColor = bottomBorderColor,
                labelColor = textSecondary,
                modifier = Modifier.weight(1f)
            )

            HeavyOutlineMetricCard(
                label = stringResource(R.string.test_result_stat_wrong_title),
                valueText = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = if (wrongAnswersCount > 0) wrongColor else textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp
                        )
                    ) {
                        append(wrongAnswersCount.toString())
                    }
                    withStyle(SpanStyle(color = textSecondary.copy(alpha = 0.6f), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)) {
                        append(" ")
                        append(stringResource(R.string.test_result_unit_question))
                    }
                },
                dotColor = if (wrongAnswersCount > 0) wrongColor else textSecondary,
                cardBackground = cardBackground,
                sideBorderColor = sideBorderColor,
                bottomBorderColor = bottomBorderColor,
                labelColor = textSecondary,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HeavyOutlineMetricCard(
                label = stringResource(R.string.test_result_stat_time_title),
                valueText = buildAnnotatedString {
                    withStyle(SpanStyle(color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 21.sp)) {
                        append(timeFormatted)
                    }
                },
                dotColor = timeDotColor,
                cardBackground = cardBackground,
                sideBorderColor = sideBorderColor,
                bottomBorderColor = bottomBorderColor,
                labelColor = textSecondary,
                modifier = Modifier.weight(1f)
            )

            HeavyOutlineMetricCard(
                label = stringResource(R.string.test_result_format_today_label, todayTestCount),
                valueText = buildAnnotatedString {
                    withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Bold, fontSize = 21.sp)) {
                        append(stringResource(R.string.test_result_accuracy_format, (todayAccuracy * 100).toInt()))
                    }
                },
                dotColor = primaryColor,
                cardBackground = cardBackground,
                sideBorderColor = sideBorderColor,
                bottomBorderColor = bottomBorderColor,
                labelColor = textSecondary,
                modifier = Modifier.weight(1f)
            )
        }

        if (actualWordCount > 0 && actualGrammarCount > 0) {
            ContentAnalysisSection(
                wordCount = actualWordCount,
                grammarCount = actualGrammarCount,
                cardBackground = cardBackground,
                sideBorderColor = sideBorderColor,
                bottomBorderColor = bottomBorderColor,
                textSecondary = textSecondary,
                isDark = isDark
            )
        }
    }
}

@Composable
private fun ResultActionButtons(
    cardBackground: Color,
    sideBorderColor: Color,
    primaryColor: Color,
    textPrimary: Color,
    onExitTest: () -> Unit,
    onRetakeTest: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val buttonShape = RoundedRectangle(24.dp)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidButton(
            onClick = onExitTest,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            backgroundColor = cardBackground,
            shape = buttonShape,
            border = BorderStroke(1.5.dp, sideBorderColor),
            elevation = 4.dp,
            useSoftShadow = true,
            isInteractive = true,
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.test_result_btn_back_menu),
                color = textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        LiquidButton(
            onClick = onRetakeTest,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            backgroundColor = primaryColor,
            shape = buttonShape,
            isInteractive = true,
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.test_result_btn_retake),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun HeroSummaryHeader(
    accuracy: Int,
    actualAccuracy: Int,
    totalQuestions: Int,
    wrongCount: Int,
    accuracyColor: Color,
    badgeBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    isDark: Boolean,
    darumaSize: Dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AccuracySummaryText(
            accuracy = accuracy,
            actualAccuracy = actualAccuracy,
            totalQuestions = totalQuestions,
            wrongCount = wrongCount,
            accuracyColor = accuracyColor,
            badgeBg = badgeBg,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            modifier = Modifier.weight(1f)
        )

        DarumaMascotDisplay(
            actualAccuracy = actualAccuracy,
            accuracyColor = accuracyColor,
            isDark = isDark,
            darumaSize = darumaSize
        )
    }
}

@Composable
private fun AccuracySummaryText(
    accuracy: Int,
    actualAccuracy: Int,
    totalQuestions: Int,
    wrongCount: Int,
    accuracyColor: Color,
    badgeBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    textAlign: TextAlign = TextAlign.Start
) {
    val subtitleText = when {
        actualAccuracy == 100 -> stringResource(R.string.test_result_sub_perfect, totalQuestions)
        actualAccuracy >= 80 -> stringResource(R.string.test_result_sub_great, wrongCount)
        actualAccuracy >= 60 -> stringResource(R.string.test_result_sub_good, wrongCount)
        else -> stringResource(R.string.test_result_sub_cheer, totalQuestions)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedRectangle(999.dp),
            color = badgeBg
        ) {
            Text(
                text = stringResource(R.string.test_result_badge_accuracy),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = textSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.padding(top = 2.dp)
        ) {
            Text(
                text = accuracy.toString(),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 52.sp,
                    lineHeight = 52.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.5).sp,
                    fontFeatureSettings = "tnum"
                ),
                color = accuracyColor
            )
            Text(
                text = "%",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = accuracyColor,
                modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
            )
        }

        Text(
            text = getMotivationalQuote(actualAccuracy),
            fontSize = 17.5.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            color = textPrimary,
            textAlign = textAlign,
            modifier = Modifier.padding(top = 2.dp)
        )

        Text(
            text = subtitleText,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = textSecondary,
            textAlign = textAlign
        )
    }
}

@Composable
private fun DarumaMascotDisplay(
    actualAccuracy: Int,
    accuracyColor: Color,
    isDark: Boolean,
    darumaSize: Dp
) {
    val darumaRes = when {
        actualAccuracy == 100 -> R.drawable.img_test_result_daruma_perfect
        actualAccuracy >= 80 -> R.drawable.img_test_result_daruma_great
        actualAccuracy >= 60 -> R.drawable.img_test_result_daruma_good
        else -> R.drawable.img_test_result_daruma_cheer
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(darumaSize + 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(darumaSize + 2.dp)
        ) {
            if (isDark) {
                Canvas(modifier = Modifier.size(darumaSize * 0.85f)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accuracyColor.copy(alpha = 0.22f), Color.Transparent)
                        )
                    )
                }
            }
            Image(
                painter = painterResource(id = darumaRes),
                contentDescription = stringResource(R.string.test_result_cd_daruma),
                modifier = Modifier
                    .size(darumaSize)
                    .graphicsLayer { rotationZ = 4f }
            )
        }

        val shadowColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
        Canvas(
            modifier = Modifier
                .width(darumaSize * 0.62f)
                .height(8.dp)
        ) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(shadowColor, Color.Transparent),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.width / 2f
                )
            )
        }
    }
}

/**
 * 底部加重描边容器：利用同曲率 G2 底层托出 4dp 厚实底边，保证圆角边缘无缝顺滑
 */
@Composable
private fun HeavyBottomOutlineCard(
    cardBackground: Color,
    sideBorderColor: Color,
    bottomBorderColor: Color,
    modifier: Modifier = Modifier,
    shape: RoundedRectangle = RoundedRectangle(20.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .background(color = bottomBorderColor, shape = shape)
            .padding(bottom = 2.5.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = cardBackground,
            border = BorderStroke(1.5.dp, sideBorderColor),
            shadowElevation = 0.dp
        ) {
            Box(content = content)
        }
    }
}

@Composable
private fun HeavyOutlineMetricCard(
    label: String,
    valueText: androidx.compose.ui.text.AnnotatedString,
    dotColor: Color,
    cardBackground: Color,
    sideBorderColor: Color,
    bottomBorderColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    HeavyBottomOutlineCard(
        cardBackground = cardBackground,
        sideBorderColor = sideBorderColor,
        bottomBorderColor = bottomBorderColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = labelColor
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

/**
 * 内容分布分析组件
 */
@Composable
fun ContentAnalysisSection(
    wordCount: Int,
    grammarCount: Int,
    cardBackground: Color,
    sideBorderColor: Color,
    bottomBorderColor: Color,
    textSecondary: Color,
    isDark: Boolean
) {
    val total = wordCount + grammarCount
    val wordWeight = if (total > 0) wordCount.toFloat() / total else 1f
    val wordPercent = (wordWeight * 100).toInt()
    val grammarPercent = 100 - wordPercent
    val wordColor = if (isDark) TestResultPalette.ContentWordTrackDark else TestResultPalette.ContentWordTrackLight
    val grammarColor = if (isDark) TestResultPalette.ContentGrammarTrackDark else TestResultPalette.ContentGrammarTrackLight

    HeavyBottomOutlineCard(
        cardBackground = cardBackground,
        sideBorderColor = sideBorderColor,
        bottomBorderColor = bottomBorderColor,
        shape = RoundedRectangle(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.test_result_format_words_percent, wordPercent),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedRectangle(999.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(wordWeight.coerceAtLeast(0.01f))
                        .clip(RoundedRectangle(999.dp))
                        .background(wordColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight((1f - wordWeight).coerceAtLeast(0.01f))
                        .clip(RoundedRectangle(999.dp))
                        .background(grammarColor)
                )
            }

            Text(
                text = stringResource(R.string.test_result_format_grammars_percent, grammarPercent),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = textSecondary,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
            )
        }
    }
}

/**
 * 根据正确率获取颜色 (现代高对比色彩配色)
 */
@Composable
fun getAccuracyColor(accuracy: Int): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when {
        accuracy >= 80 -> if (isDark) NemoSecondaryDark else NemoSecondary
        accuracy >= 60 -> if (isDark) NemoWarningDark else NemoWarning
        else -> if (isDark) NemoDangerDark else NemoDanger
    }
}

/**
 * 获取激励性语句
 */
@Composable
fun getMotivationalQuote(accuracy: Int): String {
    return when {
        accuracy == 100 -> stringResource(R.string.test_result_quote_perfect)
        accuracy >= 80 -> stringResource(R.string.test_result_quote_great)
        accuracy >= 60 -> stringResource(R.string.test_result_quote_good)
        else -> stringResource(R.string.test_result_quote_cheer)
    }
}

@Preview(name = "0% 待巩固 - 浅色纯白", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun TestResultCheerLightPreview() {
    NemoTheme(darkTheme = false) {
        TestResultComponent(
            correctAnswers = 0,
            totalQuestions = 10,
            wrongAnswers = emptyList(),
            startTimeMillis = 0L,
            endTimeMillis = 601_000L,
            todayTestCount = 2,
            todayAccuracy = 0f,
            onRetakeTest = {},
            onExitTest = {}
        )
    }
}

@Preview(name = "100% 满分 - 浅色纯白", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun TestResultPerfectLightPreview() {
    NemoTheme(darkTheme = false) {
        TestResultComponent(
            correctAnswers = 10,
            totalQuestions = 10,
            wrongAnswers = emptyList(),
            startTimeMillis = 0L,
            endTimeMillis = 102_000L,
            actualWordCount = 7,
            actualGrammarCount = 3,
            todayTestCount = 5,
            todayAccuracy = 0.88f,
            onRetakeTest = {},
            onExitTest = {}
        )
    }
}

@Preview(name = "90% 优秀 - 深色模式", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun TestResultGreatDarkPreview() {
    NemoTheme(darkTheme = true) {
        TestResultComponent(
            correctAnswers = 9,
            totalQuestions = 10,
            wrongAnswers = emptyList(),
            startTimeMillis = 0L,
            endTimeMillis = 134_000L,
            todayTestCount = 4,
            todayAccuracy = 0.78f,
            onRetakeTest = {},
            onExitTest = {}
        )
    }
}

@Preview(name = "平板横屏 100% - 浅色纯白", showBackground = true, widthDp = 1024, heightDp = 640)
@Composable
private fun TestResultTabletLandscapeLightPreview() {
    NemoTheme(darkTheme = false) {
        TestResultComponent(
            correctAnswers = 10,
            totalQuestions = 10,
            wrongAnswers = emptyList(),
            startTimeMillis = 0L,
            endTimeMillis = 102_000L,
            actualWordCount = 7,
            actualGrammarCount = 3,
            todayTestCount = 5,
            todayAccuracy = 0.88f,
            onRetakeTest = {},
            onExitTest = {}
        )
    }
}

@Preview(name = "平板横屏 0% - 深色模式", showBackground = true, widthDp = 1024, heightDp = 640)
@Composable
private fun TestResultTabletLandscapeDarkPreview() {
    NemoTheme(darkTheme = true) {
        TestResultComponent(
            correctAnswers = 0,
            totalQuestions = 10,
            wrongAnswers = emptyList(),
            startTimeMillis = 0L,
            endTimeMillis = 601_000L,
            todayTestCount = 2,
            todayAccuracy = 0f,
            onRetakeTest = {},
            onExitTest = {}
        )
    }
}

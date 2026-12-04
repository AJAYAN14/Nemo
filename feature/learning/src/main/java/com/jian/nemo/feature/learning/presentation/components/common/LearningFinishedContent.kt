package com.jian.nemo.feature.learning.presentation.components.common

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.R as DesignR
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.BentoColors
import com.jian.nemo.core.designsystem.theme.LearningPalette
import com.jian.nemo.core.designsystem.theme.NemoKonfettiColors
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.dialog.BonusMode
import com.jian.nemo.core.ui.component.dialog.BonusStudyDialog
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.feature.learning.R
import com.jian.nemo.feature.learning.presentation.components.dialogs.DailyAchievementShareDialog
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * 学习微会话及每日目标达成结算页面组件。
 *
 * 采用 Bento 便当格布局呈现核心战报、24 格离散分段构成进度、复习预估与加餐入口。
 */
@Composable
fun LearningFinishedContent(
    title: String = stringResource(R.string.learning_finished_default_title),
    subtitle: String = stringResource(R.string.learning_finished_default_subtitle),
    completedToday: Int = 0,
    dailyGoal: Int = 20,
    sessionDurationSeconds: Long = 0L,
    sessionMaxCombo: Int = 0,
    sessionNewCount: Int = 0,
    sessionReviewCount: Int = 0,
    sessionRelearnCount: Int = 0,
    tomorrowReviewForecastCount: Int = 0,
    todayDueReviewCount: Int = 0,
    dailyStreak: Int = 1,
    isGrandAchievement: Boolean = false,
    showShareDialog: Boolean = false,
    onDismissShareDialog: () -> Unit = {},
    onConfirmBonus: (Int, BonusMode) -> Unit = { _, _ -> },
    onBackClick: () -> Unit = {},
    showBonusCard: Boolean = true,
    showNextGroupButton: Boolean = false,
    onNextGroupClick: () -> Unit = {},
    topContentPadding: androidx.compose.ui.unit.Dp? = null,
    showBackground: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp >= 600
    val isTabletLandscape = isTablet && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val effectiveTopPadding = topContentPadding ?: (statusBarTop + 60.dp + 12.dp)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val bgColor = if (isDark) LearningPalette.WaitingBgDark else LearningPalette.WaitingBgLight
    val cardBg = if (isDark) LearningPalette.WaitingCardBgDark else LearningPalette.WaitingCardBgLight
    val trackIdleColor = if (isDark) LearningPalette.FinishedTrackIdleDark else LearningPalette.FinishedTrackIdleLight
    val textPrimary = if (isDark) LearningPalette.WaitingTextPrimaryDark else LearningPalette.WaitingTextPrimaryLight
    val textSecondary = if (isDark) LearningPalette.WaitingTextSecondaryDark else LearningPalette.WaitingTextSecondaryLight
    val textMuted = if (isDark) LearningPalette.WaitingTextMutedDark else LearningPalette.WaitingTextMutedLight
    val restBtnBg = if (isDark) LearningPalette.WaitingRestBtnDark else LearningPalette.WaitingRestBtnLight
    val restBtnText = if (isDark) LearningPalette.WaitingRestBtnTextDark else LearningPalette.WaitingRestBtnTextLight
    val bonusBg = if (isDark) LearningPalette.FinishedBonusBgDark else LearningPalette.FinishedBonusBgLight
    val bonusIconBg = if (isDark) LearningPalette.FinishedBonusIconBgDark else LearningPalette.FinishedBonusIconBgLight
    val bonusText = if (isDark) LearningPalette.FinishedBonusTextDark else LearningPalette.FinishedBonusTextLight

    val themePrimary = MaterialTheme.colorScheme.primary
    val accentGreen = BentoColors.AccentGreen
    val accentBlue = themePrimary
    val accentOrange = BentoColors.AccentOrange

    val digitFontFamily = remember {
        FontFamily(Font(DesignR.font.sf_text_medium, FontWeight.Medium))
    }

    // 互斥三分类计算：旧词总数拆解为「顺畅巩固」与「反复攻克」，杜绝一词两算
    val smoothReviewCount = (sessionReviewCount - sessionRelearnCount).coerceAtLeast(0)
    val relearnCount = sessionRelearnCount.coerceAtLeast(0)
    val sessionTotalCount = (sessionNewCount + maxOf(sessionReviewCount, sessionRelearnCount)).coerceAtLeast(1)

    val isInspection = LocalInspectionMode.current
    val countUpNumber = remember(isInspection, sessionTotalCount) {
        Animatable(if (isInspection) sessionTotalCount.toFloat() else 0f)
    }
    val comboAnim = remember(isInspection, sessionMaxCombo) {
        Animatable(if (isInspection) sessionMaxCombo.toFloat() else 0f)
    }
    val barProgressAnim = remember(isInspection) {
        Animatable(if (isInspection) 1f else 0f)
    }
    var showBonusDialog by remember { mutableStateOf(false) }
    var showConfetti by remember { mutableStateOf(false) }

    LaunchedEffect(sessionTotalCount, sessionMaxCombo, isInspection) {
        if (isInspection) return@LaunchedEffect
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.let {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    it.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    it.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    it.vibrate(25)
                }
            }
        } catch (_: Exception) {}

        launch {
            countUpNumber.animateTo(
                targetValue = sessionTotalCount.toFloat(),
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(120)
            barProgressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(200)
            comboAnim.animateTo(
                targetValue = sessionMaxCombo.toFloat(),
                animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow)
            )
        }
        if (isGrandAchievement) {
            launch {
                delay(300)
                showConfetti = true
            }
        }
    }

    val displayedNumber = countUpNumber.value.roundToInt()
    val displayedCombo = comboAnim.value.roundToInt()
    val durationFormatted = remember(sessionDurationSeconds) {
        if (sessionDurationSeconds <= 0L) {
            "1m"
        } else {
            val m = sessionDurationSeconds / 60
            val s = sessionDurationSeconds % 60
            if (m > 0) "%d:%02d".format(m, s) else "${s}s"
        }
    }
    val heroSubtext = if (sessionDurationSeconds > 0 && sessionTotalCount > 0) {
        val avgSeconds = String.format(Locale.getDefault(), "%.1f", sessionDurationSeconds.toFloat() / sessionTotalCount)
        stringResource(R.string.learn_finish_avg_seconds_format, avgSeconds)
    } else {
        subtitle
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (showBackground) Modifier.background(bgColor) else Modifier)
    ) {
        if (isTabletLandscape) {
            var rootSize by remember { mutableStateOf(IntSize.Zero) }
            var rootOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
            var botSlotBounds by remember { mutableStateOf<Rect?>(null) }

            val viewportLayout = remember(rootSize, rootOffsetInRoot, botSlotBounds) {
                val bounds = botSlotBounds
                if (rootSize.width > 0 && rootSize.height > 0 && bounds != null && bounds.width > 0f && bounds.height > 0f) {
                    val localCenterX = (bounds.left + bounds.right) * 0.5f - rootOffsetInRoot.x
                    val localCenterY = (bounds.top + bounds.bottom) * 0.5f - rootOffsetInRoot.y
                    val cx = (localCenterX / rootSize.width).coerceIn(0.15f, 0.85f)
                    val cy = (1f - localCenterY / rootSize.height).coerceIn(0.15f, 0.85f)
                    val minRoot = minOf(rootSize.width, rootSize.height).toFloat().coerceAtLeast(1f)
                    val minSlot = minOf(bounds.width, bounds.height)
                    val refScale = ((minSlot * 0.88f) / minRoot).coerceIn(0.25f, 1.5f)
                    Triple(cx, cy, refScale)
                } else {
                    Triple(0.28f, 0.46f, 0.58f)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        rootSize = coords.size
                        rootOffsetInRoot = coords.positionInRoot()
                    }
            ) {
                SquishySettlementBotView(
                    themePrimary = themePrimary,
                    viewportCenterX = viewportLayout.first,
                    viewportCenterY = viewportLayout.second,
                    referenceScale = viewportLayout.third,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = effectiveTopPadding, bottom = 24.dp, start = 36.dp, end = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 1060.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(5f)
                                .fillMaxHeight()
                                .heightIn(min = 420.dp)
                                .onGloballyPositioned { coords ->
                                    botSlotBounds = coords.boundsInRoot()
                                }
                        )

                        Column(
                            modifier = Modifier
                                .weight(6f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FinishedTopBentoRow(
                                title = title,
                                displayedNumber = displayedNumber,
                                heroSubtext = heroSubtext,
                                displayedCombo = displayedCombo,
                                durationFormatted = durationFormatted,
                                themePrimary = themePrimary,
                                cardBg = cardBg,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                textMuted = textMuted,
                                digitFontFamily = digitFontFamily,
                                heroMinHeight = 156.dp
                            )
                            FinishedBreakdownCard(
                                smoothReviewCount = smoothReviewCount,
                                sessionNewCount = sessionNewCount,
                                relearnCount = relearnCount,
                                progress = barProgressAnim.value,
                                cardBg = cardBg,
                                trackIdleColor = trackIdleColor,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                accentGreen = accentGreen,
                                accentBlue = accentBlue,
                                accentOrange = accentOrange
                            )
                            FinishedForecastRow(
                                todayDueReviewCount = todayDueReviewCount,
                                tomorrowReviewForecastCount = tomorrowReviewForecastCount,
                                cardBg = cardBg,
                                textPrimary = textPrimary,
                                textMuted = textMuted,
                                digitFontFamily = digitFontFamily
                            )
                            if (showBonusCard) {
                                FinishedBonusBar(
                                    bonusBg = bonusBg,
                                    bonusIconBg = bonusIconBg,
                                    bonusText = bonusText,
                                    textSecondary = textSecondary,
                                    onClick = { showBonusDialog = true }
                                )
                            }
                            FinishedActionButtons(
                                showNextGroupButton = showNextGroupButton,
                                onBackClick = onBackClick,
                                onNextGroupClick = onNextGroupClick,
                                themePrimary = themePrimary,
                                restBtnBg = restBtnBg,
                                restBtnText = restBtnText,
                                verticalStack = !showBonusCard
                            )
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
            ) {
                val viewportMinHeight = maxHeight
                val settledVerticalArrangement = remember {
                    object : Arrangement.Vertical {
                        override fun Density.arrange(
                            totalSize: Int,
                            sizes: IntArray,
                            outPositions: IntArray
                        ) {
                            if (sizes.size != 3) {
                                var y = 0
                                sizes.forEachIndexed { index, size ->
                                    outPositions[index] = y
                                    y += size
                                }
                                return
                            }
                            val contentSum = sizes[0] + sizes[1] + sizes[2]
                            val remaining = (totalSize - contentSum).coerceAtLeast(0)
                            val topExtra = (remaining * 0.62f).roundToInt()
                            outPositions[0] = 0
                            outPositions[1] = sizes[0] + topExtra
                            outPositions[2] = maxOf(outPositions[1] + sizes[1], totalSize - sizes[2])
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .then(if (isTablet) Modifier.widthIn(max = 460.dp) else Modifier.fillMaxWidth())
                            .fillMaxWidth()
                            .heightIn(min = viewportMinHeight),
                        verticalArrangement = settledVerticalArrangement
                    ) {
                        Spacer(modifier = Modifier.height(effectiveTopPadding.coerceAtLeast(0.dp)))

                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            FinishedTopBentoRow(
                                title = title,
                                displayedNumber = displayedNumber,
                                heroSubtext = heroSubtext,
                                displayedCombo = displayedCombo,
                                durationFormatted = durationFormatted,
                                themePrimary = themePrimary,
                                cardBg = cardBg,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                textMuted = textMuted,
                                digitFontFamily = digitFontFamily
                            )

                            FinishedBreakdownCard(
                                smoothReviewCount = smoothReviewCount,
                                sessionNewCount = sessionNewCount,
                                relearnCount = relearnCount,
                                progress = barProgressAnim.value,
                                cardBg = cardBg,
                                trackIdleColor = trackIdleColor,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                accentGreen = accentGreen,
                                accentBlue = accentBlue,
                                accentOrange = accentOrange
                            )

                            FinishedForecastRow(
                                todayDueReviewCount = todayDueReviewCount,
                                tomorrowReviewForecastCount = tomorrowReviewForecastCount,
                                cardBg = cardBg,
                                textPrimary = textPrimary,
                                textMuted = textMuted,
                                digitFontFamily = digitFontFamily
                            )

                            if (showBonusCard) {
                                FinishedBonusBar(
                                    bonusBg = bonusBg,
                                    bonusIconBg = bonusIconBg,
                                    bonusText = bonusText,
                                    textSecondary = textSecondary,
                                    onClick = { showBonusDialog = true }
                                )
                            }
                        }

                        Column {
                            Spacer(modifier = Modifier.height(16.dp))
                            FinishedActionButtons(
                                showNextGroupButton = showNextGroupButton,
                                onBackClick = onBackClick,
                                onNextGroupClick = onNextGroupClick,
                                themePrimary = themePrimary,
                                restBtnBg = restBtnBg,
                                restBtnText = restBtnText
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }

        if (isGrandAchievement) {
            AnimatedVisibility(
                visible = showConfetti,
                enter = fadeIn(animationSpec = tween(400)),
                exit = fadeOut(animationSpec = tween(1200)),
                modifier = Modifier.fillMaxSize()
            ) {
                val partyColors = remember(themePrimary) {
                    listOf(themePrimary.toArgb()) + NemoKonfettiColors
                }
                val party = remember(partyColors) {
                    Party(
                        speed = 8f,
                        maxSpeed = 26f,
                        damping = 0.9f,
                        spread = 360,
                        colors = partyColors,
                        emitter = Emitter(duration = 150, TimeUnit.MILLISECONDS).max(80),
                        position = Position.Relative(0.5, 0.15)
                    )
                }

                KonfettiView(
                    modifier = Modifier.fillMaxSize(),
                    parties = listOf(party)
                )
            }
        }

        if (showBonusDialog) {
            BonusStudyDialog(
                onDismissRequest = { showBonusDialog = false },
                onConfirmBonus = { bonusCount, bonusMode ->
                    showBonusDialog = false
                    onConfirmBonus(bonusCount, bonusMode)
                }
            )
        }

        if (showShareDialog) {
            DailyAchievementShareDialog(
                sessionTotalCount = sessionTotalCount,
                sessionMaxCombo = sessionMaxCombo,
                sessionDurationSeconds = sessionDurationSeconds,
                dailyStreak = dailyStreak,
                onDismissRequest = onDismissShareDialog
            )
        }
    }
}

@Composable
private fun FinishedTopBentoRow(
    title: String,
    displayedNumber: Int,
    heroSubtext: String,
    displayedCombo: Int,
    durationFormatted: String,
    themePrimary: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    textMuted: Color,
    digitFontFamily: FontFamily,
    heroMinHeight: androidx.compose.ui.unit.Dp = 186.dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 左侧 7/12：主色纯色高亮核心便当块
        Box(
            modifier = Modifier
                .weight(7f)
                .fillMaxHeight()
                .heightIn(min = heroMinHeight)
                .clip(RoundedRectangle(24.dp))
                .background(themePrimary)
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "$displayedNumber",
                            fontSize = 54.sp,
                            fontFamily = digitFontFamily,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-1).sp,
                            lineHeight = 54.sp,
                            color = Color.White,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = stringResource(R.string.learn_finish_unit_word),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.padding(start = 4.dp, bottom = 7.dp)
                        )
                    }

                    Text(
                        text = heroSubtext,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 右侧 5/12：最高连击与专注用时双叠块
        Column(
            modifier = Modifier
                .weight(5f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedRectangle(20.dp))
                    .background(cardBg)
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.learn_finish_max_combo),
                        fontSize = 11.5.sp,
                        color = textMuted
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "$displayedCombo",
                            fontSize = 26.sp,
                            fontFamily = digitFontFamily,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 26.sp,
                            color = textPrimary,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = stringResource(R.string.learn_finish_unit_times),
                            fontSize = 12.sp,
                            color = textSecondary,
                            modifier = Modifier.padding(start = 3.dp, bottom = 2.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedRectangle(20.dp))
                    .background(cardBg)
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.learn_finish_focus_duration),
                        fontSize = 11.5.sp,
                        color = textMuted
                    )
                    Text(
                        text = durationFormatted,
                        fontSize = 24.sp,
                        fontFamily = digitFontFamily,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 24.sp,
                        color = textPrimary,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

@Composable
private fun FinishedBreakdownCard(
    smoothReviewCount: Int,
    sessionNewCount: Int,
    relearnCount: Int,
    progress: Float,
    cardBg: Color,
    trackIdleColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    accentGreen: Color,
    accentBlue: Color,
    accentOrange: Color,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false
) {
    val totalBars = 24
    val barColors = remember(
        smoothReviewCount,
        sessionNewCount,
        relearnCount,
        accentGreen,
        accentBlue,
        accentOrange
    ) {
        val sum = smoothReviewCount + sessionNewCount + relearnCount
        if (sum <= 0) {
            List(totalBars) { accentGreen }
        } else {
            val counts = listOf(
                smoothReviewCount to accentGreen,
                sessionNewCount to accentBlue,
                relearnCount to accentOrange
            ).filter { it.first > 0 }

            val allocated = counts.map { (value, color) ->
                val raw = (value.toFloat() / sum) * totalBars
                color to raw.toInt().coerceAtLeast(1)
            }.toMutableList()

            var diff = totalBars - allocated.sumOf { it.second }
            if (diff != 0 && allocated.isNotEmpty()) {
                val maxIdx = allocated.indices.maxByOrNull { allocated[it].second } ?: 0
                allocated[maxIdx] = allocated[maxIdx].first to (allocated[maxIdx].second + diff).coerceAtLeast(1)
            }

            buildList {
                allocated.forEach { (color, count) ->
                    repeat(count) { add(color) }
                }
            }.take(totalBars)
        }
    }

    val litCount = (progress * totalBars).roundToInt().coerceIn(0, totalBars)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
            .clip(RoundedRectangle(20.dp))
            .background(cardBg)
            .padding(16.dp)
    ) {
        Column(
            modifier = if (fillHeight) Modifier.fillMaxHeight() else Modifier,
            verticalArrangement = if (fillHeight) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.learn_finish_today_word_count),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary
                )
                Text(
                    text = stringResource(R.string.learn_finish_100_percent_mastered),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = accentGreen
                )
            }

            // 24 格离散竖向胶囊分段进度条
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until totalBars) {
                    val segColor = if (i < litCount) {
                        barColors.getOrElse(i) { accentGreen }
                    } else {
                        trackIdleColor
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (fillHeight) 32.dp else 24.dp)
                            .clip(CircleShape)
                            .background(segColor)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(
                    dotColor = accentGreen,
                    label = "${stringResource(R.string.learn_finish_old_words_consolidate)} $smoothReviewCount",
                    textColor = textSecondary
                )
                LegendItem(
                    dotColor = accentBlue,
                    label = "${stringResource(R.string.learn_finish_new_words_expand)} $sessionNewCount",
                    textColor = textSecondary
                )
                if (relearnCount > 0) {
                    LegendItem(
                        dotColor = accentOrange,
                        label = "${stringResource(R.string.learn_finish_relearn_conquer)} $relearnCount",
                        textColor = textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendItem(
    dotColor: Color,
    label: String,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            fontSize = 11.5.sp,
            color = textColor,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun FinishedForecastRow(
    todayDueReviewCount: Int,
    tomorrowReviewForecastCount: Int,
    cardBg: Color,
    textPrimary: Color,
    textMuted: Color,
    digitFontFamily: FontFamily,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .clip(RoundedRectangle(20.dp))
                .background(cardBg)
                .padding(16.dp)
        ) {
            Column(
                modifier = if (fillHeight) Modifier.fillMaxHeight() else Modifier,
                verticalArrangement = if (fillHeight) Arrangement.SpaceBetween else Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.learn_finish_today_due_review),
                    fontSize = 12.sp,
                    color = textMuted
                )
                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "${todayDueReviewCount.coerceAtLeast(0)}",
                        fontSize = 22.sp,
                        fontFamily = digitFontFamily,
                        fontWeight = FontWeight.Medium,
                        color = textPrimary,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = stringResource(R.string.learn_finish_unit_words),
                        fontSize = 12.sp,
                        color = textMuted,
                        modifier = Modifier.padding(start = 3.dp, bottom = 2.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .clip(RoundedRectangle(20.dp))
                .background(cardBg)
                .padding(16.dp)
        ) {
            Column(
                modifier = if (fillHeight) Modifier.fillMaxHeight() else Modifier,
                verticalArrangement = if (fillHeight) Arrangement.SpaceBetween else Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.learn_finish_tomorrow_review_forecast),
                    fontSize = 12.sp,
                    color = textMuted
                )
                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "${tomorrowReviewForecastCount.coerceAtLeast(0)}",
                        fontSize = 22.sp,
                        fontFamily = digitFontFamily,
                        fontWeight = FontWeight.Medium,
                        color = textPrimary,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = stringResource(R.string.learn_finish_unit_words),
                        fontSize = 12.sp,
                        color = textMuted,
                        modifier = Modifier.padding(start = 3.dp, bottom = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FinishedBonusBar(
    bonusBg: Color,
    bonusIconBg: Color,
    bonusText: Color,
    textSecondary: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedRectangle(20.dp))
            .background(bonusBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(bonusIconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = bonusText,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.learn_finish_bonus_title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = bonusText
                )
                Text(
                    text = stringResource(R.string.learn_finish_bonus_subtitle),
                    fontSize = 12.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = bonusText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun FinishedActionButtons(
    showNextGroupButton: Boolean,
    onBackClick: () -> Unit,
    onNextGroupClick: () -> Unit,
    themePrimary: Color,
    restBtnBg: Color,
    restBtnText: Color,
    verticalStack: Boolean = false
) {
    if (showNextGroupButton) {
        if (verticalStack) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidButton(
                    onClick = onNextGroupClick,
                    backgroundColor = themePrimary,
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
                        Text(
                            text = stringResource(R.string.learn_finish_btn_learn_next_group),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                LiquidButton(
                    onClick = onBackClick,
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
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = restBtnText,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.learn_finish_btn_complete_today),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = restBtnText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidButton(
                    onClick = onBackClick,
                    backgroundColor = restBtnBg,
                    shape = RoundedRectangle(16.dp),
                    elevation = 0.dp,
                    useSoftShadow = false,
                    highlight = false,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = restBtnText,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.learn_finish_btn_complete_today),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = restBtnText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                LiquidButton(
                    onClick = onNextGroupClick,
                    backgroundColor = themePrimary,
                    shape = RoundedRectangle(16.dp),
                    elevation = 0.dp,
                    useSoftShadow = false,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.learn_finish_btn_learn_next_group),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    } else {
        LiquidButton(
            onClick = onBackClick,
            backgroundColor = themePrimary,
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
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.learn_finish_btn_complete_today),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun FinishedPreviewScaffold(
    isDark: Boolean,
    showBonusCard: Boolean = true,
    showNextGroupButton: Boolean = !showBonusCard
) {
    NemoTheme(darkTheme = isDark) {
        val backdrop = rememberLayerBackdrop()
        val bgColor = if (isDark) LearningPalette.WaitingBgDark else LearningPalette.WaitingBgLight

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
            ) {
                LearningFinishedContent(
                    title = stringResource(R.string.learning_finished_default_title),
                    subtitle = stringResource(R.string.learning_finished_default_subtitle),
                    completedToday = 32,
                    dailyGoal = 30,
                    sessionDurationSeconds = 402L,
                    sessionMaxCombo = 14,
                    sessionNewCount = 11,
                    sessionReviewCount = 21,
                    sessionRelearnCount = 3,
                    tomorrowReviewForecastCount = 24,
                    todayDueReviewCount = 8,
                    dailyStreak = 12,
                    showNextGroupButton = showNextGroupButton,
                    showBonusCard = showBonusCard,
                    topContentPadding = 68.dp
                )
            }

            CommonHeader(
                title = "",
                onBack = {},
                backgroundColor = Color.Transparent,
                backdrop = backdrop,
                backButtonSize = 48.dp,
                chromaticAberration = false,
                centerContent = {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) LearningPalette.BannerOrangeBgDark else LearningPalette.BannerOrangeBgLight,
                        border = BorderStroke(
                            1.dp,
                            if (isDark) LearningPalette.BannerOrangeBorderDark else LearningPalette.BannerOrangeBorderLight
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.learn_screen_badge_daily_streak, 12),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) LearningPalette.BannerOrangeTextDark else LearningPalette.BannerOrangeTextLight
                            )
                        }
                    }
                },
                actions = {
                    FrostedLiquidGlassButton(
                        onClick = {},
                        backdrop = backdrop,
                        shape = CircleShape,
                        hasLens = true,
                        chromaticAberration = false,
                        contentPadding = PaddingValues(0.dp),
                        isInteractive = true,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_share_ios),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            )
        }
    }
}

@Preview(name = "Finished Phone Light", widthDp = 390, heightDp = 844)
@Composable
private fun FinishedContentPhoneLightPreview() {
    FinishedPreviewScaffold(isDark = false)
}

@Preview(
    name = "Finished Phone Dark",
    widthDp = 390,
    heightDp = 844,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun FinishedContentPhoneDarkPreview() {
    FinishedPreviewScaffold(isDark = true)
}

@Preview(
    name = "Finished Tablet Landscape",
    widthDp = 1100,
    heightDp = 680,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun FinishedContentTabletLandscapePreview() {
    FinishedPreviewScaffold(isDark = true, showBonusCard = false)
}

@Preview(
    name = "Finished Tablet Landscape Bonus",
    widthDp = 1100,
    heightDp = 680,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun FinishedContentTabletLandscapeBonusPreview() {
    FinishedPreviewScaffold(isDark = true, showBonusCard = true)
}

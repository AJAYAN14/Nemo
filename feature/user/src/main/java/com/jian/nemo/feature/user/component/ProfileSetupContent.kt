package com.jian.nemo.feature.user.component

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoDanger
import com.jian.nemo.core.designsystem.theme.NemoDangerDark
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import com.jian.nemo.core.designsystem.theme.MPlusRounded1c
import com.jian.nemo.core.designsystem.theme.OnboardingPalette
import com.jian.nemo.core.ui.component.AvatarImage
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.util.PresetAvatars
import com.jian.nemo.feature.user.R
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch

import kotlin.random.Random

private fun generateRandomNickname(
    current: String,
    zhAdjectives: Array<String>,
    zhNouns: Array<String>,
    enAdjectives: Array<String>,
    enNouns: Array<String>
): String {
    repeat(8) {
        val useChinese = Random.nextBoolean()
        val candidate = if (useChinese && zhAdjectives.isNotEmpty() && zhNouns.isNotEmpty()) {
            (zhAdjectives.random() + zhNouns.random()).take(16)
        } else if (enAdjectives.isNotEmpty() && enNouns.isNotEmpty()) {
            (enAdjectives.random() + enNouns.random()).take(16)
        } else {
            current
        }
        if (candidate.isNotBlank() && candidate != current) return candidate
    }
    return if (zhAdjectives.isNotEmpty() && zhNouns.isNotEmpty()) {
        (zhAdjectives.first() + zhNouns.first()).take(16)
    } else {
        current
    }
}

private data class WordTierSpec(
    val value: Int,
    val tagRes: Int,
    val metaRes: Int,
    val tilt: Float,
    val tagTilt: Float,
    val sticker: OnboardingStickerKind
)

private data class GrammarTierSpec(
    val value: Int,
    val tagRes: Int,
    val metaRes: Int,
    val tilt: Float,
    val tagTilt: Float,
    val sticker: OnboardingStickerKind
)

private data class TimeTierSpec(
    val hour: Int,
    val display: String,
    val shortLabel: String,
    val subRes: Int,
    val tagRes: Int,
    val metaRes: Int,
    val tilt: Float,
    val tagTilt: Float,
    val sticker: OnboardingStickerKind
)

private val WORD_TIERS = listOf(
    WordTierSpec(5, R.string.user_onboarding_word_tag_5, R.string.user_onboarding_word_meta_5, -4f, -2f, OnboardingStickerKind.WORD_5),
    WordTierSpec(10, R.string.user_onboarding_word_tag_10, R.string.user_onboarding_word_meta_10, -3.5f, -2f, OnboardingStickerKind.WORD_10),
    WordTierSpec(20, R.string.user_onboarding_word_tag_20, R.string.user_onboarding_word_meta_20, 3f, 2f, OnboardingStickerKind.WORD_20),
    WordTierSpec(30, R.string.user_onboarding_word_tag_30, R.string.user_onboarding_word_meta_30, -3f, -2f, OnboardingStickerKind.WORD_30),
    WordTierSpec(50, R.string.user_onboarding_word_tag_50, R.string.user_onboarding_word_meta_50, 4f, 2f, OnboardingStickerKind.WORD_50)
)

private val GRAMMAR_TIERS = listOf(
    GrammarTierSpec(5, R.string.user_onboarding_grammar_tag_5, R.string.user_onboarding_grammar_meta_5, 3.5f, 2f, OnboardingStickerKind.GRAMMAR_5),
    GrammarTierSpec(10, R.string.user_onboarding_grammar_tag_10, R.string.user_onboarding_grammar_meta_10, -3.5f, -2f, OnboardingStickerKind.GRAMMAR_10),
    GrammarTierSpec(15, R.string.user_onboarding_grammar_tag_15, R.string.user_onboarding_grammar_meta_15, 3f, 2f, OnboardingStickerKind.GRAMMAR_15),
    GrammarTierSpec(20, R.string.user_onboarding_grammar_tag_20, R.string.user_onboarding_grammar_meta_20, -3f, -2f, OnboardingStickerKind.GRAMMAR_20),
    GrammarTierSpec(25, R.string.user_onboarding_grammar_tag_25, R.string.user_onboarding_grammar_meta_25, 4f, 2f, OnboardingStickerKind.GRAMMAR_25)
)

private val TIME_TIERS = listOf(
    TimeTierSpec(0, "00:00", "0:00", R.string.user_onboarding_time_sub_0, R.string.user_onboarding_time_tag_0, R.string.user_onboarding_time_meta_0, -3f, -2f, OnboardingStickerKind.TIME_0),
    TimeTierSpec(2, "02:00", "2:00", R.string.user_onboarding_time_sub_2, R.string.user_onboarding_time_tag_2, R.string.user_onboarding_time_meta_2, 3f, 2f, OnboardingStickerKind.TIME_2),
    TimeTierSpec(4, "04:00", "4:00", R.string.user_onboarding_time_sub_4, R.string.user_onboarding_time_tag_4, R.string.user_onboarding_time_meta_4, -3f, -2f, OnboardingStickerKind.TIME_4),
    TimeTierSpec(5, "05:00", "5:00", R.string.user_onboarding_time_sub_5, R.string.user_onboarding_time_tag_5, R.string.user_onboarding_time_meta_5, 3.5f, 2f, OnboardingStickerKind.TIME_5),
    TimeTierSpec(6, "06:00", "6:00", R.string.user_onboarding_time_sub_6, R.string.user_onboarding_time_tag_6, R.string.user_onboarding_time_meta_6, -3.5f, -2f, OnboardingStickerKind.TIME_6)
)

data class OnboardingResult(
    val dailyGoal: Int,
    val grammarDailyGoal: Int,
    val learningDayResetHour: Int,
    val isRandomNewContentEnabled: Boolean
)

@Composable
fun ProfileSetupContent(
    nickname: String,
    onNicknameChange: (String) -> Unit,
    avatarPath: String?,
    isGoogleOnlyUser: Boolean,
    password: String,
    onPasswordChange: (String) -> Unit,
    isPasswordVisible: Boolean,
    onTogglePasswordVisibility: () -> Unit,
    isLoading: Boolean,
    onSkip: () -> Unit,
    onStartClick: (OnboardingResult) -> Unit,
    onAvatarClick: () -> Unit,
    onPresetAvatarSelected: (String) -> Unit,
    initialStep: Int = 1
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val backdrop = rememberLayerBackdrop()

    var step by remember { mutableIntStateOf(initialStep.coerceIn(1, 6)) }
    var wordIdx by remember { mutableIntStateOf(1) }
    var wordIncreasing by remember { mutableStateOf(true) }
    var grammarIdx by remember { mutableIntStateOf(0) }
    var grammarIncreasing by remember { mutableStateOf(true) }
    var timeIdx by remember { mutableIntStateOf(2) }
    var timeIncreasing by remember { mutableStateOf(true) }
    var shuffleIdx by remember { mutableIntStateOf(1) }
    var shuffleIncreasing by remember { mutableStateOf(true) }
    val zhAdjectives = stringArrayResource(R.array.user_onboarding_nickname_zh_adjectives)
    val zhNouns = stringArrayResource(R.array.user_onboarding_nickname_zh_nouns)
    val enAdjectives = stringArrayResource(R.array.user_onboarding_nickname_en_adjectives)
    val enNouns = stringArrayResource(R.array.user_onboarding_nickname_en_nouns)
    var confirmPassword by remember { mutableStateOf("") }
    var isConfirmPasswordVisible by remember { mutableStateOf(false) }
    var showOptionalPassword by remember { mutableStateOf(false) }

    BackHandler(enabled = step > 1 && !isLoading) {
        step--
    }

    val screenBg = if (isDark) OnboardingPalette.ScreenBgDark else OnboardingPalette.ScreenBgLight
    val inkPrimary = if (isDark) OnboardingPalette.InkPrimaryDark else OnboardingPalette.InkPrimaryLight
    val inkSecondary = if (isDark) OnboardingPalette.InkSecondaryDark else OnboardingPalette.InkSecondaryLight
    val inkTertiary = if (isDark) OnboardingPalette.InkTertiaryDark else OnboardingPalette.InkTertiaryLight
    val trackBg = if (isDark) OnboardingPalette.TrackBgDark else OnboardingPalette.TrackBgLight

    val kanaColors = when (step) {
        1 -> OnboardingPalette.KanaStep1Hex
        2 -> OnboardingPalette.KanaStep2Hex
        3 -> OnboardingPalette.KanaStep3Hex
        4 -> OnboardingPalette.KanaStep4Hex
        5 -> OnboardingPalette.KanaStep5Hex
        else -> OnboardingPalette.KanaStep6Hex
    }
    val kanaFadeBg = if (isDark) {
        "linear-gradient(to bottom, rgba(0,0,0,0) 0%, #000000 100%)"
    } else {
        "linear-gradient(to bottom, rgba(255,255,255,0) 0%, #FFFFFF 100%)"
    }

    val trimmedNickname = nickname.trim()
    val hasPassword = password.isNotEmpty()
    val passwordMismatch = isGoogleOnlyUser && hasPassword && confirmPassword.isNotEmpty() && password != confirmPassword
    val passwordTooShort = isGoogleOnlyUser && hasPassword && password.length < 6
    val isPasswordValid = !isGoogleOnlyUser || !hasPassword || (password.length >= 6 && password == confirmPassword)
    val canProceedStep1 = trimmedNickname.isNotEmpty() && trimmedNickname.length <= 16 && isPasswordValid

    val primaryBtnText = when (step) {
        in 1..4 -> stringResource(R.string.user_onboarding_btn_continue)
        5 -> stringResource(R.string.user_onboarding_btn_finish)
        else -> stringResource(R.string.user_onboarding_btn_start)
    }
    val stepAccentTint by animateColorAsState(
        targetValue = when (step) {
            1 -> OnboardingPalette.AccentProfile
            2 -> OnboardingPalette.AccentWord
            3 -> OnboardingPalette.AccentGrammar
            4 -> OnboardingPalette.AccentTime
            5 -> OnboardingPalette.AccentShuffle
            else -> OnboardingPalette.AccentProfile
        },
        animationSpec = tween(260),
        label = "OnboardingPrimaryGlassTint"
    )

    CompositionLocalProvider(
        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = MPlusRounded1c)
    ) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
    ) {
        val isTablet = maxWidth >= 600.dp
        val isTabletLandscape = isTablet && maxHeight < 680.dp
        val waveHeight = when {
            isTabletLandscape -> 200.dp
            isTablet -> 240.dp
            else -> 290.dp
        }
        val contentMaxWidth = if (isTablet) 640.dp else 520.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(waveHeight)
                .align(Alignment.TopCenter)
                .layerBackdrop(backdrop)
        ) {
            KanaWaveBackground(
                isDark = isDark,
                colors = kanaColors,
                fadeBg = kanaFadeBg,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (isDark) 0.72f else 0.52f)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(waveHeight * 0.56f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                screenBg.copy(alpha = 0f),
                                screenBg.copy(alpha = 0.75f),
                                screenBg
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = contentMaxWidth)
                    .fillMaxSize()
            ) {
                OnboardingTopBar(
                    step = step,
                    backdrop = backdrop,
                    trackBg = trackBg,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    onBackClick = { if (step > 1) step-- },
                    onSkipClick = onSkip
                )

                val stepSlidePx = with(LocalDensity.current) { 22.dp.roundToPx() }
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        if (forward) {
                            (slideInHorizontally(tween(320, easing = SpringSmoothEasing)) { stepSlidePx } +
                                fadeIn(tween(320, easing = SpringSmoothEasing))) togetherWith
                                (slideOutHorizontally(tween(240, easing = VinylEaseOutEasing)) { -stepSlidePx } +
                                    fadeOut(tween(200, easing = VinylEaseOutEasing)))
                        } else {
                            (slideInHorizontally(tween(320, easing = SpringSmoothEasing)) { -stepSlidePx } +
                                fadeIn(tween(320, easing = SpringSmoothEasing))) togetherWith
                                (slideOutHorizontally(tween(240, easing = VinylEaseOutEasing)) { stepSlidePx } +
                                    fadeOut(tween(200, easing = VinylEaseOutEasing)))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    label = "OnboardingStepContent"
                ) { currentStep ->
                    when (currentStep) {
                        1 -> Step1ProfileView(
                            nickname = nickname,
                            onNicknameChange = onNicknameChange,
                            avatarPath = avatarPath,
                            isGoogleOnlyUser = isGoogleOnlyUser,
                            password = password,
                            onPasswordChange = onPasswordChange,
                            confirmPassword = confirmPassword,
                            onConfirmPasswordChange = { confirmPassword = it },
                            isPasswordVisible = isPasswordVisible,
                            onTogglePasswordVisibility = onTogglePasswordVisibility,
                            isConfirmPasswordVisible = isConfirmPasswordVisible,
                            onToggleConfirmPasswordVisibility = { isConfirmPasswordVisible = !isConfirmPasswordVisible },
                            showOptionalPassword = showOptionalPassword,
                            onToggleShowOptionalPassword = { showOptionalPassword = !showOptionalPassword },
                            passwordTooShort = passwordTooShort,
                            passwordMismatch = passwordMismatch,
                            isTablet = isTablet,
                            isDark = isDark,
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            inkTertiary = inkTertiary,
                            trackBg = trackBg,
                            onAvatarClick = onAvatarClick,
                            onPresetAvatarSelected = onPresetAvatarSelected,
                            onRandomizeNickname = {
                                onNicknameChange(
                                    generateRandomNickname(
                                        current = nickname,
                                        zhAdjectives = zhAdjectives,
                                        zhNouns = zhNouns,
                                        enAdjectives = enAdjectives,
                                        enNouns = enNouns
                                    )
                                )
                            }
                        )

                        2 -> Step2WordGoalView(
                            selectedIdx = wordIdx,
                            isIncreasing = wordIncreasing,
                            isTabletLandscape = isTabletLandscape,
                            isDark = isDark,
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            onSelect = { next ->
                                if (next != wordIdx) {
                                    wordIncreasing = next > wordIdx
                                    wordIdx = next
                                }
                            }
                        )

                        3 -> Step3GrammarGoalView(
                            selectedIdx = grammarIdx,
                            isIncreasing = grammarIncreasing,
                            isTabletLandscape = isTabletLandscape,
                            isDark = isDark,
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            onSelect = { next ->
                                if (next != grammarIdx) {
                                    grammarIncreasing = next > grammarIdx
                                    grammarIdx = next
                                }
                            }
                        )

                        4 -> Step4ResetTimeView(
                            selectedIdx = timeIdx,
                            isIncreasing = timeIncreasing,
                            isTabletLandscape = isTabletLandscape,
                            isDark = isDark,
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            onSelect = { next ->
                                if (next != timeIdx) {
                                    timeIncreasing = next > timeIdx
                                    timeIdx = next
                                }
                            }
                        )

                        5 -> Step5ShuffleModeView(
                            selectedIdx = shuffleIdx,
                            isIncreasing = shuffleIncreasing,
                            isTabletLandscape = isTabletLandscape,
                            isDark = isDark,
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            inkTertiary = inkTertiary,
                            onSelect = { next ->
                                if (next != shuffleIdx) {
                                    shuffleIncreasing = next > shuffleIdx
                                    shuffleIdx = next
                                }
                            }
                        )

                        else -> Step6SummaryCollageView(
                            username = trimmedNickname.ifBlank { stringResource(R.string.user_profile_setup_default_username) },
                            avatarPath = avatarPath,
                            wordTier = WORD_TIERS[wordIdx],
                            grammarTier = GRAMMAR_TIERS[grammarIdx],
                            timeTier = TIME_TIERS[timeIdx],
                            isRandomOrder = shuffleIdx == 1,
                            isTablet = isTablet,
                            isDark = isDark,
                            inkPrimary = inkPrimary,
                            inkSecondary = inkSecondary,
                            onEditStep = { target -> step = target }
                        )
                    }
                }

                OnboardingBottomCtaBar(
                    showBack = step > 1,
                    primaryText = primaryBtnText,
                    primaryEnabled = if (step == 1) canProceedStep1 else true,
                    primaryTint = stepAccentTint,
                    isLoading = isLoading,
                    isDark = isDark,
                    onBackClick = { if (step > 1) step-- },
                    onPrimaryClick = {
                        if (step < 6) {
                            step++
                        } else {
                            onStartClick(
                                OnboardingResult(
                                    dailyGoal = WORD_TIERS[wordIdx].value,
                                    grammarDailyGoal = GRAMMAR_TIERS[grammarIdx].value,
                                    learningDayResetHour = TIME_TIERS[timeIdx].hour,
                                    isRandomNewContentEnabled = shuffleIdx == 1
                                )
                            )
                        }
                    },
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                )
            }
        }
    }
    }
}

@Composable
private fun OnboardingTopBar(
    step: Int,
    backdrop: Backdrop,
    trackBg: Color,
    inkPrimary: Color,
    inkSecondary: Color,
    onBackClick: () -> Unit,
    onSkipClick: () -> Unit
) {
    val segAccent = when (step) {
        1 -> OnboardingPalette.AccentProfile
        2 -> OnboardingPalette.AccentWord
        3 -> OnboardingPalette.AccentGrammar
        4 -> OnboardingPalette.AccentTime
        5 -> OnboardingPalette.AccentShuffle
        else -> inkPrimary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            if (step > 1) {
                FrostedLiquidGlassButton(
                    onClick = onBackClick,
                    backdrop = backdrop,
                    shape = CircleShape,
                    hasLens = true,
                    contentPadding = PaddingValues(0.dp),
                    isInteractive = true,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = com.jian.nemo.core.designsystem.R.drawable.ic_arrow_back_rounded_wght700),
                        contentDescription = stringResource(R.string.user_onboarding_desc_back),
                        tint = inkPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in 1..5) {
                val active = step == 6 || index <= step
                val segColor by animateColorAsState(
                    targetValue = if (active) segAccent else trackBg,
                    animationSpec = tween(260),
                    label = "StepSeg_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(Capsule())
                        .background(segColor)
                )
            }
        }

        when (step) {
            1 -> {
                FrostedLiquidGlassButton(
                    onClick = onSkipClick,
                    backdrop = backdrop,
                    shape = Capsule(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.user_profile_setup_btn_skip),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MPlusRounded1c,
                        color = inkPrimary
                    )
                }
            }
            6 -> {
                Spacer(modifier = Modifier.size(48.dp))
            }
            else -> {
                Text(
                    text = stringResource(R.string.user_onboarding_step_counter, step),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = MPlusRounded1c,
                    color = inkSecondary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(48.dp)
                )
            }
        }
    }
}

@Composable
private fun StepHeader(
    title: String,
    subtitle: String,
    inkPrimary: Color,
    inkSecondary: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontSize = 29.sp,
            lineHeight = 35.sp,
            fontWeight = FontWeight.ExtraBold,
            color = inkPrimary,
            letterSpacing = (-0.6).sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = inkSecondary
        )
    }
}

@Composable
private fun Step1ProfileView(
    nickname: String,
    onNicknameChange: (String) -> Unit,
    avatarPath: String?,
    isGoogleOnlyUser: Boolean,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    isPasswordVisible: Boolean,
    onTogglePasswordVisibility: () -> Unit,
    isConfirmPasswordVisible: Boolean,
    onToggleConfirmPasswordVisibility: () -> Unit,
    showOptionalPassword: Boolean,
    onToggleShowOptionalPassword: () -> Unit,
    passwordTooShort: Boolean,
    passwordMismatch: Boolean,
    isTablet: Boolean,
    isDark: Boolean,
    inkPrimary: Color,
    inkSecondary: Color,
    inkTertiary: Color,
    trackBg: Color,
    onAvatarClick: () -> Unit,
    onPresetAvatarSelected: (String) -> Unit,
    onRandomizeNickname: () -> Unit
) {
    val quickPresets = remember { PresetAvatars.presets }
    val currentPresetId = remember(avatarPath) { PresetAvatars.getPresetId(avatarPath) }
    val avatarScale = remember { Animatable(1f) }
    val avatarTilt = remember { Animatable(-3f) }

    LaunchedEffect(avatarPath) {
        avatarScale.snapTo(1.14f)
        launch {
            avatarScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium))
        }
        launch {
            val targetTilt = if ((currentPresetId?.hashCode() ?: 0) % 2 == 0) -3f else 3f
            avatarTilt.animateTo(targetTilt, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepHeader(
            title = stringResource(R.string.user_onboarding_step1_title),
            subtitle = stringResource(R.string.user_onboarding_step1_subtitle),
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.weight(1f, fill = true).height(24.dp))

        Box(
            modifier = Modifier.size(144.dp),
            contentAlignment = Alignment.Center
        ) {
            DieCutAvatarSticker(
                avatarPath = avatarPath,
                username = nickname.ifBlank { stringResource(R.string.user_profile_setup_default_username) },
                size = 132.dp,
                borderWidth = 6.dp,
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = avatarScale.value
                        scaleY = avatarScale.value
                        rotationZ = avatarTilt.value
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onAvatarClick
                    )
            )

            Surface(
                shape = CircleShape,
                color = OnboardingPalette.AccentProfile,
                border = BorderStroke(3.dp, OnboardingPalette.StickerWhite),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-4).dp, y = (-4).dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onAvatarClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = stringResource(R.string.user_profile_setup_desc_change_avatar),
                        tint = OnboardingPalette.StickerWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier.widthIn(max = 276.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.size(32.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (nickname.isEmpty()) {
                        Text(
                            text = stringResource(R.string.user_onboarding_step1_nickname_hint),
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = inkTertiary,
                            textAlign = TextAlign.Center
                        )
                    }
                    BasicTextField(
                        value = nickname,
                        onValueChange = { if (it.length <= 16) onNicknameChange(it) },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = MPlusRounded1c,
                            color = inkPrimary,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(OnboardingPalette.AccentProfile),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                IconButton(
                    onClick = onRandomizeNickname,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.user_onboarding_desc_random_nickname),
                        tint = inkSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            HorizontalDivider(
                thickness = 2.dp,
                color = if (nickname.isNotBlank()) OnboardingPalette.AccentProfile else trackBg
            )
        }

        if (isGoogleOnlyUser) {
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.user_onboarding_step1_password_toggle),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = OnboardingPalette.AccentProfile,
                modifier = Modifier
                    .clip(Capsule())
                    .clickable(onClick = onToggleShowOptionalPassword)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
            AnimatedVisibility(visible = showOptionalPassword) {
                OptionalPasswordSection(
                    password = password,
                    onPasswordChange = onPasswordChange,
                    confirmPassword = confirmPassword,
                    onConfirmPasswordChange = onConfirmPasswordChange,
                    isPasswordVisible = isPasswordVisible,
                    onTogglePasswordVisibility = onTogglePasswordVisibility,
                    isConfirmPasswordVisible = isConfirmPasswordVisible,
                    onToggleConfirmPasswordVisibility = onToggleConfirmPasswordVisibility,
                    passwordTooShort = passwordTooShort,
                    passwordMismatch = passwordMismatch,
                    isDark = isDark,
                    inkPrimary = inkPrimary,
                    inkSecondary = inkSecondary,
                    inkTertiary = inkTertiary,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f, fill = true).height(24.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.user_onboarding_step1_presets_label),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = inkSecondary
            )
        }

        if (isTablet) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                quickPresets.chunked(6).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)
                    ) {
                        rowPresets.forEach { preset ->
                            val isSelected = currentPresetId == preset.id
                            val presetPath = PresetAvatars.createPresetPath(preset.id)
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(2.5.dp, OnboardingPalette.AccentProfile, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(3.dp)
                                    .clickable { onPresetAvatarSelected(presetPath) },
                                contentAlignment = Alignment.Center
                            ) {
                                AvatarImage(
                                    avatarPath = presetPath,
                                    username = preset.id,
                                    size = 64.dp,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 24.dp)
            ) {
                items(
                    items = quickPresets,
                    key = { it.id }
                ) { preset ->
                    val isSelected = currentPresetId == preset.id
                    val presetPath = PresetAvatars.createPresetPath(preset.id)
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.5.dp, OnboardingPalette.AccentProfile, CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(3.dp)
                            .clickable { onPresetAvatarSelected(presetPath) },
                        contentAlignment = Alignment.Center
                    ) {
                        AvatarImage(
                            avatarPath = presetPath,
                            username = preset.id,
                            size = 58.dp,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionalPasswordSection(
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    isPasswordVisible: Boolean,
    onTogglePasswordVisibility: () -> Unit,
    isConfirmPasswordVisible: Boolean,
    onToggleConfirmPasswordVisibility: () -> Unit,
    passwordTooShort: Boolean,
    passwordMismatch: Boolean,
    isDark: Boolean,
    inkPrimary: Color,
    inkSecondary: Color,
    inkTertiary: Color,
    modifier: Modifier = Modifier
) {
    val fieldBg = if (isDark) OnboardingPalette.DockBgDark else OnboardingPalette.DockBgLight
    val errorColor = if (isDark) NemoDangerDark else NemoDanger

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PasswordPillInput(
            value = password,
            onValueChange = onPasswordChange,
            placeholder = stringResource(R.string.user_profile_setup_placeholder_password),
            visible = isPasswordVisible,
            onToggleVisible = onTogglePasswordVisibility,
            bgColor = fieldBg,
            inkPrimary = inkPrimary,
            inkTertiary = inkTertiary
        )
        if (password.isNotEmpty()) {
            PasswordPillInput(
                value = confirmPassword,
                onValueChange = onConfirmPasswordChange,
                placeholder = stringResource(R.string.user_profile_setup_placeholder_confirm_password),
                visible = isConfirmPasswordVisible,
                onToggleVisible = onToggleConfirmPasswordVisibility,
                bgColor = fieldBg,
                inkPrimary = inkPrimary,
                inkTertiary = inkTertiary
            )
        }
        when {
            passwordTooShort -> Text(
                text = stringResource(R.string.user_profile_setup_err_password_length),
                fontSize = 12.sp,
                color = errorColor
            )
            passwordMismatch -> Text(
                text = stringResource(R.string.user_profile_setup_err_password_mismatch),
                fontSize = 12.sp,
                color = errorColor
            )
            else -> Text(
                text = stringResource(R.string.user_profile_setup_hint_password),
                fontSize = 12.sp,
                color = inkSecondary
            )
        }
    }
}

@Composable
private fun PasswordPillInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    bgColor: Color,
    inkPrimary: Color,
    inkTertiary: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedRectangle(14.dp))
            .background(bgColor)
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(text = placeholder, fontSize = 14.sp, color = inkTertiary)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 14.sp, fontFamily = MPlusRounded1c, color = inkPrimary),
                cursorBrush = SolidColor(OnboardingPalette.AccentProfile),
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
        }
        IconButton(onClick = onToggleVisible, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = null,
                tint = inkTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun Step2WordGoalView(
    selectedIdx: Int,
    isIncreasing: Boolean,
    isTabletLandscape: Boolean,
    isDark: Boolean,
    inkPrimary: Color,
    inkSecondary: Color,
    onSelect: (Int) -> Unit
) {
    val tier = WORD_TIERS[selectedIdx]
    val recommendLabel = stringResource(R.string.user_onboarding_tier_recommend)
    val dockOptions = remember(recommendLabel) {
        WORD_TIERS.map {
            TierDockOption(
                label = it.value.toString(),
                badgeLabel = if (it.value == 10) recommendLabel else null
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepHeader(
            title = stringResource(R.string.user_onboarding_step2_title),
            subtitle = stringResource(R.string.user_onboarding_step2_subtitle),
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary
        )

        if (isTabletLandscape) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)
            ) {
                DieCutSticker(
                    kind = tier.sticker,
                    size = 148.dp,
                    tiltDegrees = tier.tilt
                )
                Column(horizontalAlignment = Alignment.Start) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RollingNumberText(
                            text = tier.value.toString(),
                            isIncreasing = isIncreasing,
                            textColor = inkPrimary,
                            fontSize = 72.sp
                        )
                        Text(
                            text = stringResource(R.string.user_onboarding_step2_unit),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = inkSecondary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TagStickerPill(
                        text = stringResource(tier.tagRes),
                        backgroundColor = if (isDark) OnboardingPalette.TagWordBgDark else OnboardingPalette.TagWordBgLight,
                        contentColor = OnboardingPalette.AccentWord,
                        tiltDegrees = tier.tagTilt
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(tier.metaRes),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkSecondary
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                DieCutSticker(
                    kind = tier.sticker,
                    size = 160.dp,
                    tiltDegrees = tier.tilt
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RollingNumberText(
                        text = tier.value.toString(),
                        isIncreasing = isIncreasing,
                        textColor = inkPrimary
                    )
                    Text(
                        text = stringResource(R.string.user_onboarding_step2_unit),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = inkSecondary,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                TagStickerPill(
                    text = stringResource(tier.tagRes),
                    backgroundColor = if (isDark) OnboardingPalette.TagWordBgDark else OnboardingPalette.TagWordBgLight,
                    contentColor = OnboardingPalette.AccentWord,
                    tiltDegrees = tier.tagTilt
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(tier.metaRes),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        ScrubTierDock(
            options = dockOptions,
            selectedIndex = selectedIdx,
            accentColor = OnboardingPalette.AccentWord,
            isDark = isDark,
            onSelect = onSelect,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

@Composable
private fun Step3GrammarGoalView(
    selectedIdx: Int,
    isIncreasing: Boolean,
    isTabletLandscape: Boolean,
    isDark: Boolean,
    inkPrimary: Color,
    inkSecondary: Color,
    onSelect: (Int) -> Unit
) {
    val tier = GRAMMAR_TIERS[selectedIdx]
    val recommendLabel = stringResource(R.string.user_onboarding_tier_recommend)
    val dockOptions = remember(recommendLabel) {
        GRAMMAR_TIERS.map {
            TierDockOption(
                label = it.value.toString(),
                badgeLabel = if (it.value == 5) recommendLabel else null
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepHeader(
            title = stringResource(R.string.user_onboarding_step3_title),
            subtitle = stringResource(R.string.user_onboarding_step3_subtitle),
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary
        )

        if (isTabletLandscape) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)
            ) {
                DieCutSticker(
                    kind = tier.sticker,
                    size = 148.dp,
                    tiltDegrees = tier.tilt
                )
                Column(horizontalAlignment = Alignment.Start) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RollingNumberText(
                            text = tier.value.toString(),
                            isIncreasing = isIncreasing,
                            textColor = inkPrimary,
                            fontSize = 72.sp
                        )
                        Text(
                            text = stringResource(R.string.user_onboarding_step3_unit),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = inkSecondary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TagStickerPill(
                        text = stringResource(tier.tagRes),
                        backgroundColor = if (isDark) OnboardingPalette.TagGrammarBgDark else OnboardingPalette.TagGrammarBgLight,
                        contentColor = if (isDark) OnboardingPalette.TagGrammarTextDark else OnboardingPalette.TagGrammarTextLight,
                        tiltDegrees = tier.tagTilt
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(tier.metaRes),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkSecondary
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                DieCutSticker(
                    kind = tier.sticker,
                    size = 160.dp,
                    tiltDegrees = tier.tilt
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RollingNumberText(
                        text = tier.value.toString(),
                        isIncreasing = isIncreasing,
                        textColor = inkPrimary
                    )
                    Text(
                        text = stringResource(R.string.user_onboarding_step3_unit),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = inkSecondary,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                TagStickerPill(
                    text = stringResource(tier.tagRes),
                    backgroundColor = if (isDark) OnboardingPalette.TagGrammarBgDark else OnboardingPalette.TagGrammarBgLight,
                    contentColor = if (isDark) OnboardingPalette.TagGrammarTextDark else OnboardingPalette.TagGrammarTextLight,
                    tiltDegrees = tier.tagTilt
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(tier.metaRes),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        ScrubTierDock(
            options = dockOptions,
            selectedIndex = selectedIdx,
            accentColor = OnboardingPalette.AccentGrammar,
            isDark = isDark,
            onSelect = onSelect,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

@Composable
private fun Step4ResetTimeView(
    selectedIdx: Int,
    isIncreasing: Boolean,
    isTabletLandscape: Boolean,
    isDark: Boolean,
    inkPrimary: Color,
    inkSecondary: Color,
    onSelect: (Int) -> Unit
) {
    val tier = TIME_TIERS[selectedIdx]
    val dockOptions = TIME_TIERS.map {
        TierDockOption(label = it.shortLabel, subLabel = stringResource(it.subRes))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepHeader(
            title = stringResource(R.string.user_onboarding_step4_title),
            subtitle = stringResource(R.string.user_onboarding_step4_subtitle),
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary
        )

        if (isTabletLandscape) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)
            ) {
                DieCutSticker(
                    kind = tier.sticker,
                    size = 148.dp,
                    tiltDegrees = tier.tilt
                )
                Column(horizontalAlignment = Alignment.Start) {
                    RollingNumberText(
                        text = tier.display,
                        isIncreasing = isIncreasing,
                        textColor = inkPrimary,
                        fontSize = 64.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TagStickerPill(
                        text = stringResource(tier.tagRes),
                        backgroundColor = if (isDark) OnboardingPalette.TagTimeBgDark else OnboardingPalette.TagTimeBgLight,
                        contentColor = if (isDark) OnboardingPalette.TagTimeTextDark else OnboardingPalette.TagTimeTextLight,
                        tiltDegrees = tier.tagTilt
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(tier.metaRes),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkSecondary
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                DieCutSticker(
                    kind = tier.sticker,
                    size = 160.dp,
                    tiltDegrees = tier.tilt
                )
                Spacer(modifier = Modifier.height(6.dp))
                RollingNumberText(
                    text = tier.display,
                    isIncreasing = isIncreasing,
                    textColor = inkPrimary,
                    fontSize = 74.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                TagStickerPill(
                    text = stringResource(tier.tagRes),
                    backgroundColor = if (isDark) OnboardingPalette.TagTimeBgDark else OnboardingPalette.TagTimeBgLight,
                    contentColor = if (isDark) OnboardingPalette.TagTimeTextDark else OnboardingPalette.TagTimeTextLight,
                    tiltDegrees = tier.tagTilt
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(tier.metaRes),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        ScrubTierDock(
            options = dockOptions,
            selectedIndex = selectedIdx,
            accentColor = OnboardingPalette.AccentTime,
            isDark = isDark,
            onSelect = onSelect,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

@Composable
private fun Step5ShuffleModeView(
    selectedIdx: Int,
    isIncreasing: Boolean,
    isTabletLandscape: Boolean,
    isDark: Boolean,
    inkPrimary: Color,
    inkSecondary: Color,
    inkTertiary: Color,
    onSelect: (Int) -> Unit
) {
    val isRandom = selectedIdx == 1
    val orderedTitle = stringResource(R.string.user_onboarding_shuffle_ordered)
    val randomTitle = stringResource(R.string.user_onboarding_shuffle_random)
    val modeTitle = if (isRandom) randomTitle else orderedTitle
    val tagText = stringResource(
        if (isRandom) R.string.user_onboarding_shuffle_random_tag else R.string.user_onboarding_shuffle_ordered_tag
    )
    val descText = stringResource(
        if (isRandom) R.string.user_onboarding_shuffle_random_desc else R.string.user_onboarding_shuffle_ordered_desc
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepHeader(
            title = stringResource(R.string.user_onboarding_step5_title),
            subtitle = stringResource(R.string.user_onboarding_step5_subtitle),
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary
        )

        if (isTabletLandscape) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)
            ) {
                DieCutSticker(
                    kind = if (isRandom) OnboardingStickerKind.SHUFFLE_RANDOM else OnboardingStickerKind.SHUFFLE_ORDERED,
                    size = 132.dp,
                    tiltDegrees = if (isRandom) -3.5f else 3f,
                    isShuffleTap = isRandom
                )
                Column(horizontalAlignment = Alignment.Start) {
                    RollingModeTitle(
                        title = modeTitle,
                        isIncreasing = isIncreasing,
                        textColor = inkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TagStickerPill(
                        text = tagText,
                        backgroundColor = if (isDark) OnboardingPalette.TagShuffleBgDark else OnboardingPalette.TagShuffleBgLight,
                        contentColor = if (isDark) OnboardingPalette.TagShuffleTextDark else OnboardingPalette.TagShuffleTextLight,
                        tiltDegrees = if (isRandom) -2f else 2f
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = descText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkSecondary
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                DieCutSticker(
                    kind = if (isRandom) OnboardingStickerKind.SHUFFLE_RANDOM else OnboardingStickerKind.SHUFFLE_ORDERED,
                    size = 160.dp,
                    tiltDegrees = if (isRandom) -3.5f else 3f,
                    isShuffleTap = isRandom
                )
                Spacer(modifier = Modifier.height(10.dp))
                RollingModeTitle(
                    title = modeTitle,
                    isIncreasing = isIncreasing,
                    textColor = inkPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                TagStickerPill(
                    text = tagText,
                    backgroundColor = if (isDark) OnboardingPalette.TagShuffleBgDark else OnboardingPalette.TagShuffleBgLight,
                    contentColor = if (isDark) OnboardingPalette.TagShuffleTextDark else OnboardingPalette.TagShuffleTextLight,
                    tiltDegrees = if (isRandom) -2f else 2f
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = descText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }

        ShuffleSegmentDock(
            options = listOf(orderedTitle, randomTitle),
            selectedIndex = selectedIdx,
            accentColor = OnboardingPalette.AccentShuffle,
            isDark = isDark,
            onSelect = onSelect
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.user_onboarding_shuffle_footer_hint),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = inkTertiary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}

@Composable
private fun Step6SummaryCollageView(
    username: String,
    avatarPath: String?,
    wordTier: WordTierSpec,
    grammarTier: GrammarTierSpec,
    timeTier: TimeTierSpec,
    isRandomOrder: Boolean,
    isTablet: Boolean,
    isDark: Boolean,
    inkPrimary: Color,
    inkSecondary: Color,
    onEditStep: (Int) -> Unit
) {
    val isPreview = LocalInspectionMode.current
    val avatarFloatAmpPx = with(LocalDensity.current) { 3.5.dp.toPx() }
    val avatarIdleWave = if (!isPreview) {
        val infiniteTransition = rememberInfiniteTransition(label = "SummaryAvatarFloat")
        infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "SummaryAvatarFloatWave"
        ).value
    } else {
        0f
    }

    val avatarItem: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .graphicsLayer {
                    rotationZ = -5f
                    translationY = avatarIdleWave * avatarFloatAmpPx
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onEditStep(1) }
        ) {
            DieCutAvatarSticker(
                avatarPath = avatarPath,
                username = username,
                size = 116.dp,
                borderWidth = 5.5.dp
            )
            TagStickerPill(
                text = username,
                backgroundColor = if (isDark) OnboardingPalette.TagProfileBgDark else OnboardingPalette.TagProfileBgLight,
                contentColor = OnboardingPalette.AccentProfile,
                tiltDegrees = 3f,
                maxWidth = 136.dp,
                modifier = Modifier.offset(y = (-12).dp)
            )
        }
    }

    val wordItem: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(top = 8.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onEditStep(2) }
        ) {
            DieCutSticker(
                kind = wordTier.sticker,
                size = 116.dp,
                tiltDegrees = 6f,
                enterDelayMs = 55L,
                floatPhaseOffsetMs = 450,
                onClick = { onEditStep(2) }
            )
            TagStickerPill(
                text = stringResource(R.string.user_onboarding_summary_words, wordTier.value),
                backgroundColor = if (isDark) OnboardingPalette.TagWordBgDark else OnboardingPalette.TagWordBgLight,
                contentColor = OnboardingPalette.AccentWord,
                tiltDegrees = -3f,
                modifier = Modifier.offset(y = (-12).dp)
            )
        }
    }

    val grammarItem: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onEditStep(3) }
        ) {
            DieCutSticker(
                kind = grammarTier.sticker,
                size = 114.dp,
                tiltDegrees = 5f,
                enterDelayMs = 110L,
                floatPhaseOffsetMs = 900,
                onClick = { onEditStep(3) }
            )
            TagStickerPill(
                text = stringResource(R.string.user_onboarding_summary_grammar, grammarTier.value),
                backgroundColor = if (isDark) OnboardingPalette.TagGrammarBgDark else OnboardingPalette.TagGrammarBgLight,
                contentColor = if (isDark) OnboardingPalette.TagGrammarTextDark else OnboardingPalette.TagGrammarTextLight,
                tiltDegrees = -2f,
                modifier = Modifier.offset(y = (-12).dp)
            )
        }
    }

    val timeItem: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(top = 6.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onEditStep(4) }
        ) {
            DieCutSticker(
                kind = timeTier.sticker,
                size = 114.dp,
                tiltDegrees = -5f,
                enterDelayMs = 165L,
                floatPhaseOffsetMs = 1350,
                onClick = { onEditStep(4) }
            )
            TagStickerPill(
                text = stringResource(R.string.user_onboarding_summary_time, timeTier.shortLabel),
                backgroundColor = if (isDark) OnboardingPalette.TagTimeBgDark else OnboardingPalette.TagTimeBgLight,
                contentColor = if (isDark) OnboardingPalette.TagTimeTextDark else OnboardingPalette.TagTimeTextLight,
                tiltDegrees = 3f,
                modifier = Modifier.offset(y = (-12).dp)
            )
        }
    }

    val shuffleItem: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onEditStep(5) }
        ) {
            DieCutSticker(
                kind = if (isRandomOrder) OnboardingStickerKind.SHUFFLE_RANDOM else OnboardingStickerKind.SHUFFLE_ORDERED,
                size = 116.dp,
                tiltDegrees = -3f,
                isShuffleTap = isRandomOrder,
                enterDelayMs = 220L,
                floatPhaseOffsetMs = 1800,
                onClick = { onEditStep(5) }
            )
            TagStickerPill(
                text = stringResource(
                    if (isRandomOrder) R.string.user_onboarding_shuffle_random else R.string.user_onboarding_shuffle_ordered
                ),
                backgroundColor = if (isDark) OnboardingPalette.TagShuffleBgDark else OnboardingPalette.TagShuffleBgLight,
                contentColor = if (isDark) OnboardingPalette.TagShuffleTextDark else OnboardingPalette.TagShuffleTextLight,
                tiltDegrees = 2.5f,
                modifier = Modifier.offset(y = (-12).dp)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepHeader(
            title = stringResource(R.string.user_onboarding_step6_title, username),
            subtitle = stringResource(R.string.user_onboarding_step6_subtitle),
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary
        )

        Spacer(modifier = Modifier.height(18.dp))

        if (isTablet) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                avatarItem()
                wordItem()
                grammarItem()
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                timeItem()
                shuffleItem()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                avatarItem()
                wordItem()
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                grammarItem()
                timeItem()
            }
            Spacer(modifier = Modifier.height(8.dp))
            shuffleItem()
        }
    }
}

@Composable
private fun DieCutAvatarSticker(
    avatarPath: String?,
    username: String,
    size: androidx.compose.ui.unit.Dp,
    borderWidth: androidx.compose.ui.unit.Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    val innerSize = size - borderWidth * 2
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                val radius = this.size.minDimension / 2f
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    val shadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = OnboardingPalette.StickerShadow.toArgb()
                        style = AndroidPaint.Style.FILL
                        maskFilter = BlurMaskFilter(11.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    native.drawCircle(cx, cy + 6.dp.toPx(), radius, shadowPaint)

                    val whitePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = OnboardingPalette.StickerWhite.toArgb()
                        style = AndroidPaint.Style.FILL
                    }
                    native.drawCircle(cx, cy, radius, whitePaint)

                    val hairlinePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = OnboardingPalette.StickerShadow.copy(alpha = 0.08f).toArgb()
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = 1.dp.toPx()
                    }
                    native.drawCircle(cx, cy, radius - 0.5.dp.toPx(), hairlinePaint)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AvatarImage(
            avatarPath = avatarPath,
            username = username,
            size = innerSize,
            modifier = Modifier
                .size(innerSize)
                .clip(CircleShape)
        )
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 852)
@Composable
fun ProfileSetupOnboardingStep1Preview() {
    ProfileSetupContent(
        nickname = "JIAN",
        onNicknameChange = {},
        avatarPath = PresetAvatars.createPresetPath("avatar_01"),
        isGoogleOnlyUser = false,
        password = "",
        onPasswordChange = {},
        isPasswordVisible = false,
        onTogglePasswordVisibility = {},
        isLoading = false,
        onSkip = {},
        onStartClick = {},
        onAvatarClick = {},
        onPresetAvatarSelected = {},
        initialStep = 1
    )
}

@Preview(showBackground = true, widthDp = 393, heightDp = 852)
@Composable
fun ProfileSetupOnboardingStep2Preview() {
    ProfileSetupContent(
        nickname = "JIAN",
        onNicknameChange = {},
        avatarPath = PresetAvatars.createPresetPath("avatar_01"),
        isGoogleOnlyUser = false,
        password = "",
        onPasswordChange = {},
        isPasswordVisible = false,
        onTogglePasswordVisibility = {},
        isLoading = false,
        onSkip = {},
        onStartClick = {},
        onAvatarClick = {},
        onPresetAvatarSelected = {},
        initialStep = 2
    )
}

@Preview(showBackground = true, widthDp = 1024, heightDp = 640)
@Composable
fun ProfileSetupOnboardingTabletStep2Preview() {
    ProfileSetupContent(
        nickname = "JIAN",
        onNicknameChange = {},
        avatarPath = PresetAvatars.createPresetPath("avatar_01"),
        isGoogleOnlyUser = false,
        password = "",
        onPasswordChange = {},
        isPasswordVisible = false,
        onTogglePasswordVisibility = {},
        isLoading = false,
        onSkip = {},
        onStartClick = {},
        onAvatarClick = {},
        onPresetAvatarSelected = {},
        initialStep = 2
    )
}

@Preview(showBackground = true, widthDp = 1024, heightDp = 640)
@Composable
fun ProfileSetupOnboardingTabletStep6Preview() {
    ProfileSetupContent(
        nickname = "JIAN",
        onNicknameChange = {},
        avatarPath = PresetAvatars.createPresetPath("avatar_01"),
        isGoogleOnlyUser = false,
        password = "",
        onPasswordChange = {},
        isPasswordVisible = false,
        onTogglePasswordVisibility = {},
        isLoading = false,
        onSkip = {},
        onStartClick = {},
        onAvatarClick = {},
        onPresetAvatarSelected = {},
        initialStep = 6
    )
}

@Preview(showBackground = true, widthDp = 393, heightDp = 852)
@Composable
fun ProfileSetupOnboardingStep6LongNamePreview() {
    ProfileSetupContent(
        nickname = "每天都要认真背单词学语法的小明啊",
        onNicknameChange = {},
        avatarPath = PresetAvatars.createPresetPath("avatar_01"),
        isGoogleOnlyUser = false,
        password = "",
        onPasswordChange = {},
        isPasswordVisible = false,
        onTogglePasswordVisibility = {},
        isLoading = false,
        onSkip = {},
        onStartClick = {},
        onAvatarClick = {},
        onPresetAvatarSelected = {},
        initialStep = 6
    )
}

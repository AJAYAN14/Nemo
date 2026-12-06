package com.jian.nemo.feature.test.presentation

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.NemoDanger
import com.jian.nemo.core.designsystem.theme.NemoDangerDark
import com.jian.nemo.core.designsystem.theme.NemoErrorContainerDark
import com.jian.nemo.core.designsystem.theme.NemoErrorContainerLight
import com.jian.nemo.core.designsystem.theme.NemoInputFillDark
import com.jian.nemo.core.designsystem.theme.NemoInputFillLight
import com.jian.nemo.core.designsystem.theme.NemoOnErrorContainerDark
import com.jian.nemo.core.designsystem.theme.NemoOnErrorContainerLight
import com.jian.nemo.core.designsystem.theme.NemoOnSecondaryContainerDark
import com.jian.nemo.core.designsystem.theme.NemoOnSecondaryContainerLight
import com.jian.nemo.core.designsystem.theme.NemoPrimary
import com.jian.nemo.core.designsystem.theme.NemoPrimaryContainerDark
import com.jian.nemo.core.designsystem.theme.NemoPrimaryContainerLight
import com.jian.nemo.core.designsystem.theme.NemoPrimaryDark
import com.jian.nemo.core.designsystem.theme.NemoSecondary
import com.jian.nemo.core.designsystem.theme.NemoSecondaryContainerDark
import com.jian.nemo.core.designsystem.theme.NemoSecondaryContainerLight
import com.jian.nemo.core.designsystem.theme.NemoSecondaryDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBackground
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBackgroundDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCard
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCardDark
import com.jian.nemo.core.designsystem.theme.NotoSerifSC
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.domain.model.ExplanationPayload
import com.jian.nemo.core.domain.model.SortableChar
import com.jian.nemo.core.domain.model.TestQuestion
import com.jian.nemo.core.domain.model.Word
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.feature.test.R
import com.jian.nemo.feature.test.TestViewModel
import com.jian.nemo.feature.test.components.QuestionExplanationCard
import com.jian.nemo.feature.test.components.SimpleProgressIndicator
import com.jian.nemo.feature.test.components.TestFooter
import com.jian.nemo.feature.test.components.TestHeaderActions
import com.jian.nemo.feature.test.components.TestHeaderCenterContent
import com.jian.nemo.feature.test.components.UnifiedTestScreen
import com.kyant.backdrop.Backdrop
import kotlin.math.abs

private fun getSystemAccentColor(charId: String, isDark: Boolean): Color {
    val idHash = charId.hashCode()
    val palette = if (isDark) {
        listOf(
            SystemColors.OrangeDark,
            SystemColors.PinkDark,
            SystemColors.MintDark,
            SystemColors.PurpleDark,
            SystemColors.RedDark,
            SystemColors.BlueDark
        )
    } else {
        listOf(
            SystemColors.Orange,
            SystemColors.Pink,
            SystemColors.Mint,
            SystemColors.Purple,
            SystemColors.Red,
            SystemColors.Blue
        )
    }
    return palette[abs(idHash) % palette.size]
}

enum class ChipStatus { NORMAL, CORRECT, WRONG }

@Composable
fun SortingScreen(
    viewModel: TestViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val questions = uiState.questions
    val currentQuestion = questions.getOrNull(uiState.currentIndex) as? TestQuestion.Sorting ?: return

    SortingScreenContent(
        currentQuestion = currentQuestion,
        questions = questions,
        currentIndex = uiState.currentIndex,
        userAnswerChars = uiState.userAnswerChars,
        answeredCount = uiState.questions.count { it.isAnswered },
        totalCount = uiState.questions.size,
        timeLimitSeconds = uiState.timeLimitSeconds,
        timeRemainingSeconds = uiState.timeRemainingSeconds,
        isAutoAdvancing = uiState.isAutoAdvancing,
        onBack = { viewModel.confirmExitTest() },
        onToggleFavorite = { wordId, isFavorite -> viewModel.toggleFavorite(wordId, isFavorite) },
        onPause = { viewModel.pauseTest() },
        onSelectChar = { char -> viewModel.selectSortableChar(char) },
        onDeselectChar = { char -> viewModel.deselectSortableChar(char) },
        onPrev = { viewModel.previousQuestion() },
        onNext = { viewModel.nextQuestion() },
        onSubmit = { viewModel.submitAnswer() },
        onFinish = { viewModel.finishTest() }
    )
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun SortingScreenContent(
    currentQuestion: TestQuestion.Sorting,
    questions: List<TestQuestion>,
    currentIndex: Int,
    userAnswerChars: List<SortableChar>,
    answeredCount: Int,
    totalCount: Int,
    timeLimitSeconds: Int,
    timeRemainingSeconds: Int,
    isAutoAdvancing: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: (Int, Boolean) -> Unit,
    onPause: () -> Unit,
    onSelectChar: (SortableChar) -> Unit,
    onDeselectChar: (SortableChar) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSubmit: () -> Unit,
    onFinish: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isInspection = LocalInspectionMode.current
    val windowBackgroundColor = if (isDark) NemoSurfaceBackgroundDark else NemoSurfaceCard

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(windowBackgroundColor)
    ) {
        val isTabletLandscape = maxWidth >= 840.dp
        val isTabletPortrait = maxWidth in 600.dp..<840.dp
        val contentMaxWidth = when {
            isTabletLandscape -> 900.dp
            isTabletPortrait -> 600.dp
            else -> Dp.Unspecified
        }

        UnifiedTestScreen(
            backgroundColor = windowBackgroundColor,
            contentMaxWidth = contentMaxWidth,
            headerContentWithBackdrop = { backdrop: Backdrop ->
                val effectiveBackdrop = if (isInspection) null else backdrop
                CommonHeader(
                    title = "",
                    onBack = onBack,
                    backgroundColor = Color.Transparent,
                    backdrop = effectiveBackdrop,
                    backButtonSize = 48.dp,
                    centerContent = {
                        TestHeaderCenterContent(
                            timeLimitSeconds = timeLimitSeconds,
                            timeRemainingSeconds = timeRemainingSeconds,
                            backdrop = effectiveBackdrop
                        )
                    },
                    actions = {
                        TestHeaderActions(
                            word = currentQuestion.word,
                            onToggleFavorite = onToggleFavorite,
                            onPause = onPause,
                            backdrop = effectiveBackdrop
                        )
                    }
                )
            },
            progressContent = {
                SimpleProgressIndicator(
                    current = answeredCount,
                    total = totalCount
                )
            },
            testContent = {
                AnimatedContent(
                    targetState = currentIndex,
                    transitionSpec = {
                        if (targetState > initialState) {
                            slideInHorizontally(animationSpec = tween(300)) { width -> width } togetherWith
                                    slideOutHorizontally(animationSpec = tween(300)) { width -> -width }
                        } else {
                            slideInHorizontally(animationSpec = tween(300)) { width -> -width } togetherWith
                                    slideOutHorizontally(animationSpec = tween(300)) { width -> width }
                        }
                    },
                    label = "sorting_question_transition"
                ) { targetIndex ->
                    val questionAtTarget = questions.getOrNull(targetIndex) as? TestQuestion.Sorting ?: return@AnimatedContent
                    val shakeOffset = remember { Animatable(0f) }
                    val userAnswer = if (targetIndex == currentIndex) userAnswerChars else questionAtTarget.userAnswer

                    if (isTabletLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(32.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(0.95f),
                                horizontalAlignment = Alignment.Start
                            ) {
                                SortingPromptSection(
                                    chinese = questionAtTarget.word.chinese,
                                    isDark = isDark,
                                    showInstruction = false
                                )
                                if (questionAtTarget.isAnswered) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                                SortingFeedback(
                                    question = questionAtTarget,
                                    shakeOffset = shakeOffset
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1.05f),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = stringResource(R.string.test_sorting_instruction_word),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                    ),
                                    modifier = Modifier.padding(start = 2.dp, bottom = 10.dp)
                                )
                                AnswerContainer(
                                    question = questionAtTarget,
                                    userAnswer = userAnswer,
                                    shakeOffset = shakeOffset.value,
                                    minHeight = 128.dp,
                                    onDeselect = onDeselectChar
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                if (!questionAtTarget.isAnswered) {
                                    OptionsSection(
                                        options = questionAtTarget.options,
                                        isLandscapeContainer = true,
                                        isDark = isDark,
                                        onSelect = onSelectChar
                                    )
                                } else {
                                    QuestionExplanationCard(
                                        payload = ExplanationPayload.WordSummary(
                                            japanese = questionAtTarget.word.japanese,
                                            hiragana = questionAtTarget.word.hiragana,
                                            meaning = questionAtTarget.word.chinese
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start
                        ) {
                            SortingPromptSection(
                                chinese = questionAtTarget.word.chinese,
                                isDark = isDark
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            AnswerContainer(
                                question = questionAtTarget,
                                userAnswer = userAnswer,
                                shakeOffset = shakeOffset.value,
                                minHeight = 108.dp,
                                onDeselect = onDeselectChar
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            SortingFeedback(
                                question = questionAtTarget,
                                shakeOffset = shakeOffset
                            )
                            if (questionAtTarget.isAnswered) {
                                Spacer(modifier = Modifier.height(12.dp))
                                QuestionExplanationCard(
                                    payload = ExplanationPayload.WordSummary(
                                        japanese = questionAtTarget.word.japanese,
                                        hiragana = questionAtTarget.word.hiragana,
                                        meaning = questionAtTarget.word.chinese
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            AnimatedVisibility(
                                visible = !questionAtTarget.isAnswered,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                                label = "options_visibility"
                            ) {
                                Column(modifier = Modifier.padding(top = 6.dp)) {
                                    OptionsSection(
                                        options = questionAtTarget.options,
                                        isLandscapeContainer = false,
                                        isDark = isDark,
                                        onSelect = onSelectChar
                                    )
                                }
                            }
                        }
                    }
                }
            },
            footerContentWithBackdrop = { backdrop: Backdrop ->
                val effectiveBackdrop = if (isInspection) null else backdrop
                TestFooter(
                    onPrev = onPrev,
                    onNext = onNext,
                    onSubmit = onSubmit,
                    onFinish = onFinish,
                    canGoPrev = currentIndex > 0,
                    canSubmit = userAnswerChars.isNotEmpty(),
                    isAnswered = currentQuestion.isAnswered,
                    isLastQuestion = currentIndex == questions.size - 1,
                    submitText = stringResource(R.string.test_sorting_btn_check),
                    isAutoAdvancing = isAutoAdvancing,
                    backdrop = effectiveBackdrop
                )
            }
        )
    }
}

@Composable
private fun SortingPromptSection(
    chinese: String,
    isDark: Boolean,
    showInstruction: Boolean = true
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Surface(
            shape = RoundedRectangle(8.dp),
            color = if (isDark) NemoPrimaryContainerDark else NemoPrimaryContainerLight
        ) {
            Text(
                text = stringResource(R.string.test_sorting_tag_word),
                color = if (isDark) NemoPrimaryDark else NemoPrimary,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = chinese,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontFamily = NotoSerifSC,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                lineHeight = 44.sp
            ),
            textAlign = TextAlign.Start,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (showInstruction) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.test_sorting_instruction_word),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                ),
                textAlign = TextAlign.Start
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnswerContainer(
    question: TestQuestion.Sorting,
    userAnswer: List<SortableChar>,
    shakeOffset: Float,
    minHeight: Dp,
    onDeselect: (SortableChar) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor by animateColorAsState(
        targetValue = when {
            question.isAnswered && question.isCorrect -> if (isDark) NemoSecondaryContainerDark else NemoSecondaryContainerLight
            question.isAnswered && !question.isCorrect -> if (isDark) NemoErrorContainerDark else NemoErrorContainerLight
            else -> if (isDark) NemoSurfaceCardDark else NemoSurfaceBackground
        },
        label = "answerContainerColor"
    )

    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .offset(x = shakeOffset.dp)
            .background(containerColor, RoundedRectangle(22.dp))
            .padding(18.dp)
            .heightIn(min = minHeight),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        if (userAnswer.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = stringResource(R.string.test_sorting_placeholder_build_answer),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            val isInspection = LocalInspectionMode.current
            userAnswer.forEach { char ->
                key(char.id) {
                    val animProgress = remember { Animatable(if (isInspection) 1f else 0f) }
                    LaunchedEffect(char.id) {
                        if (!isInspection) {
                            animProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.5f,
                                    stiffness = 300f
                                )
                            )
                        }
                    }
                    val rotation = remember(char.id) { ((-8..8).random()).toFloat() }

                    SortableChip(
                        char = char,
                        isSelected = true,
                        backgroundColor = if (question.isAnswered) null else getSystemAccentColor(char.id, isDark),
                        modifier = Modifier.graphicsLayer {
                            alpha = animProgress.value
                            scaleX = 0.5f + animProgress.value * 0.5f
                            scaleY = 0.5f + animProgress.value * 0.5f
                            rotationZ = rotation
                        },
                        onClick = { onDeselect(char) },
                        status = when {
                            !question.isAnswered -> ChipStatus.NORMAL
                            question.isCorrect -> ChipStatus.CORRECT
                            else -> ChipStatus.WRONG
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionsSection(
    options: List<SortableChar>,
    isLandscapeContainer: Boolean,
    isDark: Boolean,
    onSelect: (SortableChar) -> Unit
) {
    val ghostColor = if (isDark) NemoInputFillDark.copy(alpha = 0.19f) else NemoInputFillLight.copy(alpha = 0.08f)
    val poolModifier = if (isLandscapeContainer) {
        Modifier
            .fillMaxWidth()
            .background(ghostColor, RoundedRectangle(24.dp))
            .padding(18.dp)
    } else {
        Modifier.fillMaxWidth()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.test_sorting_label_options),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
        )

        FlowRow(
            modifier = poolModifier,
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            options.forEach { char ->
                val animProgress by animateFloatAsState(
                    targetValue = if (char.isSelected) 0f else 1f,
                    animationSpec = spring(
                        dampingRatio = 0.5f,
                        stiffness = 300f
                    ),
                    label = "optionLiquidAnim_${char.id}"
                )

                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(width = 62.dp, height = 56.dp)
                            .background(ghostColor, RoundedRectangle(16.dp))
                    )
                    SortableChip(
                        char = char,
                        isSelected = false,
                        backgroundColor = null,
                        enabled = !char.isSelected,
                        modifier = Modifier
                            .size(width = 62.dp, height = 56.dp)
                            .graphicsLayer {
                                alpha = animProgress
                                scaleX = 0.5f + animProgress * 0.5f
                                scaleY = 0.5f + animProgress * 0.5f
                            },
                        onClick = { if (!char.isSelected) onSelect(char) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SortableChip(
    char: SortableChar,
    isSelected: Boolean,
    onClick: () -> Unit,
    status: ChipStatus = ChipStatus.NORMAL,
    backgroundColor: Color? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val hapticFeedback = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val targetBackgroundColor = when {
        status == ChipStatus.CORRECT -> if (isDark) NemoSecondaryDark else NemoSecondary
        status == ChipStatus.WRONG -> if (isDark) NemoDangerDark else NemoDanger
        isSelected -> backgroundColor ?: (if (isDark) NemoPrimaryDark else NemoPrimary)
        else -> if (isDark) NemoInputFillDark else NemoInputFillLight
    }

    val chipColor by animateColorAsState(
        targetValue = targetBackgroundColor,
        label = "chipColor",
        animationSpec = spring(stiffness = Spring.StiffnessLow)
    )

    val textColor = if (isSelected || status != ChipStatus.NORMAL) Color.White else MaterialTheme.colorScheme.onSurface
    val chipShape = RoundedRectangle(16.dp)

    if (LocalInspectionMode.current) {
        Box(
            modifier = modifier.background(chipColor, chipShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = char.char.toString(),
                    color = textColor,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    } else {
        LiquidButton(
            onClick = {
                if (enabled) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            },
            modifier = modifier,
            backgroundColor = chipColor,
            shape = chipShape,
            border = null,
            elevation = 0.dp,
            useSoftShadow = false,
            isInteractive = true,
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = char.char.toString(),
                    color = textColor,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SortingFeedback(
    question: TestQuestion.Sorting,
    shakeOffset: Animatable<Float, AnimationVector1D>
) {
    val context = LocalContext.current
    LaunchedEffect(question.isAnswered, question.isCorrect) {
        if (question.isAnswered && !question.isCorrect) {
            @SuppressLint("MissingPermission")
            fun vibrateDevice() {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
                } else {
                    @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                vibrator.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
            }
            vibrateDevice()
            repeat(3) {
                shakeOffset.animateTo(10f, animationSpec = keyframes { durationMillis = 50 })
                shakeOffset.animateTo(-10f, animationSpec = keyframes { durationMillis = 50 })
            }
            shakeOffset.animateTo(0f)
        }
    }

    AnimatedVisibility(
        visible = question.isAnswered,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
    ) {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val bannerBg = when {
            question.isCorrect -> if (isDark) NemoSecondaryContainerDark else NemoSecondaryContainerLight
            else -> if (isDark) NemoErrorContainerDark else NemoErrorContainerLight
        }
        val contentTint = when {
            question.isCorrect -> if (isDark) NemoOnSecondaryContainerDark else NemoOnSecondaryContainerLight
            else -> if (isDark) NemoOnErrorContainerDark else NemoOnErrorContainerLight
        }
        val iconTint = when {
            question.isCorrect -> if (isDark) NemoSecondaryDark else NemoSecondary
            else -> if (isDark) NemoDangerDark else NemoDanger
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bannerBg, RoundedRectangle(20.dp))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = if (question.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(32.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (question.isCorrect) R.string.test_sorting_feedback_correct
                        else R.string.test_sorting_feedback_wrong
                    ),
                    fontWeight = FontWeight.Black,
                    color = contentTint,
                    style = MaterialTheme.typography.titleMedium
                )
                if (!question.isCorrect) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${stringResource(R.string.test_sorting_label_correct_answer)}：${question.word.hiragana}",
                        color = contentTint.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun SortingScreenPreviewHost() {
    val sampleWord = Word(
        id = 1,
        rawId = "preview_1",
        japanese = "図書館",
        hiragana = "としょかん",
        chinese = "图书馆",
        level = "N5"
    )
    val charTo = SortableChar(char = 'と', id = "c1", isSelected = true)
    val charSho = SortableChar(char = 'し', id = "c2", isSelected = true)
    val charKa = SortableChar(char = 'か', id = "c3", isSelected = false)
    val charN = SortableChar(char = 'ん', id = "c4", isSelected = false)
    val question = TestQuestion.Sorting(
        id = 1,
        word = sampleWord,
        options = listOf(charKa, charTo, charN, charSho),
        userAnswer = listOf(charTo, charSho)
    )
    val userAnswerChars = listOf(charTo, charSho)

    NemoTheme(darkTheme = false) {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val windowBackgroundColor = if (isDark) NemoSurfaceBackgroundDark else NemoSurfaceCard

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(windowBackgroundColor)
        ) {
            val isTabletLandscape = maxWidth >= 840.dp
            val isTabletPortrait = maxWidth in 600.dp..<840.dp
            val contentMaxWidth = when {
                isTabletLandscape -> 900.dp
                isTabletPortrait -> 600.dp
                else -> Dp.Unspecified
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val containerModifier = if (contentMaxWidth != Dp.Unspecified) {
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                } else {
                    Modifier.fillMaxWidth()
                }
                Column(
                    modifier = containerModifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(NemoSurfaceBackground, RoundedRectangle(24.dp))
                        )
                        Box(
                            modifier = Modifier
                                .background(NemoSurfaceBackground, RoundedRectangle(20.dp))
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "02:45",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(NemoSurfaceBackground, RoundedRectangle(24.dp))
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    SimpleProgressIndicator(current = 2, total = 5)

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isTabletLandscape) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(32.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(0.95f)) {
                                SortingPromptSection(
                                    chinese = question.word.chinese,
                                    isDark = isDark,
                                    showInstruction = false
                                )
                            }
                            Column(modifier = Modifier.weight(1.05f)) {
                                Text(
                                    text = stringResource(R.string.test_sorting_instruction_word),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                    ),
                                    modifier = Modifier.padding(start = 2.dp, bottom = 10.dp)
                                )
                                AnswerContainer(
                                    question = question,
                                    userAnswer = userAnswerChars,
                                    shakeOffset = 0f,
                                    minHeight = 128.dp,
                                    onDeselect = {}
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                OptionsSection(
                                    options = question.options,
                                    isLandscapeContainer = true,
                                    isDark = isDark,
                                    onSelect = {}
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SortingPromptSection(chinese = question.word.chinese, isDark = isDark)
                            Spacer(modifier = Modifier.height(18.dp))
                            AnswerContainer(
                                question = question,
                                userAnswer = userAnswerChars,
                                shakeOffset = 0f,
                                minHeight = 108.dp,
                                onDeselect = {}
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                            OptionsSection(
                                options = question.options,
                                isLandscapeContainer = false,
                                isDark = isDark,
                                onSelect = {}
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.38f)
                            .height(52.dp)
                            .background(NemoSurfaceBackground, RoundedRectangle(26.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.test_footer_btn_prev),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.62f)
                            .height(52.dp)
                            .background(NemoPrimary, RoundedRectangle(26.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.test_sorting_btn_check),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Phone", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun SortingScreenPhonePreview() {
    SortingScreenPreviewHost()
}

@Preview(name = "TabletPortrait", widthDp = 700, heightDp = 960, showBackground = true)
@Composable
private fun SortingScreenTabletPortraitPreview() {
    SortingScreenPreviewHost()
}

@Preview(name = "TabletLandscape", widthDp = 1024, heightDp = 640, showBackground = true)
@Composable
private fun SortingScreenTabletLandscapePreview() {
    SortingScreenPreviewHost()
}

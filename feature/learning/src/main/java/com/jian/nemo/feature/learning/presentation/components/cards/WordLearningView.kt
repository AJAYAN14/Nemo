package com.jian.nemo.feature.learning.presentation.components.cards

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoNeutralGray
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBackgroundDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBorder
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBorderDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCard
import com.jian.nemo.core.designsystem.theme.NemoText
import com.jian.nemo.core.designsystem.theme.NemoTextLight
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.domain.model.LearningDisplaySettings
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.core.domain.model.Word
import com.jian.nemo.core.ui.component.common.LocalLiquidMenuAnchorBounds
import com.jian.nemo.core.ui.component.common.LocalLiquidMenuMotionState
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.core.ui.component.liquid.menu.rememberLiquidMenuMotionState
import com.jian.nemo.core.ui.component.speaker.SpeakerButton
import com.jian.nemo.core.ui.component.text.FuriganaText
import com.jian.nemo.core.ui.theme.resolvedExampleFontWeight
import com.jian.nemo.core.ui.theme.resolvedExampleGlossFontWeight
import com.jian.nemo.core.ui.theme.resolvedJapaneseFontFamily
import com.jian.nemo.core.ui.theme.resolvedLetterSpacing
import com.jian.nemo.core.ui.theme.resolvedReadingFontWeight
import com.jian.nemo.core.ui.theme.resolvedTitleFontWeight
import com.jian.nemo.core.ui.theme.resolvedWordMeaningFontWeight
import com.jian.nemo.feature.learning.R
import com.jian.nemo.feature.learning.presentation.CardBadge
import com.jian.nemo.feature.learning.presentation.components.common.LearnHeader
import com.jian.nemo.feature.learning.presentation.components.common.LearnHeaderMoreMenuButton
import com.jian.nemo.feature.learning.presentation.components.common.LearningStatusBar
import com.jian.nemo.feature.learning.presentation.components.srs.SRSActionArea

/**
 * 单词学习平面内容视图
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun WordLearningView(
    word: Word,
    isAnswerShown: Boolean,
    cardBadge: CardBadge? = null,
    modifier: Modifier = Modifier,
    topPadding: Dp = 12.dp,
    bottomPadding: Dp = 104.dp,
    onPracticeClick: (() -> Unit)? = null,
    onSpeakWord: (() -> Unit)? = null,
    onSpeakExample: ((String, String, String) -> Unit)? = null,
    playingAudioId: String? = null,
    displaySettings: LearningDisplaySettings = LearningDisplaySettings()
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5
    val titleScale = displaySettings.effectiveTitleScale
    val readingScale = displaySettings.effectiveReadingScale
    val meaningScale = displaySettings.effectiveMeaningScale
    val exampleScale = displaySettings.effectiveExampleScale
    val furiganaScale = displaySettings.effectiveFuriganaScale
    val labelScale = displaySettings.effectiveLabelScale
    val lineScale = displaySettings.effectiveLineSpacingScale
    val japaneseFontFamily = displaySettings.resolvedJapaneseFontFamily
    val primaryTextColor = if (isDarkTheme) Color.White else NemoText
    val secondaryTextColor = if (isDarkTheme) NemoNeutralGray else NemoTextLight
    val dividerColor = (if (isDarkTheme) NemoSurfaceBorderDark else NemoSurfaceBorder)
        .copy(alpha = if (isDarkTheme) 0.7f else 0.45f)
    val pronunciationColor = if (isDarkTheme) SystemColors.BlueDark else SystemColors.Blue

    val badgeColor = when (cardBadge) {
        CardBadge.NEW -> if (isDarkTheme) SystemColors.BlueDark else SystemColors.Blue
        CardBadge.LEARNING -> if (isDarkTheme) SystemColors.CyanDark else SystemColors.Cyan
        CardBadge.REVIEW -> if (isDarkTheme) SystemColors.GreenDark else SystemColors.Green
        CardBadge.RELEARN -> if (isDarkTheme) SystemColors.OrangeDark else SystemColors.Orange
        null -> secondaryTextColor
    }
    val badgeText = when (cardBadge) {
        CardBadge.NEW -> stringResource(R.string.card_badge_new)
        CardBadge.LEARNING -> stringResource(R.string.card_badge_learning)
        CardBadge.REVIEW -> stringResource(R.string.card_badge_review)
        CardBadge.RELEARN -> stringResource(R.string.card_badge_relearn)
        null -> null
    }

    val transitionDurationMs = 260

    SharedTransitionLayout(modifier = modifier) {
        val wordSharedState = rememberSharedContentState(key = "word_japanese_${word.id}")

        AnimatedContent(
            targetState = isAnswerShown,
            transitionSpec = {
                fadeIn(
                    animationSpec = tween(
                        durationMillis = transitionDurationMs,
                        easing = FastOutSlowInEasing
                    )
                ) togetherWith fadeOut(
                    animationSpec = tween(
                        durationMillis = 180,
                        easing = FastOutSlowInEasing
                    )
                )
            },
            label = "wordStateTransition"
        ) { shown ->
            if (!shown) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, bottom = bottomPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val levelColor = if (isDarkTheme) SystemColors.IndigoDark else SystemColors.Indigo
                            Box(
                                modifier = Modifier
                                    .clip(RoundedRectangle(6.dp))
                                    .background(levelColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = word.level,
                                    color = levelColor,
                                    fontSize = (12f * labelScale).sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (badgeText != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedRectangle(6.dp))
                                        .background(badgeColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = badgeText,
                                        color = badgeColor,
                                        fontSize = (12f * labelScale).sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val recallWordBaseSize = when {
                            word.japanese.length > 9 -> 44f
                            word.japanese.length > 6 -> 52f
                            else -> 60f
                        }
                        val recallWordFontSize = (recallWordBaseSize * titleScale).sp
                        Text(
                            text = word.japanese,
                            color = primaryTextColor,
                            fontSize = recallWordFontSize,
                            fontWeight = displaySettings.resolvedTitleFontWeight,
                            fontFamily = japaneseFontFamily,
                            letterSpacing = displaySettings.resolvedLetterSpacing(-1f),
                            textAlign = TextAlign.Center,
                            lineHeight = ((recallWordFontSize.value + 8f) * lineScale).sp,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                localeList = LocaleList("ja")
                            ),
                            modifier = Modifier.sharedElement(
                                state = wordSharedState,
                                animatedVisibilityScope = this@AnimatedContent,
                                boundsTransform = { _, _ ->
                                    tween(
                                        durationMillis = transitionDurationMs,
                                        easing = FastOutSlowInEasing
                                    )
                                }
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.learning_word_recall_hint),
                            color = secondaryTextColor.copy(alpha = 0.72f),
                            fontSize = (13f * labelScale).sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            } else {
                val examples = remember(word.id) {
                    listOf(
                        Triple(word.example1, word.gloss1, "example_${word.id}_1"),
                        Triple(word.example2, word.gloss2, "example_${word.id}_2"),
                        Triple(word.example3, word.gloss3, "example_${word.id}_3")
                    ).mapNotNull { (ex, gloss, id) ->
                        if (ex.isNullOrBlank()) null else Triple(ex, gloss, id)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = topPadding, bottom = bottomPadding),
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val answerWordBaseSize = when {
                                word.japanese.length > 9 -> 36f
                                word.japanese.length > 6 -> 40f
                                else -> 46f
                            }
                            val answerWordFontSize = (answerWordBaseSize * titleScale).sp
                            Text(
                                text = word.japanese,
                                color = primaryTextColor,
                                fontSize = answerWordFontSize,
                                fontWeight = displaySettings.resolvedTitleFontWeight,
                                fontFamily = japaneseFontFamily,
                                letterSpacing = displaySettings.resolvedLetterSpacing(-0.8f),
                                lineHeight = ((answerWordFontSize.value + 8f) * lineScale).sp,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    localeList = LocaleList("ja")
                                ),
                                modifier = Modifier.sharedElement(
                                    state = wordSharedState,
                                    animatedVisibilityScope = this@AnimatedContent,
                                    boundsTransform = { _, _ ->
                                        tween(
                                            durationMillis = transitionDurationMs,
                                            easing = FastOutSlowInEasing
                                        )
                                    }
                                )
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = word.hiragana,
                                color = pronunciationColor,
                                fontSize = (22f * readingScale).sp,
                                fontWeight = displaySettings.resolvedReadingFontWeight,
                                fontFamily = japaneseFontFamily,
                                letterSpacing = displaySettings.resolvedLetterSpacing(),
                                style = TextStyle(
                                    localeList = LocaleList("ja")
                                )
                            )
                        }

                        if (onSpeakWord != null) {
                            val isWordAudioPlaying =
                                playingAudioId == "word_${word.id}" || (word.id == 0 && playingAudioId == "word")
                            SpeakerButton(
                                isPlaying = isWordAudioPlaying,
                                onClick = onSpeakWord,
                                tint = pronunciationColor,
                                size = 56.dp,
                                iconSize = 28.dp,
                                backgroundColor = pronunciationColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val levelColor = if (isDarkTheme) SystemColors.IndigoDark else SystemColors.Indigo
                        Box(
                            modifier = Modifier
                                .clip(RoundedRectangle(6.dp))
                                .background(levelColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = word.level,
                                color = levelColor,
                                fontSize = (12f * labelScale).sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (badgeText != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedRectangle(6.dp))
                                    .background(badgeColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    color = badgeColor,
                                    fontSize = (12f * labelScale).sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedRectangle(6.dp))
                                .background(secondaryTextColor.copy(alpha = if (isDarkTheme) 0.16f else 0.10f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = word.pos ?: stringResource(R.string.pos_unknown),
                                color = secondaryTextColor,
                                fontSize = (12f * labelScale).sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(dividerColor)
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.label_word_meaning),
                            color = secondaryTextColor,
                            fontSize = (14f * labelScale).sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            modifier = Modifier.align(Alignment.Bottom)
                        )

                        if (onPracticeClick != null) {
                            val practiceColor = if (isDarkTheme) SystemColors.CyanDark else SystemColors.Cyan
                            LiquidButton(
                                onClick = onPracticeClick,
                                backgroundColor = practiceColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f),
                                shape = CircleShape,
                                elevation = 0.dp,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = stringResource(R.string.btn_practice_typing),
                                    tint = practiceColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = word.chinese,
                        color = primaryTextColor,
                        fontSize = (24f * meaningScale).sp,
                        fontWeight = displaySettings.resolvedWordMeaningFontWeight,
                        letterSpacing = displaySettings.resolvedLetterSpacing(),
                        lineHeight = (34f * meaningScale * lineScale).sp,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = if (examples.isNotEmpty()) {
                            stringResource(R.string.learning_word_example_count, examples.size)
                        } else {
                            stringResource(R.string.label_word_example)
                        },
                        color = secondaryTextColor,
                        fontSize = (14f * labelScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )

                    if (examples.isNotEmpty()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            examples.forEachIndexed { index, (example, gloss, id) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        FuriganaText(
                                            text = example,
                                            baseTextStyle = MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = (18f * exampleScale).sp,
                                                fontWeight = displaySettings.resolvedExampleFontWeight,
                                                lineHeight = (28f * exampleScale * lineScale).sp,
                                                fontFamily = japaneseFontFamily,
                                                letterSpacing = displaySettings.resolvedLetterSpacing()
                                            ),
                                            baseTextColor = primaryTextColor,
                                            furiganaTextSize = (10f * furiganaScale).sp,
                                            furiganaTextColor = secondaryTextColor,
                                            furiganaFontFamily = japaneseFontFamily,
                                            modifier = Modifier.padding(bottom = 4.dp)
                                        )
                                        if (!gloss.isNullOrBlank()) {
                                            Text(
                                                text = gloss,
                                                color = secondaryTextColor,
                                                fontSize = (15f * exampleScale).sp,
                                                fontWeight = displaySettings.resolvedExampleGlossFontWeight,
                                                letterSpacing = displaySettings.resolvedLetterSpacing(),
                                                lineHeight = (22f * exampleScale * lineScale).sp
                                            )
                                        }
                                    }

                                    if (onSpeakExample != null) {
                                        SpeakerButton(
                                            isPlaying = playingAudioId == id,
                                            onClick = { onSpeakExample(example, gloss ?: "", id) },
                                            tint = secondaryTextColor,
                                            size = 36.dp,
                                            iconSize = 20.dp,
                                            backgroundColor = Color.Transparent
                                        )
                                    }
                                }

                                if (index < examples.lastIndex) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(dividerColor)
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.label_no_example),
                            color = secondaryTextColor,
                            fontSize = (14f * exampleScale).sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WordLearningScreenPreviewShell(
    isDarkTheme: Boolean,
    isAnswerShown: Boolean
) {
    val mockWord = Word(
        id = 1,
        rawId = "preview_1",
        japanese = stringResource(R.string.learning_preview_word_japanese),
        hiragana = stringResource(R.string.learning_preview_word_hiragana),
        chinese = stringResource(R.string.learning_preview_word_chinese),
        level = stringResource(R.string.learning_preview_word_level),
        pos = stringResource(R.string.learning_preview_word_pos),
        example1 = stringResource(R.string.learning_preview_word_example1),
        gloss1 = stringResource(R.string.learning_preview_word_gloss1),
        example2 = stringResource(R.string.learning_preview_word_example2),
        gloss2 = stringResource(R.string.learning_preview_word_gloss2),
        example3 = stringResource(R.string.learning_preview_word_example3),
        gloss3 = stringResource(R.string.learning_preview_word_gloss3)
    )
    val intervals = mapOf(
        1 to stringResource(R.string.learning_preview_interval_again),
        3 to stringResource(R.string.learning_preview_interval_hard),
        4 to stringResource(R.string.learning_preview_interval_good),
        5 to stringResource(R.string.learning_preview_interval_easy)
    )
    val menuAnchorBounds = remember { mutableStateOf<Rect?>(null) }
    val liquidMenuMotionState = rememberLiquidMenuMotionState()

    NemoTheme(darkTheme = isDarkTheme) {
        val backgroundColor = if (isDarkTheme) NemoSurfaceBackgroundDark else NemoSurfaceCard
        CompositionLocalProvider(
            LocalLiquidMenuAnchorBounds provides menuAnchorBounds,
            LocalLiquidMenuMotionState provides liquidMenuMotionState
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor)
                    .padding(top = 12.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LearnHeader(
                        learningMode = LearningMode.Word,
                        completedCount = 12,
                        dailyGoal = 20,
                        totalCount = 4,
                        onClose = {},
                        canUndo = true,
                        onUndo = {},
                        queueNewCount = 0,
                        queueLearningCount = 3,
                        queueReviewCount = 0,
                        queueRelearnCount = 1,
                        backdrop = null,
                        menu = {
                            LearnHeaderMoreMenuButton(
                                isExpanded = false,
                                onClick = {},
                                backdrop = null
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    LearningStatusBar(
                        learningMode = LearningMode.Word,
                        progress = 0.6f,
                        completedCount = 12,
                        dailyGoal = 20,
                        remainingCount = 4,
                        queueNewCount = 0,
                        queueLearningCount = 3,
                        queueReviewCount = 0,
                        queueRelearnCount = 1,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    WordLearningView(
                        word = mockWord,
                        isAnswerShown = isAnswerShown,
                        cardBadge = CardBadge.RELEARN,
                        topPadding = 12.dp,
                        bottomPadding = 24.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        onPracticeClick = {},
                        onSpeakWord = {},
                        onSpeakExample = { _, _, _ -> }
                    )

                    SRSActionArea(
                        isAnswerShown = isAnswerShown,
                        ratingIntervals = intervals,
                        onShowAnswer = {},
                        onRate = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Preview(
    name = "回忆状态 · 浅色纯白",
    showBackground = true,
    widthDp = 412,
    heightDp = 892
)
@Composable
private fun WordLearningRecallLightPreview() {
    WordLearningScreenPreviewShell(
        isDarkTheme = false,
        isAnswerShown = false
    )
}

@Preview(
    name = "回忆状态 · 深色纯黑",
    showBackground = true,
    widthDp = 412,
    heightDp = 892
)
@Composable
private fun WordLearningRecallDarkPreview() {
    WordLearningScreenPreviewShell(
        isDarkTheme = true,
        isAnswerShown = false
    )
}

@Preview(
    name = "答案状态 · 浅色纯白",
    showBackground = true,
    widthDp = 412,
    heightDp = 892
)
@Composable
private fun WordLearningAnswerLightPreview() {
    WordLearningScreenPreviewShell(
        isDarkTheme = false,
        isAnswerShown = true
    )
}

@Preview(
    name = "答案状态 · 深色纯黑",
    showBackground = true,
    widthDp = 412,
    heightDp = 892
)
@Composable
private fun WordLearningAnswerDarkPreview() {
    WordLearningScreenPreviewShell(
        isDarkTheme = true,
        isAnswerShown = true
    )
}

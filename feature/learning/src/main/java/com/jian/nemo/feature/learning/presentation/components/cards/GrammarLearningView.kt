package com.jian.nemo.feature.learning.presentation.components.cards

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoNeutralGray
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBackground
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBackgroundDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBorder
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBorderDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCard
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCardDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceSubcardDark
import com.jian.nemo.core.designsystem.theme.NemoText
import com.jian.nemo.core.designsystem.theme.NemoTextLight
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.domain.model.Grammar
import com.jian.nemo.core.domain.model.GrammarExample
import com.jian.nemo.core.domain.model.GrammarUsage
import com.jian.nemo.core.domain.model.LearningDisplaySettings
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.core.ui.component.common.LocalLiquidMenuAnchorBounds
import com.jian.nemo.core.ui.component.common.LocalLiquidMenuMotionState
import com.jian.nemo.core.ui.component.liquid.menu.rememberLiquidMenuMotionState
import com.jian.nemo.core.ui.component.speaker.SpeakerButton
import com.jian.nemo.core.ui.component.text.FuriganaText
import com.jian.nemo.core.ui.theme.resolvedExampleFontWeight
import com.jian.nemo.core.ui.theme.resolvedExampleGlossFontWeight
import com.jian.nemo.core.ui.theme.resolvedGrammarConnectionFontWeight
import com.jian.nemo.core.ui.theme.resolvedGrammarExplanationFontWeight
import com.jian.nemo.core.ui.theme.resolvedGrammarSubtypeFontWeight
import com.jian.nemo.core.ui.theme.resolvedGrammarTipsFontWeight
import com.jian.nemo.core.ui.theme.resolvedJapaneseFontFamily
import com.jian.nemo.core.ui.theme.resolvedLetterSpacing
import com.jian.nemo.core.ui.theme.resolvedTitleFontWeight
import com.jian.nemo.feature.learning.R
import com.jian.nemo.feature.learning.presentation.CardBadge
import com.jian.nemo.feature.learning.presentation.components.common.LearnHeader
import com.jian.nemo.feature.learning.presentation.components.common.LearnHeaderMoreMenuButton
import com.jian.nemo.feature.learning.presentation.components.common.LearningStatusBar
import com.jian.nemo.feature.learning.presentation.components.srs.SRSActionArea
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * 语法学习平面内容视图（支持多用法横向分段切换）
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun GrammarLearningView(
    grammar: Grammar,
    isAnswerShown: Boolean,
    cardBadge: CardBadge? = null,
    modifier: Modifier = Modifier,
    topPadding: Dp = 12.dp,
    bottomPadding: Dp = 104.dp,
    onSpeakExample: ((String, String, String) -> Unit)? = null,
    playingAudioId: String? = null,
    displaySettings: LearningDisplaySettings = LearningDisplaySettings()
) {
    val haptic = LocalHapticFeedback.current
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5
    val titleScale = displaySettings.effectiveTitleScale
    val labelScale = displaySettings.effectiveLabelScale
    val lineScale = displaySettings.effectiveLineSpacingScale
    val japaneseFontFamily = displaySettings.resolvedJapaneseFontFamily
    val primaryTextColor = if (isDarkTheme) Color.White else NemoText
    val secondaryTextColor = if (isDarkTheme) NemoNeutralGray else NemoTextLight
    val dividerColor = (if (isDarkTheme) NemoSurfaceBorderDark else NemoSurfaceBorder)
        .copy(alpha = if (isDarkTheme) 0.7f else 0.45f)
    val levelColor = if (isDarkTheme) SystemColors.IndigoDark else SystemColors.Indigo
    val segmentTrackColor = if (isDarkTheme) NemoSurfaceCardDark else NemoSurfaceBackground
    val segmentSelectedColor = if (isDarkTheme) NemoSurfaceSubcardDark else NemoSurfaceCard

    val badgeColor = when (cardBadge) {
        CardBadge.NEW -> if (isDarkTheme) SystemColors.BlueDark else SystemColors.Blue
        CardBadge.LEARNING -> if (isDarkTheme) SystemColors.CyanDark else SystemColors.Cyan
        CardBadge.REVIEW -> if (isDarkTheme) SystemColors.GreenDark else SystemColors.Green
        CardBadge.RELEARN -> if (isDarkTheme) SystemColors.OrangeDark else SystemColors.Orange
        null -> secondaryTextColor
    }
    val badgeText = when (cardBadge) {
        CardBadge.NEW -> stringResource(R.string.learn_grammar_card_badge_new)
        CardBadge.LEARNING -> stringResource(R.string.learn_grammar_card_badge_learning)
        CardBadge.REVIEW -> stringResource(R.string.learn_grammar_card_badge_review)
        CardBadge.RELEARN -> stringResource(R.string.learn_grammar_card_badge_relearn)
        null -> null
    }

    var selectedUsageIndex by remember(grammar.id) { mutableIntStateOf(0) }
    val safeUsageIndex = selectedUsageIndex.coerceIn(0, (grammar.usages.size - 1).coerceAtLeast(0))
    val chineseNumbers = stringArrayResource(R.array.learning_grammar_card_chinese_numbers)
    val transitionDurationMs = 260

    SharedTransitionLayout(modifier = modifier) {
        val grammarSharedState = rememberSharedContentState(key = "grammar_title_${grammar.id}")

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
            label = "grammarStateTransition"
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
                            Box(
                                modifier = Modifier
                                    .clip(RoundedRectangle(6.dp))
                                    .background(levelColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = grammar.grammarLevel,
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

                        val recallGrammarBaseSize = when {
                            grammar.grammar.length > 12 -> 32f
                            grammar.grammar.length > 8 -> 38f
                            else -> 44f
                        }
                        val recallGrammarFontSize = (recallGrammarBaseSize * titleScale).sp
                        Text(
                            text = grammar.grammar,
                            color = primaryTextColor,
                            fontSize = recallGrammarFontSize,
                            fontWeight = displaySettings.resolvedTitleFontWeight,
                            fontFamily = japaneseFontFamily,
                            letterSpacing = displaySettings.resolvedLetterSpacing(-0.8f),
                            textAlign = TextAlign.Center,
                            lineHeight = ((recallGrammarFontSize.value + 10f) * lineScale).sp,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                localeList = LocaleList("ja")
                            ),
                            modifier = Modifier.sharedElement(
                                state = grammarSharedState,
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
                            text = stringResource(R.string.learning_grammar_recall_hint),
                            color = secondaryTextColor.copy(alpha = 0.72f),
                            fontSize = (13f * labelScale).sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = topPadding, bottom = bottomPadding),
                    horizontalAlignment = Alignment.Start
                ) {
                    val answerGrammarBaseSize = when {
                        grammar.grammar.length > 12 -> 28f
                        grammar.grammar.length > 8 -> 32f
                        else -> 36f
                    }
                    val answerGrammarFontSize = (answerGrammarBaseSize * titleScale).sp
                    Text(
                        text = grammar.grammar,
                        color = primaryTextColor,
                        fontSize = answerGrammarFontSize,
                        fontWeight = displaySettings.resolvedTitleFontWeight,
                        fontFamily = japaneseFontFamily,
                        letterSpacing = displaySettings.resolvedLetterSpacing(-0.6f),
                        lineHeight = ((answerGrammarFontSize.value + 8f) * lineScale).sp,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            localeList = LocaleList("ja")
                        ),
                        modifier = Modifier.sharedElement(
                            state = grammarSharedState,
                            animatedVisibilityScope = this@AnimatedContent,
                            boundsTransform = { _, _ ->
                                tween(
                                    durationMillis = transitionDurationMs,
                                    easing = FastOutSlowInEasing
                                )
                            }
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedRectangle(6.dp))
                                .background(levelColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = grammar.grammarLevel,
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
                        if (grammar.usages.size > 1) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedRectangle(6.dp))
                                    .background(secondaryTextColor.copy(alpha = if (isDarkTheme) 0.16f else 0.10f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.learning_grammar_usage_count, grammar.usages.size),
                                    color = secondaryTextColor,
                                    fontSize = (12f * labelScale).sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(dividerColor)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    if (grammar.usages.size > 1) {
                        GrammarUsageSegmentedControl(
                            grammarId = grammar.id,
                            usageCount = grammar.usages.size,
                            selectedIndex = safeUsageIndex,
                            chineseNumbers = chineseNumbers,
                            labelScale = labelScale,
                            isDarkTheme = isDarkTheme,
                            primaryTextColor = primaryTextColor,
                            secondaryTextColor = secondaryTextColor,
                            trackColor = segmentTrackColor,
                            selectedColor = segmentSelectedColor,
                            onSelect = { index ->
                                if (safeUsageIndex != index) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedUsageIndex = index
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                    }

                    val currentUsage = grammar.usages.getOrNull(safeUsageIndex)
                    if (currentUsage != null) {
                        AnimatedContent(
                            targetState = safeUsageIndex to currentUsage,
                            transitionSpec = {
                                val isForward = targetState.first >= initialState.first
                                val enter = fadeIn(
                                    animationSpec = tween(
                                        durationMillis = 220,
                                        easing = FastOutSlowInEasing
                                    )
                                ) + slideInHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 240,
                                        easing = FastOutSlowInEasing
                                    )
                                ) { width ->
                                    val offset = (width * 0.12f).roundToInt()
                                    if (isForward) offset else -offset
                                }
                                val exit = fadeOut(
                                    animationSpec = tween(
                                        durationMillis = 150,
                                        easing = FastOutSlowInEasing
                                    )
                                ) + slideOutHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 200,
                                        easing = FastOutSlowInEasing
                                    )
                                ) { width ->
                                    val offset = (width * 0.12f).roundToInt()
                                    if (isForward) -offset else offset
                                }
                                (enter togetherWith exit).using(SizeTransform(clip = false))
                            },
                            label = "grammarUsageTabTransition"
                        ) { (usageIdx, usage) ->
                            GrammarUsageDetailSection(
                                grammarId = grammar.id,
                                usageIndex = usageIdx,
                                usage = usage,
                                showSubtype = grammar.usages.size > 1,
                                isDarkTheme = isDarkTheme,
                                primaryTextColor = primaryTextColor,
                                secondaryTextColor = secondaryTextColor,
                                dividerColor = dividerColor,
                                accentColor = levelColor,
                                onSpeakExample = onSpeakExample,
                                playingAudioId = playingAudioId,
                                displaySettings = displaySettings
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrammarUsageSegmentedControl(
    grammarId: Int,
    usageCount: Int,
    selectedIndex: Int,
    chineseNumbers: Array<String>,
    labelScale: Float,
    isDarkTheme: Boolean,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    trackColor: Color,
    selectedColor: Color,
    onSelect: (Int) -> Unit
) {
    val density = LocalDensity.current
    val isScrollableTabs = usageCount > 3
    val scrollState = rememberScrollState()
    val itemBounds = remember(grammarId, usageCount) { mutableStateMapOf<Int, Pair<Float, Float>>() }
    var rowHeightPx by remember(grammarId, usageCount) { mutableIntStateOf(0) }
    val indicatorX = remember(grammarId, usageCount) { Animatable(0f) }
    val indicatorW = remember(grammarId, usageCount) { Animatable(0f) }
    var hasSnapped by remember(grammarId, usageCount) { mutableStateOf(false) }

    val maxBarWidth = when (usageCount) {
        2 -> 260.dp
        3 -> 360.dp
        else -> 420.dp
    }

    BoxWithConstraints(
        modifier = Modifier
            .widthIn(max = maxBarWidth)
            .fillMaxWidth()
            .clip(Capsule())
            .background(trackColor)
    ) {
        val viewportWidthPx = with(density) { maxWidth.toPx() }
        val targetBounds = itemBounds[selectedIndex]

        LaunchedEffect(selectedIndex, targetBounds) {
            if (targetBounds != null && targetBounds.second > 0f) {
                if (!hasSnapped) {
                    indicatorX.snapTo(targetBounds.first)
                    indicatorW.snapTo(targetBounds.second)
                    hasSnapped = true
                } else {
                    val spec = spring<Float>(
                        dampingRatio = 0.82f,
                        stiffness = 450f
                    )
                    launch { indicatorX.animateTo(targetBounds.first, spec) }
                    launch { indicatorW.animateTo(targetBounds.second, spec) }
                    if (isScrollableTabs && scrollState.maxValue > 0) {
                        val centerOffset = (targetBounds.first + targetBounds.second / 2f - viewportWidthPx / 2f)
                            .roundToInt()
                            .coerceIn(0, scrollState.maxValue)
                        launch { scrollState.animateScrollTo(centerOffset) }
                    }
                }
            }
        }

        val innerScrollModifier = if (isScrollableTabs) {
            Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(4.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(4.dp)
        }

        Box(modifier = innerScrollModifier) {
            if (hasSnapped && rowHeightPx > 0) {
                val indicatorWidthDp = with(density) { indicatorW.value.toDp() }
                val indicatorHeightDp = with(density) { rowHeightPx.toDp() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorX.value.roundToInt(), 0) }
                        .width(indicatorWidthDp)
                        .height(indicatorHeightDp)
                        .shadow(
                            elevation = if (isDarkTheme) 2.dp else 1.dp,
                            shape = Capsule(),
                            clip = false
                        )
                        .clip(Capsule())
                        .background(selectedColor)
                )
            }

            Row(
                modifier = if (isScrollableTabs) Modifier else Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (index in 0 until usageCount) {
                    val isSelected = selectedIndex == index
                    val labelNum = chineseNumbers.getOrNull(index) ?: (index + 1).toString()
                    val tabTitle = stringResource(R.string.learn_grammar_card_label_usage_prefix, labelNum)
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) primaryTextColor else secondaryTextColor,
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                        label = "grammarUsageTabTextColor_$index"
                    )

                    val baseItemModifier = if (isScrollableTabs) {
                        Modifier
                    } else {
                        Modifier.weight(1f)
                    }

                    Box(
                        modifier = baseItemModifier
                            .onGloballyPositioned { coords ->
                                itemBounds[index] = coords.positionInParent().x to coords.size.width.toFloat()
                                if (coords.size.height > rowHeightPx) {
                                    rowHeightPx = coords.size.height
                                }
                            }
                            .clip(Capsule())
                            .background(if (!hasSnapped && isSelected) selectedColor else Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) }
                            .padding(
                                horizontal = if (isScrollableTabs) 14.dp else 8.dp,
                                vertical = 8.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tabTitle,
                            color = textColor,
                            fontSize = (13f * labelScale).sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GrammarUsageDetailSection(
    grammarId: Int,
    usageIndex: Int,
    usage: GrammarUsage,
    showSubtype: Boolean,
    isDarkTheme: Boolean,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    dividerColor: Color,
    accentColor: Color,
    onSpeakExample: ((String, String, String) -> Unit)?,
    playingAudioId: String?,
    displaySettings: LearningDisplaySettings
) {
    val meaningScale = displaySettings.effectiveMeaningScale
    val exampleScale = displaySettings.effectiveExampleScale
    val furiganaScale = displaySettings.effectiveFuriganaScale
    val labelScale = displaySettings.effectiveLabelScale
    val lineScale = displaySettings.effectiveLineSpacingScale
    val japaneseFontFamily = displaySettings.resolvedJapaneseFontFamily

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        if (showSubtype && !usage.subtype.isNullOrBlank()) {
            Text(
                text = usage.subtype ?: "",
                color = accentColor,
                fontSize = (15f * meaningScale).sp,
                fontWeight = displaySettings.resolvedGrammarSubtypeFontWeight,
                letterSpacing = displaySettings.resolvedLetterSpacing()
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (usage.connection.isNotBlank()) {
            Text(
                text = stringResource(R.string.learn_grammar_card_label_connection),
                color = secondaryTextColor,
                fontSize = (14f * labelScale).sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = usage.connection,
                color = primaryTextColor,
                fontSize = (16f * meaningScale).sp,
                fontWeight = displaySettings.resolvedGrammarConnectionFontWeight,
                letterSpacing = displaySettings.resolvedLetterSpacing(),
                lineHeight = (25f * meaningScale * lineScale).sp,
                style = TextStyle(
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
            Spacer(modifier = Modifier.height(18.dp))
        }

        Text(
            text = stringResource(R.string.learn_grammar_card_label_explanation),
            color = accentColor,
            fontSize = (14f * labelScale).sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = usage.explanation,
            color = primaryTextColor,
            fontSize = (17f * meaningScale).sp,
            fontWeight = displaySettings.resolvedGrammarExplanationFontWeight,
            letterSpacing = displaySettings.resolvedLetterSpacing(),
            lineHeight = (27f * meaningScale * lineScale).sp,
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )
        )

        if (!usage.notes.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(22.dp))
            val tipsColor = if (isDarkTheme) SystemColors.OrangeDark else SystemColors.Orange
            val tipsBg = tipsColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedRectangle(12.dp))
                    .background(tipsBg)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = tipsColor,
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .size(16.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.learn_grammar_card_tips_prefix, usage.notes ?: ""),
                    fontSize = (14f * meaningScale).sp,
                    fontWeight = displaySettings.resolvedGrammarTipsFontWeight,
                    color = tipsColor,
                    letterSpacing = displaySettings.resolvedLetterSpacing(),
                    lineHeight = (22f * meaningScale * lineScale).sp
                )
            }
        }

        if (usage.examples.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.learning_grammar_example_count, usage.examples.size),
                color = secondaryTextColor,
                fontSize = (14f * labelScale).sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                usage.examples.forEachIndexed { index, example ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            FuriganaText(
                                text = example.sentence,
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
                            if (example.translation.isNotBlank()) {
                                Text(
                                    text = example.translation,
                                    color = secondaryTextColor,
                                    fontSize = (15f * exampleScale).sp,
                                    fontWeight = displaySettings.resolvedExampleGlossFontWeight,
                                    letterSpacing = displaySettings.resolvedLetterSpacing(),
                                    lineHeight = (22f * exampleScale * lineScale).sp
                                )
                            }
                        }

                        if (onSpeakExample != null && example.sentence.isNotBlank()) {
                            val id = "grammar_${grammarId}_u${usageIndex}_e${index}"
                            SpeakerButton(
                                isPlaying = playingAudioId == id,
                                onClick = { onSpeakExample(example.sentence, example.translation, id) },
                                tint = secondaryTextColor,
                                size = 36.dp,
                                iconSize = 20.dp,
                                backgroundColor = Color.Transparent
                            )
                        }
                    }

                    if (index < usage.examples.lastIndex) {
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
        }
    }
}

@Composable
private fun GrammarLearningScreenPreviewShell(
    isDarkTheme: Boolean,
    isAnswerShown: Boolean
) {
    val mockGrammar = Grammar(
        id = 1,
        rawId = "preview_grammar_1",
        grammar = stringResource(R.string.learning_preview_grammar_title),
        grammarLevel = stringResource(R.string.learning_preview_grammar_level),
        usages = listOf(
            GrammarUsage(
                id = 1,
                subtype = stringResource(R.string.learning_preview_grammar_u1_subtype),
                connection = stringResource(R.string.learning_preview_grammar_u1_conn),
                explanation = stringResource(R.string.learning_preview_grammar_u1_exp),
                notes = stringResource(R.string.learning_preview_grammar_u1_tips),
                examples = listOf(
                    GrammarExample(
                        sentence = stringResource(R.string.learning_preview_grammar_u1_ex1),
                        translation = stringResource(R.string.learning_preview_grammar_u1_tr1),
                        source = null,
                        isDialog = false
                    ),
                    GrammarExample(
                        sentence = stringResource(R.string.learning_preview_grammar_u1_ex2),
                        translation = stringResource(R.string.learning_preview_grammar_u1_tr2),
                        source = null,
                        isDialog = false
                    )
                )
            ),
            GrammarUsage(
                id = 2,
                subtype = stringResource(R.string.learning_preview_grammar_u2_subtype),
                connection = stringResource(R.string.learning_preview_grammar_u2_conn),
                explanation = stringResource(R.string.learning_preview_grammar_u2_exp),
                notes = null,
                examples = listOf(
                    GrammarExample(
                        sentence = stringResource(R.string.learning_preview_grammar_u2_ex1),
                        translation = stringResource(R.string.learning_preview_grammar_u2_tr1),
                        source = null,
                        isDialog = false
                    )
                )
            )
        )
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
                        learningMode = LearningMode.Grammar,
                        completedCount = 8,
                        dailyGoal = 15,
                        totalCount = 5,
                        onClose = {},
                        canUndo = true,
                        onUndo = {},
                        queueNewCount = 1,
                        queueLearningCount = 2,
                        queueReviewCount = 1,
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
                        learningMode = LearningMode.Grammar,
                        progress = 0.53f,
                        completedCount = 8,
                        dailyGoal = 15,
                        remainingCount = 5,
                        queueNewCount = 1,
                        queueLearningCount = 2,
                        queueReviewCount = 1,
                        queueRelearnCount = 1,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    GrammarLearningView(
                        grammar = mockGrammar,
                        isAnswerShown = isAnswerShown,
                        cardBadge = CardBadge.LEARNING,
                        topPadding = 12.dp,
                        bottomPadding = 24.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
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
    name = "语法回忆 · 浅色纯白",
    showBackground = true,
    widthDp = 412,
    heightDp = 892
)
@Composable
private fun GrammarLearningRecallLightPreview() {
    GrammarLearningScreenPreviewShell(
        isDarkTheme = false,
        isAnswerShown = false
    )
}

@Preview(
    name = "语法回忆 · 深色纯黑",
    showBackground = true,
    widthDp = 412,
    heightDp = 892
)
@Composable
private fun GrammarLearningRecallDarkPreview() {
    GrammarLearningScreenPreviewShell(
        isDarkTheme = true,
        isAnswerShown = false
    )
}

@Preview(
    name = "语法答案 · 浅色纯白",
    showBackground = true,
    widthDp = 412,
    heightDp = 892
)
@Composable
private fun GrammarLearningAnswerLightPreview() {
    GrammarLearningScreenPreviewShell(
        isDarkTheme = false,
        isAnswerShown = true
    )
}

@Preview(
    name = "语法答案 · 深色纯黑",
    showBackground = true,
    widthDp = 412,
    heightDp = 892
)
@Composable
private fun GrammarLearningAnswerDarkPreview() {
    GrammarLearningScreenPreviewShell(
        isDarkTheme = true,
        isAnswerShown = true
    )
}

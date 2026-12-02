package com.jian.nemo.feature.statistics

import com.jian.nemo.core.designsystem.theme.screenBackground

import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import com.jian.nemo.core.ui.modifier.softCardShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.designsystem.theme.*
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.common.LiquidScrollToTopButton
import androidx.compose.foundation.lazy.rememberLazyListState
import com.jian.nemo.core.ui.navigation.DetailContextHolder

import com.jian.nemo.feature.statistics.components.LevelBreakdownDialog
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop

/**
 * 历史统计界面 (UI/UX Pro Max)
 *
 * 展示所有已学习的单词和语法
 * 风格统一：Solid Typography, Premium Card, Squircle Icons
 */
@Composable
fun HistoricalStatisticsScreen(
    onBack: () -> Unit,
    onNavigateToWordDetail: (Int) -> Unit,
    onNavigateToGrammarDetail: (Int) -> Unit,
    viewModel: HistoricalStatisticsViewModel = hiltViewModel(),
    isEmbedded: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsState()
    val words = uiState.learnedWords
    val grammars = uiState.learnedGrammars
    val backgroundColor = MaterialTheme.colorScheme.screenBackground

    val listState = rememberLazyListState()
    val backdrop = rememberLayerBackdrop {
        drawRect(
            color = backgroundColor,
            size = Size(this.size.width * 3, this.size.height * 3),
            topLeft = Offset(-this.size.width, -this.size.height)
        )
        drawContent()
    }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var showWordDialog by remember { mutableStateOf(false) }
    var showGrammarDialog by remember { mutableStateOf(false) }

    // 处理数据分组
    val wordLevelData = remember(words) {
        words.groupBy { it.level }
            .mapValues { it.value.size }
            .toSortedMap()
    }
    val grammarLevelData = remember(grammars) {
        grammars.groupBy { it.level }
            .mapValues { it.value.size }
            .toSortedMap()
    }

    CompositionLocalProvider(LocalSettingIconStyle provides uiState.settingIconStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
        // 1. 底层滚动内容（被 backdrop 采样源录制）
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusBarTop + 60.dp + 16.dp,
                bottom = navBarBottom + if (isEmbedded) 104.dp else 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // 1. 汇总卡片
            item {
                Column {
                    StatisticsSectionTitle(stringResource(R.string.stats_history_title_cumulative_learning))
                    Spacer(modifier = Modifier.height(8.dp))
                    HistoricalSummaryCard(
                        totalWords = words.size,
                        totalGrammars = grammars.size,
                        onWordsClick = { if (words.isNotEmpty()) showWordDialog = true },
                        onGrammarsClick = { if (grammars.isNotEmpty()) showGrammarDialog = true }
                    )
                }
            }

            // 2. 单词列表 (复用 StatisticsListCard)
            item {
                Column {
                    StatisticsSectionTitle(stringResource(R.string.stats_history_format_words_learned_count, words.size))
                    Spacer(modifier = Modifier.height(8.dp))
                    if (words.isNotEmpty()) {
                        StatisticsListCard(
                            items = words,
                            onItemClick = { wordId ->
                                DetailContextHolder.setWordContext(words.map { it.id })
                                onNavigateToWordDetail(wordId)
                            },
                            isWord = true,
                            showSourceBadge = false
                        )
                    } else if (uiState.isLoading) {
                        StatisticsListSkeletonCard()
                    } else {
                        EmptyStatisticsState(
                            message = stringResource(R.string.stats_history_empty_words_message),
                            subtitle = stringResource(R.string.stats_history_empty_words_subtitle),
                            icon = Icons.Rounded.Translate,
                            accentColor = SystemColors.Green
                        )
                    }
                }
            }

            // 3. 语法列表 (复用 StatisticsListCard)
            item {
                Column {
                    StatisticsSectionTitle(stringResource(R.string.stats_history_format_grammars_learned_count, grammars.size))
                    Spacer(modifier = Modifier.height(8.dp))
                    if (grammars.isNotEmpty()) {
                        StatisticsListCard(
                            items = grammars,
                            onItemClick = { grammarId ->
                                DetailContextHolder.setGrammarContext(grammars.map { it.id })
                                onNavigateToGrammarDetail(grammarId)
                            },
                            isWord = false,
                            showSourceBadge = false
                        )
                    } else if (uiState.isLoading) {
                        StatisticsListSkeletonCard()
                    } else {
                        EmptyStatisticsState(
                            message = stringResource(R.string.stats_history_empty_grammars_message),
                            subtitle = stringResource(R.string.stats_history_empty_grammars_subtitle),
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            accentColor = SystemColors.Green
                        )
                    }
                }
            }
        }

        // 2. 悬浮回顶按钮（单词列表同款液态玻璃回顶）
        LiquidScrollToTopButton(
            listState = listState,
            backdrop = backdrop,
            bottomPadding = navBarBottom + if (isEmbedded) 104.dp else 20.dp
        )

        // 3. 悬浮顶栏与液态玻璃按钮（带柔和垂直渐变保护遮罩，读取 backdrop）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            backgroundColor.copy(alpha = 0.95f),
                            backgroundColor.copy(alpha = 0.75f),
                            backgroundColor.copy(alpha = 0.35f),
                            backgroundColor.copy(alpha = 0f)
                        )
                    )
                )
                .padding(bottom = 8.dp)
        ) {
            CommonHeader(
                title = stringResource(R.string.stats_historical_title_screen),
                onBack = onBack,
                backgroundColor = Color.Transparent,
                backdrop = backdrop,
                backButtonSize = 48.dp,
                showBackButton = !isEmbedded
            )
        }
    }

    // 单词级别分布弹窗
    if (showWordDialog) {
        LevelBreakdownDialog(
            title = stringResource(R.string.stats_historical_title_word_dist),
            data = wordLevelData,
            totalData = uiState.wordTotalCountMap,
            themeColor = SystemColors.Blue,
            predictions = uiState.wordPredictions,
            overallPrediction = uiState.wordOverallPrediction,
            itemUnit = stringResource(R.string.stats_history_label_unit_word),
            onDismiss = { showWordDialog = false }
        )
    }

    // 语法级别分布弹窗
    if (showGrammarDialog) {
        LevelBreakdownDialog(
            title = stringResource(R.string.stats_historical_title_grammar_dist),
            data = grammarLevelData,
            totalData = uiState.grammarTotalCountMap,
            themeColor = SystemColors.Green,
            predictions = uiState.grammarPredictions,
            overallPrediction = uiState.grammarOverallPrediction,
            itemUnit = stringResource(R.string.stats_history_label_unit_item),
            onDismiss = { showGrammarDialog = false }
        )
    }
    }
}


@Composable
fun HistoricalSummaryCard(
    totalWords: Int,
    totalGrammars: Int,
    onWordsClick: () -> Unit,
    onGrammarsClick: () -> Unit
) {
    val wordColor = SystemColors.Blue
    val grammarColor = SystemColors.Green

    PremiumCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Words
            StatItem(
                value = totalWords.toString(),
                label = stringResource(R.string.stats_historical_label_word_total),
                color = wordColor,
                modifier = Modifier.weight(1f),
                onClick = onWordsClick
            )

            // Grammar
            StatItem(
                value = totalGrammars.toString(),
                label = stringResource(R.string.stats_historical_label_grammar_total),
                color = grammarColor,
                modifier = Modifier.weight(1f),
                onClick = onGrammarsClick
            )
        }
    }
}

// 统计项组件 (Squircle Style)
@Composable
fun StatItem(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "statItemScale"
    )

    val bgAlpha = if (isDark) 0.12f else 0.06f

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedRectangle(14.dp))
            .background(color.copy(alpha = bgAlpha))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 16.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = Rubik,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun PremiumCard(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by if(onClick != null) {
        val isPressed by interactionSource.collectIsPressedAsState()
         animateFloatAsState(
            targetValue = if (isPressed) 0.98f else 1f,
            label = "cardScale",
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = MaterialTheme.colorScheme.surface


    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shape = RoundedRectangle(26.dp),
        color = containerColor,

        modifier = modifier
            .fillMaxWidth()
            .softCardShadow(borderRadius = 26.dp, isDark = isDark)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        interactionSource = interactionSource,
        content = { Column(modifier = Modifier.padding(12.dp), content = content) }
    )
}

package com.jian.nemo.feature.statistics.presentation.dashboard

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.ui.component.animation.NemoChasingDotsLoader
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import com.jian.nemo.feature.statistics.HistoricalStatisticsScreen
import com.jian.nemo.feature.statistics.R
import com.jian.nemo.feature.statistics.StatisticsScreen
import com.jian.nemo.feature.statistics.calendar.LearningCalendarScreen
import com.jian.nemo.feature.statistics.presentation.curve.ForgettingCurveScreen

enum class ProgressDetailDestination {
    TODAY_STATS,
    HISTORICAL_STATISTICS,
    FORGETTING_CURVE,
    LEARNING_CALENDAR,
    WORD_LIST,
    GRAMMAR_LIST,
    CATEGORY_VOCABULARY,
    LIBRARY,
    CATEGORY_PRACTICE,
    LEECH_MANAGEMENT
}

/**
 * 进度复习界面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressDashboardScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToCategoryPractice: () -> Unit = {},
    onNavigateToLearningCalendar: () -> Unit = {},
    onNavigateToStatistics: () -> Unit = {},
    onNavigateToHistoricalStatistics: () -> Unit = {},
    onNavigateToWordList: () -> Unit = {},
    onNavigateToGrammarList: () -> Unit = {},
    onNavigateToLibrary: () -> Unit = {},
    onNavigateToCategoryVocabulary: () -> Unit = {},
    onNavigateToLeechManagement: () -> Unit = {},
    onNavigateToForgettingCurve: () -> Unit = {},
    onNavigateToWordDetail: (Int) -> Unit = {},
    onNavigateToGrammarDetail: (Int) -> Unit = {},
    externalDetailContent: (@Composable (ProgressDetailDestination) -> Unit)? = null,
    viewModel: ProgressDashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val stats = uiState.stats

    val backgroundColor = MaterialTheme.colorScheme.screenBackground
    val cardColor = MaterialTheme.colorScheme.surface
    val isDarkTheme = backgroundColor.luminance < 0.5f

    val density = LocalDensity.current
    val statusBarHeight = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navigationBarHeight = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }

    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTablet = screenWidthDp >= 600.dp
    val isSplitLayout = isTablet && isLandscape
    val isTabletPortrait = isTablet && !isLandscape

    var selectedDetail by rememberSaveable { mutableStateOf<ProgressDetailDestination?>(null) }

    val navigateOrSelect: (ProgressDetailDestination, () -> Unit) -> Unit = { destination, fallback ->
        val isExternalDestination = destination == ProgressDetailDestination.WORD_LIST ||
            destination == ProgressDetailDestination.GRAMMAR_LIST ||
            destination == ProgressDetailDestination.CATEGORY_VOCABULARY ||
            destination == ProgressDetailDestination.LIBRARY ||
            destination == ProgressDetailDestination.CATEGORY_PRACTICE

        if (isSplitLayout && (!isExternalDestination || externalDetailContent != null)) {
            selectedDetail = destination
        } else {
            fallback()
        }
    }

    CompositionLocalProvider(LocalSettingIconStyle provides uiState.settingIconStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            if (stats != null) {
                val summaryBlock: @Composable () -> Unit = {
                    LearningSummaryCard(
                        progress = uiState.totalProgress,
                        masteredCount = stats.totalMastered,
                        totalWords = stats.totalWords + stats.totalGrammars,
                        todayLearned = stats.todayTotalLearned,
                        dailyGoal = stats.wordDailyGoal + stats.grammarDailyGoal,
                        unmasteredCount = (stats.totalWords + stats.totalGrammars) - stats.totalMastered,
                        studyStreak = stats.dailyStreak,
                        dueCount = stats.totalDue,
                        totalStudyDays = stats.totalStudyDays,
                        weekStudyDays = stats.weekStudyDays,
                        cardColor = cardColor
                    )
                }

                when {
                    isSplitLayout -> {
                        val listContent: LazyListScope.() -> Unit = {
                            item {
                                ImmersiveDashboardHeader(title = stringResource(R.string.stats_dashboard_title_screen))
                            }
                            item {
                                summaryBlock()
                            }
                            item {
                                DataAndResourcesSection(
                                    isDarkTheme = isDarkTheme,
                                    cardColor = cardColor,
                                    selectedDestination = selectedDetail,
                                    onCategoryPracticeClick = {
                                        navigateOrSelect(ProgressDetailDestination.CATEGORY_PRACTICE, onNavigateToCategoryPractice)
                                    },
                                    onStatisticsClick = {
                                        navigateOrSelect(ProgressDetailDestination.TODAY_STATS, onNavigateToStatistics)
                                    },
                                    onLearningCalendarClick = {
                                        navigateOrSelect(ProgressDetailDestination.LEARNING_CALENDAR, onNavigateToLearningCalendar)
                                    },
                                    onHistoricalStatisticsClick = {
                                        navigateOrSelect(ProgressDetailDestination.HISTORICAL_STATISTICS, onNavigateToHistoricalStatistics)
                                    },
                                    onWordListClick = {
                                        navigateOrSelect(ProgressDetailDestination.WORD_LIST, onNavigateToWordList)
                                    },
                                    onGrammarListClick = {
                                        navigateOrSelect(ProgressDetailDestination.GRAMMAR_LIST, onNavigateToGrammarList)
                                    },
                                    onLibraryClick = {
                                        navigateOrSelect(ProgressDetailDestination.LIBRARY, onNavigateToLibrary)
                                    },
                                    onCategoryClassificationClick = {
                                        navigateOrSelect(ProgressDetailDestination.CATEGORY_VOCABULARY, onNavigateToCategoryVocabulary)
                                    },
                                    onLeechManagementClick = {
                                        navigateOrSelect(ProgressDetailDestination.LEECH_MANAGEMENT, onNavigateToLeechManagement)
                                    },
                                    onForgettingCurveClick = {
                                        navigateOrSelect(ProgressDetailDestination.FORGETTING_CURVE, onNavigateToForgettingCurve)
                                    }
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(0.42f)
                                    .fillMaxHeight(),
                                contentPadding = PaddingValues(
                                    start = 20.dp,
                                    end = 16.dp,
                                    top = statusBarHeight + 16.dp,
                                    bottom = navigationBarHeight + 104.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                                content = listContent
                            )
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(0.58f)
                                    .fillMaxHeight()
                            ) {
                                AnimatedContent(
                                    targetState = selectedDetail,
                                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                                    label = "progressSplitDetail"
                                ) { detail ->
                                    when (detail) {
                                        null -> ProgressSplitEmptyState(
                                            bottomPadding = navigationBarHeight + 104.dp
                                        )
                                        ProgressDetailDestination.TODAY_STATS -> StatisticsScreen(
                                            onBack = {},
                                            onNavigateToWordDetail = onNavigateToWordDetail,
                                            onNavigateToGrammarDetail = onNavigateToGrammarDetail,
                                            isEmbedded = true
                                        )
                                        ProgressDetailDestination.HISTORICAL_STATISTICS -> HistoricalStatisticsScreen(
                                            onBack = {},
                                            onNavigateToWordDetail = onNavigateToWordDetail,
                                            onNavigateToGrammarDetail = onNavigateToGrammarDetail,
                                            isEmbedded = true
                                        )
                                        ProgressDetailDestination.FORGETTING_CURVE -> ForgettingCurveScreen(
                                            onBack = {},
                                            isEmbedded = true
                                        )
                                        ProgressDetailDestination.LEARNING_CALENDAR -> LearningCalendarScreen(
                                            onNavigateBack = {},
                                            isEmbedded = true
                                        )
                                        ProgressDetailDestination.LEECH_MANAGEMENT -> LeechManagementScreen(
                                            onBack = {},
                                            onNavigateToWordDetail = onNavigateToWordDetail,
                                            onNavigateToGrammarDetail = onNavigateToGrammarDetail,
                                            isEmbedded = true
                                        )
                                        ProgressDetailDestination.WORD_LIST,
                                        ProgressDetailDestination.GRAMMAR_LIST,
                                        ProgressDetailDestination.CATEGORY_VOCABULARY,
                                        ProgressDetailDestination.LIBRARY,
                                        ProgressDetailDestination.CATEGORY_PRACTICE -> {
                                            externalDetailContent?.invoke(detail)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    isTabletPortrait -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 24.dp,
                                end = 24.dp,
                                top = statusBarHeight + 16.dp,
                                bottom = navigationBarHeight + 104.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            item {
                                ImmersiveDashboardHeader(title = stringResource(R.string.stats_dashboard_title_screen))
                            }
                            item {
                                TabletLearningSummaryRow(
                                    progress = uiState.totalProgress,
                                    todayLearned = stats.todayTotalLearned,
                                    dailyGoal = stats.wordDailyGoal + stats.grammarDailyGoal,
                                    masteredCount = stats.totalMastered,
                                    unmasteredCount = (stats.totalWords + stats.totalGrammars) - stats.totalMastered,
                                    studyStreak = stats.dailyStreak,
                                    dueCount = stats.totalDue,
                                    totalStudyDays = stats.totalStudyDays,
                                    weekStudyDays = stats.weekStudyDays
                                )
                            }
                            item {
                                TabletPortraitDataAndResourcesSection(
                                    onCategoryPracticeClick = onNavigateToCategoryPractice,
                                    onStatisticsClick = onNavigateToStatistics,
                                    onLearningCalendarClick = onNavigateToLearningCalendar,
                                    onHistoricalStatisticsClick = onNavigateToHistoricalStatistics,
                                    onWordListClick = onNavigateToWordList,
                                    onGrammarListClick = onNavigateToGrammarList,
                                    onLibraryClick = onNavigateToLibrary,
                                    onCategoryClassificationClick = onNavigateToCategoryVocabulary,
                                    onLeechManagementClick = onNavigateToLeechManagement,
                                    onForgettingCurveClick = onNavigateToForgettingCurve
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = statusBarHeight + 16.dp,
                                bottom = navigationBarHeight + 104.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            item {
                                ImmersiveDashboardHeader(title = stringResource(R.string.stats_dashboard_title_screen))
                            }
                            item {
                                summaryBlock()
                            }
                            item {
                                DataAndResourcesSection(
                                    isDarkTheme = isDarkTheme,
                                    cardColor = cardColor,
                                    onCategoryPracticeClick = onNavigateToCategoryPractice,
                                    onStatisticsClick = onNavigateToStatistics,
                                    onLearningCalendarClick = onNavigateToLearningCalendar,
                                    onHistoricalStatisticsClick = onNavigateToHistoricalStatistics,
                                    onWordListClick = onNavigateToWordList,
                                    onGrammarListClick = onNavigateToGrammarList,
                                    onLibraryClick = onNavigateToLibrary,
                                    onCategoryClassificationClick = onNavigateToCategoryVocabulary,
                                    onLeechManagementClick = onNavigateToLeechManagement,
                                    onForgettingCurveClick = onNavigateToForgettingCurve
                                )
                            }
                        }
                    }
                }
            } else if (uiState.isLoading) {
                NemoChasingDotsLoader(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun ProgressSplitEmptyState(
    bottomPadding: Dp
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
            .padding(bottom = bottomPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.widthIn(max = 360.dp)
        ) {
            Surface(
                shape = RoundedRectangle(28.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                modifier = Modifier.size(100.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.stats_dashboard_split_empty_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.stats_dashboard_split_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private val Color.luminance: Float
    get() = (0.299f * red + 0.587f * green + 0.114f * blue)

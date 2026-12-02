package com.jian.nemo.feature.test.presentation.dashboard

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.BentoColors
import com.jian.nemo.core.designsystem.theme.Rubik
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.component.SlidingDotIndicator
import com.jian.nemo.core.ui.component.progress.NemoCircularProgress
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import com.jian.nemo.feature.test.R
import com.jian.nemo.feature.test.presentation.ability.AbilityWorkshopScreen
import com.jian.nemo.feature.test.presentation.settings.TestSettingsScreen
import com.jian.nemo.feature.test.presentation.settings.model.TestNavigationEvent
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val CAROUSEL_AUTO_SCROLL_MS = 5000L

enum class TestDetailDestination {
    MISTAKES,
    FAVORITES,
    MULTIPLE_CHOICE,
    TYPING,
    CARD_MATCHING,
    SORTING,
    ABILITY_WORKSHOP
}

private data class CompactStatsPage(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val primaryValue: String,
    val primaryLabel: String,
    val secondaryValue: String,
    val secondaryUnit: String,
    val secondaryLabel: String,
    val ringValue: Int,
    val ringLabel: String,
    val useSoftRingColor: Boolean = false
)

/**
 * 测试选择主界面
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TestDashboardScreen(
    viewModel: TestDashboardViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {},
    onNavigateToTestSettings: (String?) -> Unit = {},
    onNavigateToMistakes: () -> Unit = {},
    onNavigateToFavorites: () -> Unit = {},
    onNavigateToGrammarTest: () -> Unit = {},
    onNavigateToAbilityWorkshop: () -> Unit = {},
    onNavigateToTestExecution: (TestNavigationEvent) -> Unit = {},
    onNavigateToAbilityGame: (String) -> Unit = {},
    externalDetailContent: (@Composable (TestDetailDestination) -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsState()

    val backgroundColor = MaterialTheme.colorScheme.screenBackground
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val density = LocalDensity.current
    val statusBarHeight = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navigationBarHeight = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }

    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTablet = screenWidthDp >= 600.dp
    val isSplitLayout = isTablet && isLandscape
    val isTabletPortrait = isTablet && !isLandscape

    var selectedDetail by rememberSaveable { mutableStateOf<TestDetailDestination?>(null) }

    val navigateOrSelect: (TestDetailDestination, () -> Unit) -> Unit = { destination, fallback ->
        val isExternalDestination = destination == TestDetailDestination.MISTAKES ||
            destination == TestDetailDestination.FAVORITES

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
            when {
                isSplitLayout -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = 20.dp,
                                    end = 16.dp,
                                    top = statusBarHeight + 16.dp,
                                    bottom = navigationBarHeight + 104.dp
                                )
                        ) {
                            ImmersiveTestHeader(title = stringResource(R.string.test_dashboard_title_screen))
                            Spacer(modifier = Modifier.height(20.dp))
                            StatsPager(uiState = uiState)
                            Spacer(modifier = Modifier.height(16.dp))
                            TestEntranceSections(
                                uiState = uiState,
                                isDark = isDark,
                                selectedDetail = selectedDetail,
                                tileHorizontalGap = 12.dp,
                                onMistakesClick = {
                                    navigateOrSelect(TestDetailDestination.MISTAKES, onNavigateToMistakes)
                                },
                                onFavoritesClick = {
                                    navigateOrSelect(TestDetailDestination.FAVORITES, onNavigateToFavorites)
                                },
                                onMultipleChoiceClick = {
                                    navigateOrSelect(TestDetailDestination.MULTIPLE_CHOICE) {
                                        onNavigateToTestSettings("multiple_choice")
                                    }
                                },
                                onTypingClick = {
                                    navigateOrSelect(TestDetailDestination.TYPING) {
                                        onNavigateToTestSettings("typing")
                                    }
                                },
                                onCardMatchingClick = {
                                    navigateOrSelect(TestDetailDestination.CARD_MATCHING) {
                                        onNavigateToTestSettings("card_matching")
                                    }
                                },
                                onSortingClick = {
                                    navigateOrSelect(TestDetailDestination.SORTING) {
                                        onNavigateToTestSettings("sorting")
                                    }
                                },
                                onWorkshopClick = {
                                    navigateOrSelect(TestDetailDestination.ABILITY_WORKSHOP, onNavigateToAbilityWorkshop)
                                }
                            )
                        }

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
                                contentKey = { detail ->
                                    when (detail) {
                                        TestDetailDestination.MULTIPLE_CHOICE,
                                        TestDetailDestination.TYPING,
                                        TestDetailDestination.CARD_MATCHING,
                                        TestDetailDestination.SORTING -> "TEST_SETTINGS"
                                        else -> detail
                                    }
                                },
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                                label = "testSplitDetail"
                            ) { detail ->
                                when (detail) {
                                    null -> TestSplitEmptyState(
                                        bottomPadding = navigationBarHeight + 104.dp
                                    )
                                    TestDetailDestination.MULTIPLE_CHOICE,
                                    TestDetailDestination.TYPING,
                                    TestDetailDestination.CARD_MATCHING,
                                    TestDetailDestination.SORTING -> {
                                        val modeId = when (detail) {
                                            TestDetailDestination.MULTIPLE_CHOICE -> "multiple_choice"
                                            TestDetailDestination.TYPING -> "typing"
                                            TestDetailDestination.CARD_MATCHING -> "card_matching"
                                            TestDetailDestination.SORTING -> "sorting"
                                            else -> null
                                        }
                                        TestSettingsScreen(
                                            testModeId = modeId,
                                            onBack = {},
                                            onNavigate = onNavigateToTestExecution,
                                            isEmbedded = true
                                        )
                                    }
                                    TestDetailDestination.ABILITY_WORKSHOP -> {
                                        AbilityWorkshopScreen(
                                            onBack = {},
                                            onNavigateToGame = onNavigateToAbilityGame,
                                            isEmbedded = true
                                        )
                                    }
                                    TestDetailDestination.MISTAKES,
                                    TestDetailDestination.FAVORITES -> {
                                        externalDetailContent?.invoke(detail)
                                    }
                                }
                            }
                        }
                    }
                }

                isTabletPortrait -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = 24.dp,
                                end = 24.dp,
                                top = statusBarHeight + 16.dp,
                                bottom = navigationBarHeight + 104.dp
                            )
                    ) {
                        ImmersiveTestHeader(title = stringResource(R.string.test_dashboard_title_screen))
                        Spacer(modifier = Modifier.height(20.dp))
                        TabletStatsRow(uiState = uiState)
                        Spacer(modifier = Modifier.height(20.dp))
                        TestEntranceSections(
                            uiState = uiState,
                            isDark = isDark,
                            selectedDetail = null,
                            tileHorizontalGap = 16.dp,
                            onMistakesClick = onNavigateToMistakes,
                            onFavoritesClick = onNavigateToFavorites,
                            onMultipleChoiceClick = { onNavigateToTestSettings("multiple_choice") },
                            onTypingClick = { onNavigateToTestSettings("typing") },
                            onCardMatchingClick = { onNavigateToTestSettings("card_matching") },
                            onSortingClick = { onNavigateToTestSettings("sorting") },
                            onWorkshopClick = onNavigateToAbilityWorkshop
                        )
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = statusBarHeight + 16.dp,
                                bottom = navigationBarHeight + 104.dp
                            )
                    ) {
                        ImmersiveTestHeader(title = stringResource(R.string.test_dashboard_title_screen))
                        Spacer(modifier = Modifier.height(20.dp))
                        StatsPager(uiState = uiState)
                        Spacer(modifier = Modifier.height(16.dp))
                        TestEntranceSections(
                            uiState = uiState,
                            isDark = isDark,
                            selectedDetail = null,
                            tileHorizontalGap = 16.dp,
                            onMistakesClick = onNavigateToMistakes,
                            onFavoritesClick = onNavigateToFavorites,
                            onMultipleChoiceClick = { onNavigateToTestSettings("multiple_choice") },
                            onTypingClick = { onNavigateToTestSettings("typing") },
                            onCardMatchingClick = { onNavigateToTestSettings("card_matching") },
                            onSortingClick = { onNavigateToTestSettings("sorting") },
                            onWorkshopClick = onNavigateToAbilityWorkshop
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TestEntranceSections(
    uiState: TestDashboardUiState,
    isDark: Boolean,
    selectedDetail: TestDetailDestination?,
    tileHorizontalGap: Dp,
    onMistakesClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onMultipleChoiceClick: () -> Unit,
    onTypingClick: () -> Unit,
    onCardMatchingClick: () -> Unit,
    onSortingClick: () -> Unit,
    onWorkshopClick: () -> Unit
) {
    SectionTitle(stringResource(R.string.test_dashboard_section_review))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(tileHorizontalGap)
    ) {
        DashboardTile(
            modifier = Modifier.weight(1f),
            title = stringResource(R.string.test_dashboard_item_mistakes),
            subtitle = stringResource(R.string.test_dashboard_format_count_items, uiState.wrongWordsCount),
            icon = Icons.Rounded.Cancel,
            color = if (isDark) SystemColors.RedDark else SystemColors.Red,
            isSelected = selectedDetail == TestDetailDestination.MISTAKES,
            onClick = onMistakesClick
        )
        DashboardTile(
            modifier = Modifier.weight(1f),
            title = stringResource(R.string.test_dashboard_item_favorites),
            subtitle = stringResource(R.string.test_dashboard_format_count_items, uiState.favoriteWordsCount),
            icon = Icons.Rounded.Star,
            color = if (isDark) SystemColors.OrangeDark else SystemColors.Orange,
            isSelected = selectedDetail == TestDetailDestination.FAVORITES,
            onClick = onFavoritesClick
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    SectionTitle(stringResource(R.string.test_dashboard_section_basic))
    Column(verticalArrangement = Arrangement.spacedBy(tileHorizontalGap)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(tileHorizontalGap)
        ) {
            DashboardTile(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.test_dashboard_type_choice_title),
                subtitle = stringResource(R.string.test_dashboard_type_choice_subtitle),
                icon = Icons.AutoMirrored.Rounded.Assignment,
                color = if (isDark) SystemColors.GreenDark else SystemColors.Green,
                isSelected = selectedDetail == TestDetailDestination.MULTIPLE_CHOICE,
                onClick = onMultipleChoiceClick
            )
            DashboardTile(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.test_dashboard_type_typing_title),
                subtitle = stringResource(R.string.test_dashboard_type_typing_subtitle),
                icon = Icons.Rounded.TextFields,
                color = if (isDark) SystemColors.IndigoDark else SystemColors.Indigo,
                isSelected = selectedDetail == TestDetailDestination.TYPING,
                onClick = onTypingClick
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(tileHorizontalGap)
        ) {
            DashboardTile(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.test_dashboard_type_card_title),
                subtitle = stringResource(R.string.test_dashboard_type_card_subtitle),
                icon = Icons.Rounded.ViewModule,
                color = if (isDark) SystemColors.TealDark else SystemColors.Teal,
                isSelected = selectedDetail == TestDetailDestination.CARD_MATCHING,
                onClick = onCardMatchingClick
            )
            DashboardTile(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.test_dashboard_type_sorting_title),
                subtitle = stringResource(R.string.test_dashboard_type_sorting_subtitle),
                icon = Icons.Rounded.Extension,
                color = if (isDark) SystemColors.PurpleDark else SystemColors.Purple,
                isSelected = selectedDetail == TestDetailDestination.SORTING,
                onClick = onSortingClick
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    SectionTitle(stringResource(R.string.test_dashboard_section_other))
    DashboardBanner(
        title = stringResource(R.string.test_dashboard_workshop_title),
        subtitle = stringResource(R.string.test_dashboard_workshop_subtitle),
        icon = Icons.Rounded.AllInclusive,
        gradientColors = if (isDark) listOf(SystemColors.BlueDark, SystemColors.BlueDark.copy(alpha = 0.8f)) else listOf(SystemColors.Blue, SystemColors.Blue.copy(alpha = 0.8f)),
        isSelected = selectedDetail == TestDetailDestination.ABILITY_WORKSHOP,
        onClick = onWorkshopClick
    )
}

@Composable
private fun rememberStatsPages(
    uiState: TestDashboardUiState,
    isDark: Boolean
): List<CompactStatsPage> {
    return listOf(
        CompactStatsPage(
            title = stringResource(R.string.test_dashboard_stat_today_title),
            icon = Icons.Rounded.Bolt,
            accent = if (isDark) SystemColors.BlueDark else SystemColors.Blue,
            primaryValue = uiState.todayTestCount.toString(),
            primaryLabel = stringResource(R.string.test_dashboard_stat_tested_questions),
            secondaryValue = uiState.consecutiveTestDays.toString(),
            secondaryUnit = stringResource(R.string.test_dashboard_stat_unit_day),
            secondaryLabel = stringResource(R.string.test_dashboard_stat_streak_learn),
            ringValue = (uiState.todayAccuracy * 100).roundToInt(),
            ringLabel = stringResource(R.string.test_dashboard_stat_accuracy_today)
        ),
        CompactStatsPage(
            title = stringResource(R.string.test_dashboard_stat_total_title),
            icon = Icons.Rounded.EmojiEvents,
            accent = if (isDark) SystemColors.OrangeDark else SystemColors.Orange,
            primaryValue = uiState.totalTestCount.toString(),
            primaryLabel = stringResource(R.string.test_dashboard_stat_total_tests),
            secondaryValue = uiState.maxTestStreak.toString(),
            secondaryUnit = stringResource(R.string.test_dashboard_stat_unit_day),
            secondaryLabel = stringResource(R.string.test_dashboard_stat_max_streak),
            ringValue = (uiState.overallAccuracy * 100).roundToInt(),
            ringLabel = stringResource(R.string.test_dashboard_stat_accuracy_total),
            useSoftRingColor = true
        )
    )
}

@Composable
private fun TabletStatsRow(
    uiState: TestDashboardUiState
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pages = rememberStatsPages(uiState = uiState, isDark = isDark)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        pages.forEach { pageData ->
            StatsSummaryCard(
                pageData = pageData,
                isDark = isDark,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StatsPager(
    uiState: TestDashboardUiState
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pageCount = 10000
    val pagerState = rememberPagerState(
        initialPage = pageCount / 2,
        pageCount = { pageCount }
    )
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(pagerState, isDragged) {
        while (true) {
            delay(CAROUSEL_AUTO_SCROLL_MS)
            if (!isDragged) {
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
            }
        }
    }

    val pages = rememberStatsPages(uiState = uiState, isDark = isDark)
    val activePage = pages[pagerState.currentPage % pages.size]
    val visualPageIndex = pagerState.currentPage % pages.size

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            contentPadding = PaddingValues(horizontal = 6.dp),
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val pageData = pages[page % pages.size]
            StatsSummaryCard(
                pageData = pageData,
                isDark = isDark,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            SlidingDotIndicator(
                pagerState = pagerState,
                pageCount = 2,
                activeColor = activePage.accent,
                inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${visualPageIndex + 1}/${pages.size}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun StatsSummaryCard(
    pageData: CompactStatsPage,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val baseRingColor = when {
        pageData.ringValue < 60 -> if (isDark) SystemColors.RedDark else SystemColors.Red
        pageData.ringValue < 85 -> if (isDark) SystemColors.OrangeDark else SystemColors.Orange
        else -> if (isDark) SystemColors.GreenDark else SystemColors.Green
    }
    val ringColor = if (pageData.useSoftRingColor) baseRingColor.copy(alpha = 0.9f) else baseRingColor

    Surface(
        shape = RoundedRectangle(24.dp),
        color = if (isDark) MaterialTheme.colorScheme.surfaceContainer else Color.White,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val iconStyle = LocalSettingIconStyle.current
                    val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
                    val headerContainerBg = if (isSoftTranslucent) pageData.accent.copy(alpha = 0.15f) else pageData.accent
                    val headerIconTint = if (isSoftTranslucent) pageData.accent else Color.White

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(headerContainerBg, RoundedRectangle(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = pageData.icon,
                            contentDescription = null,
                            tint = headerIconTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = pageData.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactStatItem(
                        value = pageData.primaryValue,
                        label = pageData.primaryLabel,
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        isDark = isDark
                    )
                    CompactStatItem(
                        value = pageData.secondaryValue,
                        label = pageData.secondaryLabel,
                        unit = pageData.secondaryUnit,
                        valueColor = pageData.accent,
                        isDark = isDark
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.size(84.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NemoCircularProgress(
                            progress = pageData.ringValue / 100f,
                            modifier = Modifier.fillMaxSize(),
                            color = ringColor,
                            trackColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceVariant,
                            strokeWidth = 10.dp
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = pageData.ringValue.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = Rubik,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = ringColor,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = pageData.ringLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStatItem(
    value: String,
    label: String,
    valueColor: Color,
    isDark: Boolean,
    unit: String = ""
) {
    Surface(
        shape = RoundedRectangle(24.dp),
        color = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = Rubik,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = valueColor
                )
                if (unit.isNotEmpty()) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
private fun DashboardTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    val iconStyle = LocalSettingIconStyle.current
    val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
    val containerBgColor = if (isSoftTranslucent) color.copy(alpha = 0.15f) else color
    val iconTint = if (isSoftTranslucent) color else Color.White

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val baseSurfaceColor = if (isDark) MaterialTheme.colorScheme.surfaceContainer else BentoColors.Surface
    val surfaceColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.10f)
    } else {
        baseSurfaceColor
    }
    val textMain = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isDark -> MaterialTheme.colorScheme.onSurface
        else -> BentoColors.TextMain
    }
    val textSub = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BentoColors.TextSub

    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedRectangle(24.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(containerBgColor, RoundedRectangle(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = textMain,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = textSub,
                    lineHeight = 14.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DashboardBanner(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradientColors: List<Color>,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val baseSurfaceColor = if (isDark) MaterialTheme.colorScheme.surfaceContainer else BentoColors.Surface
    val surfaceColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.10f)
    } else {
        baseSurfaceColor
    }
    val textMain = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isDark -> MaterialTheme.colorScheme.onSurface
        else -> BentoColors.TextMain
    }
    val textSub = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BentoColors.TextSub

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
            .clickable(onClick = onClick),
        shape = RoundedRectangle(24.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = gradientColors.first().copy(alpha = 0.08f),
                modifier = Modifier
                    .size(80.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 10.dp)
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = textMain
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = textSub
                )
            }
        }
    }
}

@Composable
private fun TestSplitEmptyState(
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
                        imageVector = Icons.Rounded.Interests,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.test_dashboard_split_empty_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.test_dashboard_split_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

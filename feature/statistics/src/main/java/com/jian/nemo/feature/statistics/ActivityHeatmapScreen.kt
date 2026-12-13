package com.jian.nemo.feature.statistics

import com.jian.nemo.core.designsystem.theme.screenBackground

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.CompositionLocalProvider
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import com.jian.nemo.core.ui.modifier.softCardShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.domain.usecase.statistics.HeatmapDay
import com.jian.nemo.core.ui.component.animation.NemoChasingDotsLoader

import com.jian.nemo.core.designsystem.theme.*
import com.jian.nemo.core.ui.animation.rememberIsTransitionSettled
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.common.TopProgressiveBlurContainer
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.feature.statistics.presentation.components.HeatmapShareBottomSheet
import com.jian.nemo.feature.statistics.presentation.components.LearningHeatmapCard
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.text.TextStyle
import kotlin.math.sin

/**
 * 学习热力图与数据高光界面
 */
@Composable
fun ActivityHeatmapScreen(
    onBack: () -> Unit,
    viewModel: ActivityHeatmapViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showShareSheet by remember { mutableStateOf(false) }

    ActivityHeatmapContent(
        uiState = uiState,
        onBack = onBack,
        onShareClick = { showShareSheet = true }
    )

    // 分享底板
    if (showShareSheet) {
        HeatmapShareBottomSheet(
            uiState = uiState,
            onDismiss = { showShareSheet = false }
        )
    }
}

@Composable
private fun ActivityHeatmapContent(
    uiState: ActivityHeatmapUiState,
    onBack: () -> Unit,
    onShareClick: () -> Unit
) {
    val backgroundColor = MaterialTheme.colorScheme.screenBackground
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardColor = if (isDarkTheme) MaterialTheme.colorScheme.surfaceContainer else Color.White
    val backdrop = rememberLayerBackdrop()
    val isTransitionSettled = rememberIsTransitionSettled()
    val activeBackdrop = if (isTransitionSettled) backdrop else null
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    CompositionLocalProvider(LocalSettingIconStyle provides uiState.settingIconStyle) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            val isWideScreen = maxWidth >= 840.dp
            val horizontalPadding = if (isWideScreen) 24.dp else 16.dp
            val sectionSpacing = if (isWideScreen) 20.dp else 24.dp
            val itemWidthModifier = if (isWideScreen) {
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1220.dp)
            } else {
                Modifier.fillMaxWidth()
            }

            // 1. 底层滚动内容（被 backdrop 采样源录制）
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isTransitionSettled) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(backgroundColor),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = statusBarTop + 60.dp + 16.dp,
                    bottom = navBarBottom + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(sectionSpacing)
            ) {
                item {
                    Column(modifier = itemWidthModifier) {
                        HeatmapSectionTitle(stringResource(R.string.stats_heatmap_title_annual_review))
                        if (uiState.isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                NemoChasingDotsLoader()
                            }
                        } else {
                            LearningHeatmapCard(
                                heatmapData = uiState.heatmapData,
                                isDarkTheme = isDarkTheme,
                                cardColor = cardColor
                            )
                        }
                    }
                }

                if (!uiState.isLoading) {
                    if (isWideScreen) {
                        // 平板横屏：记忆全景与数据高光组成等高 Bento 双栏
                        item {
                            Row(
                                modifier = itemWidthModifier.height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    HeatmapSectionTitle(stringResource(R.string.stats_heatmap_title_memory_panorama))
                                    MemoryPanoramaCard(
                                        data = uiState.panoramaData,
                                        isDarkTheme = isDarkTheme,
                                        fillHeight = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    HeatmapSectionTitle(stringResource(R.string.stats_heatmap_title_data_highlights))
                                    RichStatsGrid(
                                        streak = uiState.streak,
                                        longestStreak = uiState.longestStreak,
                                        totalActiveDays = uiState.totalActiveDays,
                                        bestDayCount = uiState.bestDayCount,
                                        bestDayDate = uiState.bestDayDate,
                                        dailyAverage = uiState.dailyAverage,
                                        todayCount = uiState.todayCount,
                                        fillHeight = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Column(modifier = itemWidthModifier) {
                                HeatmapSectionTitle(stringResource(R.string.stats_heatmap_title_memory_panorama))
                                MemoryPanoramaCard(
                                    data = uiState.panoramaData,
                                    isDarkTheme = isDarkTheme
                                )
                            }
                        }

                        item {
                            Column(modifier = itemWidthModifier) {
                                HeatmapSectionTitle(stringResource(R.string.stats_heatmap_title_data_highlights))
                                RichStatsGrid(
                                    streak = uiState.streak,
                                    longestStreak = uiState.longestStreak,
                                    totalActiveDays = uiState.totalActiveDays,
                                    bestDayCount = uiState.bestDayCount,
                                    bestDayDate = uiState.bestDayDate,
                                    dailyAverage = uiState.dailyAverage,
                                    todayCount = uiState.todayCount
                                )
                            }
                        }
                    }

                    // 3. Motivational Footer
                    item {
                        Box(
                            modifier = itemWidthModifier.padding(top = if (isWideScreen) 4.dp else 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.stats_heatmap_banner_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            // 2. 悬浮顶栏与液态玻璃按钮（顶部渐进模糊背景，读取 backdrop）
            TopProgressiveBlurContainer(
                backdrop = activeBackdrop,
                backgroundColor = backgroundColor,
            ) {
                CommonHeader(
                    title = stringResource(R.string.stats_heatmap_title_screen),
                    onBack = onBack,
                    backgroundColor = Color.Transparent,
                    backdrop = activeBackdrop,
                    backButtonSize = 48.dp,
                    actions = {
                        if (!uiState.isLoading) {
                            FrostedLiquidGlassButton(
                                onClick = onShareClick,
                                backdrop = activeBackdrop,
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                isInteractive = true,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_share_glass),
                                    contentDescription = stringResource(R.string.stats_heatmap_cd_share),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

// Re-using the RichStatsGrid logic here (copied from previous iteration)
@Composable
private fun RichStatsGrid(
    streak: Int,
    longestStreak: Int,
    totalActiveDays: Int,
    bestDayCount: Int,
    bestDayDate: Long,
    dailyAverage: Int,
    todayCount: Int,
    fillHeight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val rowModifier = if (fillHeight) {
            Modifier
                .fillMaxWidth()
                .weight(1f)
        } else {
            Modifier.fillMaxWidth()
        }
        val itemHeightModifier = if (fillHeight) Modifier.fillMaxHeight() else Modifier

        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Streak
            RichStatItem(
                icon = Icons.Rounded.LocalFireDepartment,
                label = stringResource(R.string.stats_heatmap_label_current_streak),
                value = streak.toString(),
                unit = stringResource(R.string.stats_heatmap_unit_days),
                subLabel = stringResource(R.string.stats_heatmap_format_longest_streak, longestStreak),
                color = SystemColors.Orange,
                fillHeight = fillHeight,
                modifier = Modifier
                    .weight(1f)
                    .then(itemHeightModifier)
            )

            // Total Days
            RichStatItem(
                icon = Icons.Rounded.Bolt,
                label = stringResource(R.string.stats_heatmap_label_active_days),
                value = totalActiveDays.toString(),
                unit = stringResource(R.string.stats_heatmap_unit_days),
                subLabel = stringResource(R.string.stats_heatmap_label_unremitting),
                color = NemoPrimary,
                fillHeight = fillHeight,
                modifier = Modifier
                    .weight(1f)
                    .then(itemHeightModifier)
            )
        }

        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Best Day
            val dateStr = if (bestDayDate > 0) {
                 val formatter = SimpleDateFormat("MM/dd", Locale.CHINA)
                 formatter.format(Date(bestDayDate * 86_400_000L))
            } else "--/--"

            RichStatItem(
                icon = Icons.Rounded.EmojiEvents,
                label = stringResource(R.string.stats_heatmap_label_best_day),
                value = bestDayCount.toString(),
                unit = stringResource(R.string.stats_heatmap_unit_items),
                subLabel = dateStr,
                color = SystemColors.Green,
                fillHeight = fillHeight,
                modifier = Modifier
                    .weight(1f)
                    .then(itemHeightModifier)
            )

             // Daily Average
             RichStatItem(
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                label = stringResource(R.string.stats_heatmap_label_daily_avg),
                value = dailyAverage.toString(),
                unit = stringResource(R.string.stats_heatmap_unit_items),
                subLabel = if (todayCount >= dailyAverage && dailyAverage > 0) {
                    stringResource(R.string.stats_heatmap_label_above_avg)
                } else {
                    stringResource(R.string.stats_heatmap_label_steady_progress)
                },
                color = SystemColors.Purple,
                fillHeight = fillHeight,
                modifier = Modifier
                    .weight(1f)
                    .then(itemHeightModifier)
            )
        }
    }
}

@Composable
private fun RichStatItem(
    icon: ImageVector,
    label: String,
    value: String,
    unit: String,
    subLabel: String,
    color: Color,
    fillHeight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = if (isDark) MaterialTheme.colorScheme.surfaceContainer else Color.White

    Surface(
        shape = RoundedRectangle(22.dp),
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .softCardShadow(borderRadius = 22.dp, isDark = isDark)
    ) {
        Column(
            modifier = Modifier
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(16.dp),
            verticalArrangement = if (fillHeight) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp)
        ) {
            val iconStyle = LocalSettingIconStyle.current
            val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
            val containerBg = if (isSoftTranslucent) color.copy(alpha = if (isDark) 0.20f else 0.15f) else color
            val iconTint = if (isSoftTranslucent) color else Color.White

            // 顶部：Squircle 语义图标 + 胶囊状态标签
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = containerBg,
                            shape = RoundedRectangle(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp) // 严格保持 2:3 黄金比例 (36 * 2/3 = 24.dp)
                    )
                }

                if (subLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedRectangle(6.dp),
                        color = color.copy(alpha = if (isDark) 0.15f else 0.08f)
                    ) {
                        Text(
                            text = subLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = color,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // 中部与底部：粗体数据与淡雅指标说明
            Column {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val intValue = value.toIntOrNull()
                    if (intValue != null) {
                        EntranceCountUpText(
                            targetValue = intValue,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = Rubik,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        Text(
                            text = value,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = Rubik,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun HeatmapSectionTitle(
    text: String,
    modifier: Modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.1.sp
        ),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
private fun MemoryPanoramaCard(
    data: MemoryPanoramaData,
    isDarkTheme: Boolean,
    fillHeight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surfaceContainer else Color.White
    val isInPreview = LocalInspectionMode.current
    val haptic = LocalHapticFeedback.current
    var selectedBucketId by remember { mutableStateOf<String?>(null) }
    val isTransitionSettled = rememberIsTransitionSettled()
    var hasEntered by remember { mutableStateOf(isInPreview) }

    LaunchedEffect(isTransitionSettled) {
        if (isTransitionSettled) {
            hasEntered = true
        }
    }

    val maxRatio = remember(data.buckets) {
        data.buckets.maxOfOrNull { it.ratio }?.coerceAtLeast(0.01f) ?: 1f
    }

    Surface(
        shape = RoundedRectangle(26.dp),
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .softCardShadow(borderRadius = 26.dp, isDark = isDarkTheme)
    ) {
        Column(
            modifier = Modifier
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(24.dp),
            verticalArrangement = if (fillHeight) Arrangement.SpaceBetween else Arrangement.spacedBy(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.stats_heatmap_title_panorama),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = stringResource(R.string.stats_heatmap_format_total_count, data.totalCount),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = Rubik,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillHeight) Modifier.weight(1f, fill = false) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                data.buckets.forEach { bucket ->
                    val bucketColor = resolvePanoramaBucketColor(bucket.id, isDarkTheme)
                    val slotBg = bucketColor.copy(alpha = if (isDarkTheme) 0.16f else 0.10f)
                    val isSelected = selectedBucketId == bucket.id
                    val isDimmed = selectedBucketId != null && !isSelected

                    val targetAlpha = if (isDimmed) 0.35f else 1f
                    val animatedAlpha by animateFloatAsState(
                        targetValue = targetAlpha,
                        animationSpec = tween(durationMillis = 200),
                        label = "bucketAlpha"
                    )
                    val finalFillRatio = (bucket.ratio / maxRatio).coerceIn(0.30f, 1f)
                    val animatedFillScale by animateFloatAsState(
                        targetValue = if (hasEntered) 1f else 0f,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "bucketFill"
                    )
                    val animatedScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.03f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.7f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "bucketScale"
                    )

                    val percentText = "${(bucket.ratio * 100).toInt()}%"
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .alpha(animatedAlpha)
                            .scale(animatedScale)
                            .semantics(mergeDescendants = true) {
                                stateDescription = if (isSelected) percentText else ""
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedBucketId = if (isSelected) null else bucket.id
                            }
                    ) {
                        EntranceCountUpText(
                            targetValue = bucket.count,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = Rubik,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedRectangle(16.dp))
                                .background(slotBg)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = bucketColor,
                                            shape = RoundedRectangle(16.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(6.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(finalFillRatio)
                                    .graphicsLayer {
                                        scaleY = animatedFillScale.coerceAtLeast(0f)
                                        transformOrigin = TransformOrigin(0.5f, 1f)
                                    }
                                    .clip(RoundedRectangle(11.dp))
                                    .background(bucketColor)
                                    .padding(top = 6.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Text(
                                    text = percentText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = Rubik,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = bucket.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }
    }
}

private fun resolvePanoramaBucketColor(bucketId: String, isDarkTheme: Boolean): Color {
    return when (bucketId) {
        "young_early" -> if (isDarkTheme) StatisticsPalette.EarlyRedDark else StatisticsPalette.EarlyRed
        "young_developing" -> if (isDarkTheme) StatisticsPalette.CompositeOrangeDark else StatisticsPalette.CompositeOrange
        "mature" -> if (isDarkTheme) StatisticsPalette.DevelopingBlueDark else StatisticsPalette.DevelopingBlue
        "expert" -> if (isDarkTheme) StatisticsPalette.MatureGreenDark else StatisticsPalette.MatureGreen
        else -> if (isDarkTheme) StatisticsPalette.DevelopingBlueDark else StatisticsPalette.DevelopingBlue
    }
}

/**
 * 带有优雅入场数流攀升效果的数字组件 (Entrance Spring CountUp)
 * 仅在页面进入或目标值首次加载时播放一次平滑入场动效，快起缓停，带轻微落盘弹簧反馈
 */
@Composable
private fun EntranceCountUpText(
    targetValue: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    durationMillis: Int = 850,
    prefix: String = "",
    suffix: String = "",
    useGrouping: Boolean = true,
    marqueeMinLength: Int = 5
) {
    val isInPreview = LocalInspectionMode.current
    val isTransitionSettled = rememberIsTransitionSettled()
    val animatedProgress = remember { Animatable(if (isInPreview) 1f else 0f) }
    val arrivalScale = remember { Animatable(1f) }

    LaunchedEffect(targetValue, isInPreview, isTransitionSettled) {
        if (isInPreview) {
            animatedProgress.snapTo(1f)
            arrivalScale.snapTo(1f)
        } else if (!isTransitionSettled) {
            animatedProgress.snapTo(0f)
            arrivalScale.snapTo(1f)
        } else if (targetValue > 0) {
            animatedProgress.snapTo(0f)
            arrivalScale.snapTo(1f)
            animatedProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = durationMillis,
                    easing = FastOutSlowInEasing
                )
            )
            arrivalScale.animateTo(
                targetValue = 1.05f,
                animationSpec = tween(90, easing = LinearOutSlowInEasing)
            )
            arrivalScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
            )
        } else {
            animatedProgress.snapTo(1f)
            arrivalScale.snapTo(1f)
        }
    }

    val currentValue = (targetValue * animatedProgress.value).toInt()
    val formattedNumber = if (useGrouping && targetValue >= 1000) {
        String.format(Locale.US, "%,d", currentValue)
    } else {
        currentValue.toString()
    }

    val fullText = "$prefix$formattedNumber$suffix"
    val shouldMarquee = fullText.length >= marqueeMinLength

    Text(
        text = fullText,
        style = style.copy(
            fontFeatureSettings = "tnum"
        ),
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .scale(arrivalScale.value)
            .then(
                if (shouldMarquee) {
                    Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        initialDelayMillis = 1200,
                        repeatDelayMillis = 1200
                    )
                } else {
                    Modifier
                }
            )
    )
}

@Composable
private fun rememberPreviewHeatmapUiState(): ActivityHeatmapUiState {
    val earlyLabel = stringResource(R.string.stats_heatmap_bucket_early)
    val developingLabel = stringResource(R.string.stats_heatmap_bucket_developing)
    val matureLabel = stringResource(R.string.stats_heatmap_bucket_mature)
    val expertLabel = stringResource(R.string.stats_heatmap_bucket_expert)

    return remember(earlyLabel, developingLabel, matureLabel, expertLabel) {
        val endEpoch = 20789L
        val startEpoch = endEpoch - 364L
        val days = (0 until 365).map { offset ->
            val seed = sin(offset * 12.9898 + 78.233) * 43758.5453
            val rand = seed - kotlin.math.floor(seed)
            val score = rand + if (offset > 260) 0.22 else if (offset > 150) 0.10 else 0.0
            val level = when {
                offset >= 347 -> if (score > 0.85) 4 else if (score > 0.6) 3 else if (score > 0.35) 2 else 1
                score > 0.92 -> 4
                score > 0.76 -> 3
                score > 0.54 -> 2
                score > 0.35 -> 1
                else -> 0
            }
            val count = when (level) {
                4 -> 78
                3 -> 44
                2 -> 22
                1 -> 8
                else -> 0
            }
            HeatmapDay(date = startEpoch + offset, count = count, level = level)
        }
        val activeDays = days.count { it.count > 0 }
        val totalReviews = days.sumOf { it.count }

        ActivityHeatmapUiState(
            heatmapData = days,
            panoramaData = MemoryPanoramaData(
                totalCount = 1260,
                buckets = listOf(
                    PanoramaBucket("young_early", earlyLabel, 142, 0.11f, StabilityEarlyHex),
                    PanoramaBucket("young_developing", developingLabel, 386, 0.31f, StabilityDevelopingHex),
                    PanoramaBucket("mature", matureLabel, 478, 0.38f, StabilityMatureHex),
                    PanoramaBucket("expert", expertLabel, 254, 0.20f, StabilityExpertHex)
                )
            ),
            streak = 18,
            longestStreak = 42,
            totalActiveDays = activeDays,
            bestDayCount = 98,
            bestDayDate = endEpoch - 39L,
            dailyAverage = if (activeDays > 0) totalReviews / activeDays else 0,
            todayCount = 44,
            isLoading = false
        )
    }
}

@Preview(
    name = "Tablet Landscape Light",
    showBackground = true,
    device = "spec:width=1280dp,height=800dp,dpi=240"
)
@Composable
private fun ActivityHeatmapTabletLandscapeLightPreview() {
    NemoTheme(darkTheme = false) {
        ActivityHeatmapContent(
            uiState = rememberPreviewHeatmapUiState(),
            onBack = {},
            onShareClick = {}
        )
    }
}

@Preview(
    name = "Tablet Landscape Dark",
    showBackground = true,
    device = "spec:width=1280dp,height=800dp,dpi=240"
)
@Composable
private fun ActivityHeatmapTabletLandscapeDarkPreview() {
    NemoTheme(darkTheme = true) {
        ActivityHeatmapContent(
            uiState = rememberPreviewHeatmapUiState(),
            onBack = {},
            onShareClick = {}
        )
    }
}

@Preview(
    name = "Phone Portrait Light",
    showBackground = true,
    device = "spec:width=411dp,height=915dp,dpi=420"
)
@Composable
private fun ActivityHeatmapPhonePortraitPreview() {
    NemoTheme(darkTheme = false) {
        ActivityHeatmapContent(
            uiState = rememberPreviewHeatmapUiState(),
            onBack = {},
            onShareClick = {}
        )
    }
}


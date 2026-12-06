package com.jian.nemo.feature.statistics.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.HeatmapPalette
import com.jian.nemo.core.designsystem.theme.Rubik
import com.jian.nemo.core.domain.usecase.statistics.HeatmapDay
import com.jian.nemo.feature.statistics.ActivityHeatmapUiState
import com.jian.nemo.feature.statistics.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PosterInkPrimary = Color(0xFF020617)
private val PosterInkBody = Color(0xFF0F172A)
private val PosterInkSecondary = Color(0xFF64748B)
private val PosterInkMuted = Color(0xFF94A3B8)
private val PosterBorder = Color(0xFFF1F5F9)

/**
 * 学习成就纯白极简分享海报
 */
@Composable
fun HeatmapSharePoster(
    uiState: ActivityHeatmapUiState,
    @Suppress("UNUSED_PARAMETER") isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val dateText = remember {
        SimpleDateFormat("yyyy.MM.dd", Locale.CHINA).format(Date())
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedRectangle(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PosterBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            // 顶部品牌与日期
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NEMO",
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 2.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = PosterInkBody
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = PosterInkMuted
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 连胜大数字与摘要
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${uiState.streak}",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = Rubik,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 46.sp,
                        lineHeight = 46.sp
                    ),
                    color = PosterInkPrimary
                )
                Text(
                    text = stringResource(R.string.stats_poster_text_streak_days),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PosterInkSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "今日已完成 ${uiState.todayCount} 词 · 累计学习 ${uiState.panoramaData.totalCount} 词",
                style = MaterialTheme.typography.labelSmall,
                color = PosterInkMuted
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 近 20 周蓝阶热力图矩阵
            PosterHeatmapMatrix(heatmapData = uiState.heatmapData)

            Spacer(modifier = Modifier.height(10.dp))

            // 图例行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "近 20 周学习轨迹",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = PosterInkMuted
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.stats_heatmap_legend_less),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = PosterInkMuted
                    )
                    listOf(
                        HeatmapPalette.Level0,
                        HeatmapPalette.Level1,
                        HeatmapPalette.Level2,
                        HeatmapPalette.Level3,
                        HeatmapPalette.Level4
                    ).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(color, RoundedRectangle(2.dp))
                        )
                    }
                    Text(
                        text = stringResource(R.string.stats_heatmap_legend_more),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = PosterInkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            HorizontalDivider(
                color = PosterBorder,
                thickness = 1.dp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 底部等宽居中三列指标
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PosterMetricColumn(
                    label = stringResource(R.string.stats_heatmap_label_active_days),
                    value = "${uiState.totalActiveDays}",
                    unit = stringResource(R.string.stats_poster_unit_days),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(PosterBorder)
                )
                PosterMetricColumn(
                    label = stringResource(R.string.stats_heatmap_label_best_day),
                    value = "${uiState.bestDayCount}",
                    unit = stringResource(R.string.stats_poster_unit_items),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(PosterBorder)
                )
                PosterMetricColumn(
                    label = stringResource(R.string.stats_heatmap_label_daily_avg),
                    value = "${uiState.dailyAverage}",
                    unit = stringResource(R.string.stats_poster_unit_items),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PosterHeatmapMatrix(heatmapData: List<HeatmapDay>) {
    val columns = 20
    val rows = 7
    val totalCells = columns * rows

    val levels = remember(heatmapData) {
        val recent = heatmapData.takeLast(totalCells).map { it.level }
        val paddingCount = (totalCells - recent.size).coerceAtLeast(0)
        List(paddingCount) { 0 } + recent
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gap = 3.dp
        val cellSize = (maxWidth - gap * (columns - 1)) / columns

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            for (col in 0 until columns) {
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    for (row in 0 until rows) {
                        val level = levels[col * rows + row]
                        val cellColor = when (level) {
                            1 -> HeatmapPalette.Level1
                            2 -> HeatmapPalette.Level2
                            3 -> HeatmapPalette.Level3
                            4 -> HeatmapPalette.Level4
                            else -> HeatmapPalette.Level0
                        }
                        Box(
                            modifier = Modifier
                                .size(cellSize)
                                .background(cellColor, RoundedRectangle(2.5.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterMetricColumn(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = PosterInkMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = Rubik,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = PosterInkBody
                    )
                ) {
                    append(value)
                }
                append(" ")
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.sp,
                        color = PosterInkMuted
                    )
                ) {
                    append(unit)
                }
            }
        )
    }
}

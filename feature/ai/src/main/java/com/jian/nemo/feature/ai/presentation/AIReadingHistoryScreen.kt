package com.jian.nemo.feature.ai.presentation

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.BentoColors
import com.jian.nemo.core.designsystem.theme.NemoNeutrals
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.domain.model.AIReadingHistory
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.component.NemoDialog
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import com.jian.nemo.core.ui.modifier.softCardShadow
import com.jian.nemo.feature.ai.R
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AIReadingHistoryScreen(
    viewModel: AIReadingViewModel,
    onNavigateBack: () -> Unit,
    onHistorySelected: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var selectedHistoryId by remember { mutableStateOf<Int?>(null) }

    val backdrop = rememberLayerBackdrop()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp >= 600
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTabletLandscape = isTablet && isLandscape

    CompositionLocalProvider(LocalSettingIconStyle provides uiState.settingIconStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.background)
        ) {
            if (uiState.readingHistory.isEmpty()) {
                EmptyState(
                    isTablet = isTablet,
                    onBack = onNavigateBack,
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop)
                        .background(colorScheme.background)
                        .padding(top = statusBarTop + 60.dp, bottom = navBarBottom)
                )
            } else if (isTabletLandscape) {
                val selectedHistory = uiState.readingHistory.find { it.id == selectedHistoryId }
                    ?: uiState.readingHistory.first()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop)
                        .background(colorScheme.background),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 1040.dp)
                            .fillMaxSize()
                            .padding(
                                top = statusBarTop + 60.dp + 16.dp,
                                bottom = navBarBottom + 24.dp,
                                start = 24.dp,
                                end = 24.dp
                            ),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            modifier = Modifier
                                .weight(5f)
                                .fillMaxHeight()
                        ) {
                            items(uiState.readingHistory, key = { it.id }) { history ->
                                MasterHistoryItemCard(
                                    history = history,
                                    isSelected = history.id == selectedHistory.id,
                                    isDark = isDark,
                                    onClick = { selectedHistoryId = history.id }
                                )
                            }
                        }

                        HistoryDetailPreviewCard(
                            history = selectedHistory,
                            isDark = isDark,
                            onOpenArticle = {
                                viewModel.onEvent(AIReadingEvent.LoadHistoryArticle(selectedHistory))
                                onHistorySelected()
                            },
                            onDelete = {
                                viewModel.onEvent(AIReadingEvent.DeleteHistory(selectedHistory.id))
                            },
                            modifier = Modifier
                                .weight(7f)
                                .fillMaxHeight()
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop)
                        .background(colorScheme.background),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = if (isTablet) 24.dp else 16.dp,
                            end = if (isTablet) 24.dp else 16.dp,
                            top = statusBarTop + 60.dp + 16.dp,
                            bottom = navBarBottom + 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isTablet) Modifier.widthIn(max = 680.dp) else Modifier)
                    ) {
                        items(uiState.readingHistory, key = { it.id }) { history ->
                            CompactHistoryItemCard(
                                history = history,
                                isDark = isDark,
                                onClick = {
                                    viewModel.onEvent(AIReadingEvent.LoadHistoryArticle(history))
                                    onHistorySelected()
                                },
                                onDelete = {
                                    viewModel.onEvent(AIReadingEvent.DeleteHistory(history.id))
                                }
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colorScheme.background.copy(alpha = 0.95f),
                                colorScheme.background.copy(alpha = 0.75f),
                                colorScheme.background.copy(alpha = 0.35f),
                                colorScheme.background.copy(alpha = 0f)
                            )
                        )
                    )
                    .padding(bottom = 8.dp)
            ) {
                CommonHeader(
                    title = stringResource(R.string.ai_reading_history_title),
                    onBack = onNavigateBack,
                    backgroundColor = Color.Transparent,
                    backdrop = backdrop,
                    backButtonSize = 48.dp,
                    actions = {
                        if (uiState.readingHistory.isNotEmpty()) {
                            FrostedLiquidGlassButton(
                                onClick = { showDeleteAllDialog = true },
                                backdrop = backdrop,
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                isInteractive = true,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(com.jian.nemo.core.designsystem.R.drawable.ic_delete_wght700),
                                    contentDescription = stringResource(R.string.ai_reading_clear_all),
                                    tint = colorScheme.onSurface,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                )
            }
        }

        if (showDeleteAllDialog) {
            NemoDialog(
                onDismissRequest = { showDeleteAllDialog = false },
                title = stringResource(R.string.ai_reading_confirm_clear_title),
                text = stringResource(R.string.ai_reading_confirm_clear_desc),
                confirmText = stringResource(R.string.ai_reading_btn_clear),
                dismissText = stringResource(R.string.ai_reading_btn_cancel),
                isDangerous = true,
                onConfirm = {
                    viewModel.onEvent(AIReadingEvent.ClearAllHistory)
                    showDeleteAllDialog = false
                }
            )
        }
    }
}

@Composable
private fun MasterHistoryItemCard(
    history: AIReadingHistory,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardShape = RoundedRectangle(18.dp)
    val surfaceColor = when {
        isSelected && isDark -> colorScheme.surfaceContainerHigh
        isSelected -> Color.White
        isDark -> colorScheme.surfaceContainer.copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.72f)
    }
    val borderStroke = if (isSelected) {
        BorderStroke(1.5.dp, colorScheme.primary)
    } else {
        BorderStroke(1.dp, if (isDark) colorScheme.outlineVariant.copy(alpha = 0.16f) else NemoNeutrals.Gray100)
    }

    val timeStr = rememberFormattedHistoryTime(history.createdAt)

    Surface(
        color = surfaceColor,
        shape = cardShape,
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isSelected) Modifier.softCardShadow(borderRadius = 18.dp, isDark = isDark) else Modifier)
            .clip(cardShape)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LevelChip(level = history.level, isHighlighted = isSelected, isDark = isDark)
                HistoryStatusBadge(history = history, isDark = isDark)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = history.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) colorScheme.onSurface else BentoColors.TextMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = timeStr,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDark) colorScheme.onSurfaceVariant.copy(alpha = 0.7f) else BentoColors.TextSub
            )
        }
    }
}

@Composable
private fun HistoryDetailPreviewCard(
    history: AIReadingHistory,
    isDark: Boolean,
    onOpenArticle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardShape = RoundedRectangle(26.dp)
    val surfaceColor = if (isDark) colorScheme.surfaceContainer else Color.White
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.18f) else NemoNeutrals.Gray100
    val timeStr = rememberFormattedHistoryTime(history.createdAt)
    val excerpt = remember(history.contentRaw) { extractReadableExcerpt(history.contentRaw) }
    val dangerColor = if (isDark) SystemColors.RedDark else SystemColors.Red

    Surface(
        color = surfaceColor,
        shape = cardShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.softCardShadow(borderRadius = 26.dp, isDark = isDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.ai_reading_history_eyebrow_format, history.level),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = if (isDark) colorScheme.onSurfaceVariant.copy(alpha = 0.7f) else BentoColors.TextSub
                    )
                    HistoryStatusBadge(history = history, isDark = isDark)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = history.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 32.sp
                    ),
                    color = if (isDark) colorScheme.onSurface else BentoColors.TextMain
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "$timeStr · ${stringResource(R.string.ai_reading_history_vocab_count_format, history.vocabulary.size)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDark) colorScheme.onSurfaceVariant.copy(alpha = 0.7f) else BentoColors.TextSub
                )

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    color = if (isDark) colorScheme.surfaceContainerHigh else BentoColors.BgBase.copy(alpha = 0.6f),
                    shape = RoundedRectangle(18.dp),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = excerpt,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 25.sp),
                        color = if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextMain.copy(alpha = 0.85f),
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            HorizontalDivider(color = borderColor)

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidButton(
                    onClick = onDelete,
                    backgroundColor = surfaceColor,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, borderColor),
                    elevation = 2.dp,
                    modifier = Modifier.height(46.dp)
                ) {
                    Text(
                        text = stringResource(R.string.ai_reading_history_btn_delete_item),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = dangerColor,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                LiquidButton(
                    onClick = onOpenArticle,
                    backgroundColor = colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ai_reading_history_btn_open_article),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactHistoryItemCard(
    history: AIReadingHistory,
    isDark: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardShape = RoundedRectangle(18.dp)
    val surfaceColor = if (isDark) colorScheme.surfaceContainer else Color.White
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.16f) else NemoNeutrals.Gray100
    val timeStr = rememberFormattedHistoryTime(history.createdAt)

    Surface(
        color = surfaceColor,
        shape = cardShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LevelChip(level = history.level, isHighlighted = false, isDark = isDark)
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) colorScheme.onSurfaceVariant.copy(alpha = 0.7f) else BentoColors.TextSub
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = history.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) colorScheme.onSurface else BentoColors.TextMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            HistoryStatusBadge(history = history, isDark = isDark)

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.ai_reading_delete_item),
                    tint = if (isDark) colorScheme.onSurfaceVariant.copy(alpha = 0.55f) else BentoColors.TextSub.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun LevelChip(
    level: String,
    isHighlighted: Boolean,
    isDark: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val bgColor = when {
        isHighlighted -> colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f)
        isDark -> colorScheme.secondaryContainer.copy(alpha = 0.45f)
        else -> NemoNeutrals.Gray100
    }
    val textColor = when {
        isHighlighted -> colorScheme.primary
        isDark -> colorScheme.onSecondaryContainer
        else -> BentoColors.TextMain
    }

    Surface(
        shape = RoundedRectangle(6.dp),
        color = bgColor
    ) {
        Text(
            text = level,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun HistoryStatusBadge(
    history: AIReadingHistory,
    isDark: Boolean
) {
    val totalQuestions = history.questions.size
    val correctCount = history.questions.filterIndexed { index, question ->
        val userAns = history.selectedAnswers.getOrNull(index)
        userAns != null && userAns == question.answer
    }.size

    val badgeColor = if (history.isSubmitted) {
        if (correctCount == totalQuestions) {
            if (isDark) SystemColors.GreenDark else SystemColors.Green
        } else {
            if (isDark) SystemColors.RedDark else SystemColors.Red
        }
    } else {
        if (isDark) SystemColors.OrangeDark else SystemColors.Orange
    }

    val badgeBg = badgeColor.copy(alpha = if (isDark) 0.16f else 0.10f)
    val labelText = if (history.isSubmitted) {
        stringResource(R.string.ai_reading_score_format, correctCount, totalQuestions)
    } else {
        stringResource(R.string.ai_reading_status_ongoing)
    }

    Surface(
        shape = CircleShape,
        color = badgeBg
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = badgeColor
            )
        }
    }
}

@Composable
private fun EmptyState(
    isTablet: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconStyle = LocalSettingIconStyle.current
    val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    val emptyIconColor = if (isDark) SystemColors.IndigoDark else SystemColors.Indigo
    val emptyContainerBg = if (isSoftTranslucent) emptyIconColor.copy(alpha = 0.15f) else emptyIconColor
    val emptyIconTint = if (isSoftTranslucent) emptyIconColor else Color.White
    val iconShape = RoundedRectangle(28.dp)

    Box(
        modifier = modifier.padding(horizontal = if (isTablet) 32.dp else 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isTablet) Modifier.widthIn(max = 460.dp) else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .softCardShadow(borderRadius = 28.dp, isDark = isDark)
                    .clip(iconShape)
                    .background(emptyContainerBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = emptyIconTint
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.ai_reading_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.ai_reading_empty_desc),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                maxLines = 2,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            LiquidButton(
                onClick = onBack,
                backgroundColor = colorScheme.primary,
                shape = CircleShape,
                modifier = if (isTablet) {
                    Modifier.height(50.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                }
            ) {
                Text(
                    text = stringResource(R.string.ai_reading_btn_start),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = Color.White,
                    modifier = if (isTablet) Modifier.padding(horizontal = 48.dp) else Modifier
                )
            }
        }
    }
}

@Composable
private fun rememberFormattedHistoryTime(timestamp: Long): String {
    val pattern = stringResource(R.string.learning_ai_reading_format_date_month_day_time)
    val formatter = remember(pattern) { SimpleDateFormat(pattern, Locale.getDefault()) }
    return remember(timestamp, formatter) { formatter.format(Date(timestamp)) }
}

private fun extractReadableExcerpt(raw: String): String {
    if (raw.isBlank()) return ""
    return raw
        .replace(Regex("<rt>.*?</rt>", RegexOption.DOT_MATCHES_ALL), "")
        .replace(Regex("</p>|<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace(Regex("\\[([^|\\]]+)\\|[^\\]]+\\]"), "$1")
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}

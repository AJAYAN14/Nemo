package com.jian.nemo.feature.ai.presentation

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.BentoColors
import com.jian.nemo.core.designsystem.theme.NemoNeutrals
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.domain.model.AIExerciseHistory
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
fun AIHistoryScreen(
    onNavigateBack: () -> Unit,
    viewModel: AIHistoryViewModel = hiltViewModel()
) {
    val historyList by viewModel.historyState.collectAsState()
    val playingAudioId by viewModel.playingAudioId.collectAsState()
    val settingIconStyle by viewModel.settingIconStyle.collectAsState()
    var showClearConfirm by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<AIExerciseHistory?>(null) }
    var focusedHistoryId by remember { mutableStateOf<Int?>(null) }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val backgroundColor = MaterialTheme.colorScheme.screenBackground
    val backdrop = rememberLayerBackdrop()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp >= 600
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTabletLandscape = isTablet && isLandscape

    CompositionLocalProvider(LocalSettingIconStyle provides settingIconStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            if (historyList.isEmpty()) {
                EmptyHistoryView(
                    isTablet = isTablet,
                    onStartPractice = onNavigateBack,
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop)
                        .background(backgroundColor)
                        .padding(top = statusBarTop + 60.dp, bottom = navBarBottom)
                )
            } else if (isTabletLandscape) {
                val focusedHistory = historyList.find { it.id == focusedHistoryId } ?: historyList.first()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop)
                        .background(backgroundColor),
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
                            items(historyList, key = { it.id }) { history ->
                                MasterExerciseItemCard(
                                    history = history,
                                    isSelected = history.id == focusedHistory.id,
                                    isDark = isDark,
                                    onClick = { focusedHistoryId = history.id }
                                )
                            }
                        }

                        ExerciseDetailPreviewCard(
                            history = focusedHistory,
                            isDark = isDark,
                            onOpenDetail = { selectedItem = focusedHistory },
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
                        .background(backgroundColor),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isTablet) Modifier.widthIn(max = 680.dp) else Modifier),
                        contentPadding = PaddingValues(
                            start = if (isTablet) 24.dp else 16.dp,
                            end = if (isTablet) 24.dp else 16.dp,
                            top = statusBarTop + 60.dp + 16.dp,
                            bottom = navBarBottom + 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(historyList, key = { it.id }) { history ->
                            CompactExerciseItemCard(
                                history = history,
                                isDark = isDark,
                                onClick = { selectedItem = history }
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
                    title = stringResource(R.string.learn_ai_history_title),
                    onBack = onNavigateBack,
                    backgroundColor = Color.Transparent,
                    backdrop = backdrop,
                    backButtonSize = 48.dp,
                    actions = {
                        if (historyList.isNotEmpty()) {
                            FrostedLiquidGlassButton(
                                onClick = { showClearConfirm = true },
                                backdrop = backdrop,
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                isInteractive = true,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(com.jian.nemo.core.designsystem.R.drawable.ic_delete_wght700),
                                    contentDescription = stringResource(R.string.learn_ai_history_cd_clear),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                )
            }

            AnimatedContent(
                targetState = selectedItem,
                transitionSpec = {
                    (fadeIn() + slideInVertically(initialOffsetY = { it / 2 }))
                        .togetherWith(fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }))
                },
                label = "DetailOverlay"
            ) { targetItem ->
                if (targetItem != null) {
                    AIExerciseDetailDialog(
                        history = targetItem,
                        playingAudioId = playingAudioId,
                        onSpeak = { text, id -> viewModel.speakText(text, id) },
                        onDismiss = { selectedItem = null }
                    )
                }
            }

            if (showClearConfirm) {
                NemoDialog(
                    onDismissRequest = { showClearConfirm = false },
                    title = stringResource(R.string.learn_ai_history_dialog_clear_title),
                    text = stringResource(R.string.learn_ai_history_dialog_clear_msg),
                    confirmText = stringResource(R.string.learn_ai_history_confirm_clear),
                    dismissText = stringResource(R.string.ai_reading_btn_cancel),
                    isDangerous = true,
                    onConfirm = {
                        viewModel.clearAllHistory()
                        showClearConfirm = false
                    }
                )
            }
        }
    }
}

@Composable
private fun MasterExerciseItemCard(
    history: AIExerciseHistory,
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
    val dateStr = rememberFormattedExerciseTime(history.createdAt)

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
                ExerciseTypeChip(type = history.type, isDark = isDark)
                ExerciseScoreBadge(score = history.score, isDark = isDark)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = history.question,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) colorScheme.onSurface else BentoColors.TextMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${history.difficulty} · $dateStr",
                style = MaterialTheme.typography.bodySmall,
                color = if (isDark) colorScheme.onSurfaceVariant.copy(alpha = 0.7f) else BentoColors.TextSub
            )
        }
    }
}

@Composable
private fun ExerciseDetailPreviewCard(
    history: AIExerciseHistory,
    isDark: Boolean,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardShape = RoundedRectangle(26.dp)
    val surfaceColor = if (isDark) colorScheme.surfaceContainer else Color.White
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.18f) else NemoNeutrals.Gray100
    val titleColor = if (isDark) colorScheme.onSurface else BentoColors.TextMain
    val subColor = if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextSub
    val typeLabel = if (history.type == "CN_TO_JP") {
        stringResource(R.string.learn_ai_history_cn_to_jp)
    } else {
        stringResource(R.string.learn_ai_history_jp_to_cn)
    }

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
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            R.string.learn_ai_history_eyebrow_format,
                            history.difficulty,
                            typeLabel
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = subColor.copy(alpha = 0.8f)
                    )
                    ExerciseScoreBadge(score = history.score, isDark = isDark)
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.learn_ai_history_label_question),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = subColor
                    )
                    Text(
                        text = history.question,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 26.sp
                        ),
                        color = titleColor
                    )
                }

                Surface(
                    color = if (isDark) colorScheme.surfaceContainerHigh else BentoColors.BgBase.copy(alpha = 0.6f),
                    shape = RoundedRectangle(16.dp),
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.learn_ai_history_label_user_answer),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = subColor
                        )
                        Text(
                            text = history.userAnswer,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = titleColor
                        )
                    }
                }

                Surface(
                    color = colorScheme.primary.copy(alpha = if (isDark) 0.14f else 0.06f),
                    shape = RoundedRectangle(16.dp),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.learn_ai_history_label_feedback),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.primary
                        )
                        Text(
                            text = history.feedback,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = if (isDark) colorScheme.onSurface else BentoColors.TextMain.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            HorizontalDivider(color = borderColor)

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                LiquidButton(
                    onClick = onOpenDetail,
                    backgroundColor = colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.learn_ai_history_btn_open_detail),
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
private fun CompactExerciseItemCard(
    history: AIExerciseHistory,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardShape = RoundedRectangle(18.dp)
    val surfaceColor = if (isDark) colorScheme.surfaceContainer else Color.White
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.16f) else NemoNeutrals.Gray100
    val dateStr = rememberFormattedExerciseTime(history.createdAt)

    Surface(
        color = surfaceColor,
        shape = cardShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExerciseTypeChip(type = history.type, isDark = isDark)
                    Text(
                        text = "${history.difficulty} · $dateStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) colorScheme.onSurfaceVariant.copy(alpha = 0.7f) else BentoColors.TextSub
                    )
                }
                ExerciseScoreBadge(score = history.score, isDark = isDark)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = history.question,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) colorScheme.onSurface else BentoColors.TextMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExerciseTypeChip(
    type: String,
    isDark: Boolean
) {
    val typeTagColor = if (type == "CN_TO_JP") {
        if (isDark) SystemColors.BlueDark else SystemColors.Blue
    } else {
        if (isDark) SystemColors.PurpleDark else SystemColors.Purple
    }
    val typeTagBg = typeTagColor.copy(alpha = if (isDark) 0.16f else 0.1f)
    Surface(
        color = typeTagBg,
        shape = RoundedRectangle(6.dp)
    ) {
        Text(
            text = if (type == "CN_TO_JP") {
                stringResource(R.string.learn_ai_history_cn_to_jp)
            } else {
                stringResource(R.string.learn_ai_history_jp_to_cn)
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = typeTagColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ExerciseScoreBadge(
    score: Int,
    isDark: Boolean
) {
    val scoreColor = when {
        score >= 80 -> if (isDark) SystemColors.GreenDark else SystemColors.Green
        score >= 60 -> if (isDark) SystemColors.OrangeDark else SystemColors.Orange
        else -> if (isDark) SystemColors.RedDark else SystemColors.Red
    }
    val bgAlpha = if (isDark) 0.16f else 0.1f
    Surface(
        color = scoreColor.copy(alpha = bgAlpha),
        shape = CircleShape
    ) {
        Text(
            text = stringResource(R.string.learn_ai_history_score_format, score),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = scoreColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptyHistoryView(
    isTablet: Boolean,
    onStartPractice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconStyle = LocalSettingIconStyle.current
    val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    val historyIconColor = if (isDark) SystemColors.IndigoDark else SystemColors.Indigo
    val historyContainerBg = if (isSoftTranslucent) historyIconColor.copy(alpha = 0.15f) else historyIconColor
    val historyIconTint = if (isSoftTranslucent) historyIconColor else Color.White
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
                    .background(historyContainerBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = historyIconTint
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.learn_ai_history_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.learn_ai_history_empty_desc),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                maxLines = 2,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            LiquidButton(
                onClick = onStartPractice,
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
                    text = stringResource(R.string.learn_ai_history_btn_start),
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
private fun rememberFormattedExerciseTime(timestamp: Long): String {
    val formatter = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    return remember(timestamp, formatter) { formatter.format(Date(timestamp)) }
}

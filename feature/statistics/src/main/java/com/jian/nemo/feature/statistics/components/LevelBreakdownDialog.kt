package com.jian.nemo.feature.statistics.components

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.Rubik
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.ui.component.dialog.NemoWindowBlurBehind
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.feature.statistics.LevelPredictionInfo
import com.jian.nemo.feature.statistics.OverallPredictionSummary
import com.jian.nemo.feature.statistics.R
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * 等级分布弹窗
 * 
 * 展示单词/语法的等级占比，支持点击等级卡片展开预测达成日期与3秒自动收起
 */
@Composable
fun LevelBreakdownDialog(
    title: String,
    data: Map<String, Int>,
    totalData: Map<String, Int>,
    themeColor: Color,
    predictions: Map<String, LevelPredictionInfo> = emptyMap(),
    overallPrediction: OverallPredictionSummary? = null,
    itemUnit: String = stringResource(R.string.stats_breakdown_unit_word_default),
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        NemoWindowBlurBehind()

        LevelBreakdownDialogCard(
            title = title,
            data = data,
            totalData = totalData,
            themeColor = themeColor,
            predictions = predictions,
            overallPrediction = overallPrediction,
            itemUnit = itemUnit,
            onDismiss = onDismiss
        )
    }
}

/**
 * 等级分布卡片主体组件（解耦平台 Window，支持纯净 Compose 预览与内嵌展示）
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun LevelBreakdownDialogCard(
    title: String,
    data: Map<String, Int>,
    totalData: Map<String, Int>,
    themeColor: Color,
    predictions: Map<String, LevelPredictionInfo> = emptyMap(),
    overallPrediction: OverallPredictionSummary? = null,
    itemUnit: String = stringResource(R.string.stats_breakdown_unit_word_default),
    onDismiss: () -> Unit
) {
    val totalCount = remember(data) { data.values.sum() }
    val grandTotalCount = remember(totalData) { totalData.values.sum() }
    val grandPercentage = remember(totalCount, grandTotalCount) {
        if (grandTotalCount > 0) {
            (totalCount.toFloat() / grandTotalCount * 100).toInt()
        } else {
            0
        }
    }

    var expandedLevel by remember { mutableStateOf<String?>(null) }
    var isPinned by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    var isDialogVisible by remember { mutableStateOf(false) }
    var isProgressAnimated by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isDialogVisible = true
        delay(120L)
        isProgressAnimated = true
    }

    // 仅在非固定（单击触发）时，3 秒后自动收起
    LaunchedEffect(expandedLevel, isPinned) {
        if (expandedLevel != null && !isPinned) {
            delay(3000L)
            expandedLevel = null
        }
    }

    val dialogScale by animateFloatAsState(
        targetValue = if (isDialogVisible) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "dialogScale"
    )
    val dialogAlpha by animateFloatAsState(
        targetValue = if (isDialogVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "dialogAlpha"
    )

    val levelList = remember { listOf("N5", "N4", "N3", "N2", "N1") }
    val levelColors = remember(themeColor) {
        mapOf(
            "N1" to SystemColors.Red,
            "N2" to SystemColors.Orange,
            "N3" to SystemColors.Yellow,
            "N4" to SystemColors.Green,
            "N5" to SystemColors.Blue
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "activeNodePulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Surface(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .widthIn(max = 356.dp)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = dialogScale
                scaleY = dialogScale
                alpha = dialogAlpha
            },
        shape = RoundedRectangle(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                            letterSpacing = (-0.3).sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.stats_breakdown_label_mastery_ratio, totalCount, grandTotalCount),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }

                LiquidButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                    },
                    backgroundColor = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    elevation = 0.dp,
                    highlight = true,
                    isInteractive = true,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = com.jian.nemo.core.designsystem.R.drawable.ic_google_close_rounded_bold),
                        contentDescription = stringResource(com.jian.nemo.core.ui.R.string.core_ui_dialog_cd_close),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 顶部核心总览与联合分段进度条
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = String.format(Locale.US, "%,d", totalCount),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = Rubik,
                                fontSize = 28.sp,
                                lineHeight = 32.sp,
                                letterSpacing = (-0.8).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = itemUnit,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Text(
                        text = "$grandPercentage%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = Rubik,
                            fontSize = 17.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = themeColor,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedRectangle(3.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (grandTotalCount > 0) {
                        levelList.forEach { level ->
                            val count = data[level] ?: 0
                            if (count > 0) {
                                val targetFraction = count.toFloat() / grandTotalCount
                                val animatedFraction by animateFloatAsState(
                                    targetValue = if (isProgressAnimated) targetFraction else 0.0001f,
                                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 260f),
                                    label = "segment_$level"
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .weight(animatedFraction.coerceAtLeast(0.0001f))
                                        .background(levelColors[level] ?: themeColor)
                                )
                            }
                        }
                        val remaining = (grandTotalCount - totalCount).coerceAtLeast(0)
                        if (remaining > 0) {
                            Spacer(modifier = Modifier.weight(remaining.toFloat() / grandTotalCount))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 阶梯时间轴列表 (N5 -> N1)
            Column(modifier = Modifier.fillMaxWidth()) {
                levelList.forEachIndexed { index, level ->
                    val count = data[level] ?: 0
                    val total = totalData[level] ?: 0
                    val color = levelColors[level] ?: themeColor
                    val prediction = predictions[level]
                    val isExpanded = expandedLevel == level
                    val isLast = index == levelList.lastIndex

                    val actualProgress = if (total > 0) count.toFloat() / total else 0f
                    val percent = (actualProgress * 100).toInt()
                    val isDone = total > 0 && count >= total
                    val isZero = count == 0
                    val isCurrent = !isDone && !isZero

                    var rowVisible by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(70L + index * 45L)
                        rowVisible = true
                    }
                    val rowAlpha by animateFloatAsState(
                        targetValue = if (rowVisible) 1f else 0f,
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                        label = "rowAlpha_$level"
                    )
                    val rowOffsetY by animateFloatAsState(
                        targetValue = if (rowVisible) 0f else 18f,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
                        label = "rowOffset_$level"
                    )

                    val animateProgress by animateFloatAsState(
                        targetValue = if (isProgressAnimated) actualProgress else 0f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 260f),
                        label = "levelProgress_$level"
                    )

                    val cardInteractionSource = remember { MutableInteractionSource() }
                    val isCardPressed by cardInteractionSource.collectIsPressedAsState()
                    val cardScale by animateFloatAsState(
                        targetValue = if (isCardPressed) 0.985f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy),
                        label = "cardScale_$level"
                    )
                    val arrowRotation by animateFloatAsState(
                        targetValue = if (isExpanded) 180f else 0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "arrowRotation_$level"
                    )

                    val subLineText = when {
                        prediction == null -> if (isDone) stringResource(R.string.stats_breakdown_achieved_default) else ""
                        prediction.isCompleted -> stringResource(
                            R.string.stats_breakdown_format_achieve_record,
                            prediction.completionDateText ?: stringResource(R.string.stats_breakdown_achieved_default)
                        )
                        else -> stringResource(
                            R.string.stats_breakdown_format_predict_finish,
                            prediction.predictedDateText ?: "—"
                        )
                    }

                    val lineColor = if (isDone) color.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = rowAlpha
                                translationY = rowOffsetY
                            }
                            .drawBehind {
                                if (!isLast) {
                                    val centerX = 9.dp.toPx()
                                    val startY = 32.dp.toPx()
                                    val endY = (size.height + 6.dp.toPx()).coerceAtLeast(startY)
                                    if (endY > startY) {
                                        drawLine(
                                            color = lineColor,
                                            start = Offset(centerX, startY),
                                            end = Offset(centerX, endY),
                                            strokeWidth = 1.5.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                    ) {
                        // 左侧时间轴节点
                        Box(
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .size(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isDone -> {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(color),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                isCurrent -> {
                                    Box(
                                        modifier = Modifier.size(18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .graphicsLayer {
                                                    scaleX = pulseScale
                                                    scaleY = pulseScale
                                                    alpha = pulseAlpha
                                                }
                                                .clip(CircleShape)
                                                .background(color)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                        )
                                    }
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // 右侧等级内容与可展开预测面板
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = if (isLast) 2.dp else 6.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = cardScale
                                        scaleY = cardScale
                                    }
                                    .clip(RoundedRectangle(12.dp))
                                    .background(
                                        if (isExpanded) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.14f)
                                        else Color.Transparent
                                    )
                                    .combinedClickable(
                                        interactionSource = cardInteractionSource,
                                        indication = ripple(),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (isExpanded) {
                                                expandedLevel = null
                                                isPinned = false
                                            } else {
                                                expandedLevel = level
                                                isPinned = false
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (isExpanded && isPinned) {
                                                expandedLevel = null
                                                isPinned = false
                                            } else {
                                                expandedLevel = level
                                                isPinned = true
                                            }
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = level,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = Rubik,
                                                fontSize = 14.sp,
                                                lineHeight = 18.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isZero) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f) else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${String.format(Locale.US, "%,d", count)} / ${String.format(Locale.US, "%,d", total)}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = Rubik,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isZero) 0.45f else 0.78f)
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "$percent%",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = Rubik,
                                                fontSize = 13.sp,
                                                lineHeight = 18.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = if (percent > 0) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        )
                                        if (prediction != null) {
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isExpanded) 0.8f else 0.4f),
                                                modifier = Modifier
                                                    .padding(start = 2.dp)
                                                    .size(15.dp)
                                                    .graphicsLayer { rotationZ = arrowRotation }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedRectangle(2.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                ) {
                                    if (animateProgress > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animateProgress.coerceAtLeast(0.025f))
                                                .fillMaxHeight()
                                                .clip(RoundedRectangle(2.dp))
                                                .background(color.copy(alpha = if (isDone) 0.82f else 1f))
                                        )
                                    }
                                }

                                if (subLineText.isNotEmpty() || (isPinned && isExpanded)) {
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = subLineText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isZero) 0.45f else 0.72f)
                                        )
                                        if (isPinned && isExpanded) {
                                            Text(
                                                text = stringResource(
                                                    if (prediction?.isCompleted == true) R.string.stats_breakdown_badge_locking
                                                    else R.string.stats_breakdown_badge_locked
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.Medium,
                                                color = color.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = isExpanded && prediction != null,
                                enter = fadeIn(
                                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                ) + expandVertically(
                                    expandFrom = Alignment.Top,
                                    animationSpec = spring(
                                        stiffness = 340f,
                                        dampingRatio = 0.82f
                                    )
                                ),
                                exit = fadeOut(
                                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                ) + shrinkVertically(
                                    shrinkTowards = Alignment.Top,
                                    animationSpec = spring(
                                        stiffness = 380f,
                                        dampingRatio = 0.9f
                                    )
                                )
                            ) {
                                if (prediction != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (prediction.isCompleted) {
                                            Text(
                                                text = stringResource(R.string.stats_breakdown_label_learned_ratio, count, total),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontFeatureSettings = "tnum"),
                                                color = color
                                            )
                                        } else {
                                            Text(
                                                text = stringResource(
                                                    R.string.stats_breakdown_format_remaining_days,
                                                    prediction.remainingDays,
                                                    prediction.remainingCount,
                                                    itemUnit
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Medium,
                                                color = color
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 全等级通关预测概览
            if (overallPrediction != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedRectangle(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.08f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (overallPrediction.isAllCompleted) {
                                    stringResource(R.string.stats_breakdown_all_completed)
                                } else {
                                    stringResource(
                                        R.string.stats_breakdown_prediction_format,
                                        overallPrediction.estimatedCompletionDateText ?: "—"
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!overallPrediction.isAllCompleted) {
                                Text(
                                    text = stringResource(R.string.stats_breakdown_format_daily_goal_deduction, overallPrediction.dailyGoal, itemUnit),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                        if (!overallPrediction.isAllCompleted) {
                            Text(
                                text = stringResource(R.string.stats_breakdown_format_approx_days, overallPrediction.totalRemainingDays),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = Rubik,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = themeColor
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// Jetpack Compose Previews
// ==========================================

@Preview(name = "LevelBreakdownDialog - 浅色模式", showBackground = true, backgroundColor = 0xFFF7F8FA)
@Composable
private fun LevelBreakdownDialogLightPreview() {
    NemoTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            LevelBreakdownDialogCard(
                title = "单词等级分布",
                data = mapOf("N5" to 120, "N4" to 85, "N3" to 40, "N2" to 15, "N1" to 5),
                totalData = mapOf("N5" to 200, "N4" to 250, "N3" to 300, "N2" to 200, "N1" to 100),
                themeColor = SystemColors.Indigo,
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "LevelBreakdownDialog - 深色模式", showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun LevelBreakdownDialogDarkPreview() {
    NemoTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            LevelBreakdownDialogCard(
                title = "语法等级分布",
                data = mapOf("N5" to 45, "N4" to 30, "N3" to 20, "N2" to 10, "N1" to 2),
                totalData = mapOf("N5" to 60, "N4" to 80, "N3" to 100, "N2" to 80, "N1" to 50),
                themeColor = SystemColors.Pink,
                onDismiss = {}
            )
        }
    }
}

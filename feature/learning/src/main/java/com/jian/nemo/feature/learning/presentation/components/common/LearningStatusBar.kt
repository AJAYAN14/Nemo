package com.jian.nemo.feature.learning.presentation.components.common

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.theme.NemoNeutralGray
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBorder
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBorderDark
import com.jian.nemo.core.designsystem.theme.NemoTextLight
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.feature.learning.R
import com.jian.nemo.feature.learning.presentation.components.dialogs.LearningOverviewDialog
import com.jian.nemo.feature.learning.presentation.components.dialogs.QueueExplanationDialog

/**
 * 学习内容区顶部固定进度与队列统计栏
 */
@Composable
fun LearningStatusBar(
    learningMode: LearningMode,
    progress: Float,
    completedCount: Int,
    dailyGoal: Int,
    remainingCount: Int,
    queueNewCount: Int,
    queueLearningCount: Int,
    queueReviewCount: Int,
    queueRelearnCount: Int,
    modifier: Modifier = Modifier,
    autoRevealProgress: Float? = null
) {
    val haptic = LocalHapticFeedback.current
    var showOverviewDialog by remember { mutableStateOf(false) }
    var showQueueExplanationDialog by remember { mutableStateOf(false) }

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5
    val secondaryTextColor = if (isDarkTheme) NemoNeutralGray else NemoTextLight
    val trackColor = (if (isDarkTheme) NemoSurfaceBorderDark else NemoSurfaceBorder)
        .copy(alpha = if (isDarkTheme) 0.7f else 0.45f)
    val progressColor = MaterialTheme.colorScheme.primary

    val newColor = if (isDarkTheme) SystemColors.BlueDark else SystemColors.Blue
    val learningColor = if (isDarkTheme) SystemColors.CyanDark else SystemColors.Cyan
    val reviewColor = if (isDarkTheme) SystemColors.GreenDark else SystemColors.Green
    val relearnColor = if (isDarkTheme) SystemColors.OrangeDark else SystemColors.Orange

    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "learning_linear_progress"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(Capsule())
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = animatedProgress)
                    .fillMaxHeight()
                    .clip(Capsule())
                    .background(progressColor)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .padding(top = 3.dp)
        ) {
            if (autoRevealProgress != null && autoRevealProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = autoRevealProgress.coerceIn(0f, 1f))
                        .height(2.dp)
                        .clip(Capsule())
                        .background(newColor.copy(alpha = 0.65f))
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.learning_word_remaining_count, remainingCount),
                color = secondaryTextColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showOverviewDialog = true
                }
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showQueueExplanationDialog = true
                }
            ) {
                Text(
                    text = queueNewCount.toString(),
                    color = newColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = queueLearningCount.toString(),
                    color = learningColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = queueReviewCount.toString(),
                    color = reviewColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = queueRelearnCount.toString(),
                    color = relearnColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showOverviewDialog) {
        LearningOverviewDialog(
            onDismissRequest = { showOverviewDialog = false },
            learningMode = learningMode,
            completedCount = completedCount,
            dailyGoal = dailyGoal,
            remainingCount = remainingCount,
            queueNewCount = queueNewCount,
            queueLearningCount = queueLearningCount,
            queueReviewCount = queueReviewCount,
            queueRelearnCount = queueRelearnCount,
            isDarkTheme = isDarkTheme
        )
    }

    if (showQueueExplanationDialog) {
        QueueExplanationDialog(
            onDismissRequest = { showQueueExplanationDialog = false },
            queueNewCount = queueNewCount,
            queueLearningCount = queueLearningCount,
            queueReviewCount = queueReviewCount,
            queueRelearnCount = queueRelearnCount,
            isDarkTheme = isDarkTheme
        )
    }
}

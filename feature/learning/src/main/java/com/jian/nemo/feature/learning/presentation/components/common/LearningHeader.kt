package com.jian.nemo.feature.learning.presentation.components.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.feature.learning.R
import com.jian.nemo.feature.learning.presentation.components.dialogs.LearningOverviewDialog
import com.kyant.backdrop.Backdrop

/**
 * 学习界面头部组件
 */
@Composable
fun LearnHeader(
    learningMode: LearningMode,
    completedCount: Int,
    dailyGoal: Int,
    totalCount: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    canUndo: Boolean = false,
    onUndo: (() -> Unit)? = null,
    queueNewCount: Int = 0,
    queueLearningCount: Int = 0,
    queueReviewCount: Int = 0,
    queueRelearnCount: Int = 0,
    backdrop: Backdrop? = null,
    menu: @Composable (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var showTodayOverviewDialog by remember { mutableStateOf(false) }

    val remainingCount = totalCount
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val contentColor = MaterialTheme.colorScheme.onSurface
    val headerTitle = if (learningMode == LearningMode.Word) {
        stringResource(R.string.learn_common_title_word_learning)
    } else {
        stringResource(R.string.learn_common_title_grammar_learning)
    }

    val capsuleSurfaceColor = if (isDarkTheme) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.White.copy(alpha = 0.15f)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        CommonHeader(
            title = headerTitle,
            onBack = onClose,
            backgroundColor = Color.Transparent,
            backdrop = backdrop,
            backButtonSize = 48.dp,
            chromaticAberration = false,
            actions = {
                if (onUndo != null) {
                    val isUndoEnabled = canUndo
                    val undoAlpha by animateFloatAsState(
                        targetValue = if (isUndoEnabled) 1f else 0.35f,
                        label = "UndoAlpha"
                    )
                    FrostedLiquidGlassButton(
                        onClick = {
                            if (isUndoEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUndo.invoke()
                            }
                        },
                        shape = CircleShape,
                        backdrop = backdrop,
                        hasLens = true,
                        chromaticAberration = false,
                        contentPadding = PaddingValues(0.dp),
                        isInteractive = isUndoEnabled,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(com.jian.nemo.core.designsystem.R.drawable.ic_undo_wght700),
                            contentDescription = stringResource(R.string.learn_common_desc_undo),
                            tint = contentColor.copy(alpha = undoAlpha),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                if (remainingCount > 0) {
                    FrostedLiquidGlassButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showTodayOverviewDialog = true
                        },
                        shape = Capsule(),
                        border = null,
                        surfaceColor = capsuleSurfaceColor,
                        backdrop = backdrop,
                        hasLens = true,
                        chromaticAberration = false,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        isInteractive = true,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(R.string.learn_common_label_remaining_prefix).trim(),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = contentColor.copy(alpha = 0.65f),
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$remainingCount",
                                fontSize = 18.5.sp,
                                fontWeight = FontWeight.Black,
                                color = contentColor.copy(alpha = 0.95f),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                menu?.invoke()
            }
        )

        if (showTodayOverviewDialog) {
            LearningOverviewDialog(
                onDismissRequest = { showTodayOverviewDialog = false },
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
    }
}

@Preview(name = "LearnHeader - 浅色模式", showBackground = true, backgroundColor = 0xFFF7F8FA)
@Composable
private fun LearnHeaderLightPreview() {
    NemoTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            LearnHeader(
                learningMode = LearningMode.Word,
                completedCount = 5,
                dailyGoal = 20,
                totalCount = 15,
                onClose = {},
                canUndo = true,
                onUndo = {}
            )
        }
    }
}

@Preview(name = "LearnHeader - 深色模式", showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun LearnHeaderDarkPreview() {
    NemoTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            LearnHeader(
                learningMode = LearningMode.Word,
                completedCount = 5,
                dailyGoal = 20,
                totalCount = 15,
                onClose = {},
                canUndo = true,
                onUndo = {}
            )
        }
    }
}

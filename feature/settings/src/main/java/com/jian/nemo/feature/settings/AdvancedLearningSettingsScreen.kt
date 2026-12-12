package com.jian.nemo.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import com.jian.nemo.core.designsystem.theme.SystemColors
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.feature.settings.components.FloatingLiquidIsland
import com.jian.nemo.feature.settings.components.LeechSentinelCard
import com.jian.nemo.feature.settings.components.LiquidMemoryHud
import com.jian.nemo.feature.settings.components.RetentionPrecisionRuler
import com.jian.nemo.feature.settings.components.StepPipelineEditor
import com.jian.nemo.feature.settings.components.TemporalHorizonSection
import com.jian.nemo.feature.settings.components.UnsavedChangesDialog
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt

/**
 * 记忆算法调校视界 (SRS Memory Algorithm Studio)
 *
 * 全新重构版本：
 * 1. 深度融合 Nemo 标志性的「底层贯穿录制 + 悬浮液态玻璃顶栏 + 柔和多阶垂直渐变遮罩 (Backdrop Lens + Gradient Mask)」；
 * 2. 多维度语义色彩系统：赋予每个卡片模块贴合其物理隐喻的专属色系，告别单一紫色；
 * 3. 顶部操作栏集成一键「恢复默认设置」功能（仅非默认状态下显示，采用 30/48 比例与 Replay 图标）；
 * 4. 时间胶囊序号像素级绝对居中，阈值计数器与目标保留率均配备大号字号与机械翻牌物理动效；
 * 5. 悬浮操作岛改用全透明无底色液态玻璃（ClearLiquidGlassButton），实时透镜折射。
 */
private data class AlgorithmDraftBaseline(
    val learningSteps: String,
    val relearningSteps: String,
    val learnAheadLimit: Int,
    val leechThreshold: Int,
    val leechAction: String,
    val targetRetention: Float,
    val sessionBatchSize: Int,
    val maxDailyReviews: Int,
    val backlogNewItemStrategy: String
)

private fun SettingsUiState.toAlgorithmBaseline(): AlgorithmDraftBaseline {
    return AlgorithmDraftBaseline(
        learningSteps = learningSteps.trim(),
        relearningSteps = relearningSteps.trim(),
        learnAheadLimit = learnAheadLimit,
        leechThreshold = leechThreshold.coerceIn(1, 12),
        leechAction = if (leechAction == "bury_today") "bury_today" else "skip",
        targetRetention = targetRetention,
        sessionBatchSize = sessionBatchSize,
        maxDailyReviews = maxDailyReviews,
        backlogNewItemStrategy = backlogNewItemStrategy
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedLearningSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    isEmbedded: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsState()

    var baseline by remember { mutableStateOf(uiState.toAlgorithmBaseline()) }

    // 本地即时响应状态
    var stepsInput by remember { mutableStateOf(baseline.learningSteps) }
    var relearningStepsInput by remember { mutableStateOf(baseline.relearningSteps) }
    var limitInput by remember { mutableFloatStateOf(baseline.learnAheadLimit.toFloat()) }
    var leechThresholdInput by remember { mutableIntStateOf(baseline.leechThreshold) }
    var leechActionInput by remember { mutableStateOf(baseline.leechAction) }
    var retentionInput by remember { mutableFloatStateOf(baseline.targetRetention) }
    var batchSizeInput by remember { mutableIntStateOf(baseline.sessionBatchSize) }
    var maxReviewsInput by remember { mutableIntStateOf(baseline.maxDailyReviews) }
    var strategyInput by remember { mutableStateOf(baseline.backlogNewItemStrategy) }

    // 远端同步到达时，仅在用户没有未保存草稿的情况下无感刷新表单；若用户正在编辑草稿则予以保留
    LaunchedEffect(
        uiState.learningSteps,
        uiState.relearningSteps,
        uiState.learnAheadLimit,
        uiState.leechThreshold,
        uiState.leechAction,
        uiState.targetRetention,
        uiState.sessionBatchSize,
        uiState.maxDailyReviews,
        uiState.backlogNewItemStrategy
    ) {
        val incoming = uiState.toAlgorithmBaseline()
        val hasDraftDirty =
            stepsInput.trim() != baseline.learningSteps ||
            relearningStepsInput.trim() != baseline.relearningSteps ||
            limitInput.toInt() != baseline.learnAheadLimit ||
            leechThresholdInput != baseline.leechThreshold ||
            leechActionInput != baseline.leechAction ||
            (retentionInput * 100).roundToInt() != (baseline.targetRetention * 100).roundToInt() ||
            batchSizeInput != baseline.sessionBatchSize ||
            maxReviewsInput != baseline.maxDailyReviews ||
            strategyInput != baseline.backlogNewItemStrategy

        if (!hasDraftDirty) {
            stepsInput = incoming.learningSteps
            relearningStepsInput = incoming.relearningSteps
            limitInput = incoming.learnAheadLimit.toFloat()
            leechThresholdInput = incoming.leechThreshold
            leechActionInput = incoming.leechAction
            retentionInput = incoming.targetRetention
            batchSizeInput = incoming.sessionBatchSize
            maxReviewsInput = incoming.maxDailyReviews
            strategyInput = incoming.backlogNewItemStrategy
        }
        baseline = incoming
    }

    // 弹窗状态管理
    var showExitConfirmation by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // 判断当前配置是否为默认黄金推荐值（不是默认值才显示恢复按钮）
    val isDefaultSettings = remember(
        stepsInput,
        relearningStepsInput,
        limitInput,
        leechThresholdInput,
        leechActionInput,
        retentionInput,
        batchSizeInput,
        maxReviewsInput,
        strategyInput
    ) {
        stepsInput.trim() == "1 10" &&
        relearningStepsInput.trim() == "1 10" &&
        limitInput.toInt() == 20 &&
        leechThresholdInput == 5 &&
        leechActionInput == "skip" &&
        (retentionInput * 100).roundToInt() == 90 &&
        batchSizeInput == 20 &&
        maxReviewsInput == 0 &&
        strategyInput == "taste"
    }

    // 判断是否有未保存的更改
    val hasUnsavedChanges = remember(
        stepsInput,
        relearningStepsInput,
        limitInput,
        leechThresholdInput,
        leechActionInput,
        retentionInput,
        batchSizeInput,
        maxReviewsInput,
        strategyInput,
        uiState
    ) {
        stepsInput.trim() != uiState.learningSteps.trim() ||
        relearningStepsInput.trim() != uiState.relearningSteps.trim() ||
        limitInput.toInt() != uiState.learnAheadLimit ||
        leechThresholdInput != uiState.leechThreshold ||
        leechActionInput != (if (uiState.leechAction == "bury_today") "bury_today" else "skip") ||
        (retentionInput * 100).toInt() != (uiState.targetRetention * 100).toInt() ||
        batchSizeInput != uiState.sessionBatchSize ||
        maxReviewsInput != uiState.maxDailyReviews ||
        strategyInput != uiState.backlogNewItemStrategy
    }

    // 拦截系统返回手势与按键
    BackHandler(enabled = hasUnsavedChanges) {
        showExitConfirmation = true
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val retentionColor = if (isDark) SystemColors.PurpleDark else SystemColors.Purple
    val learningStepColor = if (isDark) SystemColors.BlueDark else SystemColors.Blue
    val relearningStepColor = if (isDark) SystemColors.OrangeDark else SystemColors.Orange
    val leechColor = if (isDark) SystemColors.RedDark else SystemColors.Red
    val temporalColor = if (isDark) SystemColors.CyanDark else SystemColors.Cyan
    val backlogColor = if (isDark) SystemColors.GreenDark else SystemColors.Green

    val backgroundColor = MaterialTheme.colorScheme.background
    val backdrop = rememberLayerBackdrop()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // 保存逻辑封装
    val onSaveAndExit = {
        if (stepsInput.isNotBlank() && relearningStepsInput.isNotBlank()) {
            viewModel.onEvent(
                SettingsEvent.SaveAdvancedLearningSettings(
                    learningSteps = stepsInput.trim(),
                    relearningSteps = relearningStepsInput.trim(),
                    learnAheadLimit = limitInput.toInt(),
                    leechThreshold = leechThresholdInput,
                    leechAction = leechActionInput,
                    targetRetention = retentionInput,
                    sessionBatchSize = batchSizeInput,
                    maxDailyReviews = maxReviewsInput,
                    backlogNewItemStrategy = strategyInput
                )
            )
            onNavigateBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // 1. 底层页面滚动内容（被 backdrop 采样源录制，全屏贯穿至状态栏）
        Column(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(backgroundColor)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // 顶部弹性占位：未滑动时避开顶栏，向上滚动时平滑穿入顶栏遮罩与液态玻璃下方
            Spacer(modifier = Modifier.height(statusBarTop + 60.dp + 16.dp))

            // 1. 流体记忆视界 HUD 仿真卡片 (动态衰减曲面 + SloshGauge 负荷蓄水池)
            LiquidMemoryHud(
                targetRetention = retentionInput,
                accentColor = retentionColor
            )

            // 2. 目标保留率磁吸精密标尺 (Modern Fractional Picker - 锁定水平手势与微调按钮)
            RetentionPrecisionRuler(
                targetRetention = retentionInput,
                onRetentionChange = { retentionInput = it },
                accentColor = retentionColor
            )

            // 3. 初次学习阶梯时空管道 (Step Pipeline) — 探索蓝
            StepPipelineEditor(
                title = stringResource(R.string.settings_algorithm_title_new_step),
                subtitle = stringResource(R.string.settings_algorithm_label_new_step_subtitle),
                stepsString = stepsInput,
                onStepsChange = { stepsInput = it },
                accentColor = learningStepColor
            )

            // 4. 遗忘重学阶梯时空管道 (Relearning Steps) — 暖琥珀橙
            StepPipelineEditor(
                title = stringResource(R.string.settings_algorithm_title_relearn_step),
                subtitle = stringResource(R.string.settings_algorithm_label_relearn_step_subtitle),
                stepsString = relearningStepsInput,
                onStepsChange = { relearningStepsInput = it },
                accentColor = relearningStepColor
            )

            // 5. 积压排产与微会话控制 — 活力翠绿 (方案 2.4 核心落地)
            com.jian.nemo.feature.settings.components.BacklogControllerCard(
                sessionBatchSize = batchSizeInput,
                onBatchSizeChange = { batchSizeInput = it },
                maxDailyReviews = maxReviewsInput,
                onMaxReviewsChange = { maxReviewsInput = it },
                strategy = strategyInput,
                onStrategyChange = { strategyInput = it },
                accentColor = backlogColor
            )

            // 6. 水蛭防爆哨兵 (机械翻牌大号步进器 + 橡胶果冻分段器) — 守护玫瑰红
            LeechSentinelCard(
                leechThreshold = leechThresholdInput,
                onThresholdChange = { leechThresholdInput = it },
                leechAction = leechActionInput,
                onActionChange = { leechActionInput = it },
                accentColor = leechColor
            )

            // 7. 提前复习时间视界 — 极光薄荷青
            TemporalHorizonSection(
                limitMinutes = limitInput,
                onLimitChange = { limitInput = it },
                accentColor = temporalColor
            )

            // 底部预留悬浮操作岛和手势区安全高度
            Spacer(modifier = Modifier.height(navBarBottom + if (isEmbedded) 156.dp else 84.dp))
            }
        }

        // 2. 悬浮顶栏与液态玻璃按钮（带柔和垂直渐变保护遮罩，读取 backdrop）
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
                title = stringResource(R.string.settings_algorithm_title_header),
                onBack = {
                    if (hasUnsavedChanges) {
                        showExitConfirmation = true
                    } else {
                        onNavigateBack()
                    }
                },
                backgroundColor = Color.Transparent,
                backdrop = backdrop,
                backButtonSize = 48.dp,
                showBackButton = !isEmbedded,
                actions = {
                    // 右侧一键「恢复默认」流体玻璃按钮：仅当非默认配置时显示，严格采用 30/48 比例与环形 Replay 图标
                    AnimatedVisibility(
                        visible = !isDefaultSettings,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut()
                    ) {
                        FrostedLiquidGlassButton(
                            onClick = { showResetConfirmDialog = true },
                            backdrop = backdrop,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            isInteractive = true,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = com.jian.nemo.core.designsystem.R.drawable.ic_replay_wght700),
                                contentDescription = stringResource(R.string.settings_algorithm_btn_reset_desc),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            )
        }

        // 3. 底部流体悬浮操作岛 (有修改时以果冻弹簧滑出，应用按钮为全透明无底色液态玻璃)
        FloatingLiquidIsland(
            visible = hasUnsavedChanges,
            onApply = onSaveAndExit,
            backdrop = backdrop,
            accentColor = retentionColor,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottom + if (isEmbedded) 104.dp else 8.dp)
        )

        // 4. 恢复默认二次确认弹窗 (采用项目通用统一弹窗 NemoDialog)
        if (showResetConfirmDialog) {
            com.jian.nemo.core.ui.component.NemoDialog(
                onDismissRequest = { showResetConfirmDialog = false },
                title = stringResource(R.string.settings_algorithm_dialog_reset_title),
                confirmText = stringResource(R.string.settings_algorithm_dialog_btn_confirm_reset),
                dismissText = stringResource(R.string.settings_algorithm_dialog_btn_cancel),
                confirmButtonColor = retentionColor,
                onConfirm = {
                    stepsInput = "1 10"
                    relearningStepsInput = "1 10"
                    limitInput = 20f
                    leechThresholdInput = 5
                    leechActionInput = "skip"
                    retentionInput = 0.90f
                    batchSizeInput = 20
                    maxReviewsInput = 0
                    strategyInput = "taste"
                    showResetConfirmDialog = false
                },
                content = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_algorithm_dialog_reset_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedRectangle(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(stringResource(R.string.settings_adv_preset_learning_steps), style = MaterialTheme.typography.labelSmall)
                                Text(stringResource(R.string.settings_adv_preset_relearning_steps), style = MaterialTheme.typography.labelSmall)
                                Text(stringResource(R.string.settings_adv_preset_early_review_tolerance), style = MaterialTheme.typography.labelSmall)
                                Text(stringResource(R.string.settings_adv_preset_leech_threshold), style = MaterialTheme.typography.labelSmall)
                                Text(stringResource(R.string.settings_adv_preset_leech_action), style = MaterialTheme.typography.labelSmall)
                                Text(stringResource(R.string.settings_adv_preset_fsrs_target_retention), style = MaterialTheme.typography.labelSmall)
                                Text(stringResource(R.string.settings_adv_preset_micro_session_capacity), style = MaterialTheme.typography.labelSmall)
                                Text(stringResource(R.string.settings_adv_preset_daily_review_limit), style = MaterialTheme.typography.labelSmall)
                                Text(stringResource(R.string.settings_adv_preset_backlog_strategy), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            )
        }

        // 5. 未保存退出确认弹窗
        if (showExitConfirmation) {
            UnsavedChangesDialog(
                onSaveAndExit = onSaveAndExit,
                onDiscardChanges = onNavigateBack,
                onDismiss = { showExitConfirmation = false },
                accentColor = retentionColor
            )
        }
    }
}

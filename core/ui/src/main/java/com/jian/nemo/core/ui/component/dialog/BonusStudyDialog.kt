package com.jian.nemo.core.ui.component.dialog

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.UiPalette
import com.jian.nemo.core.ui.R
import com.jian.nemo.core.ui.component.surface.NemoSegmentedControl

/**
 * 今日加餐居中配置对话框 (BonusStudyDialog)
 *
 * 基于通用配置弹窗 [CommonConfigDialog] 构建，注入加餐专属的双模式滑动分段控制器。
 */
@Composable
fun BonusStudyDialog(
    onDismissRequest: () -> Unit,
    onConfirmBonus: (Int, BonusMode) -> Unit,
    modifier: Modifier = Modifier,
    initialQuantity: Int = 10,
    initialMode: BonusMode = BonusMode.ReviewBacklog
) {
    var selectedMode by remember(initialMode) { mutableStateOf(initialMode) }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val vibrator = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            context.getSystemService(Vibrator::class.java)
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun performHapticClick() {
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(15, 120))
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val presets = remember { listOf(10, 20, 30, 40, 50, 100) }
    val accentOrange = UiPalette.BonusOrange

    CommonConfigDialog(
        headerIcon = Icons.Rounded.Bolt,
        headerIconTint = accentOrange,
        headerIconBgColor = UiPalette.BonusWarmBgLight,
        headerIconBgColorDark = UiPalette.BonusWarmBgDark,
        title = stringResource(R.string.core_ui_bonus_dialog_title),
        subtitle = stringResource(R.string.core_ui_bonus_dialog_subtitle),
        initialValue = initialQuantity,
        min = 1,
        max = 200,
        step = 1,
        presets = presets,
        presetLabelFormatter = { preset ->
            context.getString(R.string.core_ui_bonus_dialog_preset_item_format, preset)
        },
        stepperAccentColor = Color.Unspecified,
        onDismissRequest = onDismissRequest,
        onConfirm = { quantity ->
            onConfirmBonus(quantity, selectedMode)
        },
        modifier = modifier,
        extraContent = {
            BonusModeSegmentedControl(
                selectedMode = selectedMode,
                isDark = isDark,
                accentColor = accentOrange,
                onSelectMode = { mode ->
                    if (selectedMode != mode) {
                        performHapticClick()
                        selectedMode = mode
                    }
                }
            )
        }
    )
}

@Composable
private fun BonusModeSegmentedControl(
    selectedMode: BonusMode,
    isDark: Boolean,
    accentColor: Color,
    onSelectMode: (BonusMode) -> Unit
) {
    val backlogLabel = stringResource(R.string.core_ui_bonus_dialog_mode_backlog)
    val newItemsLabel = stringResource(R.string.core_ui_bonus_dialog_mode_new)
    val items = remember(backlogLabel, newItemsLabel) {
        listOf(
            BonusMode.ReviewBacklog to backlogLabel,
            BonusMode.NewItems to newItemsLabel,
        )
    }
    NemoSegmentedControl(
        items = items,
        selected = selectedMode,
        onSelected = onSelectMode,
        modifier = Modifier.fillMaxWidth(),
        height = 44.dp,
    )
}

/**
 * 预设奖励学习弹窗单回调重载
 */
@Composable
fun BonusStudyDialog(
    onDismissRequest: () -> Unit,
    onConfirmBonus: (Int) -> Unit,
    modifier: Modifier = Modifier,
    initialQuantity: Int = 10
) {
    BonusStudyDialog(
        onDismissRequest = onDismissRequest,
        onConfirmBonus = { count, _ -> onConfirmBonus(count) },
        modifier = modifier,
        initialQuantity = initialQuantity
    )
}

@Preview(name = "BonusStudyDialog - Light", showBackground = true)
@Composable
private fun BonusStudyDialogLightPreview() {
    BonusStudyDialogPreviewContent(darkTheme = false)
}

@Preview(name = "BonusStudyDialog - Dark", showBackground = true)
@Composable
private fun BonusStudyDialogDarkPreview() {
    BonusStudyDialogPreviewContent(darkTheme = true)
}

@Composable
private fun BonusStudyDialogPreviewContent(darkTheme: Boolean) {
    NemoTheme(darkTheme = darkTheme) {
        val context = LocalContext.current
        var selectedMode by remember { mutableStateOf(BonusMode.ReviewBacklog) }
        var selectedValue by remember { mutableStateOf(10) }
        val presets = remember { listOf(10, 20, 30, 40, 50, 100) }
        val accentOrange = UiPalette.BonusOrange

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            CommonConfigDialogContent(
                headerIcon = Icons.Rounded.Bolt,
                headerIconTint = accentOrange,
                headerIconBgColor = UiPalette.BonusWarmBgLight,
                headerIconBgColorDark = UiPalette.BonusWarmBgDark,
                title = stringResource(R.string.core_ui_bonus_dialog_title),
                subtitle = stringResource(R.string.core_ui_bonus_dialog_subtitle),
                selectedValue = selectedValue,
                onValueChange = { selectedValue = it },
                min = 1,
                max = 200,
                step = 1,
                presets = presets,
                presetLabelFormatter = { preset ->
                    context.getString(R.string.core_ui_bonus_dialog_preset_item_format, preset)
                },
                stepperAccentColor = Color.Unspecified,
                extraContent = {
                    BonusModeSegmentedControl(
                        selectedMode = selectedMode,
                        isDark = darkTheme,
                        accentColor = accentOrange,
                        onSelectMode = { selectedMode = it }
                    )
                },
                isDark = darkTheme,
                onHapticClick = {},
                onDismissRequest = {},
                onConfirm = {}
            )
        }
    }
}

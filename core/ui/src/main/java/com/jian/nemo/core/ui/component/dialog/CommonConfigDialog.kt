package com.jian.nemo.core.ui.component.dialog

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.jian.nemo.core.designsystem.theme.UiPalette
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.jian.nemo.core.ui.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jian.nemo.core.designsystem.component.PremiumStepper

/**
 * 项目通用参数配置对话框 (CommonConfigDialog)
 * 100% 提取并标准化“今日加餐”高质感美学设计，供全 App 设置与配置弹窗通用调用。
 */
@Composable
fun CommonConfigDialog(
    headerIcon: ImageVector,
    headerIconTint: Color,
    headerIconBgColor: Color = headerIconTint.copy(alpha = 0.12f),
    headerIconBgColorDark: Color = headerIconTint.copy(alpha = 0.22f),
    title: String,
    subtitle: String,
    initialValue: Int,
    min: Int = 1,
    max: Int = 200,
    step: Int = 1,
    presets: List<Int>,
    presetLabelFormatter: (Int) -> String = { "$it" },
    confirmText: String = stringResource(R.string.core_ui_dialog_btn_confirm),
    confirmButtonColor: Color = headerIconTint,
    stepperAccentColor: Color = headerIconTint,
    extraContent: (@Composable () -> Unit)? = null,
    onDismissRequest: () -> Unit,
    onConfirm: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedValue by remember(initialValue) { mutableIntStateOf(initialValue) }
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

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        NemoWindowBlurBehind()

        CommonConfigDialogContent(
            headerIcon = headerIcon,
            headerIconTint = headerIconTint,
            headerIconBgColor = headerIconBgColor,
            headerIconBgColorDark = headerIconBgColorDark,
            title = title,
            subtitle = subtitle,
            selectedValue = selectedValue,
            onValueChange = { selectedValue = it },
            min = min,
            max = max,
            step = step,
            presets = presets,
            presetLabelFormatter = presetLabelFormatter,
            stepperAccentColor = stepperAccentColor,
            extraContent = extraContent,
            isDark = isDark,
            onHapticClick = ::performHapticClick,
            onDismissRequest = onDismissRequest,
            onConfirm = { onConfirm(selectedValue) },
            modifier = modifier
        )
    }
}

@Composable
internal fun CommonConfigDialogContent(
    headerIcon: ImageVector,
    headerIconTint: Color,
    headerIconBgColor: Color,
    headerIconBgColorDark: Color,
    title: String,
    subtitle: String,
    selectedValue: Int,
    onValueChange: (Int) -> Unit,
    min: Int,
    max: Int,
    step: Int,
    presets: List<Int>,
    presetLabelFormatter: (Int) -> String,
    stepperAccentColor: Color,
    extraContent: (@Composable () -> Unit)?,
    isDark: Boolean,
    onHapticClick: () -> Unit,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
        Surface(
            modifier = modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = RoundedRectangle(32.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            ),
            shadowElevation = 0.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                // 居中核心布局
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 居中 54.dp Header Icon 气泡
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedRectangle(18.dp))
                            .background(if (isDark) headerIconBgColorDark else headerIconBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = null,
                            tint = headerIconTint,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 主大标题
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // 柔和副标题
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )

                    if (extraContent != null) {
                        Spacer(modifier = Modifier.height(20.dp))
                        extraContent()
                        Spacer(modifier = Modifier.height(20.dp))
                    } else {
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    // 3. 中间 PremiumStepper 巨幅加减器 (保持分位独立滚轮与手写输入)
                    PremiumStepper(
                        value = selectedValue,
                        onValueChange = onValueChange,
                        min = min,
                        max = max,
                        step = step,
                        accentColor = stepperAccentColor
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // 4. 全胶囊 Choice Chips (2 行排列)
                    val rows = presets.chunked(3)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rows.forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowPresets.forEach { preset ->
                                    val isSelected = selectedValue == preset
                                    val chipBgColor by animateColorAsState(
                                        targetValue = if (isSelected) {
                                            if (isDark) Color.White else UiPalette.DialogBlackText
                                        } else {
                                            if (isDark) UiPalette.DialogDarkActiveBg else Color.Transparent
                                        },
                                        label = "ChipBgColor"
                                    )
                                    val chipTextColor by animateColorAsState(
                                        targetValue = if (isSelected) {
                                            if (isDark) Color.Black else Color.White
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        label = "ChipTextColor"
                                    )
                                    val chipBorderColor = if (isSelected) {
                                        Color.Transparent
                                    } else {
                                        if (isDark) UiPalette.DialogDarkBorder else UiPalette.DialogLightBorder
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .border(BorderStroke(1.dp, chipBorderColor), CircleShape)
                                            .clip(CircleShape)
                                            .background(chipBgColor)
                                            .clickable {
                                                onHapticClick()
                                                onValueChange(preset)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = presetLabelFormatter(preset),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = chipTextColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 5. 底部「关闭」与「确认」并排操作按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                onHapticClick()
                                onDismissRequest()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) UiPalette.DialogCloseBgDark else UiPalette.DialogCloseBgLight,
                                contentColor = if (isDark) UiPalette.DialogCloseTextDark else UiPalette.DialogCloseTextLight
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.core_common_btn_close),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            )
                        }

                        Button(
                            onClick = {
                                onHapticClick()
                                onConfirm()
                                onDismissRequest()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) UiPalette.DialogConfirmGreenDark else UiPalette.DialogConfirmGreenLight,
                                contentColor = UiPalette.PureWhite
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.core_ui_bonus_dialog_btn_confirm),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            )
                        }
                    }
                }
            }
        }
}

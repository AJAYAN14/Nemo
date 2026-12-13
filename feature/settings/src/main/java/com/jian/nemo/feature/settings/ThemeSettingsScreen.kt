package com.jian.nemo.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.ui.animation.rememberIsTransitionSettled
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.jian.nemo.core.ui.animation.LocalThemeRevealController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.common.TopProgressiveBlurContainer
import com.jian.nemo.core.ui.component.common.NemoRoundCheckbox
import com.jian.nemo.core.ui.component.liquid.LiquidToggle
import com.jian.nemo.core.ui.component.NemoDialog
import com.jian.nemo.core.designsystem.theme.*
import com.jian.nemo.feature.settings.R
import java.time.LocalTime
import com.jian.nemo.core.designsystem.theme.NemoIndigo
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.domain.repository.AppIconStyle
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import com.jian.nemo.core.designsystem.R as DesignR
import com.jian.nemo.feature.settings.components.LocalSettingIconStyle
import com.jian.nemo.feature.settings.components.PremiumCard
import com.jian.nemo.feature.settings.components.SettingsSectionTitle
import com.jian.nemo.feature.settings.components.SquircleSettingItem
import com.jian.nemo.feature.settings.components.ThemeTimePickerDialog

import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    isEmbedded: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsState()

    val backdrop = rememberLayerBackdrop()
    val isTransitionSettled = rememberIsTransitionSettled()
    val activeBackdrop = if (isTransitionSettled) backdrop else null
    val revealController = LocalThemeRevealController.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val backgroundColor = MaterialTheme.colorScheme.background

    // 计算实际生效的深浅色与自动模式状态
    val isSystemInDark = isSystemInDarkTheme()
    val isAuto = uiState.darkMode == DarkModeOption.AUTO
    val isEffectiveDark = when (uiState.darkMode) {
        DarkModeOption.LIGHT -> false
        DarkModeOption.DARK -> true
        DarkModeOption.AUTO -> {
            if (uiState.darkModeStrategy == DarkModeStrategy.FOLLOW_SYSTEM) {
                isSystemInDark
            } else {
                isWithinScheduledDarkWindow(
                    startTime = uiState.darkModeStartTime,
                    endTime = uiState.darkModeEndTime,
                    fallback = isSystemInDark
                )
            }
        }
    }

    // 弹窗状态
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showThemeColorDialog by remember { mutableStateOf(false) }
    var showIconStyleDialog by remember { mutableStateOf(false) }
    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var pendingAppIconStyle by remember { mutableStateOf<AppIconStyle?>(null) }

    CompositionLocalProvider(LocalSettingIconStyle provides uiState.settingIconStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            // 1. 底层滚动内容（转场稳定后挂载 backdrop 采样源，按需懒加载各分组卡片）
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isTransitionSettled) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(backgroundColor),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusBarTop + 60.dp + 16.dp,
                    bottom = navBarBottom + if (isEmbedded) 104.dp else 24.dp
                ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item(key = "display_mode") {
                Column(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                ) {
                Spacer(modifier = Modifier.height(16.dp))

                SettingsSectionTitle(
                    text = stringResource(R.string.settings_theme_title_display_mode),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                PremiumCard {
                    Column {
                        ThemeSelectionGrid(
                            selectedMode = if (isAuto) {
                                if (isEffectiveDark) DarkModeOption.DARK else DarkModeOption.LIGHT
                            } else {
                                uiState.darkMode
                            },
                            onModeSelected = { mode, origin ->
                                val targetIsDark = (mode == DarkModeOption.DARK)
                                if (targetIsDark != isEffectiveDark && revealController != null) {
                                    revealController.triggerReveal(origin) {
                                        viewModel.onEvent(SettingsEvent.SetDarkMode(mode))
                                    }
                                } else {
                                    viewModel.onEvent(SettingsEvent.SetDarkMode(mode))
                                }
                            }
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                            thickness = 0.5.dp
                        )

                        var autoRowCenter by remember { mutableStateOf<Offset?>(null) }
                        var autoToggleCenter by remember { mutableStateOf<Offset?>(null) }
                        val autoWillBeDark = if (uiState.darkModeStrategy == DarkModeStrategy.FOLLOW_SYSTEM) {
                            isSystemInDark
                        } else {
                            isWithinScheduledDarkWindow(
                                startTime = uiState.darkModeStartTime,
                                endTime = uiState.darkModeEndTime,
                                fallback = isSystemInDark
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    autoRowCenter = Offset(
                                        x = pos.x + coords.size.width / 2f,
                                        y = pos.y + coords.size.height / 2f
                                    )
                                }
                                .clickable {
                                    val nextAuto = !isAuto
                                    if (nextAuto) {
                                        if (autoWillBeDark != isEffectiveDark && revealController != null) {
                                            revealController.triggerReveal(autoToggleCenter ?: autoRowCenter) {
                                                viewModel.onEvent(SettingsEvent.SetDarkMode(DarkModeOption.AUTO))
                                            }
                                        } else {
                                            viewModel.onEvent(SettingsEvent.SetDarkMode(DarkModeOption.AUTO))
                                        }
                                    } else {
                                        viewModel.onEvent(
                                            SettingsEvent.SetDarkMode(
                                                if (isEffectiveDark) DarkModeOption.DARK else DarkModeOption.LIGHT
                                            )
                                        )
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_theme_label_auto),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_theme_desc_auto_switch),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    autoToggleCenter = Offset(
                                        x = pos.x + coords.size.width / 2f,
                                        y = pos.y + coords.size.height / 2f
                                    )
                                }
                            ) {
                                LiquidToggle(
                                    checked = isAuto,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            if (autoWillBeDark != isEffectiveDark && revealController != null) {
                                                revealController.triggerReveal(autoToggleCenter ?: autoRowCenter) {
                                                    viewModel.onEvent(SettingsEvent.SetDarkMode(DarkModeOption.AUTO))
                                                }
                                            } else {
                                                viewModel.onEvent(SettingsEvent.SetDarkMode(DarkModeOption.AUTO))
                                            }
                                        } else {
                                            viewModel.onEvent(
                                                SettingsEvent.SetDarkMode(
                                                    if (isEffectiveDark) DarkModeOption.DARK else DarkModeOption.LIGHT
                                                )
                                            )
                                        }
                                    },
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = uiState.darkMode == DarkModeOption.AUTO,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(20.dp))
                        SettingsSectionTitle(
                            text = stringResource(R.string.settings_theme_title_auto_switch_mode),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        PremiumCard {
                            StrategyOptionItem(
                                title = stringResource(R.string.settings_theme_title_follow_system),
                                subtitle = stringResource(R.string.settings_theme_subtitle_follow_system),
                                isSelected = uiState.darkModeStrategy == DarkModeStrategy.FOLLOW_SYSTEM,
                                onClick = { origin ->
                                    if (isAuto && isSystemInDark != isEffectiveDark && revealController != null) {
                                        revealController.triggerReveal(origin) {
                                            viewModel.onEvent(SettingsEvent.SetDarkModeStrategy(DarkModeStrategy.FOLLOW_SYSTEM))
                                        }
                                    } else {
                                        viewModel.onEvent(SettingsEvent.SetDarkModeStrategy(DarkModeStrategy.FOLLOW_SYSTEM))
                                    }
                                }
                            )
                            StrategyOptionItem(
                                title = stringResource(R.string.settings_theme_title_scheduled),
                                subtitle = stringResource(R.string.settings_theme_subtitle_scheduled),
                                isSelected = uiState.darkModeStrategy == DarkModeStrategy.SCHEDULED,
                                showDivider = false,
                                onClick = { origin ->
                                    val scheduledWillBeDark = isWithinScheduledDarkWindow(
                                        startTime = uiState.darkModeStartTime,
                                        endTime = uiState.darkModeEndTime,
                                        fallback = isSystemInDark
                                    )
                                    if (isAuto && scheduledWillBeDark != isEffectiveDark && revealController != null) {
                                        revealController.triggerReveal(origin) {
                                            viewModel.onEvent(SettingsEvent.SetDarkModeStrategy(DarkModeStrategy.SCHEDULED))
                                        }
                                    } else {
                                        viewModel.onEvent(SettingsEvent.SetDarkModeStrategy(DarkModeStrategy.SCHEDULED))
                                    }
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = isAuto && uiState.darkModeStrategy == DarkModeStrategy.SCHEDULED,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(20.dp))
                                SettingsSectionTitle(
                                    text = stringResource(R.string.settings_theme_section_scheduled_time),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                                PremiumCard {
                                    SquircleSettingItem(
                                        icon = Icons.Rounded.DarkMode,
                                        iconColor = NemoIndigo,
                                        title = stringResource(R.string.settings_theme_title_dark_mode_start),
                                        subtitle = uiState.darkModeStartTime,
                                        onClick = { showStartTimePicker = true },
                                        trailing = {
                                            Text(
                                                text = uiState.darkModeStartTime,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    )
                                    SquircleSettingItem(
                                        icon = Icons.Rounded.LightMode,
                                        iconColor = NemoWarning,
                                        title = stringResource(R.string.settings_theme_title_dark_mode_end),
                                        subtitle = uiState.darkModeEndTime,
                                        showDivider = false,
                                        onClick = { showEndTimePicker = true },
                                        trailing = {
                                            Text(
                                                text = uiState.darkModeEndTime,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                }
                }

                item(key = "customization") {
                Column(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                ) {
                SettingsSectionTitle(
                    text = stringResource(R.string.settings_section_title_customization),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                PremiumCard {
                    SquircleSettingItem(
                        icon = Icons.Rounded.Palette,
                        iconColor = NemoPink,
                        title = stringResource(R.string.settings_theme_title_color_palette),
                        subtitle = stringResource(R.string.settings_theme_subtitle_color_palette),
                        onClick = { showThemeColorDialog = true },
                        showDivider = true
                    )
                    SquircleSettingItem(
                        icon = Icons.Rounded.Category,
                        iconColor = NemoIndigo,
                        title = stringResource(R.string.settings_theme_title_icon_style),
                        subtitle = when (uiState.settingIconStyle) {
                            SettingIconStyle.SOFT_TRANSLUCENT -> stringResource(R.string.settings_theme_icon_style_soft_translucent)
                            SettingIconStyle.VIBRANT_SOLID -> stringResource(R.string.settings_theme_icon_style_vibrant_solid)
                        },
                        onClick = { showIconStyleDialog = true },
                        showDivider = false
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
                }
                }

                item(key = "app_icon") {
                Column(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                ) {
                SettingsSectionTitle(
                    text = stringResource(R.string.settings_theme_section_app_icon),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                PremiumCard {
                    AppIconSelectionGrid(
                        selectedStyle = uiState.appIconStyle,
                        onStyleSelected = { style ->
                            if (uiState.appIconStyle != style) {
                                pendingAppIconStyle = style
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
                }
                }
            }

        // 2. 悬浮顶栏与液态玻璃按钮（顶部渐进模糊背景，转场稳定后读取 backdrop）
        TopProgressiveBlurContainer(
            backdrop = activeBackdrop,
            backgroundColor = backgroundColor,
            bottomPadding = 8.dp,
        ) {
            CommonHeader(
                title = stringResource(R.string.settings_theme_title_screen),
                onBack = onBack,
                backgroundColor = Color.Transparent,
                backdrop = activeBackdrop,
                backButtonSize = 48.dp,
                showBackButton = !isEmbedded
            )
        }

        // 3. 通用顶部通知
        NemoSnackbar(
            visible = snackbarVisible,
            message = snackbarMessage,
            type = NemoSnackbarType.SUCCESS,
            autoDismissMs = 2000L,
            onDismiss = { snackbarVisible = false },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = statusBarTop + 8.dp)
        )
    }
}

    if (showIconStyleDialog) {
        IconStyleSelectionDialog(
            currentStyle = uiState.settingIconStyle,
            onDismiss = { showIconStyleDialog = false },
            onStyleSelect = { style ->
                viewModel.onEvent(SettingsEvent.SetSettingIconStyle(style))
                showIconStyleDialog = false
            }
        )
    }

    if (pendingAppIconStyle != null) {
        val targetStyle = pendingAppIconStyle!!
        NemoDialog(
            onDismissRequest = { pendingAppIconStyle = null },
            title = stringResource(R.string.settings_theme_dialog_title_change_app_icon),
            confirmText = stringResource(R.string.settings_theme_btn_confirm_change),
            dismissText = stringResource(R.string.settings_btn_cancel),
            onConfirm = {
                pendingAppIconStyle = null
                viewModel.onEvent(SettingsEvent.SetAppIconStyle(targetStyle))
            },
            content = {
                Text(
                    text = stringResource(R.string.settings_theme_dialog_msg_change_app_icon),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp
                )
            }
        )
    }

    if (showThemeColorDialog) {
        com.jian.nemo.feature.settings.components.ThemeColorDialog(
            currentColor = uiState.themeColor,
            onDismiss = { showThemeColorDialog = false },
            onColorSelect = { color ->
                // 默认主题蓝传 null 以恢复默认
                val defaultBlue = SystemColors.Blue.value
                val colorArgb = if (color.value == defaultBlue) null else color.value.toLong()
                viewModel.onEvent(SettingsEvent.SetThemeColor(colorArgb))
                showThemeColorDialog = false
            }
        )
    }

    if (showStartTimePicker) {
        ThemeTimePickerDialog(
            isStartTime = true,
            initialTime = uiState.darkModeStartTime,
            onDismiss = { showStartTimePicker = false },
            onTimeSelected = { time ->
                showStartTimePicker = false
                val targetWillBeDark = isWithinScheduledDarkWindow(
                    startTime = time,
                    endTime = uiState.darkModeEndTime,
                    fallback = isSystemInDark
                )
                if (isAuto && uiState.darkModeStrategy == DarkModeStrategy.SCHEDULED &&
                    targetWillBeDark != isEffectiveDark && revealController != null
                ) {
                    revealController.triggerReveal(null) {
                        viewModel.onEvent(SettingsEvent.SetDarkModeStartTime(time))
                    }
                } else {
                    viewModel.onEvent(SettingsEvent.SetDarkModeStartTime(time))
                }
            }
        )
    }

    if (showEndTimePicker) {
        ThemeTimePickerDialog(
            isStartTime = false,
            initialTime = uiState.darkModeEndTime,
            onDismiss = { showEndTimePicker = false },
            onTimeSelected = { time ->
                showEndTimePicker = false
                val targetWillBeDark = isWithinScheduledDarkWindow(
                    startTime = uiState.darkModeStartTime,
                    endTime = time,
                    fallback = isSystemInDark
                )
                if (isAuto && uiState.darkModeStrategy == DarkModeStrategy.SCHEDULED &&
                    targetWillBeDark != isEffectiveDark && revealController != null
                ) {
                    revealController.triggerReveal(null) {
                        viewModel.onEvent(SettingsEvent.SetDarkModeEndTime(time))
                    }
                } else {
                    viewModel.onEvent(SettingsEvent.SetDarkModeEndTime(time))
                }
            }
        )
    }
}

private fun isWithinScheduledDarkWindow(
    startTime: String,
    endTime: String,
    fallback: Boolean
): Boolean {
    return try {
        val now = LocalTime.now()
        val start = LocalTime.parse(startTime)
        val end = LocalTime.parse(endTime)
        if (start.isBefore(end)) {
            !now.isBefore(start) && now.isBefore(end)
        } else {
            !now.isBefore(start) || now.isBefore(end)
        }
    } catch (_: Exception) {
        fallback
    }
}

@Composable
private fun ThemeSelectionGrid(
    selectedMode: DarkModeOption,
    onModeSelected: (DarkModeOption, Offset?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ThemeOption(
            mode = DarkModeOption.LIGHT,
            label = stringResource(R.string.settings_theme_label_light),
            isSelected = selectedMode == DarkModeOption.LIGHT,
            onClick = { origin -> onModeSelected(DarkModeOption.LIGHT, origin) }
        )
        ThemeOption(
            mode = DarkModeOption.DARK,
            label = stringResource(R.string.settings_theme_label_dark),
            isSelected = selectedMode == DarkModeOption.DARK,
            onClick = { origin -> onModeSelected(DarkModeOption.DARK, origin) }
        )
    }
}

@Composable
private fun ThemeOption(
    mode: DarkModeOption,
    label: String,
    isSelected: Boolean,
    onClick: (Offset?) -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = MaterialTheme.colorScheme.primary
    var centerOffset by remember { mutableStateOf<Offset?>(null) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "theme_option_press_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                centerOffset = Offset(
                    x = pos.x + coords.size.width / 2f,
                    y = pos.y + coords.size.height / 2f
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick(centerOffset) }
            .padding(4.dp)
    ) {
        DeviceMockup(
            mode = mode,
            isSelected = isSelected,
            interactionSource = interactionSource,
            pressScale = pressScale
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DeviceMockup(
    mode: DarkModeOption,
    isSelected: Boolean,
    interactionSource: MutableInteractionSource,
    pressScale: Float = 1f
) {
    val isDark = mode == DarkModeOption.DARK
    val accentColor = MaterialTheme.colorScheme.primary
    val deviceBg = if (isDark) ThemePreviewDeviceBgDark else ThemePreviewDeviceBgLight
    val deviceBorder = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.15f)
    val islandColor = if (isDark) Color.Black else ThemePreviewIslandLight
    val navBarColor = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.20f)
    val cardColor = if (isDark) ThemePreviewCardDark else Color.White
    val cardTitleColor = if (isDark) Color.White.copy(alpha = 0.40f) else Color.Black.copy(alpha = 0.35f)
    val cardSubtitleColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.15f)
    val listRowColor = if (isDark) ThemePreviewRowDark else Color.White.copy(alpha = 0.80f)
    val tabInactiveColor = if (isDark) Color.White.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.25f)
    val homeIndicatorColor = if (isDark) Color.White.copy(alpha = 0.50f) else Color.Black.copy(alpha = 0.40f)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.30f else 0.06f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 96.dp, height = 188.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
    ) {
        // 外部选中轮廓
        Box(
            modifier = Modifier
                .size(width = 96.dp, height = 188.dp)
                .border(
                    width = 2.5.dp,
                    color = if (isSelected) accentColor else Color.Transparent,
                    shape = RoundedRectangle(24.dp)
                )
        )

        // 手机本体
        Box(
            modifier = Modifier
                .size(width = 88.dp, height = 180.dp)
                .clip(RoundedRectangle(20.dp))
                .background(deviceBg)
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(
                        bounded = true,
                        color = if (isDark) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.12f)
                    )
                )
                .border(
                    width = 1.5.dp,
                    color = deviceBorder,
                    shape = RoundedRectangle(20.dp)
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(5.dp))

                // 顶部胶囊
                Box(
                    modifier = Modifier
                        .size(width = 28.dp, height = 7.5.dp)
                        .clip(CircleShape)
                        .background(islandColor)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 模拟导航栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 5.dp)
                            .clip(RoundedRectangle(3.dp))
                            .background(navBarColor)
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.8f))
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 主预览卡片
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(44.dp)
                        .shadow(
                            elevation = if (isDark) 3.dp else 1.5.dp,
                            shape = RoundedRectangle(8.dp),
                            ambientColor = shadowColor,
                            spotColor = shadowColor
                        )
                        .clip(RoundedRectangle(8.dp))
                        .background(cardColor)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = 26.dp, height = 4.dp)
                                    .clip(RoundedRectangle(2.dp))
                                    .background(cardTitleColor)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 3.dp)
                                .clip(RoundedRectangle(2.dp))
                                .background(cardSubtitleColor)
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 22.dp, height = 3.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.7f))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 两条列表行占位
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    repeat(2) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedRectangle(6.dp))
                                .background(listRowColor)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // 底部 Tab 指示点
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(tabInactiveColor)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 底部 Home Indicator
                Box(
                    modifier = Modifier
                        .size(width = 32.dp, height = 2.5.dp)
                        .clip(CircleShape)
                        .background(homeIndicatorColor)
                )

                Spacer(modifier = Modifier.height(5.dp))
            }
        }
    }
}

@Composable
private fun StrategyOptionItem(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    showDivider: Boolean = true,
    onClick: (Offset?) -> Unit
) {
    var itemCenter by remember { mutableStateOf<Offset?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                itemCenter = Offset(
                    x = pos.x + coords.size.width / 2f,
                    y = pos.y + coords.size.height / 2f
                )
            }
            .clickable { onClick(itemCenter) }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        NemoRoundCheckbox(
            checked = isSelected,
            size = 20.dp,
            checkSize = 13.dp
        )
    }
    if (showDivider) {
        HorizontalDivider(
            modifier = Modifier.padding(start = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
            thickness = 0.5.dp
        )
    }
}


@Composable
private fun IconStyleSelectionDialog(
    currentStyle: SettingIconStyle,
    onDismiss: () -> Unit,
    onStyleSelect: (SettingIconStyle) -> Unit
) {
    var selectedStyle by remember { mutableStateOf(currentStyle) }

    NemoDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_theme_dialog_title_select_icon_style),
        confirmText = stringResource(R.string.settings_btn_confirm),
        dismissText = stringResource(R.string.settings_btn_cancel),
        onConfirm = { onStyleSelect(selectedStyle) },
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconStyleOptionRow(
                    title = stringResource(R.string.settings_theme_icon_style_vibrant_solid_short),
                    description = stringResource(R.string.settings_theme_icon_style_desc_vibrant_solid),
                    isSelected = selectedStyle == SettingIconStyle.VIBRANT_SOLID,
                    onClick = { selectedStyle = SettingIconStyle.VIBRANT_SOLID }
                )
                IconStyleOptionRow(
                    title = stringResource(R.string.settings_theme_icon_style_soft_translucent_short),
                    description = stringResource(R.string.settings_theme_icon_style_desc_soft_translucent),
                    isSelected = selectedStyle == SettingIconStyle.SOFT_TRANSLUCENT,
                    onClick = { selectedStyle = SettingIconStyle.SOFT_TRANSLUCENT }
                )
            }
        }
    )
}

@Composable
private fun IconStyleOptionRow(
    title: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedRectangle(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        NemoRoundCheckbox(
            checked = isSelected,
            size = 20.dp,
            checkSize = 13.dp
        )
    }
}

@Preview(name = "StrategyOptionItem Preview", showBackground = true)
@Composable
private fun StrategyOptionItemPreview() {
    MaterialTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            StrategyOptionItem(
                title = stringResource(R.string.settings_theme_strategy_system_title),
                subtitle = stringResource(R.string.settings_theme_strategy_system_subtitle),
                isSelected = true,
                onClick = {}
            )
            StrategyOptionItem(
                title = stringResource(R.string.settings_theme_strategy_schedule_title),
                subtitle = stringResource(R.string.settings_theme_strategy_schedule_subtitle),
                isSelected = false,
                onClick = {}
            )
        }
    }
}

@Preview(name = "StrategyOptionItem Preview - Dark Mode", showBackground = true)
@Composable
private fun StrategyOptionItemDarkPreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface {
            Column(modifier = Modifier.padding(16.dp)) {
                StrategyOptionItem(
                    title = stringResource(R.string.settings_theme_strategy_system_title),
                    subtitle = stringResource(R.string.settings_theme_strategy_system_subtitle),
                    isSelected = true,
                    onClick = {}
                )
                StrategyOptionItem(
                    title = stringResource(R.string.settings_theme_strategy_schedule_title),
                    subtitle = stringResource(R.string.settings_theme_strategy_schedule_subtitle),
                    isSelected = false,
                    onClick = {}
                )
            }
        }
    }
}

@Preview(name = "IconStyleOptionRow Preview", showBackground = true)
@Composable
private fun IconStyleOptionRowPreview() {
    MaterialTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            IconStyleOptionRow(
                title = stringResource(R.string.settings_theme_icon_style_vibrant_solid_short),
                description = stringResource(R.string.settings_theme_icon_style_vibrant_solid_desc),
                isSelected = true,
                onClick = {}
            )
            Spacer(modifier = Modifier.height(8.dp))
            IconStyleOptionRow(
                title = stringResource(R.string.settings_theme_icon_style_soft_translucent_short),
                description = stringResource(R.string.settings_theme_icon_style_soft_translucent_desc),
                isSelected = false,
                onClick = {}
            )
        }
    }
}

@Preview(name = "IconStyleOptionRow Preview - Dark Mode", showBackground = true)
@Composable
private fun IconStyleOptionRowDarkPreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface {
            Column(modifier = Modifier.padding(16.dp)) {
                IconStyleOptionRow(
                    title = stringResource(R.string.settings_theme_icon_style_vibrant_solid_short),
                    description = stringResource(R.string.settings_theme_icon_style_vibrant_solid_desc),
                    isSelected = true,
                    onClick = {}
                )
                Spacer(modifier = Modifier.height(8.dp))
                IconStyleOptionRow(
                    title = stringResource(R.string.settings_theme_icon_style_soft_translucent_short),
                    description = stringResource(R.string.settings_theme_icon_style_soft_translucent_desc),
                    isSelected = false,
                    onClick = {}
                )
            }
        }
    }
}

@Preview(name = "ThemeSelectionCard Preview - Light", showBackground = true)
@Composable
private fun ThemeSelectionCardLightPreview() {
    MaterialTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            PremiumCard {
                Column {
                    ThemeSelectionGrid(
                        selectedMode = DarkModeOption.LIGHT,
                        onModeSelected = { _, _ -> }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                        thickness = 0.5.dp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_theme_label_auto),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.settings_theme_desc_auto_switch),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        LiquidToggle(
                            checked = true,
                            onCheckedChange = {},
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconSelectionGrid(
    selectedStyle: AppIconStyle,
    onStyleSelected: (AppIconStyle) -> Unit
) {
    val icons = remember {
        listOf(
            AppIconOptionData(AppIconStyle.DEFAULT, DesignR.drawable.ic_launcher_preview_white),
            AppIconOptionData(AppIconStyle.BLUE, DesignR.drawable.ic_launcher_preview_blue),
            AppIconOptionData(AppIconStyle.RED, DesignR.drawable.ic_launcher_preview_red),
            AppIconOptionData(AppIconStyle.SKY, DesignR.drawable.ic_launcher_preview_sky),
            AppIconOptionData(AppIconStyle.PURPLE, DesignR.drawable.ic_launcher_preview_purple)
        )
    }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(icons, key = { it.style }) { item ->
            AppIconOption(
                drawableRes = item.drawableRes,
                isSelected = selectedStyle == item.style,
                imageScale = 1.0f,
                onClick = { onStyleSelected(item.style) }
            )
        }
    }
}

private data class AppIconOptionData(
    val style: AppIconStyle,
    @androidx.annotation.DrawableRes val drawableRes: Int
)

@Composable
private fun AppIconOption(
    @androidx.annotation.DrawableRes drawableRes: Int,
    isSelected: Boolean,
    imageScale: Float = 1.0f,
    onClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary

    // 整个图标选择项：高度紧凑轻薄，无多余灰色大盒子
    Box(
        modifier = Modifier
            .clickable(
                onClick = onClick,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            )
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        // 贴合图标外缘的紧凑选中高亮环
        Box(
            modifier = Modifier
                .size(72.dp)
                .border(
                    width = if (isSelected) 2.5.dp else 0.dp,
                    color = if (isSelected) primaryColor else Color.Transparent,
                    shape = RoundedRectangle(19.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            // 图标容器：64dp 尺寸，按指定缩放比例渲染
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedRectangle(16.dp))
                    .background(Color.White)
                    .border(
                        width = 0.5.dp,
                        color = Color.Black.copy(alpha = 0.08f),
                        shape = RoundedRectangle(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                val iconBitmap = ImageBitmap.imageResource(id = drawableRes)
                val iconPainter = remember(iconBitmap) {
                    BitmapPainter(image = iconBitmap, filterQuality = FilterQuality.High)
                }
                Image(
                    painter = iconPainter,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = imageScale, scaleY = imageScale)
                )
            }
        }

        // 选中时在右上角精致呈现的对勾微标
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(19.dp)
                    .clip(RoundedRectangle(10.dp))
                    .background(primaryColor)
                    .border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedRectangle(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}



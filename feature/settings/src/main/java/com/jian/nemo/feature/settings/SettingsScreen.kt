package com.jian.nemo.feature.settings

import com.jian.nemo.core.designsystem.theme.screenBackground

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.vector.ImageVector
import com.jian.nemo.feature.settings.R
import com.jian.nemo.core.designsystem.R as DesignR
import com.jian.nemo.core.designsystem.theme.*
import com.jian.nemo.core.ui.component.AvatarImage
import com.jian.nemo.core.ui.component.NemoDialog
import com.jian.nemo.core.ui.component.liquid.LiquidToggle
import com.jian.nemo.core.ui.component.common.NemoNativeLiquidCapsuleMenuTrigger
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import com.jian.nemo.core.ui.component.liquid.menu.records.GlassMenuItemRecord
import com.jian.nemo.feature.settings.components.*
import java.text.SimpleDateFormat
import java.util.*

private enum class SettingsDetailDestination {
    ACCOUNT,
    CLOUD_BACKUP_HISTORY,
    THEME,
    LEARNING_DISPLAY,
    ADVANCED_LEARNING,
    AI_SETTINGS,
    TTS_SETTINGS,
    STORAGE_MANAGEMENT,
    LIQUID_LAB,
    CORNER_LAB,
    ABOUT
}

/**
 * 设置界面 (V2 Clean & Visual)
 *
 * 采用 Premium Card + List 布局，配合 Squircle 图标
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToTtsSettings: () -> Unit,
    onNavigateToLearningDisplay: () -> Unit = {},
    onNavigateToAdvancedLearning: () -> Unit,
    onNavigateToThemeSettings: () -> Unit,
    onNavigateToAiSettings: () -> Unit,
    onNavigateToCloudBackupHistory: () -> Unit,
    onNavigateToLiquidLab: () -> Unit,
    onNavigateToCornerLab: () -> Unit,
    onNavigateToStorageManagement: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onCheckUpdate: () -> Unit,
    accountDetailContent: (@Composable () -> Unit)? = null,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // 获取真实登录状态
    val currentUser = uiState.user
    val isLoggedIn = uiState.isLoggedIn
    val avatarPath: String? = uiState.avatarPath

    // 对话框状态
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showRandomNewContentConfirmDialog by remember { mutableStateOf(false) }

    var isResetting by remember { mutableStateOf(false) }
    var resetErrorMessage by remember { mutableStateOf<String?>(null) }
    var isExportCompressed by remember { mutableStateOf(true) }

    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var snackbarType by remember { mutableStateOf(NemoSnackbarType.INFO) }

    val keywordFailure = stringResource(R.string.settings_keyword_label_failure)
    val keywordException = stringResource(R.string.settings_keyword_label_exception)

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let {
            snackbarMessage = it
            snackbarType = if (it.contains(keywordFailure) || it.contains(keywordException)) NemoSnackbarType.ERROR else NemoSnackbarType.SUCCESS
            snackbarVisible = true
            viewModel.onEvent(SettingsEvent.ClearToast)
        }
    }

    // 导出文件选择器
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.onEvent(SettingsEvent.ConfirmExport(it, isExportCompressed)) }
    }

    // 导入文件选择器
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.onEvent(SettingsEvent.ImportData(it)) }
    }

    val useDarkTheme = when (uiState.darkMode) {
        DarkModeOption.LIGHT -> false
        DarkModeOption.DARK -> true
        DarkModeOption.AUTO -> {
            if (uiState.darkModeStrategy == DarkModeStrategy.FOLLOW_SYSTEM) {
                isSystemInDarkTheme()
            } else {
                try {
                    val now = java.time.LocalTime.now()
                    val start = java.time.LocalTime.parse(uiState.darkModeStartTime)
                    val end = java.time.LocalTime.parse(uiState.darkModeEndTime)
                    if (start < end) now in start..<end
                    else now !in end..<start
                } catch (_: Exception) {
                    isSystemInDarkTheme()
                }
            }
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.screenBackground

    // Edge-to-Edge
    val density = LocalDensity.current
    val statusBarHeight = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navigationBarHeight = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val configuration = LocalConfiguration.current
    val appContext = LocalContext.current.applicationContext
    var resumeTrigger by remember { mutableIntStateOf(0) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        resumeTrigger++
    }

    // 元数据仅读取已加载的内存级配置与版本信息，进入设置页即刻异步预热，避免快速点击关于页时首帧空白
    LaunchedEffect(appContext) {
        AboutViewModel.preloadMetadata(appContext)
    }

    LaunchedEffect(configuration.screenWidthDp, density.density, resumeTrigger) {
        val targetLogoPx = AboutLogoCache.calculateTargetSizePx(
            screenWidthDp = configuration.screenWidthDp,
            density = density.density
        )
        if (AboutLogoCache.getCached(targetLogoPx) != null) return@LaunchedEffect
        delay(350L)
        AboutLogoCache.preload(appContext, targetLogoPx)
    }

    val screenWidthDp = configuration.screenWidthDp.dp
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTablet = screenWidthDp >= 600.dp
    val isSplitLayout = isTablet && isLandscape
    var selectedDetail by rememberSaveable { mutableStateOf<SettingsDetailDestination?>(null) }

    val navigateOrSelect: (SettingsDetailDestination, () -> Unit) -> Unit = { destination, fallback ->
        if (isSplitLayout) {
            selectedDetail = destination
        } else {
            fallback()
        }
    }

    val openAccountOrLogin = {
        if (isSplitLayout && isLoggedIn && accountDetailContent != null) {
            selectedDetail = SettingsDetailDestination.ACCOUNT
        } else {
            onNavigateToLogin()
        }
    }

    val listContent: LazyListScope.() -> Unit = {
        // 大标题
        item {
            ImmersiveSettingsHeader(title = stringResource(R.string.settings_title_screen))
        }

        // 账号与同步
        item {
            SettingsSectionTitle(stringResource(R.string.settings_section_title_account), modifier = Modifier.padding(horizontal = 0.dp, vertical = 8.dp))
            PremiumCard {
                if (isLoggedIn && currentUser != null) {
                    UserProfileRow(
                        username = currentUser.username,
                        email = currentUser.email,
                        avatarPath = avatarPath,
                        isSelected = isSplitLayout && selectedDetail == SettingsDetailDestination.ACCOUNT,
                        onClick = openAccountOrLogin
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 74.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                        thickness = 0.5.dp
                    )
                } else {
                    SquircleSettingItem(
                        icon = Icons.Rounded.Person,
                        iconColor = SystemColors.Blue,
                        title = stringResource(R.string.settings_item_title_login),
                        subtitle = stringResource(R.string.settings_item_subtitle_login),
                        onClick = onNavigateToLogin,
                        showDivider = true
                    )
                }

                SquircleSettingItem(
                    icon = Icons.Rounded.CloudUpload,
                    iconColor = SystemColors.Cyan,
                    title = stringResource(R.string.settings_item_title_backup),
                    subtitle = stringResource(R.string.settings_item_subtitle_backup),
                    onClick = { viewModel.onEvent(SettingsEvent.BackupToCloud) },
                    showDivider = true
                )
                SplitSelectableWrapper(selected = isSplitLayout && selectedDetail == SettingsDetailDestination.CLOUD_BACKUP_HISTORY) {
                    SquircleSettingItem(
                        icon = Icons.Rounded.History,
                        iconColor = SystemColors.Indigo,
                        title = stringResource(R.string.settings_item_title_backup_history),
                        subtitle = stringResource(R.string.settings_item_subtitle_backup_history),
                        onClick = { navigateOrSelect(SettingsDetailDestination.CLOUD_BACKUP_HISTORY, onNavigateToCloudBackupHistory) },
                        showDivider = false
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // 外观
        item {
            SettingsSectionTitle(stringResource(R.string.settings_section_title_appearance), modifier = Modifier.padding(horizontal = 0.dp, vertical = 8.dp))
            PremiumCard {
                SplitSelectableWrapper(selected = isSplitLayout && selectedDetail == SettingsDetailDestination.THEME) {
                    SquircleSettingItem(
                        icon = Icons.Rounded.Palette,
                        iconColor = SystemColors.Purple,
                        title = stringResource(R.string.settings_theme_title_screen),
                        subtitle = when (uiState.darkMode) {
                            DarkModeOption.LIGHT -> stringResource(R.string.settings_theme_label_light)
                            DarkModeOption.DARK -> stringResource(R.string.settings_theme_label_dark)
                            DarkModeOption.AUTO -> stringResource(R.string.settings_theme_label_auto)
                        },
                        onClick = { navigateOrSelect(SettingsDetailDestination.THEME, onNavigateToThemeSettings) },
                        showDivider = false
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // 学习
        item {
            SettingsSectionTitle(stringResource(R.string.settings_section_title_learning), modifier = Modifier.padding(horizontal = 0.dp, vertical = 8.dp))
            PremiumCard {
                val dailyGoalItems = listOf(5, 10, 20, 30, 50).map { goal ->
                    GlassMenuItemRecord(
                        id = goal.toString(),
                        title = stringResource(R.string.settings_components_format_word_goal, goal),
                        checked = uiState.dailyGoal == goal
                    )
                }
                SquircleSettingItem(
                    icon = Icons.Rounded.TrackChanges,
                    iconColor = SystemColors.Orange,
                    title = stringResource(R.string.settings_item_title_daily_word_goal),
                    subtitle = stringResource(R.string.settings_item_subtitle_daily_word_goal),
                    clickable = false,
                    showDivider = true,
                    trailing = {
                        SettingsCapsuleMenuButton(
                            label = stringResource(R.string.settings_format_count_piece, uiState.dailyGoal),
                            items = dailyGoalItems,
                            useDarkTheme = useDarkTheme,
                            onSelect = { item ->
                                item.id.toIntOrNull()?.let { viewModel.onEvent(SettingsEvent.SetDailyGoal(it)) }
                            }
                        )
                    }
                )

                val grammarGoalItems = listOf(5, 10, 15, 20, 25).map { goal ->
                    GlassMenuItemRecord(
                        id = goal.toString(),
                        title = stringResource(R.string.settings_components_format_grammar_goal, goal),
                        checked = uiState.grammarDailyGoal == goal
                    )
                }
                SquircleSettingItem(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    iconColor = SystemColors.Green,
                    title = stringResource(R.string.settings_item_title_daily_grammar_goal),
                    subtitle = stringResource(R.string.settings_item_subtitle_daily_grammar_goal),
                    clickable = false,
                    showDivider = true,
                    trailing = {
                        SettingsCapsuleMenuButton(
                            label = stringResource(R.string.settings_format_count_item, uiState.grammarDailyGoal),
                            items = grammarGoalItems,
                            useDarkTheme = useDarkTheme,
                            onSelect = { item ->
                                item.id.toIntOrNull()?.let { viewModel.onEvent(SettingsEvent.SetGrammarDailyGoal(it)) }
                            }
                        )
                    }
                )

                val resetHourItems = listOf(0, 2, 4, 5, 6).map { hour ->
                    val label = when (hour) {
                        0 -> stringResource(R.string.settings_components_reset_hour_midnight)
                        2 -> stringResource(R.string.settings_components_reset_hour_2am)
                        4 -> stringResource(R.string.settings_components_reset_hour_4am_recommended)
                        5 -> stringResource(R.string.settings_components_reset_hour_5am)
                        6 -> stringResource(R.string.settings_components_reset_hour_6am)
                        else -> "${hour}:00"
                    }
                    GlassMenuItemRecord(
                        id = hour.toString(),
                        title = label,
                        checked = uiState.learningDayResetHour == hour
                    )
                }
                SquircleSettingItem(
                    icon = Icons.Rounded.Timer,
                    iconColor = SystemColors.Mint,
                    title = stringResource(R.string.settings_item_title_day_reset),
                    subtitle = stringResource(R.string.settings_item_subtitle_day_reset),
                    clickable = false,
                    showDivider = true,
                    trailing = {
                        SettingsCapsuleMenuButton(
                            label = "${uiState.learningDayResetHour}:00",
                            items = resetHourItems,
                            useDarkTheme = useDarkTheme,
                            onSelect = { item ->
                                item.id.toIntOrNull()?.let { viewModel.onEvent(SettingsEvent.SetLearningDayResetHour(it)) }
                            }
                        )
                    }
                )

                SquircleSettingItem(
                    icon = Icons.Rounded.Shuffle,
                    iconColor = SystemColors.Teal,
                    title = stringResource(R.string.settings_item_title_random_extract),
                    subtitle = if (uiState.isRandomNewContentEnabled) stringResource(R.string.settings_item_subtitle_random_extract_on) else stringResource(R.string.settings_item_subtitle_random_extract_off),
                    clickable = false,
                    showDivider = true,
                    trailing = {
                        LiquidToggle(
                            checked = uiState.isRandomNewContentEnabled,
                            onCheckedChange = { next ->
                                if (next != uiState.isRandomNewContentEnabled) {
                                    showRandomNewContentConfirmDialog = true
                                }
                            },
                            accentColor = MaterialTheme.colorScheme.primary,
                            optimisticToggle = false
                        )
                    }
                )

                SplitSelectableWrapper(selected = isSplitLayout && selectedDetail == SettingsDetailDestination.LEARNING_DISPLAY) {
                    val displaySettings = uiState.learningDisplaySettings
                    SquircleSettingItem(
                        icon = Icons.Rounded.FormatSize,
                        iconColor = SystemColors.Blue,
                        title = stringResource(R.string.settings_item_title_learning_display),
                        subtitle = if (displaySettings.isDefault) {
                            stringResource(R.string.settings_item_subtitle_learning_display_default)
                        } else {
                            stringResource(
                                R.string.settings_item_subtitle_learning_display_scaled,
                                displaySettings.globalFontScale
                            )
                        },
                        onClick = { navigateOrSelect(SettingsDetailDestination.LEARNING_DISPLAY, onNavigateToLearningDisplay) },
                        showDivider = true,
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }

                SplitSelectableWrapper(selected = isSplitLayout && selectedDetail == SettingsDetailDestination.ADVANCED_LEARNING) {
                    SquircleSettingItem(
                        icon = Icons.Rounded.Memory,
                        iconColor = SystemColors.Purple,
                        title = stringResource(R.string.settings_item_title_algorithm),
                        subtitle = stringResource(R.string.settings_item_subtitle_algorithm),
                        onClick = { navigateOrSelect(SettingsDetailDestination.ADVANCED_LEARNING, onNavigateToAdvancedLearning) },
                        showDivider = true,
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }

                SplitSelectableWrapper(selected = isSplitLayout && selectedDetail == SettingsDetailDestination.AI_SETTINGS) {
                    SquircleSettingItem(
                        icon = Icons.Rounded.SmartToy,
                        iconColor = SystemColors.Blue,
                        title = stringResource(R.string.settings_item_title_ai_workshop),
                        subtitle = stringResource(R.string.settings_item_subtitle_ai_workshop),
                        onClick = { navigateOrSelect(SettingsDetailDestination.AI_SETTINGS, onNavigateToAiSettings) },
                        showDivider = false,
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // 语音
        item {
            SettingsSectionTitle(stringResource(R.string.settings_section_title_voice), modifier = Modifier.padding(horizontal = 0.dp, vertical = 8.dp))
            PremiumCard {
                SplitSelectableWrapper(selected = isSplitLayout && selectedDetail == SettingsDetailDestination.TTS_SETTINGS) {
                    SquircleSettingItem(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        iconColor = SystemColors.Pink,
                        title = stringResource(R.string.settings_item_title_tts),
                        subtitle = stringResource(R.string.settings_item_subtitle_tts),
                        onClick = { navigateOrSelect(SettingsDetailDestination.TTS_SETTINGS, onNavigateToTtsSettings) },
                        showDivider = false
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // 数据
        item {
            SettingsSectionTitle(stringResource(R.string.settings_section_title_data), modifier = Modifier.padding(horizontal = 0.dp, vertical = 8.dp))
            PremiumCard {
                SquircleSettingItem(
                    icon = Icons.Rounded.FileDownload,
                    iconColor = SystemColors.Green,
                    title = stringResource(R.string.settings_item_title_export),
                    subtitle = stringResource(R.string.settings_item_subtitle_export),
                    onClick = {
                        viewModel.onEvent(SettingsEvent.RequestExport)
                    },
                    showDivider = true
                )
                SquircleSettingItem(
                    icon = Icons.Rounded.FileUpload,
                    iconColor = SystemColors.Orange,
                    title = stringResource(R.string.settings_item_title_import),
                    subtitle = stringResource(R.string.settings_item_subtitle_import),
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                    showDivider = true
                )
                SplitSelectableWrapper(selected = isSplitLayout && selectedDetail == SettingsDetailDestination.STORAGE_MANAGEMENT) {
                    SquircleSettingItem(
                        icon = Icons.Rounded.Storage,
                        iconColor = SystemColors.Cyan,
                        title = stringResource(R.string.settings_item_title_storage),
                        subtitle = stringResource(R.string.settings_item_subtitle_storage),
                        onClick = { navigateOrSelect(SettingsDetailDestination.STORAGE_MANAGEMENT, onNavigateToStorageManagement) },
                        showDivider = true
                    )
                }

                SquircleSettingItem(
                    icon = Icons.Rounded.Delete,
                    iconColor = SystemColors.Red,
                    title = stringResource(R.string.settings_item_title_reset),
                    subtitle = stringResource(R.string.settings_item_subtitle_reset),
                    onClick = {
                        isResetting = false
                        showConfirmDialog = true
                    },
                    showDivider = false
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // 实验室
        val isLabAccessible = currentUser?.email?.equals("a.jian0629@gmail.com", ignoreCase = true) == true
        if (isLabAccessible) {
            item {
                SettingsSectionTitle(stringResource(R.string.settings_section_title_lab), modifier = Modifier.padding(horizontal = 0.dp, vertical = 8.dp))
                PremiumCard {
                    SplitSelectableWrapper(selected = isSplitLayout && selectedDetail == SettingsDetailDestination.LIQUID_LAB) {
                        SquircleSettingItem(
                            icon = Icons.Rounded.Science,
                            iconColor = SystemColors.Cyan,
                            title = stringResource(R.string.settings_item_title_liquid_lab),
                            subtitle = stringResource(R.string.settings_item_subtitle_liquid_lab),
                            onClick = { navigateOrSelect(SettingsDetailDestination.LIQUID_LAB, onNavigateToLiquidLab) },
                            showDivider = true
                        )
                    }
                    SplitSelectableWrapper(selected = isSplitLayout && selectedDetail == SettingsDetailDestination.CORNER_LAB) {
                        SquircleSettingItem(
                            icon = Icons.Rounded.Category,
                            iconColor = SystemColors.Indigo,
                            title = stringResource(R.string.settings_item_title_corner_lab),
                            subtitle = stringResource(R.string.settings_item_subtitle_corner_lab),
                            onClick = { navigateOrSelect(SettingsDetailDestination.CORNER_LAB, onNavigateToCornerLab) },
                            showDivider = false
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // 关于
        item {
            SettingsSectionTitle(stringResource(R.string.settings_section_title_about), modifier = Modifier.padding(horizontal = 0.dp, vertical = 8.dp))
            PremiumCard {
                SplitSelectableWrapper(selected = isSplitLayout && selectedDetail == SettingsDetailDestination.ABOUT) {
                    SquircleSettingItem(
                        icon = Icons.Rounded.Info,
                        iconColor = SystemColors.Gray,
                        title = stringResource(R.string.settings_about_title_screen),
                        subtitle = stringResource(R.string.settings_format_about_subtitle, uiState.appVersion),
                        onClick = { navigateOrSelect(SettingsDetailDestination.ABOUT, onNavigateToAbout) },
                        showDivider = false,
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }
            }
        }
    }

    CompositionLocalProvider(LocalSettingIconStyle provides uiState.settingIconStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            if (isSplitLayout) {
                Row(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 16.dp,
                            top = statusBarHeight + 16.dp,
                            bottom = navigationBarHeight + 104.dp
                        ),
                        content = listContent
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    )
                    Box(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                    ) {
                        AnimatedContent(
                            targetState = selectedDetail,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "settingsSplitDetail"
                        ) { detail ->
                            when (detail) {
                                null -> SettingsSplitEmptyState(
                                    bottomPadding = navigationBarHeight + 104.dp
                                )
                                SettingsDetailDestination.ACCOUNT -> {
                                    if (isLoggedIn && accountDetailContent != null) {
                                        accountDetailContent()
                                    } else {
                                        ThemeSettingsScreen(
                                            onBack = {},
                                            viewModel = viewModel,
                                            isEmbedded = true
                                        )
                                    }
                                }
                                SettingsDetailDestination.CLOUD_BACKUP_HISTORY -> CloudBackupHistoryScreen(
                                    onNavigateBack = {},
                                    viewModel = viewModel,
                                    isEmbedded = true
                                )
                                SettingsDetailDestination.THEME -> ThemeSettingsScreen(
                                    onBack = {},
                                    viewModel = viewModel,
                                    isEmbedded = true
                                )
                                SettingsDetailDestination.LEARNING_DISPLAY -> LearningDisplaySettingsScreen(
                                    onNavigateBack = {},
                                    viewModel = viewModel,
                                    isEmbedded = true
                                )
                                SettingsDetailDestination.ADVANCED_LEARNING -> AdvancedLearningSettingsScreen(
                                    onNavigateBack = {},
                                    viewModel = viewModel,
                                    isEmbedded = true
                                )
                                SettingsDetailDestination.AI_SETTINGS -> AISettingsScreen(
                                    onNavigateBack = {},
                                    isEmbedded = true
                                )
                                SettingsDetailDestination.TTS_SETTINGS -> TtsSettingsScreen(
                                    onNavigateBack = {},
                                    viewModel = viewModel,
                                    isEmbedded = true
                                )
                                SettingsDetailDestination.STORAGE_MANAGEMENT -> StorageManagementScreen(
                                    onNavigateBack = {},
                                    isEmbedded = true
                                )
                                SettingsDetailDestination.LIQUID_LAB -> LiquidGlassLabScreen(
                                    onNavigateBack = {},
                                    isEmbedded = true
                                )
                                SettingsDetailDestination.CORNER_LAB -> CornerLabScreen(
                                    onNavigateBack = {},
                                    isEmbedded = true
                                )
                                SettingsDetailDestination.ABOUT -> AboutScreen(
                                    onNavigateBack = {},
                                    onCheckUpdate = onCheckUpdate,
                                    isEmbedded = true
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .then(if (isTablet) Modifier.widthIn(max = 728.dp) else Modifier)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = if (isTablet) 24.dp else 16.dp,
                            end = if (isTablet) 24.dp else 16.dp,
                            top = statusBarHeight + 16.dp,
                            bottom = navigationBarHeight + 104.dp
                        ),
                        content = listContent
                    )
                }
            }


            NemoSnackbar(
                visible = snackbarVisible,
                message = snackbarMessage,
                type = snackbarType,
                autoDismissMs = 2000L,
                onDismiss = { snackbarVisible = false },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = statusBarHeight + 8.dp)
            )
        }
    }

    // 重置确认对话框
    if (showConfirmDialog) {
        ConfirmResetDialog(
            isResetting = isResetting,
            errorMessage = resetErrorMessage,
            isLoggedIn = isLoggedIn,
            useDarkTheme = useDarkTheme,
            onDismiss = {
                showConfirmDialog = false
            },
            onConfirm = {
                isResetting = true
                viewModel.onEvent(SettingsEvent.ResetProgress)
                showConfirmDialog = false
            }
        )
    }


    // 导出选项对话框
    if (uiState.showExportOptionsDialog) {
        ExportOptionsDialog(
            onDismiss = { viewModel.onEvent(SettingsEvent.CancelExport) },
            onConfirm = { isCompressed -> 
                isExportCompressed = isCompressed
                viewModel.onEvent(SettingsEvent.CancelExport)
                val ext = if (isCompressed) ".json.gz" else ".json"
                val fileName = "nemo_backup_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}$ext"
                exportLauncher.launch(fileName)
            }
        )
    }

    if (uiState.showRestoreStrategyDialog && uiState.pendingRestoreFileName != null) {
        RestoreStrategyDialog(
            fileName = uiState.pendingRestoreFileName!!,
            onConfirm = { strategy ->
                viewModel.onEvent(SettingsEvent.RestoreFromCloud(uiState.pendingRestoreFileName!!, strategy))
            },
            onDismiss = {
                viewModel.onEvent(SettingsEvent.CancelRestore)
            }
        )
    }

    if (uiState.restorePreview != null) {
        RestorePreviewDialog(
            preview = uiState.restorePreview!!,
            onConfirm = { viewModel.onEvent(SettingsEvent.ConfirmRestore) },
            onDismiss = { viewModel.onEvent(SettingsEvent.CancelRestorePreview) }
        )
    }

    uiState.importProgress?.let { progress ->
        DataImportProgressDialog(
            progress = progress,
            onRetryCloudSync = { viewModel.onEvent(SettingsEvent.RetryImportCloudSync) },
            onDone = { viewModel.onEvent(SettingsEvent.DismissImportProgress) },
            onDismiss = { viewModel.onEvent(SettingsEvent.DismissImportProgress) }
        )
    }

    if (showRandomNewContentConfirmDialog) {
        val willEnable = !uiState.isRandomNewContentEnabled
        NemoDialog(
            onDismissRequest = {
                showRandomNewContentConfirmDialog = false
            },
            title = if (willEnable) stringResource(R.string.settings_dialog_title_random_on) else stringResource(R.string.settings_dialog_title_random_off),
            text = if (willEnable) {
                stringResource(R.string.settings_dialog_msg_random_on)
            } else {
                stringResource(R.string.settings_dialog_msg_random_off)
            },
            confirmText = stringResource(R.string.settings_btn_confirm),
            dismissText = stringResource(R.string.settings_btn_cancel),
            onConfirm = {
                viewModel.onEvent(SettingsEvent.SetRandomNewContentEnabled(willEnable))
                showRandomNewContentConfirmDialog = false
            },
            onDismiss = {
                showRandomNewContentConfirmDialog = false
            }
        )
    }
}

@Composable
private fun SplitSelectableWrapper(
    selected: Boolean,
    content: @Composable () -> Unit
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    } else {
        Color.Transparent
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
    ) {
        content()
    }
}

/**
 * 自定义 User Profile Row (模仿 SquircleSettingItem 但带头像)
 */
@Composable
private fun UserProfileRow(
    username: String,
    email: String?,
    avatarPath: String?,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 头像代替 Icon
        AvatarImage(
            username = username,
            avatarPath = avatarPath,
            size = 42.dp,
            shape = RoundedRectangle(12.dp),
            modifier = Modifier
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
             Text(
                text = username,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (email != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

         Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun SettingsSplitEmptyState(
    bottomPadding: Dp
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
            .padding(bottom = bottomPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.widthIn(max = 360.dp)
        ) {
            Surface(
                shape = RoundedRectangle(28.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                modifier = Modifier.size(100.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_split_empty_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.settings_split_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SettingsCapsuleMenuButton(
    label: String,
    items: List<GlassMenuItemRecord>,
    useDarkTheme: Boolean,
    onSelect: (GlassMenuItemRecord) -> Unit
) {
    NemoNativeLiquidCapsuleMenuTrigger(
        items = items,
        colorScheme = if (useDarkTheme) "dark" else "light",
        alignment = "end",
        glass = false,
        openOnLongPress = true,
        onSelect = { item, _ -> onSelect(item) }
    ) {
        Row(
            modifier = Modifier
                .height(32.dp)
                .padding(start = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 15.sp,
                maxLines = 1,
                softWrap = false
            )
            Icon(
                imageVector = Icons.Rounded.UnfoldMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}




package com.jian.nemo.feature.learning.presentation.home

import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.ui.component.liquid.LiquidButton

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlin.math.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.CompositionLocalProvider
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.translate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jian.nemo.core.ui.animation.rememberIsTransitionSettled
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.designsystem.theme.BentoColors
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.designsystem.theme.NemoPrimary
import com.jian.nemo.core.designsystem.theme.NotoSerifJP
import com.jian.nemo.core.designsystem.theme.Rubik
import com.jian.nemo.core.ui.component.AvatarImage
import com.jian.nemo.core.ui.animation.LocalDecorativeAnimationsPaused
import com.jian.nemo.core.ui.component.progress.NemoCircularProgress
import com.jian.nemo.core.ui.modifier.softCardShadow
import com.jian.nemo.core.ui.modifier.softShadow
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.feature.learning.presentation.home.components.*
import com.jian.nemo.feature.learning.R

@Composable
fun HomeScreen(
    onNavigateToLearning: (LearningMode) -> Unit,
    onNavigateToKanaChart: () -> Unit,
    onNavigateToGrammarList: () -> Unit,
    onNavigateToHeatmap: () -> Unit,
    onNavigateToAIWorkshop: () -> Unit,
    onNavigateToAIReading: () -> Unit,
    onNavigateToProfile: () -> Unit = {},
    onNavigateToVerbHandbook: () -> Unit = {},
    onNavigateToReLogin: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    
    // --- 环形进度加载控制逻辑 ---
    var isInitialLoading by remember { mutableStateOf(true) }
    var isModeSwitching by remember { mutableStateOf(false) }
    

    // 首屏进入加载模拟 (500ms 演示感)
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(500)
        isInitialLoading = false
    }
    
    // 模式切换加载模拟 (每一次模式变更触发一次 400ms 的旋转转场)
    LaunchedEffect(uiState.learningMode) {
        if (!isInitialLoading) {
            isModeSwitching = true
            kotlinx.coroutines.delay(400)
            isModeSwitching = false
        }
    }
    
    val showLoadingRing = isInitialLoading || isModeSwitching
    // -------------------------
    
    // 深色模式适配逻辑
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    
    val backgroundColor = MaterialTheme.colorScheme.screenBackground
    val surfaceColor = colorScheme.surface
    val textMain = colorScheme.onSurface
    val textSub = colorScheme.onSurfaceVariant
    val textMuted = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.2f)
    // 单一权威调色盘规范色 (系统动态主色，严格遵照 docs/design/color-palette 手册)
    val wordModeColor = if (isDark) SystemColors.OrangeDark else SystemColors.Orange
    val grammarModeColor = if (isDark) SystemColors.GreenDark else SystemColors.Green
    val primaryModeColor = if (uiState.learningMode == LearningMode.Word) wordModeColor else grammarModeColor

    val reviewColor = if (isDark) SystemColors.OrangeDark else SystemColors.Orange
    val completionColor = if (isDark) SystemColors.GreenDark else SystemColors.Green
    val heatmapColor = if (isDark) SystemColors.PurpleDark else SystemColors.Purple
    val kanaColor = if (isDark) SystemColors.BlueDark else SystemColors.Blue
    val verbColor = if (isDark) SystemColors.IndigoDark else SystemColors.Indigo
    val aiWorkshopColor = if (isDark) SystemColors.PurpleDark else SystemColors.Purple
    val aiReadingColor = if (isDark) SystemColors.GreenDark else SystemColors.Green


    val morningPhrases = stringArrayResource(R.array.home_greeting_subtitles_morning)
    val afternoonPhrases = stringArrayResource(R.array.home_greeting_subtitles_afternoon)
    val eveningPhrases = stringArrayResource(R.array.home_greeting_subtitles_evening)
    val nightPhrases = stringArrayResource(R.array.home_greeting_subtitles_night)

    // 动态生成副标题短语
    val subGreeting = remember(morningPhrases, afternoonPhrases, eveningPhrases, nightPhrases) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val phrases = when (hour) {
            in 5..10 -> morningPhrases
            in 11..17 -> afternoonPhrases
            in 18..23 -> eveningPhrases
            else -> nightPhrases
        }
        phrases.random()
    }

    // 动态生成问候语 (统一使用英文)
    val greeting = remember(uiState.user) {
        val name = uiState.user?.username ?: "Nemo"
        "Hi, $name さん"
    }

    var lastClickTime by remember { mutableLongStateOf(0L) }
    var showOfflineBypassDialog by remember { mutableStateOf(false) }

    val navigateToLearningSafely: () -> Unit = {
        val now = System.currentTimeMillis()
        if (now - lastClickTime > 2000L) {
            lastClickTime = now
            onNavigateToLearning(uiState.learningMode)
        }
    }

    val handleStartButtonClick: () -> Unit = {
        when (uiState.readinessState) {
            HomeReadinessState.SyncFailed,
            HomeReadinessState.ForegroundSyncFailed -> viewModel.retryDataPreparation()
            HomeReadinessState.Ready -> navigateToLearningSafely()
            HomeReadinessState.PreparingDictionary,
            HomeReadinessState.SyncingUserData -> Unit
        }
    }



    val density = LocalDensity.current
    val statusBarHeight = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navigationBarHeight = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }

    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTablet = screenWidthDp >= 600.dp
    val isTabletLandscape = isTablet && isLandscape
    val isTabletPortrait = isTablet && !isLandscape

    CompositionLocalProvider(LocalSettingIconStyle provides uiState.settingIconStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            when {
                isTabletLandscape -> {
                    TabletLandscapeHomeLayout(
                        greeting = greeting,
                        subGreeting = subGreeting,
                        username = uiState.user?.username ?: "Nemo",
                        avatarUrl = uiState.user?.avatarUrl,
                        onNavigateToProfile = onNavigateToProfile,
                        dailyStreak = uiState.stats.dailyStreak,
                        learningMode = uiState.learningMode,
                        progressFraction = uiState.progressFraction,
                        showLoadingRing = showLoadingRing,
                        currentProgress = uiState.currentProgress,
                        dailyGoal = uiState.dailyGoal,
                        itemsDue = uiState.itemsDue,
                        reviewedToday = uiState.reviewedToday,
                        hasActiveSession = uiState.hasCurrentModeSession,
                        dailyCompletionRate = uiState.dailyCompletionRate,
                        readinessState = uiState.readinessState,
                        isCloudSessionExpired = uiState.isCloudSessionExpired,
                        onNavigateToReLogin = onNavigateToReLogin,
                        primaryModeColor = primaryModeColor,
                        reviewColor = reviewColor,
                        completionColor = completionColor,
                        heatmapColor = heatmapColor,
                        kanaColor = kanaColor,
                        verbColor = verbColor,
                        aiWorkshopColor = aiWorkshopColor,
                        aiReadingColor = aiReadingColor,
                        surfaceColor = surfaceColor,
                        dividerColor = dividerColor,
                        textMain = textMain,
                        textSub = textSub,
                        textMuted = textMuted,
                        isDark = isDark,
                        statusBarHeight = statusBarHeight,
                        navigationBarHeight = navigationBarHeight,
                        onModeChanged = { viewModel.setLearningMode(it) },
                        onStartLearning = handleStartButtonClick,
                        onRequestOfflineBypass = { showOfflineBypassDialog = true },
                        onNavigateToHeatmap = onNavigateToHeatmap,
                        onNavigateToKanaChart = onNavigateToKanaChart,
                        onNavigateToVerbHandbook = onNavigateToVerbHandbook,
                        onNavigateToAIWorkshop = onNavigateToAIWorkshop,
                        onNavigateToAIReading = onNavigateToAIReading
                    )
                }
                isTabletPortrait -> {
                    TabletPortraitHomeLayout(
                        greeting = greeting,
                        subGreeting = subGreeting,
                        username = uiState.user?.username ?: "Nemo",
                        avatarUrl = uiState.user?.avatarUrl,
                        onNavigateToProfile = onNavigateToProfile,
                        dailyStreak = uiState.stats.dailyStreak,
                        learningMode = uiState.learningMode,
                        progressFraction = uiState.progressFraction,
                        showLoadingRing = showLoadingRing,
                        currentProgress = uiState.currentProgress,
                        dailyGoal = uiState.dailyGoal,
                        itemsDue = uiState.itemsDue,
                        reviewedToday = uiState.reviewedToday,
                        hasActiveSession = uiState.hasCurrentModeSession,
                        dailyCompletionRate = uiState.dailyCompletionRate,
                        readinessState = uiState.readinessState,
                        isCloudSessionExpired = uiState.isCloudSessionExpired,
                        onNavigateToReLogin = onNavigateToReLogin,
                        primaryModeColor = primaryModeColor,
                        reviewColor = reviewColor,
                        completionColor = completionColor,
                        heatmapColor = heatmapColor,
                        kanaColor = kanaColor,
                        verbColor = verbColor,
                        aiWorkshopColor = aiWorkshopColor,
                        aiReadingColor = aiReadingColor,
                        surfaceColor = surfaceColor,
                        textMain = textMain,
                        textSub = textSub,
                        textMuted = textMuted,
                        isDark = isDark,
                        statusBarHeight = statusBarHeight,
                        navigationBarHeight = navigationBarHeight,
                        onModeChanged = { viewModel.setLearningMode(it) },
                        onStartLearning = handleStartButtonClick,
                        onRequestOfflineBypass = { showOfflineBypassDialog = true },
                        onNavigateToHeatmap = onNavigateToHeatmap,
                        onNavigateToKanaChart = onNavigateToKanaChart,
                        onNavigateToVerbHandbook = onNavigateToVerbHandbook,
                        onNavigateToAIWorkshop = onNavigateToAIWorkshop,
                        onNavigateToAIReading = onNavigateToAIReading
                    )
                }
                else -> {
                    PhoneHomeLayout(
                        greeting = greeting,
                        subGreeting = subGreeting,
                        username = uiState.user?.username ?: "Nemo",
                        avatarUrl = uiState.user?.avatarUrl,
                        onNavigateToProfile = onNavigateToProfile,
                        dailyStreak = uiState.stats.dailyStreak,
                        learningMode = uiState.learningMode,
                        progressFraction = uiState.progressFraction,
                        showLoadingRing = showLoadingRing,
                        currentProgress = uiState.currentProgress,
                        dailyGoal = uiState.dailyGoal,
                        itemsDue = uiState.itemsDue,
                        reviewedToday = uiState.reviewedToday,
                        hasActiveSession = uiState.hasCurrentModeSession,
                        dailyCompletionRate = uiState.dailyCompletionRate,
                        readinessState = uiState.readinessState,
                        isCloudSessionExpired = uiState.isCloudSessionExpired,
                        onNavigateToReLogin = onNavigateToReLogin,
                        primaryModeColor = primaryModeColor,
                        reviewColor = reviewColor,
                        completionColor = completionColor,
                        heatmapColor = heatmapColor,
                        kanaColor = kanaColor,
                        verbColor = verbColor,
                        aiWorkshopColor = aiWorkshopColor,
                        aiReadingColor = aiReadingColor,
                        surfaceColor = surfaceColor,
                        dividerColor = dividerColor,
                        textMain = textMain,
                        textSub = textSub,
                        textMuted = textMuted,
                        isDark = isDark,
                        statusBarHeight = statusBarHeight,
                        navigationBarHeight = navigationBarHeight,
                        onModeChanged = { viewModel.setLearningMode(it) },
                        onStartLearning = handleStartButtonClick,
                        onRequestOfflineBypass = { showOfflineBypassDialog = true },
                        onNavigateToHeatmap = onNavigateToHeatmap,
                        onNavigateToKanaChart = onNavigateToKanaChart,
                        onNavigateToVerbHandbook = onNavigateToVerbHandbook,
                        onNavigateToAIWorkshop = onNavigateToAIWorkshop,
                        onNavigateToAIReading = onNavigateToAIReading
                    )
                }
            }

            ForcedNotificationPopup(
                notification = uiState.activeNotification,
                onDismiss = { viewModel.dismissNotification(it) },
                canDismissByBackdrop = false
            )

            if (showOfflineBypassDialog) {
                OfflineBypassConfirmDialog(
                    onConfirm = {
                        showOfflineBypassDialog = false
                        navigateToLearningSafely()
                    },
                    onDismiss = {
                        showOfflineBypassDialog = false
                        viewModel.retryDataPreparation()
                    }
                )
            }
        }
    }
}

/**
 * 手机端单列流式布局
 */
@Composable
private fun PhoneHomeLayout(
    greeting: String,
    subGreeting: String,
    username: String,
    avatarUrl: String?,
    onNavigateToProfile: () -> Unit,
    dailyStreak: Int,
    learningMode: LearningMode,
    progressFraction: Float,
    showLoadingRing: Boolean,
    currentProgress: Int,
    dailyGoal: Int,
    itemsDue: Int,
    reviewedToday: Int,
    hasActiveSession: Boolean = false,
    dailyCompletionRate: Int,
    readinessState: HomeReadinessState,
    isCloudSessionExpired: Boolean,
    onNavigateToReLogin: () -> Unit,
    primaryModeColor: Color,
    reviewColor: Color,
    completionColor: Color,
    heatmapColor: Color,
    kanaColor: Color,
    verbColor: Color,
    aiWorkshopColor: Color,
    aiReadingColor: Color,
    surfaceColor: Color,
    dividerColor: Color,
    textMain: Color,
    textSub: Color,
    textMuted: Color,
    isDark: Boolean,
    statusBarHeight: androidx.compose.ui.unit.Dp,
    navigationBarHeight: androidx.compose.ui.unit.Dp,
    onModeChanged: (LearningMode) -> Unit,
    onStartLearning: () -> Unit,
    onRequestOfflineBypass: () -> Unit,
    onNavigateToHeatmap: () -> Unit,
    onNavigateToKanaChart: () -> Unit,
    onNavigateToVerbHandbook: () -> Unit,
    onNavigateToAIWorkshop: () -> Unit,
    onNavigateToAIReading: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = statusBarHeight + 16.dp,
                bottom = navigationBarHeight + 104.dp
            ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        HomeGreetingHeader(
            greeting = greeting,
            subGreeting = subGreeting,
            username = username,
            avatarUrl = avatarUrl,
            textMain = textMain,
            textSub = textSub,
            textMuted = textMuted,
            onNavigateToProfile = onNavigateToProfile
        )

        AnimatedVisibility(visible = isCloudSessionExpired) {
            HomeSessionExpiredBannerCard(
                surfaceColor = surfaceColor,
                textMain = textMain,
                textSub = textSub,
                isDark = isDark,
                onClick = onNavigateToReLogin
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                modifier = Modifier.graphicsLayer {},
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeControlCard(
                    dailyStreak = dailyStreak,
                    learningMode = learningMode,
                    isDark = isDark,
                    onModeChanged = onModeChanged,
                    surfaceColor = surfaceColor
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeProgressBentoCard(
                        progressFraction = progressFraction,
                        showLoadingRing = showLoadingRing,
                        currentProgress = currentProgress,
                        dailyGoal = dailyGoal,
                        primaryModeColor = primaryModeColor,
                        surfaceColor = surfaceColor,
                        textMain = textMain,
                        textSub = textSub,
                        textMuted = textMuted,
                        isDark = isDark,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeReviewBentoCard(
                            itemsDue = itemsDue,
                            reviewedToday = reviewedToday,
                            reviewColor = reviewColor,
                            surfaceColor = surfaceColor,
                            textMain = textMain,
                            textSub = textSub,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        HomeCompletionBentoCard(
                            dailyCompletionRate = dailyCompletionRate,
                            completionColor = completionColor,
                            surfaceColor = surfaceColor,
                            textMain = textMain,
                            textSub = textSub,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            BentoStartButton(
                btnColor = primaryModeColor,
                currentProgress = currentProgress,
                reviewedToday = reviewedToday,
                hasActiveSession = hasActiveSession,
                readinessState = readinessState,
                isDark = isDark,
                onClick = onStartLearning,
                onRequestOfflineBypass = onRequestOfflineBypass
            )
        }

        Column(modifier = Modifier.graphicsLayer {}) {
            HomeSectionTitle(text = stringResource(R.string.title_learning_resources))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeHeatmapBannerCard(
                    heatmapColor = heatmapColor,
                    surfaceColor = surfaceColor,
                    dividerColor = dividerColor,
                    textMain = textMain,
                    textSub = textSub,
                    isDark = isDark,
                    onClick = onNavigateToHeatmap
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeSquareResourceItem(
                        title = stringResource(R.string.menu_kana_chart_title),
                        subtitle = stringResource(R.string.menu_kana_chart_subtitle),
                        icon = Icons.Rounded.Translate,
                        iconColor = kanaColor,
                        surfaceColor = surfaceColor,
                        textMain = textMain,
                        textSub = textSub,
                        isDark = isDark,
                        onClick = onNavigateToKanaChart,
                        modifier = Modifier.weight(1f).aspectRatio(1.3f)
                    )
                    HomeSquareResourceItem(
                        title = stringResource(R.string.home_menu_verb_conjugation_title),
                        subtitle = stringResource(R.string.home_menu_verb_conjugation_subtitle),
                        icon = Icons.Rounded.Transform,
                        iconColor = verbColor,
                        surfaceColor = surfaceColor,
                        textMain = textMain,
                        textSub = textSub,
                        isDark = isDark,
                        onClick = onNavigateToVerbHandbook,
                        modifier = Modifier.weight(1f).aspectRatio(1.3f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeSquareResourceItem(
                        title = stringResource(R.string.menu_ai_workshop_title),
                        subtitle = stringResource(R.string.menu_ai_workshop_subtitle),
                        icon = Icons.Rounded.AutoAwesome,
                        iconColor = aiWorkshopColor,
                        surfaceColor = surfaceColor,
                        textMain = textMain,
                        textSub = textSub,
                        isDark = isDark,
                        onClick = onNavigateToAIWorkshop,
                        modifier = Modifier.weight(1f).aspectRatio(1.3f)
                    )
                    HomeSquareResourceItem(
                        title = stringResource(R.string.home_menu_ai_reading_title),
                        subtitle = stringResource(R.string.home_menu_ai_reading_subtitle),
                        icon = Icons.Rounded.MenuBook,
                        iconColor = aiReadingColor,
                        surfaceColor = surfaceColor,
                        textMain = textMain,
                        textSub = textSub,
                        isDark = isDark,
                        onClick = onNavigateToAIReading,
                        modifier = Modifier.weight(1f).aspectRatio(1.3f)
                    )
                }
            }
        }
    }
}

/**
 * 平板竖屏布局（横向三列进度 + 单行5项资源）
 */
@Composable
private fun TabletPortraitHomeLayout(
    greeting: String,
    subGreeting: String,
    username: String,
    avatarUrl: String?,
    onNavigateToProfile: () -> Unit,
    dailyStreak: Int,
    learningMode: LearningMode,
    progressFraction: Float,
    showLoadingRing: Boolean,
    currentProgress: Int,
    dailyGoal: Int,
    itemsDue: Int,
    reviewedToday: Int,
    hasActiveSession: Boolean = false,
    dailyCompletionRate: Int,
    readinessState: HomeReadinessState,
    isCloudSessionExpired: Boolean,
    onNavigateToReLogin: () -> Unit,
    primaryModeColor: Color,
    reviewColor: Color,
    completionColor: Color,
    heatmapColor: Color,
    kanaColor: Color,
    verbColor: Color,
    aiWorkshopColor: Color,
    aiReadingColor: Color,
    surfaceColor: Color,
    textMain: Color,
    textSub: Color,
    textMuted: Color,
    isDark: Boolean,
    statusBarHeight: androidx.compose.ui.unit.Dp,
    navigationBarHeight: androidx.compose.ui.unit.Dp,
    onModeChanged: (LearningMode) -> Unit,
    onStartLearning: () -> Unit,
    onRequestOfflineBypass: () -> Unit,
    onNavigateToHeatmap: () -> Unit,
    onNavigateToKanaChart: () -> Unit,
    onNavigateToVerbHandbook: () -> Unit,
    onNavigateToAIWorkshop: () -> Unit,
    onNavigateToAIReading: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = statusBarHeight + 16.dp,
                bottom = navigationBarHeight + 110.dp
            ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        HomeGreetingHeader(
            greeting = greeting,
            subGreeting = subGreeting,
            username = username,
            avatarUrl = avatarUrl,
            textMain = textMain,
            textSub = textSub,
            textMuted = textMuted,
            onNavigateToProfile = onNavigateToProfile
        )

        AnimatedVisibility(visible = isCloudSessionExpired) {
            HomeSessionExpiredBannerCard(
                surfaceColor = surfaceColor,
                textMain = textMain,
                textSub = textSub,
                isDark = isDark,
                onClick = onNavigateToReLogin
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HomeControlCard(
                dailyStreak = dailyStreak,
                learningMode = learningMode,
                isDark = isDark,
                onModeChanged = onModeChanged,
                surfaceColor = surfaceColor
            )

            // 进度卡片改成横向三列并排
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HomeProgressBentoCard(
                    progressFraction = progressFraction,
                    showLoadingRing = showLoadingRing,
                    currentProgress = currentProgress,
                    dailyGoal = dailyGoal,
                    primaryModeColor = primaryModeColor,
                    surfaceColor = surfaceColor,
                    textMain = textMain,
                    textSub = textSub,
                    textMuted = textMuted,
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                HomeReviewBentoCard(
                    itemsDue = itemsDue,
                    reviewedToday = reviewedToday,
                    reviewColor = reviewColor,
                    surfaceColor = surfaceColor,
                    textMain = textMain,
                    textSub = textSub,
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                HomeCompletionBentoCard(
                    dailyCompletionRate = dailyCompletionRate,
                    completionColor = completionColor,
                    surfaceColor = surfaceColor,
                    textMain = textMain,
                    textSub = textSub,
                    isDark = isDark,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            BentoStartButton(
                btnColor = primaryModeColor,
                currentProgress = currentProgress,
                reviewedToday = reviewedToday,
                hasActiveSession = hasActiveSession,
                readinessState = readinessState,
                isDark = isDark,
                onClick = onStartLearning,
                onRequestOfflineBypass = onRequestOfflineBypass
            )
        }

        // 学习资源横向排列（根据可用宽度一行5列自动排布）
        Column {
            HomeSectionTitle(text = stringResource(R.string.title_learning_resources))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeCompactResourceItem(
                    title = stringResource(R.string.title_heatmap),
                    icon = Icons.Rounded.EmojiEvents,
                    iconColor = heatmapColor,
                    surfaceColor = surfaceColor,
                    textMain = textMain,
                    isDark = isDark,
                    onClick = onNavigateToHeatmap,
                    modifier = Modifier.weight(1f)
                )
                HomeCompactResourceItem(
                    title = stringResource(R.string.menu_kana_chart_title),
                    icon = Icons.Rounded.Translate,
                    iconColor = kanaColor,
                    surfaceColor = surfaceColor,
                    textMain = textMain,
                    isDark = isDark,
                    onClick = onNavigateToKanaChart,
                    modifier = Modifier.weight(1f)
                )
                HomeCompactResourceItem(
                    title = stringResource(R.string.home_menu_verb_conjugation_title),
                    icon = Icons.Rounded.Transform,
                    iconColor = verbColor,
                    surfaceColor = surfaceColor,
                    textMain = textMain,
                    isDark = isDark,
                    onClick = onNavigateToVerbHandbook,
                    modifier = Modifier.weight(1f)
                )
                HomeCompactResourceItem(
                    title = stringResource(R.string.menu_ai_workshop_title),
                    icon = Icons.Rounded.AutoAwesome,
                    iconColor = aiWorkshopColor,
                    surfaceColor = surfaceColor,
                    textMain = textMain,
                    isDark = isDark,
                    onClick = onNavigateToAIWorkshop,
                    modifier = Modifier.weight(1f)
                )
                HomeCompactResourceItem(
                    title = stringResource(R.string.home_menu_ai_reading_title),
                    icon = Icons.Rounded.MenuBook,
                    iconColor = aiReadingColor,
                    surfaceColor = surfaceColor,
                    textMain = textMain,
                    isDark = isDark,
                    onClick = onNavigateToAIReading,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * 平板横屏双栏自适应布局（左栏今日学习 + 右栏学习资源）
 */
@Composable
private fun TabletLandscapeHomeLayout(
    greeting: String,
    subGreeting: String,
    username: String,
    avatarUrl: String?,
    onNavigateToProfile: () -> Unit,
    dailyStreak: Int,
    learningMode: LearningMode,
    progressFraction: Float,
    showLoadingRing: Boolean,
    currentProgress: Int,
    dailyGoal: Int,
    itemsDue: Int,
    reviewedToday: Int,
    hasActiveSession: Boolean = false,
    dailyCompletionRate: Int,
    readinessState: HomeReadinessState,
    isCloudSessionExpired: Boolean,
    onNavigateToReLogin: () -> Unit,
    primaryModeColor: Color,
    reviewColor: Color,
    completionColor: Color,
    heatmapColor: Color,
    kanaColor: Color,
    verbColor: Color,
    aiWorkshopColor: Color,
    aiReadingColor: Color,
    surfaceColor: Color,
    dividerColor: Color,
    textMain: Color,
    textSub: Color,
    textMuted: Color,
    isDark: Boolean,
    statusBarHeight: androidx.compose.ui.unit.Dp,
    navigationBarHeight: androidx.compose.ui.unit.Dp,
    onModeChanged: (LearningMode) -> Unit,
    onStartLearning: () -> Unit,
    onRequestOfflineBypass: () -> Unit,
    onNavigateToHeatmap: () -> Unit,
    onNavigateToKanaChart: () -> Unit,
    onNavigateToVerbHandbook: () -> Unit,
    onNavigateToAIWorkshop: () -> Unit,
    onNavigateToAIReading: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = statusBarHeight + 16.dp,
                bottom = navigationBarHeight + 110.dp
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 顶部通栏问候区
        HomeGreetingHeader(
            greeting = greeting,
            subGreeting = subGreeting,
            username = username,
            avatarUrl = avatarUrl,
            textMain = textMain,
            textSub = textSub,
            textMuted = textMuted,
            onNavigateToProfile = onNavigateToProfile
        )

        AnimatedVisibility(visible = isCloudSessionExpired) {
            HomeSessionExpiredBannerCard(
                surfaceColor = surfaceColor,
                textMain = textMain,
                textSub = textSub,
                isDark = isDark,
                onClick = onNavigateToReLogin
            )
        }

        // 顶部通栏功能控制条（连续天数与模式切换器）
        HomeControlCard(
            dailyStreak = dailyStreak,
            learningMode = learningMode,
            isDark = isDark,
            onModeChanged = onModeChanged,
            surfaceColor = surfaceColor
        )

        // 双栏布局：左右协同约束对齐，底边严格水平平齐
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 左栏：今日学习（占 0.50f）
            Column(
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeSectionTitle(text = stringResource(R.string.title_today_learning))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeProgressBentoCard(
                            progressFraction = progressFraction,
                            showLoadingRing = showLoadingRing,
                            currentProgress = currentProgress,
                            dailyGoal = dailyGoal,
                            primaryModeColor = primaryModeColor,
                            surfaceColor = surfaceColor,
                            textMain = textMain,
                            textSub = textSub,
                            textMuted = textMuted,
                            isDark = isDark,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HomeReviewBentoCard(
                                itemsDue = itemsDue,
                                reviewedToday = reviewedToday,
                                reviewColor = reviewColor,
                                surfaceColor = surfaceColor,
                                textMain = textMain,
                                textSub = textSub,
                                isDark = isDark,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            HomeCompletionBentoCard(
                                dailyCompletionRate = dailyCompletionRate,
                                completionColor = completionColor,
                                surfaceColor = surfaceColor,
                                textMain = textMain,
                                textSub = textSub,
                                isDark = isDark,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                BentoStartButton(
                    btnColor = primaryModeColor,
                    currentProgress = currentProgress,
                    reviewedToday = reviewedToday,
                    hasActiveSession = hasActiveSession,
                    readinessState = readinessState,
                    isDark = isDark,
                    onClick = onStartLearning,
                    onRequestOfflineBypass = onRequestOfflineBypass
                )
            }

            // 右栏：学习资源（占 0.50f）
            Column(
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeSectionTitle(text = stringResource(R.string.title_learning_resources))

                HomeHeatmapBannerCard(
                    heatmapColor = heatmapColor,
                    surfaceColor = surfaceColor,
                    dividerColor = dividerColor,
                    textMain = textMain,
                    textSub = textSub,
                    isDark = isDark,
                    onClick = onNavigateToHeatmap
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .defaultMinSize(minHeight = 150.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeSquareResourceItem(
                        title = stringResource(R.string.menu_kana_chart_title),
                        subtitle = stringResource(R.string.menu_kana_chart_subtitle),
                        icon = Icons.Rounded.Translate,
                        iconColor = kanaColor,
                        surfaceColor = surfaceColor,
                        textMain = textMain,
                        textSub = textSub,
                        isDark = isDark,
                        onClick = onNavigateToKanaChart,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    HomeSquareResourceItem(
                        title = stringResource(R.string.home_menu_verb_conjugation_title),
                        subtitle = stringResource(R.string.home_menu_verb_conjugation_subtitle),
                        icon = Icons.Rounded.Transform,
                        iconColor = verbColor,
                        surfaceColor = surfaceColor,
                        textMain = textMain,
                        textSub = textSub,
                        isDark = isDark,
                        onClick = onNavigateToVerbHandbook,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .defaultMinSize(minHeight = 150.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeSquareResourceItem(
                        title = stringResource(R.string.menu_ai_workshop_title),
                        subtitle = stringResource(R.string.menu_ai_workshop_subtitle),
                        icon = Icons.Rounded.AutoAwesome,
                        iconColor = aiWorkshopColor,
                        surfaceColor = surfaceColor,
                        textMain = textMain,
                        textSub = textSub,
                        isDark = isDark,
                        onClick = onNavigateToAIWorkshop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    HomeSquareResourceItem(
                        title = stringResource(R.string.home_menu_ai_reading_title),
                        subtitle = stringResource(R.string.home_menu_ai_reading_subtitle),
                        icon = Icons.Rounded.MenuBook,
                        iconColor = aiReadingColor,
                        surfaceColor = surfaceColor,
                        textMain = textMain,
                        textSub = textSub,
                        isDark = isDark,
                        onClick = onNavigateToAIReading,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

/**
 * 顶栏问候行
 */
@Composable
private fun HomeGreetingHeader(
    greeting: String,
    subGreeting: String,
    username: String,
    avatarUrl: String?,
    textMain: Color,
    textSub: Color,
    textMuted: Color,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .graphicsLayer {}
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp)
        ) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = NotoSerifJP
                ),
                color = textMain,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.basicMarquee(),
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subGreeting,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp
                ),
                color = textSub,
                maxLines = 1
            )
        }
        AvatarImage(
            username = username,
            avatarPath = avatarUrl,
            size = 44.dp,
            borderWidth = 2.dp,
            borderColor = textMuted.copy(alpha = 0.3f),
            padding = 2.dp,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onNavigateToProfile
            )
        )
    }
}

/**
 * 连续学习天数与学习模式控制卡片
 */
@Composable
private fun HomeControlCard(
    dailyStreak: Int,
    learningMode: LearningMode,
    isDark: Boolean,
    onModeChanged: (LearningMode) -> Unit,
    surfaceColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(surfaceColor, RoundedRectangle(24.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val badgeBgColor = if (isDark) BentoColors.SegmentTrackDark else MaterialTheme.colorScheme.surfaceVariant
            val textColor = MaterialTheme.colorScheme.onSurface

            StreakBadgeWithEasterEgg(
                streakDays = dailyStreak,
                badgeBgColor = badgeBgColor,
                textColor = textColor
            )
            Spacer(modifier = Modifier.weight(1f))
            val modeOptions = listOf(
                stringResource(R.string.mode_word),
                stringResource(R.string.mode_grammar)
            )
            val modeIndex = if (learningMode == LearningMode.Word) 0 else 1
            BentoAnimatedSegmentedControl(
                options = modeOptions,
                selectedIndex = modeIndex,
                isDark = isDark,
                onOptionSelected = { index ->
                    onModeChanged(if (index == 0) LearningMode.Word else LearningMode.Grammar)
                }
            )
        }
    }
}

/**
 * 今日新学进度大卡片
 */
@Composable
private fun HomeProgressBentoCard(
    progressFraction: Float,
    showLoadingRing: Boolean,
    currentProgress: Int,
    dailyGoal: Int,
    primaryModeColor: Color,
    surfaceColor: Color,
    textMain: Color,
    textSub: Color,
    textMuted: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedRectangle(24.dp),
        color = surfaceColor,
        shadowElevation = 0.dp,
        modifier = modifier
            .softCardShadow(borderRadius = 24.dp, isDark = isDark)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(vertical = 24.dp, horizontal = 16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.home_bento_learn_progress_title),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = textSub
            )
            Spacer(Modifier.height(16.dp))
            Box(contentAlignment = Alignment.Center) {
                NemoCircularProgress(
                    progress = progressFraction,
                    isLoading = showLoadingRing,
                    modifier = Modifier.size(100.dp),
                    color = primaryModeColor,
                    trackColor = primaryModeColor.copy(alpha = if (isDark) 0.15f else 0.12f)
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = !showLoadingRing,
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut()
                ) {
                    Text(
                        text = "$currentProgress",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = Rubik,
                            fontWeight = FontWeight.Bold
                        ),
                        color = textMain
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.home_bento_learn_goal_format, dailyGoal),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = textMuted
            )
        }
    }
}

/**
 * 待复习卡片
 */
@Composable
private fun HomeReviewBentoCard(
    itemsDue: Int,
    reviewedToday: Int,
    reviewColor: Color,
    surfaceColor: Color,
    textMain: Color,
    textSub: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedRectangle(24.dp),
        color = surfaceColor,
        shadowElevation = 0.dp,
        modifier = modifier
            .softCardShadow(borderRadius = 24.dp, isDark = isDark)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Center
        ) {
            HomeSquircleIconBox(
                icon = Icons.Rounded.Restore,
                iconColor = reviewColor,
                containerSize = 36.dp,
                iconSize = 24.dp,
                cornerRadius = 10.dp
            )
            Spacer(Modifier.height(12.dp))
            val reviewTotal = reviewedToday + itemsDue

            if (itemsDue > 0) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontFamily = Rubik,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp
                            )
                        ) {
                            append(reviewedToday.toString())
                        }
                        withStyle(
                            SpanStyle(
                                fontFamily = Rubik,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = textSub
                            )
                        ) {
                            append("/$reviewTotal")
                        }
                    },
                    color = textMain
                )
            } else {
                Text(
                    text = stringResource(R.string.home_bento_review_empty),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = textMain
                )
            }
            Text(
                text = stringResource(R.string.home_bento_review_progress_title),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = textSub
            )
        }
    }
}

/**
 * 新学达成率卡片
 */
@Composable
private fun HomeCompletionBentoCard(
    dailyCompletionRate: Int,
    completionColor: Color,
    surfaceColor: Color,
    textMain: Color,
    textSub: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedRectangle(24.dp),
        color = surfaceColor,
        shadowElevation = 0.dp,
        modifier = modifier
            .softCardShadow(borderRadius = 24.dp, isDark = isDark)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Center
        ) {
            HomeSquircleIconBox(
                icon = Icons.Rounded.CheckCircle,
                iconColor = completionColor,
                containerSize = 36.dp,
                iconSize = 24.dp,
                cornerRadius = 10.dp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontFamily = Rubik,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp
                        )
                    ) {
                        append(dailyCompletionRate.toString())
                    }
                    withStyle(
                        SpanStyle(
                            fontFamily = Rubik,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = textSub
                        )
                    ) {
                        append("%")
                    }
                },
                color = textMain
            )
            Text(
                text = stringResource(R.string.label_completion_rate),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = textSub
            )
        }
    }
}

/**
 * 热力图全宽大卡片
 */
@Composable
private fun HomeHeatmapBannerCard(
    heatmapColor: Color,
    surfaceColor: Color,
    dividerColor: Color,
    textMain: Color,
    textSub: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .softCardShadow(borderRadius = 24.dp, isDark = isDark)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        shape = RoundedRectangle(24.dp),
        color = surfaceColor,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HomeSquircleIconBox(
                    icon = Icons.Rounded.EmojiEvents,
                    iconColor = heatmapColor,
                    containerSize = 42.dp,
                    iconSize = 28.dp,
                    cornerRadius = 12.dp
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = stringResource(R.string.title_heatmap),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = textMain
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.desc_heatmap),
                        style = MaterialTheme.typography.labelMedium,
                        color = textSub
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = dividerColor
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = textSub,
                    modifier = Modifier.padding(8.dp).size(20.dp)
                )
            }
        }
    }
}

/**
 * 学习资源网格卡片（五十音图、动词活用、AI工坊、AI阅读）
 */
@Composable
private fun HomeSquareResourceItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    surfaceColor: Color,
    textMain: Color,
    textSub: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        shape = RoundedRectangle(24.dp),
        color = surfaceColor,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                HomeSquircleIconBox(
                    icon = icon,
                    iconColor = iconColor,
                    containerSize = 36.dp,
                    iconSize = 24.dp,
                    cornerRadius = 10.dp
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = null,
                    tint = textSub.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = textMain,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = textSub,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 平板竖屏专用的自适应横向5项紧凑资源卡片
 */
@Composable
private fun HomeCompactResourceItem(
    title: String,
    icon: ImageVector,
    iconColor: Color,
    surfaceColor: Color,
    textMain: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .softCardShadow(borderRadius = 20.dp, isDark = isDark)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        shape = RoundedRectangle(20.dp),
        color = surfaceColor,
        shadowElevation = 0.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            HomeSquircleIconBox(
                icon = icon,
                iconColor = iconColor,
                containerSize = 40.dp,
                iconSize = 24.dp,
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                color = textMain,
                maxLines = 1
            )
        }
    }
}

/**
 * 带有平滑弹性滑动指示器的切换组件
 */
@Composable
private fun BentoAnimatedSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    isDark: Boolean,
    onOptionSelected: (Int) -> Unit
) {
    val trackColor = if (isDark) BentoColors.SegmentTrackDark else MaterialTheme.colorScheme.surfaceVariant
    val pillColor = if (isDark) BentoColors.SegmentThumbDark else BentoColors.Surface

    Surface(
        shape = CircleShape,
        color = trackColor
    ) {
        BoxWithConstraints(
            modifier = Modifier.padding(3.dp).height(32.dp)
        ) {
            val optionWidth = 60.dp

            // 滑动指示器位置动画 (弹性 Spring 动画)
            val indicatorOffset by animateDpAsState(
                targetValue = optionWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
                label = "indicatorOffset"
            )

            // 背景滑块 (Pill)
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(optionWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = if (isDark) 2.dp else 1.dp,
                        shape = CircleShape,
                        clip = false
                    )
                    .clip(CircleShape)
                    .background(pillColor)
            )

            Row {
                options.forEachIndexed { index, text ->
                    val isSelected = selectedIndex == index
                    val textMain = if (isDark) MaterialTheme.colorScheme.onSurface else BentoColors.TextMain
                    val textSub = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BentoColors.TextSub
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) textMain else textSub,
                        animationSpec = tween(300),
                        label = "textColor_$index"
                    )

                    Box(
                        modifier = Modifier
                            .width(optionWidth)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onOptionSelected(index) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = text,
                            color = textColor,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

private val BentoStartShape = RoundedRectangle(24.dp)

@Composable
private fun BentoStartButton(
    btnColor: Color,
    currentProgress: Int,
    reviewedToday: Int = 0,
    hasActiveSession: Boolean = false,
    readinessState: HomeReadinessState,
    isDark: Boolean,
    onClick: () -> Unit,
    onRequestOfflineBypass: () -> Unit = {}
) {
    val isReady = readinessState == HomeReadinessState.Ready
    val isFailed = readinessState == HomeReadinessState.SyncFailed ||
        readinessState == HomeReadinessState.ForegroundSyncFailed
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    val isTransitionSettled = rememberIsTransitionSettled()
    val isDecorativePaused = LocalDecorativeAnimationsPaused.current?.value == true
    val shouldRun = isReady && lifecycleState.isAtLeast(Lifecycle.State.RESUMED) && isTransitionSettled && !isDecorativePaused
    val shouldRunState = rememberUpdatedState(shouldRun)

    val pulseAlpha = remember { Animatable(1f) }
    val shimmerProgress = remember { Animatable(-1.5f) }

    LaunchedEffect(shouldRun) {
        if (shouldRun) {
            launch {
                pulseAlpha.snapTo(1f)
                pulseAlpha.animateTo(
                    targetValue = 0.4f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
            }
            launch {
                shimmerProgress.snapTo(-1.5f)
                shimmerProgress.animateTo(
                    targetValue = 2.5f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 2400, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    )
                )
            }
        } else {
            pulseAlpha.snapTo(1f)
            shimmerProgress.snapTo(-1.5f)
        }
    }

    val isLearned = currentProgress > 0 || reviewedToday > 0 || hasActiveSession
    val buttonText = when (readinessState) {
        HomeReadinessState.PreparingDictionary -> stringResource(R.string.home_btn_preparing_dictionary)
        HomeReadinessState.SyncingUserData -> stringResource(R.string.home_btn_syncing_data)
        HomeReadinessState.SyncFailed -> stringResource(R.string.home_btn_sync_retry)
        HomeReadinessState.ForegroundSyncFailed -> stringResource(R.string.home_btn_foreground_sync_retry)
        HomeReadinessState.Ready -> if (isLearned) stringResource(R.string.btn_continue_home) else stringResource(R.string.btn_start_home)
    }
    val effectiveBtnColor = if (isReady) btnColor else btnColor.copy(alpha = 0.72f)
    val iconVector = when {
        isFailed -> Icons.Rounded.Refresh
        else -> if (isLearned) Icons.Rounded.KeyboardDoubleArrowRight else Icons.Rounded.PlayArrow
    }
    val iconPainter = rememberVectorPainter(iconVector)
    val whiteColorFilter = remember { ColorFilter.tint(Color.White) }
    val shimmerAlpha = if (isDark) 0.15f else 0.25f

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .softCardShadow(borderRadius = 24.dp, isDark = isDark),
            backgroundColor = effectiveBtnColor,
            shape = BentoStartShape,
            elevation = 0.dp,
            clipToShape = false
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = Color.White
                )
                if (readinessState == HomeReadinessState.PreparingDictionary || readinessState == HomeReadinessState.SyncingUserData) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(24.dp)
                            .graphicsLayer {
                                alpha = if (shouldRunState.value) pulseAlpha.value else 1f
                            }
                            .drawBehind {
                                with(iconPainter) {
                                    draw(
                                        size = size,
                                        colorFilter = whiteColorFilter
                                    )
                                }
                            }
                    )
                }
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        clip = true
                        shape = BentoStartShape
                    }
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            val active = shouldRunState.value
                            alpha = if (active) 1f else 0f
                            translationX = if (active) shimmerProgress.value * size.width else 0f
                        }
                        .drawWithCache {
                            val dx = size.width * 0.4f
                            val dy = size.height * 1.2f
                            val safeDx = dx.coerceAtLeast(1f)
                            val leftPad = (size.height * dy / safeDx) + 2f
                            val rightPad = (dy * dy / safeDx) + 2f
                            val rectWidth = maxOf(size.width, leftPad + dx + rightPad)
                            val shimmerBrush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0f),
                                    Color.White.copy(alpha = shimmerAlpha),
                                    Color.White.copy(alpha = 0f)
                                ),
                                start = Offset(leftPad, 0f),
                                end = Offset(leftPad + dx, dy)
                            )
                            onDrawBehind {
                                drawRect(
                                    brush = shimmerBrush,
                                    topLeft = Offset.Zero,
                                    size = Size(rectWidth, size.height)
                                )
                            }
                        }
                )
            }
        }

        AnimatedVisibility(visible = readinessState == HomeReadinessState.ForegroundSyncFailed) {
            Text(
                text = stringResource(R.string.home_btn_offline_bypass),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clip(Capsule())
                    .clickable(onClick = onRequestOfflineBypass)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun OfflineBypassConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedRectangle(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.home_offline_bypass_dialog_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = stringResource(R.string.home_offline_bypass_dialog_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.home_offline_bypass_dialog_confirm),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.home_offline_bypass_dialog_cancel),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    )
}

@Composable
private fun HomeSessionExpiredBannerCard(
    surfaceColor: Color,
    textMain: Color,
    textSub: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val warningColor = if (isDark) SystemColors.OrangeDark else SystemColors.Orange
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .softCardShadow(borderRadius = 24.dp, isDark = isDark)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        shape = RoundedRectangle(24.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, warningColor.copy(alpha = if (isDark) 0.35f else 0.25f)),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HomeSquircleIconBox(
                icon = Icons.Rounded.CloudOff,
                iconColor = warningColor,
                containerSize = 36.dp,
                iconSize = 24.dp,
                cornerRadius = 10.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_session_expired_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = textMain,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.home_session_expired_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = textSub,
                    maxLines = 2
                )
            }
            Surface(
                shape = Capsule(),
                color = warningColor.copy(alpha = if (isDark) 0.20f else 0.14f)
            ) {
                Text(
                    text = stringResource(R.string.home_session_expired_action),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = warningColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

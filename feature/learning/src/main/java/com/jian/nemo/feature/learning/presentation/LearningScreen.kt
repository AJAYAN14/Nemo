package com.jian.nemo.feature.learning.presentation

import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.designsystem.theme.LearningPalette

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.ui.text.style.TextAlign
import com.jian.nemo.core.ui.component.common.SharedHeaderAction
import com.jian.nemo.core.ui.component.common.SharedHeaderGroup
import com.jian.nemo.core.ui.component.common.TopProgressiveBlurContainer
import com.jian.nemo.core.ui.component.surface.NemoToolbarActionStyle
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.jian.nemo.feature.learning.R
import androidx.compose.runtime.CompositionLocalProvider
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.jian.nemo.core.ui.component.ContentReportDialog
import com.jian.nemo.core.ui.component.NemoDialog
import com.jian.nemo.core.domain.model.LearningMode
import androidx.compose.animation.*
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.feature.learning.presentation.components.common.ActiveNativeLearnMenuActionHandler
import com.jian.nemo.feature.learning.presentation.components.common.ActiveNativeLearnMenuAnchorCenter
import com.jian.nemo.feature.learning.presentation.components.common.ActiveNativeLearnMenuItems
import com.jian.nemo.feature.learning.presentation.components.common.ActiveNativeLearnMenuOpenState
import com.jian.nemo.feature.learning.presentation.components.common.AnimatedMenuCloseIcon
import com.jian.nemo.feature.learning.presentation.components.common.LearningFinishedContent
import com.jian.nemo.feature.learning.presentation.components.common.LearnHeaderMoreMenu
import com.jian.nemo.feature.learning.presentation.components.common.LearnHeaderMoreMenuButton
import com.jian.nemo.feature.learning.presentation.components.common.LearnHeaderMoreMenuOverlay
import com.jian.nemo.feature.learning.presentation.components.dialogs.LearningOverviewDialog
import com.jian.nemo.core.ui.component.common.SharedHeaderMenuSpec
import com.jian.nemo.core.ui.component.common.LocalLiquidMenuAnchorBounds
import androidx.compose.ui.geometry.Rect
import com.jian.nemo.feature.learning.presentation.components.common.WaitingBackground
import com.jian.nemo.feature.learning.presentation.components.common.WaitingContent
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBackground
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBackgroundDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCard
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import com.jian.nemo.core.ui.component.dialog.TypingPracticeDialog
import com.jian.nemo.feature.learning.presentation.components.cards.GrammarLearningView
import com.jian.nemo.feature.learning.presentation.components.cards.WordLearningView
import com.jian.nemo.feature.learning.presentation.components.common.LearningStatusBar
import com.jian.nemo.feature.learning.presentation.components.common.NemoWhiteboard
import com.jian.nemo.feature.learning.presentation.components.guide.RatingGuideScreen
import com.jian.nemo.feature.learning.presentation.components.srs.SRSActionArea
import com.jian.nemo.core.ui.component.animation.NemoChasingDotsLoader
import com.jian.nemo.core.ui.component.common.CommonHeader


@Composable

fun LearningScreen(
    viewModel: LearningViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    initialMode: LearningMode = LearningMode.Word
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(key1 = initialMode) {
        viewModel.onEvent(LearningEvent.StartLearning(initialMode))
    }

    // 🆕 监听生命周期与离开事件，确保“学习用时”只在用户停留于学习界面时计算
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    viewModel.onEvent(LearningEvent.ResumeTimer)
                }
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
                    viewModel.onEvent(LearningEvent.PauseTimer)
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onEvent(LearningEvent.PauseTimer)
        }
    }

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5
    val isWaiting = uiState.status == LearningStatus.Waiting
    val isFinished = uiState.status != LearningStatus.Loading &&
            uiState.status != LearningStatus.Idle &&
            !isWaiting &&
            ((uiState.learningMode == LearningMode.Word && uiState.currentWord == null) ||
             (uiState.learningMode == LearningMode.Grammar && uiState.currentGrammar == null))
    val isPlainCanvas = !isWaiting && !isFinished
    val backgroundColor = when {
        isPlainCanvas -> if (isDarkTheme) NemoSurfaceBackgroundDark else NemoSurfaceCard
        isFinished -> if (isDarkTheme) LearningPalette.WaitingBgDark else LearningPalette.WaitingBgLight
        else -> MaterialTheme.colorScheme.screenBackground
    }

    // 状态
    var showRatingGuide by rememberSaveable { mutableStateOf(false) }
    var showAnswerDelayHint by rememberSaveable { mutableStateOf(false) }
    var showAnswerDelayHintSec by rememberSaveable { mutableStateOf(1) }
    var showBuryConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var showSuspendConfirmDialog by rememberSaveable { mutableStateOf(false) }

    val delayDurationLabel = when (uiState.showAnswerDelayMs) {
        2000L -> "2s"
        3000L -> "3s"
        4000L -> "4s"
        5000L -> "5s"
        else -> "${uiState.showAnswerDelayMs / 1000}s"
    }

    var isMenuExpanded by remember { mutableStateOf(false) }
    var showSharePosterDialog by remember { mutableStateOf(false) }
    var shareSavedMessage by remember { mutableStateOf<String?>(null) }
    var triggerWaitingBlast by remember { mutableStateOf<(() -> Unit)?>(null) }

    val remainingTaskCount = if (uiState.learningMode == LearningMode.Word)
        uiState.wordList.size
    else
        uiState.grammarList.size

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val isTabletLandscape = configuration.screenWidthDp >= 600 &&
        configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val statusBarTopPx = with(density) { statusBarTop.toPx() }
    val defaultAnchor = remember(screenWidthPx, statusBarTopPx) {
        val buttonSizePx = with(density) { 48.dp.toPx() }
        val rightMarginPx = with(density) { 20.dp.toPx() }
        val topOffsetPx = statusBarTopPx + with(density) { 6.dp.toPx() }
        val left = screenWidthPx - rightMarginPx - buttonSizePx
        Rect(left = left, top = topOffsetPx, right = left + buttonSizePx, bottom = topOffsetPx + buttonSizePx)
    }
    val menuAnchorBounds = remember { mutableStateOf<Rect?>(defaultAnchor) }

    CompositionLocalProvider(
        LocalSettingIconStyle provides uiState.settingIconStyle,
        LocalLiquidMenuAnchorBounds provides menuAnchorBounds
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor)
            ) {
                if (isWaiting) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(statusBarTop + 88.dp)
                            .alpha(if (isMenuExpanded) 0f else 1f)
                            .background(
                                Brush.verticalGradient(
                                    colors = if (isDarkTheme) {
                                        listOf(
                                            Color.White.copy(alpha = 0.08f),
                                            Color.White.copy(alpha = 0.02f),
                                            Color.White.copy(alpha = 0f)
                                        )
                                    } else {
                                        listOf(
                                            Color.White.copy(alpha = 0.85f),
                                            Color.White.copy(alpha = 0.40f),
                                            Color.White.copy(alpha = 0f)
                                        )
                                    }
                                )
                            )
                    )
                }

                // 冷却等待流光背景透明度渐变 (240ms 柔和淡入/淡出)
                val waitingAlpha by animateFloatAsState(
                    targetValue = if (isWaiting) 1f else 0f,
                    animationSpec = tween(durationMillis = 240),
                    label = "waitingBackgroundAlpha"
                )

                // 仅在冷却等待态或其淡出过渡期间按需挂载 WebGL 流光背景
                if (isWaiting || waitingAlpha > 0.001f) {
                    WaitingBackground(
                        isDark = isDarkTheme,
                        isActive = isWaiting,
                        onControllerReady = { trigger ->
                            triggerWaitingBlast = trigger
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(waitingAlpha)
                    )
                }

                // 页面主体内容 (Z = 0，全屏向上贯穿至状态栏，使得可滚动卡片向上滑动时能够穿透进入顶栏背后)
                val isPlainCardActive = isPlainCanvas &&
                        ((uiState.learningMode == LearningMode.Word && uiState.currentWord != null) ||
                         (uiState.learningMode == LearningMode.Grammar && uiState.currentGrammar != null))
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = navBarBottom)
                        .then(
                            if (isPlainCardActive || isFinished) Modifier else Modifier.padding(horizontal = 16.dp)
                        )
                ) {
                    when (uiState.status) {
                        LearningStatus.Loading, LearningStatus.Idle -> {
                            Box(modifier = Modifier.fillMaxSize().padding(top = statusBarTop + 60.dp), contentAlignment = Alignment.Center) {
                                NemoChasingDotsLoader()
                            }
                        }
                        LearningStatus.PreparingData -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = statusBarTop + 60.dp)
                                    .padding(horizontal = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                NemoChasingDotsLoader()
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    text = stringResource(R.string.learning_preparing_dictionary_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.learning_preparing_dictionary_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        LearningStatus.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = statusBarTop + 60.dp)
                                    .padding(horizontal = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.learning_preparing_failed_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = uiState.error ?: stringResource(R.string.learning_preparing_failed_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(onClick = { viewModel.onEvent(LearningEvent.Retry) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = stringResource(R.string.learning_btn_retry_prepare))
                                }
                            }
                        }
                        LearningStatus.Waiting -> {
                            val pendingCount = if (uiState.learningMode == LearningMode.Word) uiState.wordList.size else uiState.grammarList.size
                            val activeQueueCount = (uiState.queueLearningCount + uiState.queueReviewCount + uiState.queueRelearnCount)
                                .let { if (it > 0) it else pendingCount }
                            WaitingContent(
                                until = uiState.waitingUntil,
                                onContinue = { viewModel.onEvent(LearningEvent.ResumeFromWaiting) },
                                onRest = onNavigateBack,
                                completedCount = uiState.completedThisSession,
                                queueCount = activeQueueCount,
                                isDark = isDarkTheme,
                                onTriggerCenterBlast = triggerWaitingBlast,
                                showBackground = false,
                                modifier = Modifier.padding(top = statusBarTop + 60.dp)
                            )
                        }
                        else -> {
                            LearningContent(
                                uiState = uiState,
                                onEvent = viewModel::onEvent,
                                backgroundColor = backgroundColor,
                                isTabletLandscape = isTabletLandscape,
                                showShareDialog = showSharePosterDialog,
                                onDismissShareDialog = { showSharePosterDialog = false },
                                onShareSaveSuccess = { shareSavedMessage = it },
                                onShowAnswerBlocked = { remainingSec ->
                                    showAnswerDelayHintSec = remainingSec
                                    showAnswerDelayHint = true
                                },
                                onBackClick = onNavigateBack,
                                topContentPadding = statusBarTop + 68.dp
                            )
                        }
                    }
                }
            }

            TopProgressiveBlurContainer(
                backgroundColor = backgroundColor,
                bottomPadding = 8.dp,
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                if (isFinished) {
                    val shareDesc = stringResource(R.string.learn_screen_desc_share)
                    CommonHeader(
                        title = "",
                        onBack = onNavigateBack,
                        backgroundColor = Color.Transparent,
                        backButtonSize = 48.dp,
                        chromaticAberration = false,
                        trailingGroups = listOf(
                            SharedHeaderGroup(
                                key = "learning_trailing",
                                actions = listOf(
                                    SharedHeaderAction(
                                        key = "share",
                                        visualKey = "share",
                                        contentDescription = shareDesc,
                                        onClick = { showSharePosterDialog = true }
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_share_glass),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                ),
                                style = NemoToolbarActionStyle.Separated
                            )
                        )
                    )
                } else {
                    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                    var showTodayOverviewDialog by remember { mutableStateOf(false) }
                    val contentColor = MaterialTheme.colorScheme.onSurface
                    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    val headerTitle = if (uiState.learningMode == LearningMode.Word) {
                        stringResource(R.string.learn_common_title_word_learning)
                    } else {
                        stringResource(R.string.learn_common_title_grammar_learning)
                    }
                    val undoDesc = stringResource(R.string.learn_common_desc_undo)
                    val remainingPrefix = stringResource(R.string.learn_common_label_remaining_prefix).trim()
                    val undoAlpha by animateFloatAsState(
                        targetValue = if (uiState.canUndo) 1f else 0.35f,
                        label = "UndoAlpha"
                    )
                    val nativeMenuItems = ActiveNativeLearnMenuItems.value
                    val showMoreMenu = !showRatingGuide

                    CommonHeader(
                        title = headerTitle,
                        onBack = onNavigateBack,
                        backgroundColor = Color.Transparent,
                        backButtonSize = 48.dp,
                        chromaticAberration = false,
                        trailingGroups = buildList {
                            val primaryActions = buildList {
                                add(
                                    SharedHeaderAction(
                                        key = "undo",
                                        visualKey = "undo",
                                        contentDescription = undoDesc,
                                        enabled = uiState.canUndo,
                                        onClick = {
                                            if (uiState.canUndo) {
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                                viewModel.onEvent(LearningEvent.Undo)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(com.jian.nemo.core.designsystem.R.drawable.ic_undo_wght700),
                                            contentDescription = null,
                                            tint = contentColor.copy(alpha = undoAlpha),
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                )
                                if (remainingTaskCount > 0) {
                                    add(
                                        SharedHeaderAction(
                                            key = "remaining",
                                            visualKey = "remaining",
                                            contentDescription = "$remainingPrefix $remainingTaskCount",
                                            onClick = {
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                                showTodayOverviewDialog = true
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = remainingPrefix,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = contentColor.copy(alpha = 0.65f),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "$remainingTaskCount",
                                                    fontSize = 18.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = contentColor.copy(alpha = 0.95f),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                            if (primaryActions.isNotEmpty()) {
                                add(
                                    SharedHeaderGroup(
                                        key = "learning_trailing",
                                        actions = primaryActions,
                                        style = NemoToolbarActionStyle.Separated
                                    )
                                )
                            }
                            if (showMoreMenu) {
                                add(
                                    SharedHeaderGroup(
                                        key = "learning_more",
                                        actions = listOf(
                                            SharedHeaderAction(
                                                key = "more",
                                                visualKey = "more",
                                                contentDescription = "",
                                                onClick = {
                                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                                    isMenuExpanded = !isMenuExpanded
                                                },
                                                menu = if (nativeMenuItems.isNotEmpty()) {
                                                    SharedHeaderMenuSpec(
                                                        items = nativeMenuItems,
                                                        onSelect = { item, _ ->
                                                            ActiveNativeLearnMenuActionHandler.value?.invoke(item.id)
                                                        },
                                                        onOpenChange = { open ->
                                                            ActiveNativeLearnMenuOpenState.value = open
                                                            if (open != isMenuExpanded) {
                                                                isMenuExpanded = open
                                                            }
                                                        },
                                                        onAnchorCenterChanged = { center ->
                                                            ActiveNativeLearnMenuAnchorCenter.value = center
                                                        },
                                                    )
                                                } else {
                                                    null
                                                }
                                            ) {
                                                if (nativeMenuItems.isNotEmpty()) {
                                                    androidx.compose.foundation.Canvas(modifier = Modifier.size(48.dp)) {
                                                        val cx = size.width / 2f
                                                        val cy = size.height / 2f
                                                        val dotRadius = 3.6.dp.toPx()
                                                        val spacing = 8.5.dp.toPx()
                                                        drawCircle(color = contentColor, radius = dotRadius, center = androidx.compose.ui.geometry.Offset(cx - spacing, cy))
                                                        drawCircle(color = contentColor, radius = dotRadius, center = androidx.compose.ui.geometry.Offset(cx, cy))
                                                        drawCircle(color = contentColor, radius = dotRadius, center = androidx.compose.ui.geometry.Offset(cx + spacing, cy))
                                                    }
                                                } else {
                                                    AnimatedMenuCloseIcon(
                                                        isExpanded = isMenuExpanded,
                                                        color = contentColor,
                                                        size = 22.dp
                                                    )
                                                }
                                            }
                                        ),
                                        style = NemoToolbarActionStyle.Separated
                                    )
                                )
                            }
                        }
                    )

                    if (showTodayOverviewDialog) {
                        LearningOverviewDialog(
                            onDismissRequest = { showTodayOverviewDialog = false },
                            learningMode = uiState.learningMode,
                            completedCount = uiState.completedToday,
                            dailyGoal = uiState.dailyGoal,
                            remainingCount = remainingTaskCount,
                            queueNewCount = uiState.queueNewCount,
                            queueLearningCount = uiState.queueLearningCount,
                            queueReviewCount = uiState.queueReviewCount,
                            queueRelearnCount = uiState.queueRelearnCount,
                            isDarkTheme = isDarkTheme
                        )
                    }
                }
            }

            LearnHeaderMoreMenuOverlay(
                isVisible = isMenuExpanded,
                anchorBounds = menuAnchorBounds.value,
                onDismiss = { isMenuExpanded = false },
                remainingCount = remainingTaskCount,
                onSuspend = {
                    isMenuExpanded = false
                    showSuspendConfirmDialog = true
                },
                onBury = {
                    isMenuExpanded = false
                    showBuryConfirmDialog = true
                },
                onReportError = { viewModel.onEvent(LearningEvent.OpenReportErrorDialog) },
                onShowRatingGuide = {
                    isMenuExpanded = false
                    showRatingGuide = true
                },
                isAutoAudioEnabled = uiState.isAutoAudioEnabled,
                onToggleAutoAudio = if (uiState.learningMode == LearningMode.Word) {
                    { viewModel.onEvent(LearningEvent.ToggleAutoPlayAudio(it)) }
                } else null,
                isShowAnswerDelayEnabled = uiState.isShowAnswerDelayEnabled,
                onToggleShowAnswerDelay = { viewModel.onEvent(LearningEvent.ToggleShowAnswerDelay(it)) },
                showAnswerDelayDurationLabel = delayDurationLabel,
                showAnswerDelaySeconds = (uiState.showAnswerDelayMs / 1000).toInt(),
                onSelectShowAnswerDelaySeconds = { sec ->
                    viewModel.onEvent(LearningEvent.SetShowAnswerDelayMs(sec * 1000L))
                    viewModel.onEvent(LearningEvent.ToggleShowAnswerDelay(true))
                },
                isAutoRevealAnswerEnabled = if (uiState.learningMode == LearningMode.Word) uiState.isAutoRevealAnswerEnabled else uiState.isGrammarAutoRevealAnswerEnabled,
                onToggleAutoRevealAnswer = {
                    if (uiState.learningMode == LearningMode.Word) {
                        viewModel.onEvent(LearningEvent.ToggleAutoRevealAnswer(it))
                    } else {
                        viewModel.onEvent(LearningEvent.ToggleGrammarAutoRevealAnswer(it))
                    }
                },
                autoRevealAnswerDurationLabel = "${(if (uiState.learningMode == LearningMode.Word) uiState.autoRevealAnswerMs else uiState.grammarAutoRevealAnswerMs) / 1000}s",
                autoRevealAnswerSeconds = ((if (uiState.learningMode == LearningMode.Word) uiState.autoRevealAnswerMs else uiState.grammarAutoRevealAnswerMs) / 1000).toInt(),
                onSelectAutoRevealAnswerSeconds = { sec ->
                    val ms = sec * 1000L
                    if (uiState.learningMode == LearningMode.Word) {
                        viewModel.onEvent(LearningEvent.SetAutoRevealAnswerMs(ms))
                        viewModel.onEvent(LearningEvent.ToggleAutoRevealAnswer(true))
                    } else {
                        viewModel.onEvent(LearningEvent.SetGrammarAutoRevealAnswerMs(ms))
                        viewModel.onEvent(LearningEvent.ToggleGrammarAutoRevealAnswer(true))
                    }
                },
                isWhiteboardEnabled = isTabletLandscape && uiState.isWhiteboardEnabled,
                onToggleWhiteboard = if (isTabletLandscape) {
                    { viewModel.onEvent(LearningEvent.ToggleWhiteboard(it)) }
                } else null,
                isDarkMode = uiState.isDarkMode,
                onSelectDarkMode = { viewModel.onEvent(LearningEvent.SetDarkMode(it)) },
                onCycleDarkMode = { viewModel.onEvent(LearningEvent.CycleDarkMode) }
            )

            // 动态构建通知列表（最新产生的通知插入在最上方）
            val notificationList = remember(
                uiState.successMessage,
                uiState.error,
                shareSavedMessage,
                showAnswerDelayHint, showAnswerDelayHintSec
            ) {
                buildList {
                    if (shareSavedMessage != null) {
                        add(
                            com.jian.nemo.core.ui.component.common.NemoNotificationData(
                                id = "share_saved_${shareSavedMessage}",
                                message = shareSavedMessage ?: "",
                                type = NemoSnackbarType.SUCCESS,
                                icon = Icons.Rounded.CheckCircle,
                                autoDismissMs = 3000L,
                                onDismiss = { shareSavedMessage = null }
                            )
                        )
                    }
                    if (showAnswerDelayHint) {
                        add(
                            com.jian.nemo.core.ui.component.common.NemoNotificationData(
                                id = "delay_hint",
                                message = context.getString(R.string.learn_screen_delay_hint, showAnswerDelayHintSec),
                                type = NemoSnackbarType.WARNING,
                                icon = Icons.Rounded.AccessTime,
                                autoDismissMs = 4000L,
                                onDismiss = { showAnswerDelayHint = false }
                            )
                        )
                    }
                    if (uiState.error != null) {
                        add(
                            com.jian.nemo.core.ui.component.common.NemoNotificationData(
                                id = "error_${uiState.error}",
                                message = uiState.error ?: "",
                                type = NemoSnackbarType.ERROR,
                                icon = Icons.Rounded.Report,
                                autoDismissMs = 4000L,
                                onDismiss = { viewModel.onEvent(LearningEvent.ClearErrorMessage) }
                            )
                        )
                    }
                    if (uiState.successMessage != null) {
                        add(
                            com.jian.nemo.core.ui.component.common.NemoNotificationData(
                                id = "success_${uiState.successMessage}",
                                message = uiState.successMessage ?: "",
                                type = NemoSnackbarType.SUCCESS,
                                icon = Icons.Rounded.CheckCircle,
                                autoDismissMs = 4000L,
                                onDismiss = { viewModel.onEvent(LearningEvent.ClearSuccessMessage) }
                            )
                        )
                    }
                }
            }

            // 顶部垂直堆叠通知容器（避让顶栏悬浮呈现）
            com.jian.nemo.core.ui.component.common.NemoNotificationStackHost(
                notifications = notificationList,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = statusBarTop + 60.dp + 8.dp)
            )

            // 评分说明覆盖层 (Edge-to-Edge with Animation)
            AnimatedVisibility(
                visible = showRatingGuide,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
            ) {
                RatingGuideScreen(
                    onDismiss = { showRatingGuide = false }
                )
            }

            // 内容报错确认弹窗 (UI/UX Pro Max Style)
            if (uiState.showReportErrorDialog) {
                ContentReportDialog(
                    learningMode = uiState.learningMode,
                    onDismiss = { viewModel.onEvent(LearningEvent.CancelReportErrorDialog) },
                    onConfirm = { errorType, desc -> viewModel.onEvent(LearningEvent.ReportContentError(errorType, desc)) }
                )
            }

            if (showBuryConfirmDialog) {
                NemoDialog(
                    onDismissRequest = { showBuryConfirmDialog = false },
                    title = stringResource(R.string.learn_menu_item_bury),
                    text = stringResource(R.string.learn_screen_dialog_bury_message),
                    confirmText = stringResource(R.string.learn_screen_dialog_bury_confirm),
                    onConfirm = {
                        showBuryConfirmDialog = false
                        viewModel.onEvent(LearningEvent.BuryCurrent)
                    }
                )
            }

            if (showSuspendConfirmDialog) {
                NemoDialog(
                    onDismissRequest = { showSuspendConfirmDialog = false },
                    title = stringResource(R.string.learn_menu_item_suspend),
                    text = stringResource(R.string.learn_screen_dialog_suspend_message),
                    confirmText = stringResource(R.string.learn_screen_dialog_suspend_confirm),
                    isDangerous = true,
                    onConfirm = {
                        showSuspendConfirmDialog = false
                        viewModel.onEvent(LearningEvent.SuspendCurrent)
                    }
                )
            }
        }
    }
}

@Composable
fun LearningContent(
    uiState: LearningUiState,
    onEvent: (LearningEvent) -> Unit,
    backgroundColor: Color, // 显式指定 Color 类型
    isTabletLandscape: Boolean = false,
    showShareDialog: Boolean = false,
    onDismissShareDialog: () -> Unit = {},
    onShareSaveSuccess: ((String) -> Unit)? = null,
    onShowAnswerBlocked: (Int) -> Unit,
    onBackClick: () -> Unit = {},
    topContentPadding: androidx.compose.ui.unit.Dp = 0.dp
) {
    if (uiState.learningMode == LearningMode.Word) {
        WordLearningContent(
            uiState = uiState,
            onEvent = onEvent,
            backgroundColor = backgroundColor, // 新增
            isTabletLandscape = isTabletLandscape,
            showShareDialog = showShareDialog,
            onDismissShareDialog = onDismissShareDialog,
            onShareSaveSuccess = onShareSaveSuccess,
            onShowAnswerBlocked = onShowAnswerBlocked,
            onBackClick = onBackClick,
            topContentPadding = topContentPadding
        )
    } else {
        GrammarLearningContent(
            uiState = uiState,
            onEvent = onEvent,
            backgroundColor = backgroundColor, // 新增
            isTabletLandscape = isTabletLandscape,
            showShareDialog = showShareDialog,
            onDismissShareDialog = onDismissShareDialog,
            onShareSaveSuccess = onShareSaveSuccess,
            onShowAnswerBlocked = onShowAnswerBlocked,
            onBackClick = onBackClick,
            topContentPadding = topContentPadding
        )
    }
}

@Composable
fun WordLearningContent(
    uiState: LearningUiState,
    onEvent: (LearningEvent) -> Unit,
    backgroundColor: Color, // 显式指定 Color 类型
    isTabletLandscape: Boolean = false,
    showShareDialog: Boolean = false,
    onDismissShareDialog: () -> Unit = {},
    onShareSaveSuccess: ((String) -> Unit)? = null,
    onShowAnswerBlocked: (Int) -> Unit,
    onBackClick: () -> Unit = {},
    topContentPadding: androidx.compose.ui.unit.Dp = 0.dp
) {
    // 跟打练习对话框状态
    var showTypingDialog by remember { mutableStateOf(false) }

    val autoRevealAnim = remember { androidx.compose.animation.core.Animatable(1f) }

    AutoRevealEffect(
        itemId = uiState.currentWord?.id,
        currentIndex = uiState.currentIndex,
        sessionProcessedCount = uiState.sessionProcessedCount,
        isAnswerShown = uiState.isAnswerShown,
        status = uiState.status,
        enabled = uiState.isAutoRevealAnswerEnabled,
        durationMs = uiState.autoRevealAnswerMs,
        showAnswerAvailableAt = uiState.showAnswerAvailableAt,
        autoRevealAnim = autoRevealAnim,
        onReveal = { onEvent(LearningEvent.ShowAnswer) }
    )

    // 跟打练习对话框
    if (showTypingDialog && uiState.currentWord != null) {
        TypingPracticeDialog(
            word = uiState.currentWord,
            onDismiss = { showTypingDialog = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val currentWord = uiState.currentWord
        if (currentWord != null) {
            TabletLandscapeWhiteboardLayout(
                showWhiteboard = isTabletLandscape && uiState.isWhiteboardEnabled,
                whiteboardKeyId = currentWord.id,
                selectedPenColorIndex = uiState.whiteboardPenColorIndex,
                onSelectPenColorIndex = { onEvent(LearningEvent.SelectWhiteboardPenColor(it)) },
                topContentPadding = topContentPadding,
                onCloseWhiteboard = { onEvent(LearningEvent.ToggleWhiteboard(false)) }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    modifier = Modifier.fillMaxSize(),
                    targetState = uiState.currentWord to uiState.sessionProcessedCount,
                    transitionSpec = {
                        val animSpec = tween<Float>(durationMillis = 220, easing = FastOutSlowInEasing)
                        val offsetSpec = tween<IntOffset>(durationMillis = 220, easing = FastOutSlowInEasing)
                        if (uiState.slideDirection == SlideDirection.FORWARD) {
                            (slideInHorizontally(animationSpec = offsetSpec) { width -> width } + fadeIn(animationSpec = animSpec)).togetherWith(
                                slideOutHorizontally(animationSpec = offsetSpec) { width -> -width } + fadeOut(animationSpec = animSpec))
                        } else {
                            (slideInHorizontally(animationSpec = offsetSpec) { width -> -width } + fadeIn(animationSpec = animSpec)).togetherWith(
                                slideOutHorizontally(animationSpec = offsetSpec) { width -> width } + fadeOut(animationSpec = animSpec))
                        }.using(
                            SizeTransform(clip = false)
                        )
                    },
                    label = "WordCardTransition"
                ) { (targetWord, targetCount) ->
                    var lastAnswerShown by remember(targetWord.id) { mutableStateOf(false) }
                    if (targetCount == uiState.sessionProcessedCount) {
                        lastAnswerShown = uiState.isAnswerShown
                    }
                    val isCardAnswerShown = if (targetCount == uiState.sessionProcessedCount) {
                        uiState.isAnswerShown
                    } else {
                        if (uiState.slideDirection == SlideDirection.FORWARD) true else lastAnswerShown
                    }
                    WordLearningView(
                        word = targetWord,
                        isAnswerShown = isCardAnswerShown,
                        cardBadge = LearningItem.WordItem(targetWord).cardBadge,
                        topPadding = topContentPadding + 53.dp,
                        bottomPadding = 104.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        onPracticeClick = {
                            showTypingDialog = true
                        },
                        onSpeakWord = { onEvent(LearningEvent.SpeakWord(targetWord.hiragana, targetWord.chinese, "word_${targetWord.id}")) },
                        onSpeakExample = { japanese, chinese, id -> onEvent(LearningEvent.SpeakExample(japanese, chinese, id)) },
                        playingAudioId = uiState.playingAudioId,
                        displaySettings = uiState.displaySettings
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    backgroundColor.copy(alpha = 0.96f),
                                    backgroundColor.copy(alpha = 0.90f),
                                    backgroundColor.copy(alpha = 0.65f),
                                    backgroundColor.copy(alpha = 0f)
                                )
                            )
                        )
                        .padding(top = topContentPadding, bottom = 10.dp)
                ) {
                    LearningStatusBar(
                        learningMode = LearningMode.Word,
                        progress = if (uiState.dailyGoal > 0) uiState.completedToday.toFloat() / uiState.dailyGoal else 0f,
                        completedCount = uiState.completedToday,
                        dailyGoal = uiState.dailyGoal,
                        remainingCount = uiState.wordList.size,
                        queueNewCount = uiState.queueNewCount,
                        queueLearningCount = uiState.queueLearningCount,
                        queueReviewCount = uiState.queueReviewCount,
                        queueRelearnCount = uiState.queueRelearnCount,
                        autoRevealProgress = if (uiState.isAutoRevealAnswerEnabled && !uiState.isAnswerShown) autoRevealAnim.value else null,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }

                SRSActionArea(
                    isAnswerShown = uiState.isAnswerShown,
                    isShowAnswerDelayEnabled = uiState.isShowAnswerDelayEnabled,
                    showAnswerAvailableAt = uiState.showAnswerAvailableAt,
                    ratingIntervals = uiState.ratingIntervals,
                    onShowAnswer = { onEvent(LearningEvent.ShowAnswer) },
                    onShowAnswerBlocked = onShowAnswerBlocked,
                    onRate = { quality -> onEvent(LearningEvent.RateWord(quality)) },
                    itemKey = currentWord.id to uiState.sessionProcessedCount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp)
                )
            }
            }
        } else if (uiState.status != LearningStatus.Loading && uiState.status != LearningStatus.Idle) {
            val finishTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 60.dp + 16.dp
            if (uiState.isTodayFullyCompleted) {
                LearningFinishedContent(
                    title = stringResource(R.string.learn_screen_finish_all_tasks_completed_title),
                    subtitle = stringResource(R.string.learn_screen_finish_all_tasks_completed_subtitle),
                    completedToday = uiState.completedToday,
                    dailyGoal = uiState.dailyGoal,
                    dailyStreak = uiState.dailyStreak,
                    sessionDurationSeconds = uiState.sessionDurationSeconds,
                    sessionMaxCombo = uiState.sessionMaxCombo,
                    sessionNewCount = uiState.sessionNewCount,
                    sessionReviewCount = uiState.sessionReviewCount,
                    sessionRelearnCount = uiState.sessionRelearnCount,
                    tomorrowReviewForecastCount = uiState.tomorrowReviewForecastCount,
                    todayDueReviewCount = uiState.todayDueReviewCount,
                    isGrandAchievement = uiState.isTodayFullyCompleted,
                    showShareDialog = showShareDialog,
                    onDismissShareDialog = onDismissShareDialog,
                    onShareSaveSuccess = onShareSaveSuccess,
                    onConfirmBonus = { bonusCount, bonusMode ->
                        onEvent(LearningEvent.StartBonusLearning(count = bonusCount, bonusMode = bonusMode, mode = LearningMode.Word))
                    },
                    onBackClick = onBackClick,
                    showBonusCard = true,
                    showNextGroupButton = false,
                    topContentPadding = finishTopPadding,
                    showBackground = false
                )
            } else if (uiState.isNewGoalMetWithReviewPending) {
                LearningFinishedContent(
                    title = stringResource(R.string.learn_screen_finish_new_words_met_review_pending_title),
                    subtitle = stringResource(
                        R.string.learn_screen_finish_new_words_met_review_pending_subtitle,
                        uiState.remainingDailyReviewCount
                    ),
                    completedToday = uiState.completedToday,
                    dailyGoal = uiState.dailyGoal,
                    dailyStreak = uiState.dailyStreak,
                    sessionDurationSeconds = uiState.sessionDurationSeconds,
                    sessionMaxCombo = uiState.sessionMaxCombo,
                    sessionNewCount = uiState.sessionNewCount,
                    sessionReviewCount = uiState.sessionReviewCount,
                    sessionRelearnCount = uiState.sessionRelearnCount,
                    tomorrowReviewForecastCount = uiState.tomorrowReviewForecastCount,
                    todayDueReviewCount = uiState.todayDueReviewCount,
                    isGrandAchievement = uiState.isTodayFullyCompleted,
                    showShareDialog = showShareDialog,
                    onDismissShareDialog = onDismissShareDialog,
                    onShareSaveSuccess = onShareSaveSuccess,
                    onConfirmBonus = { bonusCount, bonusMode ->
                        onEvent(LearningEvent.StartBonusLearning(count = bonusCount, bonusMode = bonusMode, mode = LearningMode.Word))
                    },
                    onBackClick = onBackClick,
                    showBonusCard = false,
                    showNextGroupButton = true,
                    onNextGroupClick = {
                        onEvent(LearningEvent.StartLearning(mode = LearningMode.Word))
                    },
                    topContentPadding = finishTopPadding,
                    showBackground = false
                )
            } else if (uiState.sessionReviewCount + uiState.sessionNewCount + uiState.sessionRelearnCount > 0) {
                val remainingWords = (uiState.dailyGoal - uiState.completedToday).coerceAtLeast(0)
                LearningFinishedContent(
                    title = stringResource(R.string.learn_screen_finish_micro_session_title),
                    subtitle = stringResource(R.string.learn_screen_finish_micro_session_words_helper, remainingWords),
                    completedToday = uiState.completedToday,
                    dailyGoal = uiState.dailyGoal,
                    dailyStreak = uiState.dailyStreak,
                    sessionDurationSeconds = uiState.sessionDurationSeconds,
                    sessionMaxCombo = uiState.sessionMaxCombo,
                    sessionNewCount = uiState.sessionNewCount,
                    sessionReviewCount = uiState.sessionReviewCount,
                    sessionRelearnCount = uiState.sessionRelearnCount,
                    tomorrowReviewForecastCount = uiState.tomorrowReviewForecastCount,
                    todayDueReviewCount = uiState.todayDueReviewCount,
                    isGrandAchievement = uiState.isTodayFullyCompleted,
                    showShareDialog = showShareDialog,
                    onDismissShareDialog = onDismissShareDialog,
                    onShareSaveSuccess = onShareSaveSuccess,
                    onConfirmBonus = { bonusCount, bonusMode ->
                        onEvent(LearningEvent.StartBonusLearning(count = bonusCount, bonusMode = bonusMode, mode = LearningMode.Word))
                    },
                    onBackClick = onBackClick,
                    showBonusCard = false,
                    showNextGroupButton = true,
                    onNextGroupClick = {
                        onEvent(LearningEvent.StartLearning(mode = LearningMode.Word))
                    },
                    topContentPadding = finishTopPadding,
                    showBackground = false
                )
            } else {
                LearningFinishedContent(
                    title = stringResource(R.string.learn_screen_finish_no_words_title),
                    subtitle = stringResource(R.string.learn_screen_finish_no_words_subtitle),
                    completedToday = uiState.completedToday,
                    dailyGoal = uiState.dailyGoal,
                    dailyStreak = uiState.dailyStreak,
                    sessionDurationSeconds = uiState.sessionDurationSeconds,
                    sessionMaxCombo = uiState.sessionMaxCombo,
                    sessionNewCount = uiState.sessionNewCount,
                    sessionReviewCount = uiState.sessionReviewCount,
                    sessionRelearnCount = uiState.sessionRelearnCount,
                    tomorrowReviewForecastCount = uiState.tomorrowReviewForecastCount,
                    todayDueReviewCount = uiState.todayDueReviewCount,
                    isGrandAchievement = uiState.isTodayFullyCompleted,
                    hasSessionActivity = false,
                    showShareDialog = showShareDialog,
                    onDismissShareDialog = onDismissShareDialog,
                    onShareSaveSuccess = onShareSaveSuccess,
                    onConfirmBonus = { bonusCount, bonusMode ->
                        onEvent(LearningEvent.StartBonusLearning(count = bonusCount, bonusMode = bonusMode, mode = LearningMode.Word))
                    },
                    onBackClick = onBackClick,
                    topContentPadding = finishTopPadding,
                    showBackground = false
                )
            }
        }
    }
}

@Composable
fun GrammarLearningContent(
    uiState: LearningUiState,
    onEvent: (LearningEvent) -> Unit,
    backgroundColor: Color, // 显式指定 Color 类型
    isTabletLandscape: Boolean = false,
    showShareDialog: Boolean = false,
    onDismissShareDialog: () -> Unit = {},
    onShareSaveSuccess: ((String) -> Unit)? = null,
    onShowAnswerBlocked: (Int) -> Unit,
    onBackClick: () -> Unit = {},
    topContentPadding: androidx.compose.ui.unit.Dp = 0.dp
) {
    val autoRevealAnim = remember { androidx.compose.animation.core.Animatable(1f) }

    AutoRevealEffect(
        itemId = uiState.currentGrammar?.id,
        currentIndex = uiState.currentGrammarIndex,
        sessionProcessedCount = uiState.sessionProcessedCount,
        isAnswerShown = uiState.isAnswerShown,
        status = uiState.status,
        enabled = uiState.isGrammarAutoRevealAnswerEnabled,
        durationMs = uiState.grammarAutoRevealAnswerMs,
        showAnswerAvailableAt = uiState.showAnswerAvailableAt,
        autoRevealAnim = autoRevealAnim,
        onReveal = { onEvent(LearningEvent.ShowAnswer) }
    )

    Box(modifier = Modifier.fillMaxSize()) {
        val currentGrammar = uiState.currentGrammar
        if (currentGrammar != null) {
            TabletLandscapeWhiteboardLayout(
                showWhiteboard = isTabletLandscape && uiState.isWhiteboardEnabled,
                whiteboardKeyId = currentGrammar.id + 1_000_000,
                selectedPenColorIndex = uiState.whiteboardPenColorIndex,
                onSelectPenColorIndex = { onEvent(LearningEvent.SelectWhiteboardPenColor(it)) },
                topContentPadding = topContentPadding,
                onCloseWhiteboard = { onEvent(LearningEvent.ToggleWhiteboard(false)) }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    modifier = Modifier.fillMaxSize(),
                    targetState = uiState.currentGrammar to uiState.sessionProcessedCount,
                    transitionSpec = {
                        val animSpec = tween<Float>(durationMillis = 220, easing = FastOutSlowInEasing)
                        val offsetSpec = tween<IntOffset>(durationMillis = 220, easing = FastOutSlowInEasing)
                        if (uiState.slideDirection == SlideDirection.FORWARD) {
                            (slideInHorizontally(animationSpec = offsetSpec) { width -> width } + fadeIn(animationSpec = animSpec)).togetherWith(
                                slideOutHorizontally(animationSpec = offsetSpec) { width -> -width } + fadeOut(animationSpec = animSpec))
                        } else {
                            (slideInHorizontally(animationSpec = offsetSpec) { width -> -width } + fadeIn(animationSpec = animSpec)).togetherWith(
                                slideOutHorizontally(animationSpec = offsetSpec) { width -> width } + fadeOut(animationSpec = animSpec))
                        }.using(
                            SizeTransform(clip = false)
                        )
                    },
                    label = "GrammarCardTransition"
                ) { (targetGrammar, targetCount) ->
                    var lastAnswerShown by remember(targetGrammar.id) { mutableStateOf(false) }
                    if (targetCount == uiState.sessionProcessedCount) {
                        lastAnswerShown = uiState.isAnswerShown
                    }
                    val isCardAnswerShown = if (targetCount == uiState.sessionProcessedCount) {
                        uiState.isAnswerShown
                    } else {
                        if (uiState.slideDirection == SlideDirection.FORWARD) true else lastAnswerShown
                    }
                    GrammarLearningView(
                        grammar = targetGrammar,
                        isAnswerShown = isCardAnswerShown,
                        cardBadge = LearningItem.GrammarItem(targetGrammar).cardBadge,
                        topPadding = topContentPadding + 53.dp,
                        bottomPadding = 104.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        onSpeakExample = { japanese, chinese, id -> onEvent(LearningEvent.SpeakExample(japanese, chinese, id)) },
                        playingAudioId = uiState.playingAudioId,
                        displaySettings = uiState.displaySettings
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    backgroundColor.copy(alpha = 0.96f),
                                    backgroundColor.copy(alpha = 0.90f),
                                    backgroundColor.copy(alpha = 0.65f),
                                    backgroundColor.copy(alpha = 0f)
                                )
                            )
                        )
                        .padding(top = topContentPadding, bottom = 10.dp)
                ) {
                    LearningStatusBar(
                        learningMode = LearningMode.Grammar,
                        progress = if (uiState.dailyGoal > 0) uiState.completedToday.toFloat() / uiState.dailyGoal else 0f,
                        completedCount = uiState.completedToday,
                        dailyGoal = uiState.dailyGoal,
                        remainingCount = uiState.grammarList.size,
                        queueNewCount = uiState.queueNewCount,
                        queueLearningCount = uiState.queueLearningCount,
                        queueReviewCount = uiState.queueReviewCount,
                        queueRelearnCount = uiState.queueRelearnCount,
                        autoRevealProgress = if (uiState.isGrammarAutoRevealAnswerEnabled && !uiState.isAnswerShown) autoRevealAnim.value else null,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }

                SRSActionArea(
                    isAnswerShown = uiState.isAnswerShown,
                    isShowAnswerDelayEnabled = uiState.isShowAnswerDelayEnabled,
                    showAnswerAvailableAt = uiState.showAnswerAvailableAt,
                    ratingIntervals = uiState.ratingIntervals,
                    onShowAnswer = { onEvent(LearningEvent.ShowAnswer) },
                    onShowAnswerBlocked = onShowAnswerBlocked,
                    onRate = { quality -> onEvent(LearningEvent.RateGrammar(quality)) },
                    itemKey = currentGrammar.id to uiState.sessionProcessedCount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp)
                )
            }
            }
        } else if (uiState.status != LearningStatus.Loading && uiState.status != LearningStatus.Idle) {
            val finishTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 60.dp + 16.dp
            if (uiState.isTodayFullyCompleted) {
                LearningFinishedContent(
                    title = stringResource(R.string.learn_screen_finish_all_tasks_completed_title),
                    subtitle = stringResource(R.string.learn_screen_finish_all_tasks_completed_subtitle),
                    completedToday = uiState.completedToday,
                    dailyGoal = uiState.dailyGoal,
                    dailyStreak = uiState.dailyStreak,
                    sessionDurationSeconds = uiState.sessionDurationSeconds,
                    sessionMaxCombo = uiState.sessionMaxCombo,
                    sessionNewCount = uiState.sessionNewCount,
                    sessionReviewCount = uiState.sessionReviewCount,
                    sessionRelearnCount = uiState.sessionRelearnCount,
                    tomorrowReviewForecastCount = uiState.tomorrowReviewForecastCount,
                    todayDueReviewCount = uiState.todayDueReviewCount,
                    isGrandAchievement = uiState.isTodayFullyCompleted,
                    showShareDialog = showShareDialog,
                    onDismissShareDialog = onDismissShareDialog,
                    onShareSaveSuccess = onShareSaveSuccess,
                    onConfirmBonus = { bonusCount, bonusMode ->
                        onEvent(LearningEvent.StartBonusLearning(count = bonusCount, bonusMode = bonusMode, mode = LearningMode.Grammar))
                    },
                    onBackClick = onBackClick,
                    showBonusCard = true,
                    showNextGroupButton = false,
                    topContentPadding = finishTopPadding,
                    showBackground = false
                )
            } else if (uiState.isNewGoalMetWithReviewPending) {
                LearningFinishedContent(
                    title = stringResource(R.string.learn_screen_finish_new_grammars_met_review_pending_title),
                    subtitle = stringResource(
                        R.string.learn_screen_finish_new_grammars_met_review_pending_subtitle,
                        uiState.remainingDailyReviewCount
                    ),
                    completedToday = uiState.completedToday,
                    dailyGoal = uiState.dailyGoal,
                    dailyStreak = uiState.dailyStreak,
                    sessionDurationSeconds = uiState.sessionDurationSeconds,
                    sessionMaxCombo = uiState.sessionMaxCombo,
                    sessionNewCount = uiState.sessionNewCount,
                    sessionReviewCount = uiState.sessionReviewCount,
                    sessionRelearnCount = uiState.sessionRelearnCount,
                    tomorrowReviewForecastCount = uiState.tomorrowReviewForecastCount,
                    todayDueReviewCount = uiState.todayDueReviewCount,
                    isGrandAchievement = uiState.isTodayFullyCompleted,
                    showShareDialog = showShareDialog,
                    onDismissShareDialog = onDismissShareDialog,
                    onShareSaveSuccess = onShareSaveSuccess,
                    onConfirmBonus = { bonusCount, bonusMode ->
                        onEvent(LearningEvent.StartBonusLearning(count = bonusCount, bonusMode = bonusMode, mode = LearningMode.Grammar))
                    },
                    onBackClick = onBackClick,
                    showBonusCard = false,
                    showNextGroupButton = true,
                    onNextGroupClick = {
                        onEvent(LearningEvent.StartLearning(mode = LearningMode.Grammar))
                    },
                    topContentPadding = finishTopPadding,
                    showBackground = false
                )
            } else if (uiState.sessionReviewCount + uiState.sessionNewCount + uiState.sessionRelearnCount > 0) {
                val remainingGrammars = (uiState.dailyGoal - uiState.completedToday).coerceAtLeast(0)
                LearningFinishedContent(
                    title = stringResource(R.string.learn_screen_finish_micro_session_title),
                    subtitle = stringResource(R.string.learn_screen_finish_micro_session_grammars_helper, remainingGrammars),
                    completedToday = uiState.completedToday,
                    dailyGoal = uiState.dailyGoal,
                    dailyStreak = uiState.dailyStreak,
                    sessionDurationSeconds = uiState.sessionDurationSeconds,
                    sessionMaxCombo = uiState.sessionMaxCombo,
                    sessionNewCount = uiState.sessionNewCount,
                    sessionReviewCount = uiState.sessionReviewCount,
                    sessionRelearnCount = uiState.sessionRelearnCount,
                    tomorrowReviewForecastCount = uiState.tomorrowReviewForecastCount,
                    todayDueReviewCount = uiState.todayDueReviewCount,
                    isGrandAchievement = uiState.isTodayFullyCompleted,
                    showShareDialog = showShareDialog,
                    onDismissShareDialog = onDismissShareDialog,
                    onShareSaveSuccess = onShareSaveSuccess,
                    onConfirmBonus = { bonusCount, bonusMode ->
                        onEvent(LearningEvent.StartBonusLearning(count = bonusCount, bonusMode = bonusMode, mode = LearningMode.Grammar))
                    },
                    onBackClick = onBackClick,
                    showBonusCard = false,
                    showNextGroupButton = true,
                    onNextGroupClick = {
                        onEvent(LearningEvent.StartLearning(mode = LearningMode.Grammar))
                    },
                    topContentPadding = finishTopPadding,
                    showBackground = false
                )
            } else {
                LearningFinishedContent(
                    title = stringResource(R.string.learn_screen_finish_no_grammars_title),
                    subtitle = stringResource(R.string.learn_screen_finish_no_grammars_subtitle),
                    completedToday = uiState.completedToday,
                    dailyGoal = uiState.dailyGoal,
                    dailyStreak = uiState.dailyStreak,
                    sessionDurationSeconds = uiState.sessionDurationSeconds,
                    sessionMaxCombo = uiState.sessionMaxCombo,
                    sessionNewCount = uiState.sessionNewCount,
                    sessionReviewCount = uiState.sessionReviewCount,
                    sessionRelearnCount = uiState.sessionRelearnCount,
                    tomorrowReviewForecastCount = uiState.tomorrowReviewForecastCount,
                    todayDueReviewCount = uiState.todayDueReviewCount,
                    isGrandAchievement = uiState.isTodayFullyCompleted,
                    hasSessionActivity = false,
                    showShareDialog = showShareDialog,
                    onDismissShareDialog = onDismissShareDialog,
                    onShareSaveSuccess = onShareSaveSuccess,
                    onConfirmBonus = { bonusCount, bonusMode ->
                        onEvent(LearningEvent.StartBonusLearning(count = bonusCount, bonusMode = bonusMode, mode = LearningMode.Grammar))
                    },
                    onBackClick = onBackClick,
                    topContentPadding = finishTopPadding,
                    showBackground = false
                )
            }
        }
    }
}

@Composable
private fun TabletLandscapeWhiteboardLayout(
    showWhiteboard: Boolean,
    whiteboardKeyId: Int,
    selectedPenColorIndex: Int,
    onSelectPenColorIndex: (Int) -> Unit,
    topContentPadding: androidx.compose.ui.unit.Dp,
    onCloseWhiteboard: () -> Unit,
    learningCardContent: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val whiteboardWidth = maxWidth * 0.5f

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                learningCardContent()
            }

            AnimatedVisibility(
                visible = showWhiteboard,
                enter = fadeIn(animationSpec = tween(durationMillis = 220)) +
                    expandHorizontally(
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                    ),
                exit = fadeOut(animationSpec = tween(durationMillis = 180)) +
                    shrinkHorizontally(
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(whiteboardWidth)
                        .padding(
                            top = topContentPadding,
                            end = 24.dp,
                            bottom = 16.dp
                        )
                ) {
                    NemoWhiteboard(
                        wordId = whiteboardKeyId,
                        selectedColorIndex = selectedPenColorIndex,
                        onSelectColorIndex = onSelectPenColorIndex,
                        onClose = onCloseWhiteboard,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun AutoRevealEffect(
    itemId: Int?,
    currentIndex: Int,
    sessionProcessedCount: Int,
    isAnswerShown: Boolean,
    status: LearningStatus,
    enabled: Boolean,
    durationMs: Long,
    showAnswerAvailableAt: Long,
    autoRevealAnim: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    onReveal: () -> Unit
) {
    val latestAvailableAt by androidx.compose.runtime.rememberUpdatedState(showAnswerAvailableAt)
    val latestOnReveal by androidx.compose.runtime.rememberUpdatedState(onReveal)

    LaunchedEffect(
        itemId,
        currentIndex,
        sessionProcessedCount,
        isAnswerShown,
        status,
        enabled,
        durationMs
    ) {
        if (itemId != null && enabled && !isAnswerShown && status == LearningStatus.Learning) {
            autoRevealAnim.snapTo(1f)
            autoRevealAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = durationMs.toInt().coerceAtLeast(1),
                    easing = androidx.compose.animation.core.LinearEasing
                )
            )
            val remainingLockMs = latestAvailableAt - System.currentTimeMillis()
            if (remainingLockMs > 0L) {
                kotlinx.coroutines.delay(remainingLockMs + 50L)
            }
            latestOnReveal()
        } else {
            autoRevealAnim.snapTo(1f)
        }
    }
}

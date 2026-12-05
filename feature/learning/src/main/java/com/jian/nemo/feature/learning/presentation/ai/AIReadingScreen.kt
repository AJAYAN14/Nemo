package com.jian.nemo.feature.learning.presentation.ai

import androidx.compose.animation.*
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import com.jian.nemo.core.ui.modifier.softCardShadow
import com.jian.nemo.core.ui.modifier.softShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.designsystem.theme.*
import com.jian.nemo.core.domain.model.AIReadingArticle
import com.jian.nemo.core.domain.model.AIReadingHistory
import com.jian.nemo.core.domain.model.ReadingQuestion
import com.jian.nemo.core.domain.model.ReadingVocabulary
import androidx.compose.ui.tooling.preview.Preview
import com.jian.nemo.core.ui.component.animation.NemoChasingDotsLoader
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.common.NemoRoundCheckbox
import android.content.res.Configuration
import com.jian.nemo.core.ui.component.liquid.ColoredLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import androidx.compose.ui.platform.LocalConfiguration
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.ui.graphics.Brush
import com.jian.nemo.core.ui.component.speaker.SpeakerButton
import com.jian.nemo.feature.learning.R
import kotlinx.coroutines.delay
import com.airbnb.lottie.compose.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.jian.nemo.core.designsystem.R as DesignR
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import com.jian.nemo.feature.learning.presentation.ai.components.AIWordTranslationSheet
import com.jian.nemo.feature.learning.presentation.ai.components.CustomTextToolbar
import com.jian.nemo.feature.learning.presentation.ai.components.FloatingTextToolbarPopup
import com.jian.nemo.feature.learning.presentation.ai.components.AIAuroraBackground
import java.text.BreakIterator
import java.util.Locale

private val ReadingAccentRed = LearningPalette.ReadingAccentRed
private val ReadingIconBgRed = LearningPalette.ReadingIconBgRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIReadingScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToHistory: () -> Unit,
    viewModel: AIReadingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f

    var snackbarVisible by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf("") }
    var snackbarType by remember { mutableStateOf(NemoSnackbarType.SUCCESS) }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val backdrop = rememberLayerBackdrop()
    val containerBg = colorScheme.background

    val effectiveBackdrop = backdrop

    CompositionLocalProvider(LocalSettingIconStyle provides uiState.settingIconStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(containerBg)
        ) {
        // 1. 底层页面滚动内容（被 backdrop 采样源录制，全屏贯穿至状态栏）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            when {
                uiState.isLoading -> {
                    LoadingScreen()
                }
                uiState.currentArticle == null && uiState.error != null -> {
                    ErrorScreen(
                        errorMsg = uiState.error!!,
                        isConfigured = uiState.isConfigured,
                        onRetry = { viewModel.onEvent(AIReadingEvent.GenerateArticle) },
                        onNavigateToSettings = {
                            viewModel.onEvent(AIReadingEvent.ClearError)
                            onNavigateToSettings()
                        },
                        onBack = { viewModel.onEvent(AIReadingEvent.ClearError) }
                    )
                }
                uiState.currentArticle != null -> {
                    ArticleContentScreen(
                        article = uiState.currentArticle!!,
                        uiState = uiState,
                        onEvent = viewModel::onEvent,
                        onShowCopySnackbar = { message ->
                            snackbarMessage = message
                            snackbarType = NemoSnackbarType.SUCCESS
                            snackbarVisible = true
                        }
                    )
                }
                else -> {
                    ConfigScreen(
                        uiState = uiState,
                        onEvent = viewModel::onEvent
                    )
                }
            }
        }

        // 2. 悬浮顶栏与液态玻璃按钮（带柔和垂直渐变保护遮罩，读取 backdrop）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            containerBg.copy(alpha = 0.98f),
                            containerBg.copy(alpha = 0.88f),
                            containerBg.copy(alpha = 0.55f),
                            containerBg.copy(alpha = 0.20f),
                            containerBg.copy(alpha = 0f)
                        )
                    )
                )
                .padding(bottom = 16.dp)
        ) {
            CommonHeader(
                title = stringResource(R.string.learn_reading_title),
                onBack = {
                    if (uiState.currentArticle != null) {
                        viewModel.onEvent(AIReadingEvent.ResetReader)
                    } else {
                        onNavigateBack()
                    }
                },
                backgroundColor = Color.Transparent,
                backdrop = effectiveBackdrop,
                actions = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FrostedLiquidGlassButton(
                            onClick = onNavigateToHistory,
                            backdrop = effectiveBackdrop,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            isInteractive = true,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(DesignR.drawable.ic_history_wght700),
                                contentDescription = stringResource(R.string.learn_reading_desc_history),
                                modifier = Modifier.size(28.dp),
                                tint = colorScheme.onSurface
                            )
                        }
                        if (uiState.isConfigured) {
                            FrostedLiquidGlassButton(
                                onClick = { viewModel.onEvent(AIReadingEvent.QuickSwitchPlatform) },
                                backdrop = effectiveBackdrop,
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                isInteractive = true,
                                modifier = Modifier.size(48.dp)
                            ) {
                                val platform = uiState.aiPlatform
                                when (platform) {
                                    "gemini" -> Icon(painterResource(DesignR.drawable.ic_gemini), contentDescription = "Gemini", modifier = Modifier.size(30.dp), tint = Color.Unspecified)
                                    "deepseek" -> Icon(painterResource(DesignR.drawable.ic_deepseek), contentDescription = "DeepSeek", modifier = Modifier.size(30.dp), tint = Color.Unspecified)
                                    "openai" -> Icon(painterResource(DesignR.drawable.ic_openai), contentDescription = "OpenAI", modifier = Modifier.size(30.dp), tint = Color.Unspecified)
                                    "claude" -> Icon(painterResource(DesignR.drawable.ic_claude), contentDescription = "Claude", modifier = Modifier.size(30.dp), tint = Color.Unspecified)
                                    "doubao" -> Icon(painterResource(DesignR.drawable.ic_doubao), contentDescription = "Doubao", modifier = Modifier.size(30.dp), tint = Color.Unspecified)
                                    "mimo" -> Icon(painterResource(DesignR.drawable.ic_mimo), contentDescription = "Mimo", modifier = Modifier.size(30.dp), tint = Color.Unspecified)
                                    else -> Icon(Icons.Rounded.Memory, contentDescription = "Custom", modifier = Modifier.size(30.dp), tint = colorScheme.onSurface)
                                }
                            }
                        }
                        FrostedLiquidGlassButton(
                            onClick = onNavigateToSettings,
                            backdrop = effectiveBackdrop,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            isInteractive = true,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(DesignR.drawable.ic_tune_wght700),
                                contentDescription = stringResource(R.string.learn_reading_desc_settings),
                                modifier = Modifier.size(28.dp),
                                tint = colorScheme.onSurface
                            )
                        }
                    }
                }
            )
        }

        // 切换配置别名气泡提示（弹出后 2.5s 自动消失）
        AnimatedVisibility(
            visible = uiState.switchedConfigName != null,
            enter = fadeIn(androidx.compose.animation.core.tween(200)) +
                    slideInVertically(androidx.compose.animation.core.tween(200)) { -it },
            exit  = fadeOut(androidx.compose.animation.core.tween(300)) +
                    slideOutVertically(androidx.compose.animation.core.tween(300)) { -it },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = statusBarTop + 68.dp, end = 12.dp)
        ) {
            uiState.switchedConfigName?.let { name ->
                Surface(
                    shape = RoundedRectangle(20.dp),
                    color = colorScheme.inverseSurface,
                    shadowElevation = 10.dp,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = colorScheme.inverseOnSurface,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colorScheme.inverseOnSurface
                        )
                    }
                }
            }
        }

        // 错误提示 Snackbar (只在非全屏错误状态下显示)
        if (uiState.currentArticle != null && uiState.error != null) {
            Snackbar(
                action = {
                    TextButton(onClick = { viewModel.onEvent(AIReadingEvent.ClearError) }) {
                        Text(stringResource(R.string.ai_reading_btn_confirm), color = colorScheme.inversePrimary)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBarBottom + 16.dp, start = 16.dp, end = 16.dp)
            ) {
                Text(uiState.error ?: "")
            }
        }

        // 划词/点词翻译底部面板
        AIWordTranslationSheet(
            showSheet = uiState.showTranslationSheet,
            translatingText = uiState.translatingText,
            isTranslating = uiState.isTranslating,
            translationResult = uiState.translationResult,
            translationError = uiState.translationError,
            onDismiss = { viewModel.onEvent(AIReadingEvent.CloseTranslationSheet) },
            onSpeakWord = { word ->
                viewModel.onEvent(AIReadingEvent.SpeakText(word, "translate_word"))
            },
            isSpeakingWord = uiState.playingAudioId == "translate_word"
        )

        NemoSnackbar(
            visible = snackbarVisible,
            message = snackbarMessage,
            type = snackbarType,
            icon = Icons.Rounded.CheckCircle,
            onDismiss = { snackbarVisible = false },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = statusBarTop + 8.dp)
        )
    }
    }
}

/**
 * 1. 级别与主题选择配置页 (现代流体 Bento × 物理弹簧胶囊架构)
 */
@Composable
private fun ConfigScreen(
    uiState: AIReadingUiState,
    onEvent: (AIReadingEvent) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val context = LocalContext.current

    val levels = remember { listOf("N5", "N4", "N3", "N2", "N1") }
    val topics = listOf(
        ReadingTopicInfo(
            name = stringResource(R.string.learning_ai_reading_theme_daily_life_title),
            jpTitle = "日常のひとこま",
            lead = "清晨电车、便利店与下班后的街角烟火。",
            illustrationRes = R.drawable.illu_reading_daily
        ),
        ReadingTopicInfo(
            name = stringResource(R.string.learning_ai_reading_theme_traditional_culture_title),
            jpTitle = "和の伝統美",
            lead = "茶室一隅、四季祭典与器物里的静谧美学。",
            illustrationRes = R.drawable.illu_reading_tradition
        ),
        ReadingTopicInfo(
            name = stringResource(R.string.learning_ai_reading_theme_folk_tales_title),
            jpTitle = "昔話と伝承",
            lead = "山野狐影、古老传说与口耳相传的寓言。",
            illustrationRes = R.drawable.illu_reading_folk
        ),
        ReadingTopicInfo(
            name = stringResource(R.string.learning_ai_reading_theme_cuisine_title),
            jpTitle = "四季の味覚",
            lead = "深夜拉面摊、旬味小菜与东京街巷的风土。",
            illustrationRes = R.drawable.illu_reading_cuisine
        ),
        ReadingTopicInfo(
            name = stringResource(R.string.learning_ai_reading_theme_scenery_title),
            jpTitle = "列島紀行",
            lead = "京都石板路、镰仓海风与沿途的风景手记。",
            illustrationRes = R.drawable.illu_reading_scenery
        ),
        ReadingTopicInfo(
            name = stringResource(R.string.learning_ai_reading_theme_business_title),
            jpTitle = "ビジネスと敬語",
            lead = "会议纪要、邮件往来与职场里的分寸敬语。",
            illustrationRes = R.drawable.illu_reading_business
        )
    )

    val selectedTopic = topics.find { it.name == uiState.readingTheme } ?: topics.first()
    val levelDetail = remember(uiState.difficulty, context) {
        when (uiState.difficulty) {
            "N5" -> LevelDetail(context.getString(R.string.learn_reading_level_n5_tag), context.getString(R.string.learn_reading_level_n5_desc))
            "N4" -> LevelDetail(context.getString(R.string.learn_reading_level_n4_tag), context.getString(R.string.learn_reading_level_n4_desc))
            "N3" -> LevelDetail(context.getString(R.string.learn_reading_level_n3_tag), context.getString(R.string.learn_reading_level_n3_desc))
            "N2" -> LevelDetail(context.getString(R.string.learn_reading_level_n2_tag), context.getString(R.string.learn_reading_level_n2_desc))
            "N1" -> LevelDetail(context.getString(R.string.learn_reading_level_n1_tag), context.getString(R.string.learn_reading_level_n1_desc))
            else -> LevelDetail(context.getString(R.string.learn_reading_level_adaptive_tag), context.getString(R.string.learn_reading_level_adaptive_desc))
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTablet = screenWidthDp >= 600.dp
    val isTabletLandscape = isTablet && isLandscape

    val surfaceColor = colorScheme.surfaceContainer
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.2f) else colorScheme.outlineVariant

    val levelSection: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedRectangle(22.dp),
            color = surfaceColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.learn_reading_select_level),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onSurface
                    )
                    AnimatedContent(
                        targetState = levelDetail.scope,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                        },
                        label = "levelScopeText"
                    ) { scopeText ->
                        Text(
                            text = scopeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FluidLevelSegmentedPicker(
                    levels = levels,
                    selectedLevel = uiState.difficulty,
                    onSelectLevel = { onEvent(AIReadingEvent.UpdateDifficulty(it)) },
                    isDark = isDark
                )
            }
        }
    }

    val topicSection: @Composable (Int) -> Unit = { columns ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedRectangle(22.dp),
            color = surfaceColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.learn_reading_select_theme),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in topics.indices step columns) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (col in 0 until columns) {
                                val idx = i + col
                                if (idx < topics.size) {
                                    val topic = topics[idx]
                                    ThemeCapsuleChip(
                                        title = topic.name,
                                        isSelected = uiState.readingTheme == topic.name,
                                        onClick = { onEvent(AIReadingEvent.UpdateTheme(topic.name)) },
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isTabletLandscape) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1120.dp)
                    .padding(
                        top = statusBarTop + 60.dp + 12.dp,
                        bottom = navBarBottom + 24.dp,
                        start = 28.dp,
                        end = 28.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    ReadingEditorialCoverCard(
                        difficulty = uiState.difficulty,
                        lengthTag = levelDetail.tag,
                        topic = selectedTopic,
                        isDark = isDark,
                        fillHeight = true,
                        showIllustration = true,
                        onStartReading = { onEvent(AIReadingEvent.GenerateArticle) }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    levelSection()
                    topicSection(2)
                    RecentReadingCard(
                        history = uiState.readingHistory,
                        isDark = isDark,
                        onSelectHistory = { onEvent(AIReadingEvent.LoadHistoryArticle(it)) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isTablet) 32.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(statusBarTop + 60.dp + 12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isTablet) Modifier.widthIn(max = 600.dp) else Modifier),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ReadingEditorialCoverCard(
                    difficulty = uiState.difficulty,
                    lengthTag = levelDetail.tag,
                    topic = selectedTopic,
                    isDark = isDark,
                    fillHeight = false,
                    showIllustration = false,
                    onStartReading = { onEvent(AIReadingEvent.GenerateArticle) }
                )
                levelSection()
                topicSection(3)
            }

            Spacer(Modifier.height(navBarBottom + 24.dp))
        }
    }
}

@Composable
private fun ReadingEditorialCoverCard(
    difficulty: String,
    lengthTag: String,
    topic: ReadingTopicInfo,
    isDark: Boolean,
    fillHeight: Boolean,
    showIllustration: Boolean,
    onStartReading: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.2f) else colorScheme.outlineVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier.heightIn(min = 310.dp))
            .softShadow(
                color = if (isDark) LearningPalette.ShadowDark else LearningPalette.ShadowLight,
                borderRadius = 26.dp,
                blurRadius = 18.dp,
                offsetY = 4.dp
            ),
        shape = RoundedRectangle(26.dp),
        color = colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NEMO READING · $difficulty",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        ),
                        color = colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primaryContainer
                    ) {
                        Text(
                            text = lengthTag,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.primary
                        )
                    }
                }

                Spacer(Modifier.height(if (showIllustration) 22.dp else 28.dp))

                AnimatedContent(
                    targetState = topic,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(220, delayMillis = 30)) +
                            slideInVertically(animationSpec = tween(220)) { it / 6 })
                            .togetherWith(
                                fadeOut(animationSpec = tween(140)) +
                                    slideOutVertically(animationSpec = tween(140)) { -it / 8 }
                            )
                    },
                    label = "readingCoverTopic"
                ) { item ->
                    Column {
                        Text(
                            text = item.jpTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = item.lead,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (showIllustration && fillHeight) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = topic.illustrationRes,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(160))
                        },
                        label = "readingCoverIllustration"
                    ) { resId ->
                        Image(
                            painter = painterResource(resId),
                            contentDescription = topic.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                        )
                    }
                }
            }

            Column {
                if (!showIllustration || !fillHeight) {
                    Spacer(Modifier.height(24.dp))
                }
                HorizontalDivider(color = borderColor)
                Spacer(Modifier.height(18.dp))
                LiquidButton(
                    onClick = onStartReading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    backgroundColor = colorScheme.primary,
                    shape = CircleShape,
                    isInteractive = true
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.learn_reading_btn_start_training),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentReadingCard(
    history: List<AIReadingHistory>,
    isDark: Boolean,
    onSelectHistory: (AIReadingHistory) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.2f) else colorScheme.outlineVariant
    val recentItems = remember(history) { history.take(3) }

    Surface(
        modifier = modifier,
        shape = RoundedRectangle(22.dp),
        color = colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "最近阅读",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface
                )
                if (recentItems.isNotEmpty()) {
                    Text(
                        text = "${history.size} 篇",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (recentItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "暂无阅读历史",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recentItems.forEach { item ->
                        Surface(
                            onClick = { onSelectHistory(item) },
                            shape = RoundedRectangle(14.dp),
                            color = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.background,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = item.level,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colorScheme.primary
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.isSubmitted) {
                                    Text(
                                        text = stringResource(R.string.learn_reading_status_completed),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ReadingTopicInfo(
    val name: String,
    val jpTitle: String,
    val lead: String,
    val illustrationRes: Int
)

private data class LevelDetail(val tag: String, val scope: String)

/**
 * 物理流体胶囊指示器，支持滑动吸附与平滑阻尼动效
 */
@Composable
private fun FluidLevelSegmentedPicker(
    levels: List<String>,
    selectedLevel: String,
    onSelectLevel: (String) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val trackBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceVariant
    val indicatorBg = if (isDark) colorScheme.surfaceContainerHighest else Color.White
    val selectedIndex = remember(selectedLevel, levels) {
        val idx = levels.indexOf(selectedLevel)
        if (idx >= 0) idx else 0
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(trackBg, CircleShape)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / levels.size.coerceAtLeast(1)

        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = 420f
            ),
            label = "fluidCapsuleOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .softShadow(
                    color = Color.Black.copy(alpha = if (isDark) 0.25f else 0.08f),
                    borderRadius = 20.dp,
                    blurRadius = 6.dp,
                    offsetY = 2.dp
                )
                .background(
                    color = indicatorBg,
                    shape = CircleShape
                )
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            levels.forEachIndexed { index, level ->
                val isSelected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "levelTextColor"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectLevel(level)
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = level,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 0.3.sp
                        ),
                        color = textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeCapsuleChip(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "topicCapsuleScale"
    )

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            colorScheme.primaryContainer
        } else {
            if (isDark) colorScheme.surfaceContainerHigh else colorScheme.background
        },
        animationSpec = tween(220),
        label = "topicCapsuleBg"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) colorScheme.primary else colorScheme.onSurface,
        animationSpec = tween(220),
        label = "topicCapsuleText"
    )

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            colorScheme.primary.copy(alpha = if (isDark) 0.65f else 0.45f)
        } else {
            if (isDark) colorScheme.outlineVariant.copy(alpha = 0.16f) else Color.Transparent
        },
        animationSpec = tween(220),
        label = "topicCapsuleBorder"
    )

    Surface(
        modifier = modifier
            .height(38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (!isSelected) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                }
            ),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private val ThinkingStepResIds = listOf(
    R.string.learning_ai_reading_thinking_step_preference,
    R.string.learning_ai_reading_thinking_step_context,
    R.string.learning_ai_reading_thinking_step_vocabulary,
    R.string.learning_ai_reading_thinking_step_outline,
    R.string.learning_ai_reading_thinking_step_paragraphs,
    R.string.learning_ai_reading_thinking_step_grammar,
    R.string.learning_ai_reading_thinking_step_translation,
    R.string.learning_ai_reading_thinking_step_quiz,
    R.string.learning_ai_reading_thinking_step_glossary,
    R.string.learning_ai_reading_thinking_step_typography
)

private data class ThinkingStepItem(
    val uniqueId: Int,
    val text: String,
    val isCompleted: Boolean = false
)

/**
 * 假名乱码硬解码文本组件 (Hard-Decoded Text)
 */
@Composable
private fun HardDecodedText(
    fullText: String,
    isCompleted: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val kanaPool = remember {
        listOf(
            'あ','い','う','え','お',
            'か','き','く','け','こ',
            'さ','し','す','せ','そ',
            'た','ち','つ','て','と',
            'な','に','ぬ','ね','の',
            'は','ひ','ふ','へ','ほ',
            'ま','み','む','め','も',
            'や','ゆ','よ','ら','り','る','れ','ろ','わ','を','ん'
        )
    }

    var textState by remember(fullText) { mutableStateOf(fullText) }

    LaunchedEffect(isCompleted, fullText) {
        if (!isCompleted) {
            val totalSteps = 6
            val stepDelay = 45L
            for (step in 0 until totalSteps) {
                val progress = (step + 1).toFloat() / totalSteps
                val resolvedCount = (fullText.length * progress).toInt().coerceIn(0, fullText.length)
                val sb = StringBuilder()
                for (i in fullText.indices) {
                    if (i < resolvedCount) {
                        sb.append(fullText[i])
                    } else if (fullText[i] == '：' || fullText[i] == ' ' || fullText[i] == '、') {
                        sb.append(fullText[i])
                    } else {
                        sb.append(kanaPool.random())
                    }
                }
                textState = sb.toString()
                delay(stepDelay)
            }
        } else {
            textState = fullText
        }
    }

    Text(
        text = if (isCompleted) fullText else textState,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontWeight = if (isCompleted) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.2.sp
        ),
        color = if (isCompleted) {
            if (isDark) Color.White.copy(alpha = 0.95f) else LearningPalette.AiSlateText
        } else {
            if (isDark) LearningPalette.AiSkyBlueDark else LearningPalette.AiRoyalBlueLight
        },
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * 2. 智能阅读训练加载页面：
 * 采用原生 WebGL2 全屏极光引擎 + 浮动 AI 动态思维链解码卡片
 * 固定 4 条容量滑动窗口淘汰，绿色对勾图标，深浅色自适应
 */
@Composable
private fun LoadingScreen() {
    val context = LocalContext.current
    val thinkingSteps = remember(context) {
        ThinkingStepResIds.map { context.getString(it) }
    }
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val containerBg = colorScheme.background
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val visibleSteps = remember { mutableStateListOf<ThinkingStepItem>() }
    var currentLibIndex by remember { mutableIntStateOf(0) }
    var stepCounter by remember { mutableIntStateOf(0) }
    val maxVisibleCount = 4 // 固定最多显示 4 条，第 5 条出现时第 1 条平滑消失

    LaunchedEffect(Unit) {
        while (true) {
            val stepText = thinkingSteps[currentLibIndex % thinkingSteps.size]
            currentLibIndex++
            val newItemId = ++stepCounter
            val newItem = ThinkingStepItem(uniqueId = newItemId, text = stepText, isCompleted = false)

            if (visibleSteps.size >= maxVisibleCount) {
                visibleSteps.removeAt(0)
            }
            visibleSteps.add(newItem)

            // 执行假名跳动硬解码
            delay(380)

            // 解码完成，标记完成，切换为绿色圆底打勾
            val idx = visibleSteps.indexOfFirst { it.uniqueId == newItemId }
            if (idx != -1) {
                visibleSteps[idx] = visibleSteps[idx].copy(isCompleted = true)
            }

            // 保持当前步骤展示并间隔 950ms，再进入下一步
            delay(950)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(containerBg)
    ) {
        // 1. 底层：全屏 WebGL2 极光引擎
        AIAuroraBackground(
            isDark = isDark,
            containerBg = containerBg,
            modifier = Modifier.fillMaxSize()
        )

        // 2. 顶层：悬浮 AI 动态思维链硬解码卡片（不遮挡顶栏按钮，避开 statusBarTop + 64dp）
        val isTablet = LocalConfiguration.current.screenWidthDp >= 600
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isTablet) Modifier.widthIn(max = 560.dp) else Modifier)
                .padding(top = statusBarTop + 64.dp, start = 18.dp, end = 18.dp)
                .align(Alignment.TopCenter)
        ) {
            Surface(
                shape = RoundedRectangle(22.dp),
                color = if (isDark) LearningPalette.AiSlateText.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.85f),
                border = BorderStroke(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.14f) else LearningPalette.DrawerBorderLight
                ),
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    // 头部：AI 思考标识与呼吸微光
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (isDark) LearningPalette.AiSkyBlueDark else LearningPalette.AiRoyalBlueLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.learn_reading_building_training),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = if (isDark) Color.White else LearningPalette.AiSlateText
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(
                        color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                    )
                    Spacer(Modifier.height(12.dp))

                    // 步骤列表：最大容量 4 条，按固定顺序循环推进
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = tween(250))
                    ) {
                        visibleSteps.forEach { step ->
                            key(step.uniqueId) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    // 左侧图标：进行中为微型环形转圈，已完成为绿色圆底白勾
                                    if (step.isCompleted) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(LearningPalette.ReadingAccentGreen),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = stringResource(R.string.learn_reading_status_completed),
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(18.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = if (isDark) LearningPalette.AiSkyBlueDark else LearningPalette.AiRoyalBlueLight
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(10.dp))

                                    // 右侧文字：假名乱码硬解码 -> 锁定真文
                                    HardDecodedText(
                                        fullText = step.text,
                                        isCompleted = step.isCompleted,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


/**
 * 3. 日语小短文阅读理解与测验主交互页
 */
@Composable
private fun ArticleContentScreen(
    article: AIReadingArticle,
    uiState: AIReadingUiState,
    onEvent: (AIReadingEvent) -> Unit,
    onShowCopySnackbar: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val iconStyle = LocalSettingIconStyle.current
    val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
    val surfaceColor = if (isDark) colorScheme.surfaceContainer else Color.White
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.15f) else NemoNeutrals.Gray100

    var showTranslation by remember { mutableStateOf(false) }

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    // BasicTextField 选区状态（用于划词翻译 + 点击查词）
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = article.contentRaw))
    }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    // 记录当前选中的文本，供 CustomTextToolbar 读取
    val selectedTextState = remember { mutableStateOf("") }
    // 追踪之前是否有选区，用于区分"取消选区"和"纯点击"
    var hadSelection by remember { mutableStateOf(false) }
    var lastDownOffset by remember(article.contentRaw) { mutableStateOf<Int?>(null) }
    var pendingLongPressCorrection by remember(article.contentRaw) { mutableStateOf(false) }

    val textSelectionColors = remember(colorScheme.primary) {
        TextSelectionColors(
            handleColor = colorScheme.primary,
            backgroundColor = colorScheme.primary.copy(alpha = 0.22f)
        )
    }

    // 当文章内容变化时同步 TextFieldValue
    LaunchedEffect(article.contentRaw) {
        textFieldValue = TextFieldValue(text = article.contentRaw)
        selectedTextState.value = ""
        hadSelection = false
        lastDownOffset = null
        pendingLongPressCorrection = false
    }

    val customTextToolbar = remember(article.contentRaw) {
        CustomTextToolbar(
            getSelectedText = { selectedTextState.value },
            onCopyCompleted = {
                onShowCopySnackbar(context.getString(R.string.learn_reading_snackbar_copied))
            },
            onSpeakRequested = { selectedText ->
                onEvent(AIReadingEvent.SpeakText(selectedText, "selection_tts"))
            },
            onTranslateRequested = { selectedText ->
                val contextSentence = findContextSentence(article.contentRaw, selectedText)
                onEvent(AIReadingEvent.TranslateText(selectedText, contextSentence))
            }
        )
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTablet = screenWidthDp >= 600.dp
    val isTabletLandscape = isTablet && isLandscape

    val articleAndVocabContent: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = surfaceColor,
                shape = RoundedRectangle(24.dp),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = if (isDark) colorScheme.onSurface else BentoColors.TextMain,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))

                        val isPlaying = uiState.playingAudioId == "article_full"
                        SpeakerButton(
                            isPlaying = isPlaying,
                            onClick = {
                                onEvent(AIReadingEvent.SpeakText(article.contentRaw, "article_full"))
                            }
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = borderColor)
                    Spacer(Modifier.height(16.dp))

                    val textColor = if (isDark) MaterialTheme.colorScheme.onSurface else LearningPalette.ReadingDarkText

                    CompositionLocalProvider(
                        LocalTextToolbar provides customTextToolbar,
                        LocalTextSelectionColors provides textSelectionColors
                    ) {
                        BasicTextField(
                            value = textFieldValue,
                            onValueChange = { newValue ->
                                val rawSel = newValue.selection
                                val isSelectAll = article.contentRaw.isNotEmpty() &&
                                    rawSel.min == 0 && rawSel.max == article.contentRaw.length
                                val finalSel = if (!rawSel.collapsed && pendingLongPressCorrection && !isSelectAll) {
                                    pendingLongPressCorrection = false
                                    val offset = lastDownOffset
                                    if (offset != null && offset in article.contentRaw.indices) {
                                        extractWordRangeAtOffset(article.contentRaw, offset) ?: rawSel
                                    } else {
                                        rawSel
                                    }
                                } else {
                                    if (rawSel.collapsed) {
                                        pendingLongPressCorrection = false
                                    }
                                    rawSel
                                }

                                if (finalSel.collapsed) {
                                    hadSelection = false
                                    selectedTextState.value = ""
                                } else {
                                    hadSelection = true
                                    val min = finalSel.min.coerceIn(0, article.contentRaw.length)
                                    val max = finalSel.max.coerceIn(0, article.contentRaw.length)
                                    selectedTextState.value = article.contentRaw.substring(min, max)
                                }
                                textFieldValue = newValue.copy(text = article.contentRaw, selection = finalSel)
                            },
                            onTextLayout = { textLayoutResult = it },
                            readOnly = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 32.sp,
                                letterSpacing = 0.3.sp,
                                color = textColor
                            ),
                            cursorBrush = SolidColor(Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(article.contentRaw) {
                                    val touchSlop = viewConfiguration.touchSlop
                                    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        lastDownOffset = textLayoutResult?.getOffsetForPosition(down.position)
                                        pendingLongPressCorrection = true
                                        val wasCollapsed = textFieldValue.selection.collapsed && !hadSelection
                                        val downPosition = down.position
                                        val downTime = down.uptimeMillis
                                        var isValidTap = wasCollapsed

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            if (event.changes.size > 1) {
                                                isValidTap = false
                                            }
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if ((change.position - downPosition).getDistance() > touchSlop) {
                                                isValidTap = false
                                            }
                                            if (change.changedToUpIgnoreConsumed()) {
                                                val duration = change.uptimeMillis - downTime
                                                if (isValidTap && duration < longPressTimeout) {
                                                    pendingLongPressCorrection = false
                                                    val layout = textLayoutResult
                                                    if (layout != null) {
                                                        val offset = layout.getOffsetForPosition(change.position)
                                                        if (offset in article.contentRaw.indices) {
                                                            val word = extractWordAtOffset(article.contentRaw, offset)
                                                            if (word.isNotBlank()) {
                                                                val ctx = findContextSentence(article.contentRaw, word)
                                                                onEvent(AIReadingEvent.TranslateText(word, ctx))
                                                            }
                                                        }
                                                    }
                                                }
                                                break
                                            }
                                        }
                                    }
                                }
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(article.contentRaw))
                                    onShowCopySnackbar(context.getString(R.string.learn_reading_snackbar_copied))
                                }
                            ),
                            shape = CircleShape,
                            color = if (isDark) colorScheme.surfaceContainerHigh else BentoColors.BgBase
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextSub,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.learn_reading_btn_copy),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextSub
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { showTranslation = !showTranslation }
                            ),
                            shape = CircleShape,
                            color = if (showTranslation) BentoColors.PrimaryLight else (if (isDark) colorScheme.surfaceContainerHigh else BentoColors.BgBase)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (showTranslation) Icons.Rounded.VisibilityOff else Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = if (showTranslation) BentoColors.Primary else (if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextSub),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (showTranslation) stringResource(R.string.learn_reading_hide_translation) else stringResource(R.string.learn_reading_show_translation),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (showTranslation) BentoColors.Primary else (if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextSub)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showTranslation,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        ) {
                            HorizontalDivider(color = borderColor.copy(alpha = 0.5f))
                            Spacer(Modifier.height(16.dp))
                            Surface(
                                color = if (isDark) colorScheme.surfaceContainerHigh else BentoColors.BgBase.copy(alpha = 0.5f),
                                shape = RoundedRectangle(12.dp)
                            ) {
                                SelectionContainer {
                                    Text(
                                        text = article.translation,
                                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                                        color = if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextSub,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (article.vocabulary.isNotEmpty()) {
                Column {
                    Text(
                        text = stringResource(R.string.learn_reading_section_vocab),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = if (isDark) colorScheme.onSurface else BentoColors.TextMain,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        article.vocabulary.forEachIndexed { index, voc ->
                            VocabularyItem(voc, index, uiState, onEvent)
                        }
                    }
                }
            }
        }
    }

    val quizContent: @Composable () -> Unit = {
        if (article.questions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(R.string.learn_reading_section_quiz),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = if (isDark) colorScheme.onSurface else BentoColors.TextMain,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )

                if (uiState.isSubmitted) {
                    val correctCount = article.questions.filterIndexed { index, q ->
                        uiState.selectedAnswers[index] == q.answer
                    }.size
                    val totalCount = article.questions.size

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = BentoColors.PrimaryLight.copy(alpha = if (isDark) 0.15f else 0.8f),
                        shape = RoundedRectangle(20.dp),
                        border = BorderStroke(2.dp, BentoColors.Primary)
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (correctCount == totalCount) stringResource(R.string.learn_reading_quiz_all_correct) else stringResource(R.string.learn_reading_quiz_score_format, correctCount, totalCount),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = BentoColors.Primary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (correctCount == totalCount) stringResource(R.string.learn_reading_quiz_all_correct_sub) else stringResource(R.string.learn_reading_quiz_review_sub),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextSub
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                shape = CircleShape,
                                color = BentoColors.Primary,
                                contentColor = Color.White
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(54.dp)
                                ) {
                                    Text(
                                        text = "${(correctCount * 100) / totalCount}%",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                article.questions.forEachIndexed { qIndex, question ->
                    QuestionCard(
                        question = question,
                        qIndex = qIndex,
                        selectedAns = uiState.selectedAnswers[qIndex],
                        isSubmitted = uiState.isSubmitted,
                        uiState = uiState,
                        onEvent = onEvent
                    )
                }

                if (!uiState.isSubmitted) {
                    val allAnswered = uiState.selectedAnswers.all { it != null }
                    val disabledBg = if (isDark) colorScheme.surfaceContainerHigh else NemoNeutrals.Gray200
                    val submitBg by animateColorAsState(
                        targetValue = if (allAnswered) colorScheme.primary else disabledBg,
                        animationSpec = tween(200),
                        label = "readingSubmitButtonBg"
                    )
                    LiquidButton(
                        onClick = { if (allAnswered) onEvent(AIReadingEvent.SubmitAnswers) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        backgroundColor = submitBg,
                        shape = CircleShape,
                        highlight = allAnswered,
                        useSoftShadow = allAnswered,
                        isInteractive = allAnswered
                    ) {
                        Text(
                            text = if (allAnswered) stringResource(R.string.learn_reading_btn_submit_score) else stringResource(R.string.learn_reading_btn_complete_all_questions),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (allAnswered) Color.White else (if (isDark) colorScheme.onSurface.copy(alpha = 0.3f) else NemoNeutrals.Gray400)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val backBtnBg = if (isDark) colorScheme.surfaceContainerHigh else NemoNeutrals.Gray200
                        LiquidButton(
                            onClick = { onEvent(AIReadingEvent.ResetReader) },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            backgroundColor = backBtnBg,
                            shape = CircleShape
                        ) {
                            Text(
                                text = stringResource(R.string.learn_reading_btn_back_to_config),
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                        }

                        LiquidButton(
                            onClick = { onEvent(AIReadingEvent.GenerateArticle) },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(54.dp),
                            backgroundColor = colorScheme.primary,
                            shape = CircleShape
                        ) {
                            Text(
                                text = stringResource(R.string.learn_reading_btn_switch_article),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    if (isTabletLandscape) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1160.dp)
                    .padding(horizontal = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(Modifier.height(statusBarTop + 60.dp + 12.dp))
                    articleAndVocabContent()
                    Spacer(Modifier.height(navBarBottom + 20.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(Modifier.height(statusBarTop + 60.dp + 12.dp))
                    quizContent()
                    Spacer(Modifier.height(navBarBottom + 20.dp))
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isTablet) 32.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(statusBarTop + 60.dp + 12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isTablet) Modifier.widthIn(max = 640.dp) else Modifier),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                articleAndVocabContent()
                quizContent()
            }

            Spacer(Modifier.height(navBarBottom + 24.dp))
        }
    }

    FloatingTextToolbarPopup(
        toolbar = customTextToolbar,
        topSafePaddingDp = statusBarTop + 60.dp + 12.dp
    )
}

/**
 * 重点词汇子项卡片
 */
@Composable
private fun VocabularyItem(
    voc: ReadingVocabulary,
    index: Int,
    uiState: AIReadingUiState,
    onEvent: (AIReadingEvent) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val iconStyle = LocalSettingIconStyle.current
    val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
    val surfaceColor = if (isDark) colorScheme.surfaceContainer else Color.White
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.15f) else NemoNeutrals.Gray100

    val isPlaying = uiState.playingAudioId == "voc_$index"

    Surface(
        modifier = Modifier
            .width(160.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    onEvent(AIReadingEvent.SpeakText("${voc.word}、${voc.kana}", "voc_$index"))
                }
            ),
        shape = RoundedRectangle(16.dp),
        border = BorderStroke(1.dp, borderColor),
        color = if (isPlaying) BentoColors.PrimaryLight.copy(alpha = if (isDark) 0.15f else 0.8f) else surfaceColor
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) colorScheme.surfaceContainerHigh else BentoColors.BgBase
                ) {
                    Text(
                        text = voc.pos,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = BentoColors.TextSub,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Icon(
                    imageVector = if (isPlaying) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeDown,
                    contentDescription = null,
                    tint = if (isPlaying) BentoColors.Primary else BentoColors.TextSub.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = voc.word,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = if (isDark) colorScheme.onSurface else BentoColors.TextMain
            )
            Text(
                text = voc.kana,
                style = MaterialTheme.typography.labelSmall,
                color = BentoColors.TextSub
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = borderColor.copy(alpha = 0.5f))
            Spacer(Modifier.height(8.dp))

            Text(
                text = voc.meaning,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextSub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 单个测验问题卡片组件
 */
@Composable
private fun QuestionCard(
    question: ReadingQuestion,
    qIndex: Int,
    selectedAns: Int?,
    isSubmitted: Boolean,
    uiState: AIReadingUiState,
    onEvent: (AIReadingEvent) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val iconStyle = LocalSettingIconStyle.current
    val isSoftTranslucent = (iconStyle == SettingIconStyle.SOFT_TRANSLUCENT)
    val surfaceColor = if (isDark) colorScheme.surfaceContainer else Color.White
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.15f) else NemoNeutrals.Gray100

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = surfaceColor,
        shape = RoundedRectangle(24.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // 题干与音频
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "${qIndex + 1}. ${question.question}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) colorScheme.onSurface else BentoColors.TextMain,
                    modifier = Modifier.weight(1f)
                )

                Spacer(Modifier.width(10.dp))

                val isPlaying = uiState.playingAudioId == "question_$qIndex"
                SpeakerButton(
                    isPlaying = isPlaying,
                    onClick = {
                        onEvent(AIReadingEvent.SpeakText(question.question, "question_$qIndex"))
                    }
                )
            }

            Spacer(Modifier.height(16.dp))

            // 选项列表
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                question.options.forEachIndexed { oIndex, option ->
                    val isSelected = selectedAns == oIndex
                    val isCorrect = question.answer == oIndex

                    // 计算提交后的各选项底色与边框色
                    val cardBg = when {
                        isSubmitted -> {
                            when {
                                isCorrect -> BentoColors.IconBgGreen.copy(alpha = if (isDark) 0.15f else 0.8f) // 正确选项恒为绿
                                isSelected -> ReadingIconBgRed.copy(alpha = if (isDark) 0.15f else 0.8f)  // 选错的显示为红
                                else -> if (isDark) colorScheme.surfaceContainerHigh else BentoColors.BgBase
                            }
                        }
                        else -> {
                            if (isSelected) colorScheme.primary.copy(alpha = 0.08f)
                            else if (isDark) colorScheme.surfaceContainerHigh
                            else BentoColors.BgBase
                        }
                    }

                    val cardBorder = when {
                        isSubmitted -> {
                            when {
                                isCorrect -> BentoColors.AccentGreen
                                isSelected -> ReadingAccentRed
                                else -> Color.Transparent
                            }
                        }
                        else -> {
                            if (isSelected) colorScheme.primary
                            else Color.Transparent
                        }
                    }

                    val textCol = when {
                        isSubmitted -> {
                            when {
                                isCorrect -> BentoColors.AccentGreen
                                isSelected -> ReadingAccentRed
                                else -> if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextSub
                            }
                        }
                        else -> {
                            if (isSelected) colorScheme.primary
                            else if (isDark) colorScheme.onSurfaceVariant
                            else BentoColors.TextSub
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = !isSubmitted,
                                onClick = { onEvent(AIReadingEvent.SelectAnswer(qIndex, oIndex)) }
                            ),
                        shape = RoundedRectangle(12.dp),
                        color = cardBg,
                        border = if (cardBorder != Color.Transparent) BorderStroke(1.5.dp, cardBorder) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${('A' + oIndex)}: $option",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                                color = textCol,
                                modifier = Modifier.weight(1f)
                            )

                            Spacer(Modifier.width(10.dp))

                            if (isSubmitted) {
                                when {
                                    isCorrect -> {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = stringResource(R.string.learn_reading_desc_correct),
                                            tint = BentoColors.AccentGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    isSelected -> {
                                        Icon(
                                            imageVector = Icons.Rounded.Cancel,
                                            contentDescription = stringResource(R.string.learn_reading_desc_incorrect),
                                            tint = ReadingAccentRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                NemoRoundCheckbox(
                                    checked = isSelected,
                                    size = 18.dp,
                                    checkSize = 12.dp
                                )
                            }
                        }
                    }
                }
            }

            // 解析与详解展开
            AnimatedVisibility(
                visible = isSubmitted,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                ) {
                    HorizontalDivider(color = borderColor.copy(alpha = 0.5f))
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = if (isDark) colorScheme.surfaceContainerHigh else BentoColors.BgBase.copy(alpha = 0.5f),
                        shape = RoundedRectangle(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = BentoColors.Primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.learn_reading_question_analysis),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BentoColors.Primary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = question.explanation,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextSub
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4. 出错与重试引导页
 */
@Composable
private fun ErrorScreen(
    errorMsg: String,
    isConfigured: Boolean,
    onRetry: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onBack: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val isTablet = LocalConfiguration.current.screenWidthDp >= 600
    val cardSurface = if (isDark) colorScheme.surfaceContainer else Color.White
    val borderColor = if (isDark) colorScheme.outlineVariant.copy(alpha = 0.2f) else NemoNeutrals.Gray100
    val titleColor = if (isDark) colorScheme.onSurface else BentoColors.TextMain
    val subColor = if (isDark) colorScheme.onSurfaceVariant else BentoColors.TextSub

    val iconShape = RoundedRectangle(28.dp)
    val iconTint = if (isConfigured) ReadingAccentRed else colorScheme.primary
    val primaryActionText = if (isConfigured) {
        stringResource(R.string.learn_reading_btn_regenerate)
    } else {
        stringResource(R.string.learn_reading_btn_go_to_settings)
    }
    val primaryAction = if (isConfigured) onRetry else onNavigateToSettings

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isTablet) 32.dp else 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isTablet) Modifier.widthIn(max = 440.dp) else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .softCardShadow(borderRadius = 28.dp, isDark = isDark)
                    .clip(iconShape)
                    .background(cardSurface)
                    .border(1.dp, borderColor, iconShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isConfigured) Icons.Rounded.Refresh else Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = if (isConfigured) {
                    stringResource(R.string.learn_reading_error_generate_failed)
                } else {
                    stringResource(R.string.learn_reading_error_not_configured_title)
                },
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = titleColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isConfigured) {
                    errorMsg
                } else {
                    stringResource(R.string.learn_reading_error_not_configured_desc)
                },
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = subColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp)
            )

            Spacer(modifier = Modifier.height(30.dp))

            if (isTablet) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidButton(
                        onClick = onBack,
                        backgroundColor = cardSurface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, borderColor),
                        elevation = 2.dp,
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.learn_reading_btn_back_to_config),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = titleColor,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }

                    LiquidButton(
                        onClick = primaryAction,
                        backgroundColor = colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text(
                            text = primaryActionText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 28.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidButton(
                        onClick = primaryAction,
                        backgroundColor = colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = primaryActionText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }

                    LiquidButton(
                        onClick = onBack,
                        backgroundColor = cardSurface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, borderColor),
                        elevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.learn_reading_btn_back_to_config),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = titleColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * 利用 Java BreakIterator 按日语词边界提取点击位置所在的单词范围
 */
private fun extractWordRangeAtOffset(text: String, offset: Int): TextRange? {
    if (text.isEmpty() || offset < 0 || offset >= text.length) return null

    val iterator = BreakIterator.getWordInstance(Locale.JAPAN)
    iterator.setText(text)

    var start = iterator.preceding(offset + 1)
    if (start == BreakIterator.DONE) start = 0

    var end = iterator.following(offset)
    if (end == BreakIterator.DONE) end = text.length

    while (start < end && text[start].isWhitespace()) start++
    while (end > start && text[end - 1].isWhitespace()) end--
    if (start >= end) return null

    val word = text.substring(start, end)

    // 过滤纯标点、空白和换行
    return if (word.isNotBlank() && !word.all { it.isWhitespace() || it in "。、！？「」『』（）…・〜ー—\n\r" }) {
        TextRange(start, end)
    } else null
}

/**
 * 利用 Java BreakIterator 按日语词边界提取点击位置所在的单词
 */
private fun extractWordAtOffset(text: String, offset: Int): String {
    val range = extractWordRangeAtOffset(text, offset) ?: return ""
    return text.substring(range.start, range.end)
}

/**
 * 从全文中查找包含指定文本的整句（以句号、换行等为分隔）
 */
private fun findContextSentence(fullText: String, target: String): String {
    // 以日语常见句末标点和换行符作为分隔
    val sentences = fullText.split(Regex("[。！？\\n]+"))
    for (sentence in sentences) {
        if (sentence.contains(target)) {
            return sentence.trim()
        }
    }
    // 如果没有精确匹配到句子，返回全文前 200 字
    return fullText.take(200)
}

@Preview(name = "QuestionCard Options Preview", showBackground = true)
@Composable
private fun QuestionCardPreview() {
    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            QuestionCard(
                question = ReadingQuestion(
                    question = "What is the main topic of the article?",
                    options = listOf(
                        "Technology and Innovation",
                        "Nature and Environment",
                        "History and Culture",
                        "Arts and Literature"
                    ),
                    answer = 0,
                    explanation = "The article introduces modern tech developments."
                ),
                qIndex = 0,
                selectedAns = 0,
                isSubmitted = false,
                uiState = AIReadingUiState(),
                onEvent = {}
            )
        }
    }
}

@Preview(name = "QuestionCard Options Preview - Dark Mode", showBackground = true)
@Composable
private fun QuestionCardDarkPreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface {
            Box(modifier = Modifier.padding(16.dp)) {
                QuestionCard(
                    question = ReadingQuestion(
                        question = "What is the main topic of the article?",
                        options = listOf(
                            "Technology and Innovation",
                            "Nature and Environment",
                            "History and Culture",
                            "Arts and Literature"
                        ),
                        answer = 0,
                        explanation = "The article introduces modern tech developments."
                    ),
                    qIndex = 0,
                    selectedAns = 0,
                    isSubmitted = false,
                    uiState = AIReadingUiState(),
                    onEvent = {}
                )
            }
        }
    }
}

// ==========================================
// Jetpack Compose Previews
// ==========================================

@Preview(name = "AIReadingHeader - 浅色模式", showBackground = true, backgroundColor = 0xFFF7F8FA)
@Composable
private fun AIReadingHeaderLightPreview() {
    NemoTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            CommonHeader(
                title = "AI 日语阅读",
                onBack = {},
                backgroundColor = Color.Transparent,
                backButtonSize = 48.dp,
                actions = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FrostedLiquidGlassButton(
                            onClick = {},
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(painterResource(DesignR.drawable.ic_history_wght700), contentDescription = null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurface)
                        }
                        FrostedLiquidGlassButton(
                            onClick = {},
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(painterResource(DesignR.drawable.ic_gemini), contentDescription = "Gemini", modifier = Modifier.size(30.dp), tint = Color.Unspecified)
                        }
                        FrostedLiquidGlassButton(
                            onClick = {},
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(painterResource(DesignR.drawable.ic_tune_wght700), contentDescription = null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            )
        }
    }
}

@Preview(name = "AIReadingHeader - 深色模式", showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun AIReadingHeaderDarkPreview() {
    NemoTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            CommonHeader(
                title = "AI 日语阅读",
                onBack = {},
                backgroundColor = Color.Transparent,
                backButtonSize = 48.dp,
                actions = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FrostedLiquidGlassButton(
                            onClick = {},
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(painterResource(DesignR.drawable.ic_history_wght700), contentDescription = null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurface)
                        }
                        FrostedLiquidGlassButton(
                            onClick = {},
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(painterResource(DesignR.drawable.ic_gemini), contentDescription = "Gemini", modifier = Modifier.size(30.dp), tint = Color.Unspecified)
                        }
                        FrostedLiquidGlassButton(
                            onClick = {},
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(painterResource(DesignR.drawable.ic_tune_wght700), contentDescription = null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            )
        }
    }
}



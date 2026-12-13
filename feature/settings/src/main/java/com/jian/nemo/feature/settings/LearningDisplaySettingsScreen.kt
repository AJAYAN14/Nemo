package com.jian.nemo.feature.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.jian.nemo.core.ui.component.common.TopProgressiveBlurContainer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jian.nemo.core.designsystem.R as DesignR
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.shape.UnevenRoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoNeutralGray
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBackground
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBorder
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBorderDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCard
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCardDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceSubcardDark
import com.jian.nemo.core.designsystem.theme.NemoText
import com.jian.nemo.core.designsystem.theme.NemoTextLight
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.domain.model.LearningBodyWeight
import com.jian.nemo.core.domain.model.LearningDisplaySettings
import com.jian.nemo.core.domain.model.LearningFontWeightOption
import com.jian.nemo.core.domain.model.LearningJapaneseFontStyle
import com.jian.nemo.core.domain.model.LearningLetterSpacing
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.text.FuriganaText
import com.jian.nemo.core.ui.theme.resolvedExampleFontWeight
import com.jian.nemo.core.ui.theme.resolvedExampleGlossFontWeight
import com.jian.nemo.core.ui.theme.resolvedGrammarConnectionFontWeight
import com.jian.nemo.core.ui.theme.resolvedGrammarExplanationFontWeight
import com.jian.nemo.core.ui.theme.resolvedJapaneseFontFamily
import com.jian.nemo.core.ui.theme.resolvedLetterSpacing
import com.jian.nemo.core.ui.theme.resolvedReadingFontWeight
import com.jian.nemo.core.ui.theme.resolvedTitleFontWeight
import com.jian.nemo.core.ui.theme.resolvedWordMeaningFontWeight
import com.jian.nemo.feature.settings.components.LocalSettingIconStyle
import com.jian.nemo.feature.settings.components.PremiumCard
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * 学习界面字体与排版设置子界面
 */
@Composable
fun LearningDisplaySettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    isEmbedded: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LearningDisplaySettingsContent(
        displaySettings = uiState.learningDisplaySettings,
        settingIconStyle = uiState.settingIconStyle,
        onUpdateSettings = { updated ->
            viewModel.onEvent(SettingsEvent.UpdateLearningDisplaySettings(updated))
        },
        onResetSettings = {
            viewModel.onEvent(SettingsEvent.ResetLearningDisplaySettings)
        },
        onNavigateBack = onNavigateBack,
        isEmbedded = isEmbedded
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LearningDisplaySettingsContent(
    displaySettings: LearningDisplaySettings,
    settingIconStyle: SettingIconStyle,
    onUpdateSettings: (LearningDisplaySettings) -> Unit,
    onResetSettings: () -> Unit,
    onNavigateBack: () -> Unit,
    isEmbedded: Boolean = false
) {
    val backdrop = rememberLayerBackdrop()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val backgroundColor = MaterialTheme.colorScheme.background
    val isDark = backgroundColor.luminance() < 0.5f
    val sheetContainerColor = if (isDark) NemoSurfaceCardDark else NemoSurfaceCard
    val haptic = LocalHapticFeedback.current
    val scaffoldState = rememberBottomSheetScaffoldState()

    var previewTabIndex by remember { mutableIntStateOf(0) }
    var controlTabIndex by remember { mutableIntStateOf(0) }
    val commonScrollState = rememberScrollState()
    val sizeScrollState = rememberScrollState()
    val weightScrollState = rememberScrollState()

    CompositionLocalProvider(LocalSettingIconStyle provides settingIconStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
                    .background(backgroundColor)
            ) {
                val topBarReserved = statusBarTop + 60.dp + 12.dp
                val previewBodyHeight = (maxHeight * 0.34f).coerceIn(210.dp, 276.dp)
                val previewCardEstimatedHeight = previewBodyHeight + 82.dp
                val sheetPeekHeight = (maxHeight - topBarReserved - previewCardEstimatedHeight - 16.dp)
                    .coerceIn(290.dp, 460.dp)
                val maxSheetContentHeight = (maxHeight - topBarReserved - 32.dp)
                    .coerceAtLeast(sheetPeekHeight)

                BottomSheetScaffold(
                    scaffoldState = scaffoldState,
                    sheetPeekHeight = sheetPeekHeight,
                    sheetMaxWidth = 700.dp,
                    sheetShape = UnevenRoundedRectangle(topStart = 28.dp, topEnd = 28.dp),
                    sheetContainerColor = sheetContainerColor,
                    sheetContentColor = MaterialTheme.colorScheme.onSurface,
                    sheetTonalElevation = 0.dp,
                    sheetShadowElevation = 0.dp,
                    containerColor = backgroundColor,
                    sheetDragHandle = null,
                    sheetContent = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxSheetContentHeight)
                                .padding(horizontal = 16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp, bottom = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                        )
                                )
                            }
                            SegmentedTabBar(
                                tabs = listOf(
                                    stringResource(R.string.settings_learning_display_tab_common),
                                    stringResource(R.string.settings_learning_display_tab_size),
                                    stringResource(R.string.settings_learning_display_tab_weight)
                                ),
                                selectedIndex = controlTabIndex,
                                isDark = isDark,
                                onSelect = { index ->
                                    if (controlTabIndex != index) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        controlTabIndex = index
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            AnimatedContent(
                                targetState = controlTabIndex,
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter,
                                transitionSpec = {
                                    val direction = if (targetState > initialState) 1 else -1
                                    val slideSpec = spring<IntOffset>(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                    (slideInHorizontally(animationSpec = slideSpec) { width -> direction * width / 3 } +
                                        fadeIn(tween(220, easing = FastOutSlowInEasing)))
                                        .togetherWith(
                                            slideOutHorizontally(animationSpec = slideSpec) { width -> -direction * width / 3 } +
                                                fadeOut(tween(160, easing = FastOutSlowInEasing))
                                        )
                                        .using(SizeTransform(clip = false))
                                },
                                label = "learningDisplayControlTab"
                            ) { tab ->
                                val tabScrollState = when (tab) {
                                    0 -> commonScrollState
                                    1 -> sizeScrollState
                                    else -> weightScrollState
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(tabScrollState)
                                        .padding(
                                            bottom = navBarBottom + if (isEmbedded) 104.dp else 24.dp
                                        )
                                ) {
                                    when (tab) {
                                        0 -> CommonControlTab(
                                            settings = displaySettings,
                                            isDark = isDark,
                                            onUpdate = onUpdateSettings
                                        )
                                        1 -> FontSizeControlTab(
                                            settings = displaySettings,
                                            isDark = isDark,
                                            onUpdate = onUpdateSettings
                                        )
                                        else -> FontWeightControlTab(
                                            settings = displaySettings,
                                            isDark = isDark,
                                            onUpdate = onUpdateSettings
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { _ ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(backgroundColor)
                            .padding(top = topBarReserved),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 700.dp)
                                .fillMaxWidth()
                        ) {
                            PremiumCard(
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    SegmentedTabBar(
                                        tabs = listOf(
                                            stringResource(R.string.settings_learning_display_preview_tab_word),
                                            stringResource(R.string.settings_learning_display_preview_tab_grammar)
                                        ),
                                        selectedIndex = previewTabIndex,
                                        isDark = isDark,
                                        onSelect = { index ->
                                            if (previewTabIndex != index) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                previewTabIndex = index
                                            }
                                        }
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    AnimatedContent(
                                        targetState = previewTabIndex,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(previewBodyHeight),
                                        contentAlignment = Alignment.TopStart,
                                        transitionSpec = {
                                            val direction = if (targetState > initialState) 1 else -1
                                            val slideSpec = spring<IntOffset>(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                            (slideInHorizontally(animationSpec = slideSpec) { width -> direction * width / 6 } +
                                                fadeIn(tween(200, easing = FastOutSlowInEasing)))
                                                .togetherWith(
                                                    slideOutHorizontally(animationSpec = slideSpec) { width -> -direction * width / 6 } +
                                                        fadeOut(tween(150, easing = FastOutSlowInEasing))
                                                )
                                                .using(SizeTransform(clip = false))
                                        },
                                        label = "learningDisplayPreviewTab"
                                    ) { tab ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                        ) {
                                            if (tab == 0) {
                                                WordPreviewCardContent(
                                                    settings = displaySettings,
                                                    isDark = isDark
                                                )
                                            } else {
                                                GrammarPreviewCardContent(
                                                    settings = displaySettings,
                                                    isDark = isDark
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

            // 悬浮顶栏
            TopProgressiveBlurContainer(
                backdrop = backdrop,
                backgroundColor = backgroundColor,
                bottomPadding = 8.dp,
            ) {
                val isResetEnabled = !displaySettings.isDefault
                val resetIconAlpha by animateFloatAsState(
                    targetValue = if (isResetEnabled) 1f else 0.35f,
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    label = "resetIconAlpha"
                )
                CommonHeader(
                    title = stringResource(R.string.settings_learning_display_title_screen),
                    onBack = onNavigateBack,
                    backgroundColor = Color.Transparent,
                    backdrop = backdrop,
                    backButtonSize = 48.dp,
                    showBackButton = !isEmbedded,
                    actions = {
                        FrostedLiquidGlassButton(
                            onClick = {
                                if (isResetEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onResetSettings()
                                }
                            },
                            backdrop = backdrop,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            isInteractive = isResetEnabled,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = DesignR.drawable.ic_replay_wght700),
                                contentDescription = stringResource(R.string.settings_learning_display_cd_reset),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = resetIconAlpha),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CommonControlTab(
    settings: LearningDisplaySettings,
    isDark: Boolean,
    onUpdate: (LearningDisplaySettings) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PresetChipRow(
            currentGlobalScale = settings.globalFontScale,
            isDefault = settings.isDefault,
            isDark = isDark,
            onSelectPreset = { scale ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdate(
                    settings.copy(
                        globalFontScale = scale,
                        wordTitleScale = LearningDisplaySettings.DEFAULT_SCALE,
                        readingScale = LearningDisplaySettings.DEFAULT_SCALE,
                        meaningScale = LearningDisplaySettings.DEFAULT_SCALE,
                        exampleScale = LearningDisplaySettings.DEFAULT_SCALE,
                        furiganaScale = LearningDisplaySettings.DEFAULT_SCALE
                    )
                )
            }
        )

        Column {
            CompactStepperRow(
                title = stringResource(R.string.settings_learning_display_item_global_scale),
                value = settings.globalFontScale,
                minValue = LearningDisplaySettings.MIN_GLOBAL_SCALE,
                maxValue = LearningDisplaySettings.MAX_GLOBAL_SCALE,
                isDark = isDark,
                onValueChange = { next ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUpdate(settings.copy(globalFontScale = next))
                }
            )
            CompactRowDivider()
            CompactPillRow(
                title = stringResource(R.string.settings_learning_display_item_line_spacing),
                options = listOf(
                    0.90f to stringResource(R.string.settings_learning_display_spacing_tight),
                    1.00f to stringResource(R.string.settings_learning_display_spacing_standard),
                    1.20f to stringResource(R.string.settings_learning_display_preset_comfortable)
                ),
                selectedOption = closestLineOption(settings.lineSpacingScale),
                isDark = isDark,
                onSelect = { spacing ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUpdate(settings.copy(lineSpacingScale = spacing))
                }
            )
            CompactRowDivider()
            CompactPillRow(
                title = stringResource(R.string.settings_learning_display_item_jp_font),
                options = listOf(
                    LearningJapaneseFontStyle.SERIF to stringResource(R.string.settings_learning_display_font_serif),
                    LearningJapaneseFontStyle.SANS_SERIF to stringResource(R.string.settings_learning_display_font_sans)
                ),
                selectedOption = settings.japaneseFontStyle,
                isDark = isDark,
                onSelect = { style ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onUpdate(settings.copy(japaneseFontStyle = style))
                }
            )
        }
    }
}

@Composable
private fun FontSizeControlTab(
    settings: LearningDisplaySettings,
    isDark: Boolean,
    onUpdate: (LearningDisplaySettings) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column {
        CompactStepperRow(
            title = stringResource(R.string.settings_learning_display_item_title_scale),
            value = settings.wordTitleScale,
            minValue = LearningDisplaySettings.MIN_ITEM_SCALE,
            maxValue = LearningDisplaySettings.MAX_TITLE_SCALE,
            isDark = isDark,
            onValueChange = { next ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdate(settings.copy(wordTitleScale = next))
            }
        )
        CompactRowDivider()
        CompactStepperRow(
            title = stringResource(R.string.settings_learning_display_item_reading_scale),
            value = settings.readingScale,
            minValue = LearningDisplaySettings.MIN_ITEM_SCALE,
            maxValue = LearningDisplaySettings.MAX_ITEM_SCALE,
            isDark = isDark,
            onValueChange = { next ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdate(settings.copy(readingScale = next))
            }
        )
        CompactRowDivider()
        CompactStepperRow(
            title = stringResource(R.string.settings_learning_display_item_meaning_scale),
            value = settings.meaningScale,
            minValue = LearningDisplaySettings.MIN_ITEM_SCALE,
            maxValue = LearningDisplaySettings.MAX_ITEM_SCALE,
            isDark = isDark,
            onValueChange = { next ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdate(settings.copy(meaningScale = next))
            }
        )
        CompactRowDivider()
        CompactStepperRow(
            title = stringResource(R.string.settings_learning_display_item_example_scale),
            value = settings.exampleScale,
            minValue = LearningDisplaySettings.MIN_ITEM_SCALE,
            maxValue = LearningDisplaySettings.MAX_ITEM_SCALE,
            isDark = isDark,
            onValueChange = { next ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdate(settings.copy(exampleScale = next))
            }
        )
        CompactRowDivider()
        CompactStepperRow(
            title = stringResource(R.string.settings_learning_display_item_furigana_scale),
            value = settings.furiganaScale,
            minValue = LearningDisplaySettings.MIN_FURIGANA_SCALE,
            maxValue = LearningDisplaySettings.MAX_ITEM_SCALE,
            isDark = isDark,
            onValueChange = { next ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdate(settings.copy(furiganaScale = next))
            }
        )
    }
}

@Composable
private fun FontWeightControlTab(
    settings: LearningDisplaySettings,
    isDark: Boolean,
    onUpdate: (LearningDisplaySettings) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column {
        CompactPillRow(
            title = stringResource(R.string.settings_learning_display_item_title_weight),
            options = listOf(
                LearningFontWeightOption.REGULAR to stringResource(R.string.settings_learning_display_weight_regular),
                LearningFontWeightOption.MEDIUM to stringResource(R.string.settings_learning_display_weight_medium),
                LearningFontWeightOption.BOLD to stringResource(R.string.settings_learning_display_weight_bold),
                LearningFontWeightOption.EXTRA_BOLD to stringResource(R.string.settings_learning_display_weight_extra_bold)
            ),
            selectedOption = settings.titleWeight,
            isDark = isDark,
            onSelect = { weight ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdate(settings.copy(titleWeight = weight))
            }
        )
        CompactRowDivider()
        CompactPillRow(
            title = stringResource(R.string.settings_learning_display_item_reading_weight),
            options = listOf(
                LearningFontWeightOption.REGULAR to stringResource(R.string.settings_learning_display_weight_regular),
                LearningFontWeightOption.MEDIUM to stringResource(R.string.settings_learning_display_weight_medium),
                LearningFontWeightOption.BOLD to stringResource(R.string.settings_learning_display_weight_bold)
            ),
            selectedOption = settings.readingWeight,
            isDark = isDark,
            onSelect = { weight ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdate(settings.copy(readingWeight = weight))
            }
        )
        CompactRowDivider()
        CompactPillRow(
            title = stringResource(R.string.settings_learning_display_item_meaning_weight),
            options = listOf(
                LearningBodyWeight.LIGHTER to stringResource(R.string.settings_learning_display_body_weight_lighter),
                LearningBodyWeight.STANDARD to stringResource(R.string.settings_learning_display_body_weight_standard),
                LearningBodyWeight.BOLD to stringResource(R.string.settings_learning_display_body_weight_bold)
            ),
            selectedOption = settings.meaningWeight,
            isDark = isDark,
            onSelect = { weight ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdate(settings.copy(meaningWeight = weight))
            }
        )
        CompactRowDivider()
        CompactPillRow(
            title = stringResource(R.string.settings_learning_display_item_example_weight),
            options = listOf(
                LearningFontWeightOption.REGULAR to stringResource(R.string.settings_learning_display_weight_regular),
                LearningFontWeightOption.MEDIUM to stringResource(R.string.settings_learning_display_weight_medium),
                LearningFontWeightOption.BOLD to stringResource(R.string.settings_learning_display_weight_bold)
            ),
            selectedOption = settings.exampleWeight,
            isDark = isDark,
            onSelect = { weight ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdate(settings.copy(exampleWeight = weight))
            }
        )
        CompactRowDivider()
        CompactPillRow(
            title = stringResource(R.string.settings_learning_display_item_letter_spacing),
            options = listOf(
                LearningLetterSpacing.TIGHT to stringResource(R.string.settings_learning_display_spacing_tight),
                LearningLetterSpacing.STANDARD to stringResource(R.string.settings_learning_display_spacing_standard),
                LearningLetterSpacing.WIDE to stringResource(R.string.settings_learning_display_spacing_wide)
            ),
            selectedOption = settings.letterSpacing,
            isDark = isDark,
            onSelect = { spacing ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdate(settings.copy(letterSpacing = spacing))
            }
        )
    }
}

@Composable
private fun SegmentedTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    isDark: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = if (isDark) NemoSurfaceSubcardDark else NemoSurfaceBackground
    val selectedColor = if (isDark) NemoSurfaceCardDark else NemoSurfaceCard
    val primaryText = if (isDark) Color.White else NemoText
    val secondaryText = if (isDark) NemoNeutralGray else NemoTextLight
    val tabSpacing = 4.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(trackColor)
            .padding(4.dp)
            .height(34.dp)
    ) {
        val tabCount = tabs.size.coerceAtLeast(1)
        val tabWidth = ((maxWidth - tabSpacing * (tabCount - 1)) / tabCount).coerceAtLeast(0.dp)
        val safeSelectedIndex = selectedIndex.coerceIn(0, tabCount - 1)
        val indicatorOffset by animateDpAsState(
            targetValue = (tabWidth + tabSpacing) * safeSelectedIndex,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = 420f
            ),
            label = "segmentedIndicatorOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = if (isDark) 2.dp else 1.dp,
                    shape = CircleShape,
                    clip = false
                )
                .clip(CircleShape)
                .background(selectedColor)
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(tabSpacing)
        ) {
            tabs.forEachIndexed { index, title ->
                val selected = safeSelectedIndex == index
                val txtColor by animateColorAsState(
                    targetValue = if (selected) primaryText else secondaryText,
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    label = "tabTxt"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = txtColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun WordPreviewCardContent(
    settings: LearningDisplaySettings,
    isDark: Boolean
) {
    val primaryText = if (isDark) Color.White else NemoText
    val secondaryText = if (isDark) NemoNeutralGray else NemoTextLight
    val dividerColor = (if (isDark) NemoSurfaceBorderDark else NemoSurfaceBorder)
        .copy(alpha = if (isDark) 0.7f else 0.45f)
    val pronunciationColor = if (isDark) SystemColors.BlueDark else SystemColors.Blue
    val levelColor = if (isDark) SystemColors.IndigoDark else SystemColors.Indigo

    val scaleAnimSpec = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val titleScale by animateFloatAsState(settings.effectiveTitleScale, scaleAnimSpec, label = "titleScale")
    val readingScale by animateFloatAsState(settings.effectiveReadingScale, scaleAnimSpec, label = "readingScale")
    val meaningScale by animateFloatAsState(settings.effectiveMeaningScale, scaleAnimSpec, label = "meaningScale")
    val exampleScale by animateFloatAsState(settings.effectiveExampleScale, scaleAnimSpec, label = "exampleScale")
    val furiganaScale by animateFloatAsState(settings.effectiveFuriganaScale, scaleAnimSpec, label = "furiganaScale")
    val lineScale by animateFloatAsState(settings.effectiveLineSpacingScale, scaleAnimSpec, label = "lineScale")
    val labelScale by animateFloatAsState(settings.effectiveLabelScale, scaleAnimSpec, label = "labelScale")
    val japaneseFontFamily = settings.resolvedJapaneseFontFamily

    Column(modifier = Modifier.fillMaxWidth()) {
        val wordFontSize = (38f * titleScale).sp
        Text(
            text = stringResource(R.string.settings_learning_display_preview_word_jp),
            color = primaryText,
            fontSize = wordFontSize,
            fontWeight = settings.resolvedTitleFontWeight,
            fontFamily = japaneseFontFamily,
            letterSpacing = settings.resolvedLetterSpacing(-0.8f),
            lineHeight = ((wordFontSize.value + 6f) * lineScale).sp,
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                localeList = LocaleList("ja")
            )
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.settings_learning_display_preview_word_kana),
            color = pronunciationColor,
            fontSize = (19f * readingScale).sp,
            fontWeight = settings.resolvedReadingFontWeight,
            fontFamily = japaneseFontFamily,
            letterSpacing = settings.resolvedLetterSpacing(),
            style = TextStyle(localeList = LocaleList("ja"))
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(levelColor.copy(alpha = if (isDark) 0.18f else 0.10f))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_learning_display_preview_word_level),
                    color = levelColor,
                    fontSize = (11f * labelScale).sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(secondaryText.copy(alpha = if (isDark) 0.16f else 0.10f))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_learning_display_preview_word_pos),
                    color = secondaryText,
                    fontSize = (11f * labelScale).sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(dividerColor)
        )
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.settings_learning_display_preview_word_cn),
            color = primaryText,
            fontSize = (20f * meaningScale).sp,
            fontWeight = settings.resolvedWordMeaningFontWeight,
            letterSpacing = settings.resolvedLetterSpacing(),
            lineHeight = (28f * meaningScale * lineScale).sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        FuriganaText(
            text = stringResource(R.string.settings_learning_display_preview_word_ex),
            baseTextStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = (16f * exampleScale).sp,
                fontWeight = settings.resolvedExampleFontWeight,
                lineHeight = (24f * exampleScale * lineScale).sp,
                fontFamily = japaneseFontFamily,
                letterSpacing = settings.resolvedLetterSpacing()
            ),
            baseTextColor = primaryText,
            furiganaTextSize = (9f * furiganaScale).sp,
            furiganaTextColor = secondaryText,
            furiganaFontFamily = japaneseFontFamily,
            modifier = Modifier.padding(bottom = 2.dp)
        )

        Text(
            text = stringResource(R.string.settings_learning_display_preview_word_gloss),
            color = secondaryText,
            fontSize = (13f * exampleScale).sp,
            fontWeight = settings.resolvedExampleGlossFontWeight,
            letterSpacing = settings.resolvedLetterSpacing(),
            lineHeight = (19f * exampleScale * lineScale).sp
        )
    }
}

@Composable
private fun GrammarPreviewCardContent(
    settings: LearningDisplaySettings,
    isDark: Boolean
) {
    val primaryText = if (isDark) Color.White else NemoText
    val secondaryText = if (isDark) NemoNeutralGray else NemoTextLight
    val dividerColor = (if (isDark) NemoSurfaceBorderDark else NemoSurfaceBorder)
        .copy(alpha = if (isDark) 0.7f else 0.45f)
    val levelColor = if (isDark) SystemColors.IndigoDark else SystemColors.Indigo

    val scaleAnimSpec = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val titleScale by animateFloatAsState(settings.effectiveTitleScale, scaleAnimSpec, label = "gTitleScale")
    val meaningScale by animateFloatAsState(settings.effectiveMeaningScale, scaleAnimSpec, label = "gMeaningScale")
    val exampleScale by animateFloatAsState(settings.effectiveExampleScale, scaleAnimSpec, label = "gExampleScale")
    val furiganaScale by animateFloatAsState(settings.effectiveFuriganaScale, scaleAnimSpec, label = "gFuriganaScale")
    val lineScale by animateFloatAsState(settings.effectiveLineSpacingScale, scaleAnimSpec, label = "gLineScale")
    val labelScale by animateFloatAsState(settings.effectiveLabelScale, scaleAnimSpec, label = "gLabelScale")
    val japaneseFontFamily = settings.resolvedJapaneseFontFamily

    Column(modifier = Modifier.fillMaxWidth()) {
        val grammarFontSize = (30f * titleScale).sp
        Text(
            text = stringResource(R.string.settings_learning_display_preview_grammar_title),
            color = primaryText,
            fontSize = grammarFontSize,
            fontWeight = settings.resolvedTitleFontWeight,
            fontFamily = japaneseFontFamily,
            letterSpacing = settings.resolvedLetterSpacing(-0.6f),
            lineHeight = ((grammarFontSize.value + 6f) * lineScale).sp,
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                localeList = LocaleList("ja")
            )
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(levelColor.copy(alpha = if (isDark) 0.18f else 0.10f))
                .padding(horizontal = 10.dp, vertical = 2.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_learning_display_preview_grammar_level),
                color = levelColor,
                fontSize = (11f * labelScale).sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(dividerColor)
        )
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.settings_learning_display_preview_grammar_conn),
            color = primaryText,
            fontSize = (14f * meaningScale).sp,
            fontWeight = settings.resolvedGrammarConnectionFontWeight,
            letterSpacing = settings.resolvedLetterSpacing(),
            lineHeight = (20f * meaningScale * lineScale).sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.settings_learning_display_preview_grammar_exp),
            color = primaryText,
            fontSize = (15f * meaningScale).sp,
            fontWeight = settings.resolvedGrammarExplanationFontWeight,
            letterSpacing = settings.resolvedLetterSpacing(),
            lineHeight = (22f * meaningScale * lineScale).sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        FuriganaText(
            text = stringResource(R.string.settings_learning_display_preview_grammar_ex),
            baseTextStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = (16f * exampleScale).sp,
                fontWeight = settings.resolvedExampleFontWeight,
                lineHeight = (24f * exampleScale * lineScale).sp,
                fontFamily = japaneseFontFamily,
                letterSpacing = settings.resolvedLetterSpacing()
            ),
            baseTextColor = primaryText,
            furiganaTextSize = (9f * furiganaScale).sp,
            furiganaTextColor = secondaryText,
            furiganaFontFamily = japaneseFontFamily,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        Text(
            text = stringResource(R.string.settings_learning_display_preview_grammar_gloss),
            color = secondaryText,
            fontSize = (13f * exampleScale).sp,
            fontWeight = settings.resolvedExampleGlossFontWeight,
            letterSpacing = settings.resolvedLetterSpacing(),
            lineHeight = (19f * exampleScale * lineScale).sp
        )
    }
}

@Composable
private fun PresetChipRow(
    currentGlobalScale: Float,
    isDefault: Boolean,
    isDark: Boolean,
    onSelectPreset: (Float) -> Unit
) {
    val presets = listOf(
        0.90f to stringResource(R.string.settings_learning_display_preset_compact),
        1.00f to stringResource(R.string.settings_learning_display_preset_standard),
        1.15f to stringResource(R.string.settings_learning_display_preset_comfortable),
        1.30f to stringResource(R.string.settings_learning_display_preset_large)
    )
    val accent = MaterialTheme.colorScheme.primary
    val inactiveBg = if (isDark) NemoSurfaceSubcardDark else NemoSurfaceBackground

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presets.forEach { (scale, label) ->
            val isSelected = if (scale == 1.00f) {
                isDefault
            } else {
                abs(currentGlobalScale - scale) < 0.02f
            }
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (isPressed) 0.96f else 1f,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = 600f),
                label = "presetPressScale"
            )
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) accent else inactiveBg,
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                label = "presetBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                label = "presetTxt"
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(CircleShape)
                    .background(bgColor)
                    .clickable(interactionSource = interactionSource, indication = null) {
                        onSelectPreset(scale)
                    }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = textColor
                )
                Text(
                    text = stringResource(R.string.settings_learning_display_format_scale, scale),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun CompactStepperRow(
    title: String,
    value: Float,
    minValue: Float,
    maxValue: Float,
    isDark: Boolean,
    onValueChange: (Float) -> Unit
) {
    val trackBg = if (isDark) NemoSurfaceSubcardDark else NemoSurfaceBackground
    val btnBg = if (isDark) NemoSurfaceCardDark else NemoSurfaceCard
    val accent = MaterialTheme.colorScheme.primary
    val canDecrease = value > minValue + 0.005f
    val canIncrease = value < maxValue - 0.005f

    val decInteraction = remember { MutableInteractionSource() }
    val decPressed by decInteraction.collectIsPressedAsState()
    val decScale by animateFloatAsState(
        targetValue = if (decPressed && canDecrease) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 600f),
        label = "stepperDecScale"
    )
    val decAlpha by animateFloatAsState(
        targetValue = if (canDecrease) 1f else 0.3f,
        animationSpec = tween(150),
        label = "stepperDecAlpha"
    )

    val incInteraction = remember { MutableInteractionSource() }
    val incPressed by incInteraction.collectIsPressedAsState()
    val incScale by animateFloatAsState(
        targetValue = if (incPressed && canIncrease) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 600f),
        label = "stepperIncScale"
    )
    val incAlpha by animateFloatAsState(
        targetValue = if (canIncrease) 1f else 0.3f,
        animationSpec = tween(150),
        label = "stepperIncAlpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(trackBg)
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        scaleX = decScale
                        scaleY = decScale
                    }
                    .clip(CircleShape)
                    .background(btnBg)
                    .clickable(
                        interactionSource = decInteraction,
                        indication = null,
                        enabled = canDecrease
                    ) {
                        onValueChange(roundStep((value - 0.05f).coerceIn(minValue, maxValue)))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.settings_learning_display_cd_decrease),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = decAlpha),
                    modifier = Modifier.size(16.dp)
                )
            }

            AnimatedContent(
                targetState = value,
                modifier = Modifier.width(48.dp),
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    val isUp = targetState > initialState
                    (slideInVertically(tween(130, easing = FastOutSlowInEasing)) { h ->
                        if (isUp) -h / 2 else h / 2
                    } + fadeIn(tween(130)))
                        .togetherWith(
                            slideOutVertically(tween(100, easing = FastOutSlowInEasing)) { h ->
                                if (isUp) h / 2 else -h / 2
                            } + fadeOut(tween(100))
                        )
                        .using(SizeTransform(clip = false))
                },
                label = "stepperValue"
            ) { displayValue ->
                Text(
                    text = stringResource(R.string.settings_learning_display_format_scale, displayValue),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    textAlign = TextAlign.Center
                )
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        scaleX = incScale
                        scaleY = incScale
                    }
                    .clip(CircleShape)
                    .background(btnBg)
                    .clickable(
                        interactionSource = incInteraction,
                        indication = null,
                        enabled = canIncrease
                    ) {
                        onValueChange(roundStep((value + 0.05f).coerceIn(minValue, maxValue)))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.settings_learning_display_cd_increase),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = incAlpha),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun <T> CompactPillRow(
    title: String,
    options: List<Pair<T, String>>,
    selectedOption: T,
    isDark: Boolean,
    onSelect: (T) -> Unit
) {
    val trackBg = if (isDark) NemoSurfaceSubcardDark else NemoSurfaceBackground
    val selectedBg = if (isDark) NemoSurfaceCardDark else NemoSurfaceCard
    val accent = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current

    val selectedIndex = options.indexOfFirst { it.first == selectedOption }.coerceAtLeast(0)
    val itemBounds = remember(options.size) { mutableStateMapOf<Int, Pair<Float, Float>>() }
    var rowHeightPx by remember { mutableIntStateOf(0) }
    val indicatorX = remember { Animatable(0f) }
    val indicatorW = remember { Animatable(0f) }
    var hasSnapped by remember { mutableStateOf(false) }

    val targetBounds = itemBounds[selectedIndex]
    LaunchedEffect(selectedIndex, targetBounds) {
        if (targetBounds != null && targetBounds.second > 0f) {
            if (!hasSnapped) {
                indicatorX.snapTo(targetBounds.first)
                indicatorW.snapTo(targetBounds.second)
                hasSnapped = true
            } else {
                val spec = spring<Float>(
                    dampingRatio = 0.82f,
                    stiffness = 450f
                )
                launch { indicatorX.animateTo(targetBounds.first, spec) }
                launch { indicatorW.animateTo(targetBounds.second, spec) }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(trackBg)
                .padding(3.dp)
        ) {
            if (hasSnapped && rowHeightPx > 0) {
                val indicatorWidthDp = with(density) { indicatorW.value.toDp() }
                val indicatorHeightDp = with(density) { rowHeightPx.toDp() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorX.value.roundToInt(), 0) }
                        .width(indicatorWidthDp)
                        .height(indicatorHeightDp)
                        .shadow(
                            elevation = if (isDark) 2.dp else 1.dp,
                            shape = CircleShape,
                            clip = false
                        )
                        .clip(CircleShape)
                        .background(selectedBg)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEachIndexed { index, (option, label) ->
                    val selected = index == selectedIndex
                    val pillTxt by animateColorAsState(
                        targetValue = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(160, easing = FastOutSlowInEasing),
                        label = "pillTxt"
                    )
                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                itemBounds[index] = coords.positionInParent().x to coords.size.width.toFloat()
                                if (coords.size.height > rowHeightPx) {
                                    rowHeightPx = coords.size.height
                                }
                            }
                            .clip(CircleShape)
                            .background(if (!hasSnapped && selected) selectedBg else Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(option) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = pillTxt,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactRowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
        thickness = 0.5.dp
    )
}

private fun closestLineOption(scale: Float): Float = when {
    scale < 0.95f -> 0.90f
    scale > 1.10f -> 1.20f
    else -> 1.00f
}

private fun roundStep(value: Float): Float = (value * 20f).roundToInt() / 20f

@Preview(
    name = "学习界面排版设置 · 浅色",
    showBackground = true,
    widthDp = 412,
    heightDp = 915
)
@Composable
private fun LearningDisplaySettingsLightPreview() {
    NemoTheme(darkTheme = false) {
        LearningDisplaySettingsContent(
            displaySettings = LearningDisplaySettings(globalFontScale = 1.15f),
            settingIconStyle = SettingIconStyle.SOFT_TRANSLUCENT,
            onUpdateSettings = {},
            onResetSettings = {},
            onNavigateBack = {}
        )
    }
}

@Preview(
    name = "学习界面排版设置 · 深色",
    showBackground = true,
    widthDp = 412,
    heightDp = 915
)
@Composable
private fun LearningDisplaySettingsDarkPreview() {
    NemoTheme(darkTheme = true) {
        LearningDisplaySettingsContent(
            displaySettings = LearningDisplaySettings(globalFontScale = 1.15f),
            settingIconStyle = SettingIconStyle.SOFT_TRANSLUCENT,
            onUpdateSettings = {},
            onResetSettings = {},
            onNavigateBack = {}
        )
    }
}

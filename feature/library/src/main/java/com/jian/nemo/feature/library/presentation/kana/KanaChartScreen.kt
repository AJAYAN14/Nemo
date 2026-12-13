package com.jian.nemo.feature.library.presentation.kana

import android.os.Build
import android.util.LruCache
import com.jian.nemo.core.designsystem.theme.LearningPalette
import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.ui.component.common.TopProgressiveBlurContainer
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.createInteractiveHighlightRuntimeShader
import com.jian.nemo.core.ui.component.liquid.resolveShapeBorderMask
import com.jian.nemo.core.ui.component.liquid.resolveShapeFillMask
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import com.jian.nemo.core.designsystem.theme.NemoTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.jian.nemo.core.designsystem.theme.SystemColors
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.invalidateSemantics
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp.Companion.Hairline
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.collectAsState
import com.jian.nemo.core.designsystem.theme.NotoSerifJP
import com.jian.nemo.core.ui.animation.rememberIsTransitionSettled
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.modifier.softCardShadow
import com.jian.nemo.feature.library.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

private val KanaCardCornerRadius = 16.dp
private val KanaCardShape = RoundedRectangle(KanaCardCornerRadius)
private val KanaSectionCardShape = RoundedRectangle(24.dp)
private val KanaRowShape = RoundedRectangle(14.dp)
private val KanaSectionAccentShape = RoundedRectangle(2.dp)

private val VowelColumnHeaders = listOf("a", "i", "u", "e", "o")
private val YoonColumnHeaders = listOf("ya", "", "yu", "", "yo")
private val SeionRowLabels = listOf("あ", "か", "さ", "た", "な", "は", "ま", "や", "ら", "わ", "ん")
private val DakuonRowLabels = listOf("が", "ざ", "だ", "ば", "ぱ")
private val YoonRowLabels = listOf("き", "し", "ち", "に", "ひ", "み", "り", "ぎ", "じ", "び", "ぴ")

private data class KanaCell(
    val hiragana: String,
    val katakana: String?,
    val romaji: String,
    val isPlaceholder: Boolean = false,
    val isEmpty: Boolean = false
)

private enum class KanaType {
    Hiragana,
    Katakana
}

private val CategoryRowColors = listOf(
    SystemColors.Indigo,  // あ行
    SystemColors.Green,   // か行
    SystemColors.Orange,  // さ行
    SystemColors.Purple,  // た行
    SystemColors.Cyan,    // な行
    SystemColors.Pink,    // は行
    SystemColors.Blue,    // ま行
    SystemColors.Yellow,  // や行
    SystemColors.Mint,    // ら行
    SystemColors.Teal,    // わ行
    SystemColors.Red      // ん行
)

private fun getCategoryRowColor(rowIndex: Int, isDark: Boolean): Color {
    val index = rowIndex % CategoryRowColors.size
    return if (isDark) {
        when (index) {
            0 -> SystemColors.IndigoDark
            1 -> SystemColors.GreenDark
            2 -> SystemColors.OrangeDark
            3 -> SystemColors.PurpleDark
            4 -> SystemColors.CyanDark
            5 -> SystemColors.PinkDark
            6 -> SystemColors.BlueDark
            7 -> SystemColors.YellowDark
            8 -> SystemColors.MintDark
            9 -> SystemColors.TealDark
            else -> SystemColors.RedDark
        }
    } else {
        CategoryRowColors[index]
    }
}

private val EP = KanaCell("", "", "", isEmpty = true)

@Composable
fun KanaChartScreen(
    onNavigateBack: () -> Unit,
    viewModel: KanaChartViewModel = hiltViewModel()
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current

    val backgroundColor = MaterialTheme.colorScheme.screenBackground
    val textMain = if (isDark) colorScheme.onSurface else LearningPalette.KanaSlateDark
    val textSub = if (isDark) colorScheme.onSurfaceVariant else LearningPalette.KanaSlateSub
    var currentType by remember { mutableIntStateOf(0) }
    var currentSection by remember { mutableStateOf("seion") }
    val isKatakana = currentType == 1
    val kanaMorphProgress = remember { Animatable(0f) }
    val swapIconRotation = remember { Animatable(0f) }
    val kanaMorphProvider = remember(kanaMorphProgress) { { kanaMorphProgress.value } }

    LaunchedEffect(isKatakana) {
        val target = if (isKatakana) 1f else 0f
        if (kanaMorphProgress.value != target) {
            val remaining = abs(target - kanaMorphProgress.value).coerceIn(0.15f, 1f)
            kanaMorphProgress.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = (540f * remaining).roundToInt(),
                    easing = LinearEasing
                )
            )
        }
    }

    LaunchedEffect(currentType) {
        val targetAngle = if (currentType == 0) 0f else 180f
        if (swapIconRotation.value != targetAngle) {
            swapIconRotation.animateTo(
                targetValue = targetAngle,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f)
            )
        }
    }

    val accentColor = when (currentSection) {
        "dakuon" -> if (isDark) SystemColors.GreenDark else SystemColors.Green
        "yoon" -> if (isDark) SystemColors.PurpleDark else SystemColors.Purple
        else -> if (isDark) SystemColors.IndigoDark else SystemColors.Indigo
    }

    val playingAudioId by viewModel.playingAudioId.collectAsState()

    val sectionOrder = remember { mapOf("seion" to 0, "dakuon" to 1, "yoon" to 2) }
    val backdrop = rememberLayerBackdrop()
    val isTransitionSettled = rememberIsTransitionSettled()
    val activeBackdrop = if (isTransitionSettled) backdrop else null
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val textMeasurer = rememberTextMeasurer(cacheSize = 256)
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val typography = MaterialTheme.typography
    val kanaStyleNormal = remember(typography) {
        typography.titleLarge.copy(
            fontFamily = NotoSerifJP,
            fontWeight = FontWeight.Black,
            fontSize = 21.sp
        )
    }
    val kanaStyleLong = remember(typography) {
        typography.titleLarge.copy(
            fontFamily = NotoSerifJP,
            fontWeight = FontWeight.Black,
            fontSize = 16.sp
        )
    }
    val romajiStyle = remember(typography) {
        typography.labelSmall.copy(
            fontWeight = FontWeight.Medium
        )
    }
    val playingCardBorder = remember { BorderStroke(2.dp, Color.White) }

    val onSpeakAction = remember(viewModel) {
        { speakText: String, id: String -> viewModel.speakKana(speakText, id) }
    }
    val onHapticAction = remember(haptic) {
        { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val isWideTablet = maxWidth >= 840.dp
        val isMediumTablet = maxWidth >= 600.dp && !isWideTablet

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isTransitionSettled) Modifier.layerBackdrop(backdrop) else Modifier)
                .background(backgroundColor),
            contentAlignment = Alignment.TopCenter
        ) {
            if (isWideTablet) {
                val leftScrollState = rememberScrollState()
                val rightScrollState = rememberScrollState()
                val seionAccent = if (isDark) SystemColors.IndigoDark else SystemColors.Indigo
                val dakuonAccent = if (isDark) SystemColors.GreenDark else SystemColors.Green
                val yoonAccent = if (isDark) SystemColors.PurpleDark else SystemColors.Purple

                Row(
                    modifier = Modifier
                        .widthIn(max = 1120.dp)
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(leftScrollState)
                    ) {
                        Spacer(modifier = Modifier.height(statusBarTop + 60.dp + 16.dp))
                        KanaSectionBlock(
                            data = seionData,
                            titleRes = R.string.kana_section_seion,
                            descRes = null,
                            columnHeaders = VowelColumnHeaders,
                            rowLabels = SeionRowLabels,
                            accentColor = seionAccent,
                            textMain = textMain,
                            textSub = textSub,
                            isDark = isDark,
                            isKatakana = isKatakana,
                            kanaMorphProvider = kanaMorphProvider,
                            playingAudioId = playingAudioId,
                            playingCardBorder = playingCardBorder,
                            kanaStyleNormal = kanaStyleNormal,
                            kanaStyleLong = kanaStyleLong,
                            romajiStyle = romajiStyle,
                            textMeasurer = textMeasurer,
                            density = density,
                            layoutDirection = layoutDirection,
                            onSpeak = onSpeakAction,
                            onHaptic = onHapticAction
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        KanaSectionBlock(
                            data = dakuonData,
                            titleRes = R.string.kana_section_dakuon,
                            descRes = R.string.kana_desc_dakuon,
                            columnHeaders = VowelColumnHeaders,
                            rowLabels = DakuonRowLabels,
                            accentColor = dakuonAccent,
                            textMain = textMain,
                            textSub = textSub,
                            isDark = isDark,
                            isKatakana = isKatakana,
                            kanaMorphProvider = kanaMorphProvider,
                            playingAudioId = playingAudioId,
                            playingCardBorder = playingCardBorder,
                            kanaStyleNormal = kanaStyleNormal,
                            kanaStyleLong = kanaStyleLong,
                            romajiStyle = romajiStyle,
                            textMeasurer = textMeasurer,
                            density = density,
                            layoutDirection = layoutDirection,
                            onSpeak = onSpeakAction,
                            onHaptic = onHapticAction
                        )
                        Spacer(modifier = Modifier.height(navBarBottom + 24.dp))
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rightScrollState)
                    ) {
                        Spacer(modifier = Modifier.height(statusBarTop + 60.dp + 16.dp))
                        KanaSectionBlock(
                            data = yoonData,
                            titleRes = R.string.kana_section_yoon,
                            descRes = R.string.kana_desc_yoon,
                            columnHeaders = YoonColumnHeaders,
                            rowLabels = YoonRowLabels,
                            accentColor = yoonAccent,
                            textMain = textMain,
                            textSub = textSub,
                            isDark = isDark,
                            isKatakana = isKatakana,
                            kanaMorphProvider = kanaMorphProvider,
                            playingAudioId = playingAudioId,
                            playingCardBorder = playingCardBorder,
                            kanaStyleNormal = kanaStyleNormal,
                            kanaStyleLong = kanaStyleLong,
                            romajiStyle = romajiStyle,
                            textMeasurer = textMeasurer,
                            density = density,
                            layoutDirection = layoutDirection,
                            onSpeak = onSpeakAction,
                            onHaptic = onHapticAction
                        )
                        Spacer(modifier = Modifier.height(navBarBottom + 24.dp))
                    }
                }
            } else {
                AnimatedContent(
                    targetState = currentSection,
                    transitionSpec = {
                        val oldIndex = sectionOrder[initialState] ?: 0
                        val newIndex = sectionOrder[targetState] ?: 0
                        if (newIndex > oldIndex) {
                            (slideInHorizontally { width -> width } + fadeIn()).togetherWith(slideOutHorizontally { width -> -width } + fadeOut())
                        } else {
                            (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(slideOutHorizontally { width -> width } + fadeOut())
                        }
                    },
                    label = "kanaPagination",
                    modifier = Modifier.fillMaxSize()
                ) { section ->
                    val (data, titleRes, descRes) = when (section) {
                        "dakuon" -> Triple(dakuonData, R.string.kana_section_dakuon, R.string.kana_desc_dakuon)
                        "yoon" -> Triple(yoonData, R.string.kana_section_yoon, R.string.kana_desc_yoon)
                        else -> Triple(seionData, R.string.kana_section_seion, null)
                    }
                    val (colHeaders, rLabels) = when (section) {
                        "dakuon" -> VowelColumnHeaders to DakuonRowLabels
                        "yoon" -> YoonColumnHeaders to YoonRowLabels
                        else -> VowelColumnHeaders to SeionRowLabels
                    }
                    val scrollState = rememberScrollState()

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .then(
                                    if (isMediumTablet) {
                                        Modifier.widthIn(max = 660.dp).fillMaxWidth()
                                    } else {
                                        Modifier.fillMaxWidth()
                                    }
                                )
                                .padding(horizontal = 16.dp)
                        ) {
                            Spacer(modifier = Modifier.height(statusBarTop + 60.dp + 16.dp))
                            KanaSectionBlock(
                                data = data,
                                titleRes = titleRes,
                                descRes = descRes,
                                columnHeaders = colHeaders,
                                rowLabels = rLabels,
                                accentColor = accentColor,
                                textMain = textMain,
                                textSub = textSub,
                                isDark = isDark,
                                isKatakana = isKatakana,
                                kanaMorphProvider = kanaMorphProvider,
                                playingAudioId = playingAudioId,
                                playingCardBorder = playingCardBorder,
                                kanaStyleNormal = kanaStyleNormal,
                                kanaStyleLong = kanaStyleLong,
                                romajiStyle = romajiStyle,
                                textMeasurer = textMeasurer,
                                density = density,
                                layoutDirection = layoutDirection,
                                onSpeak = onSpeakAction,
                                onHaptic = onHapticAction
                            )
                            Spacer(modifier = Modifier.height(88.dp))
                        }
                    }
                }
            }
        }

        // 2. 悬浮顶栏与液态玻璃按钮（顶部渐进模糊背景，读取 backdrop）
        TopProgressiveBlurContainer(
            backdrop = activeBackdrop,
            backgroundColor = backgroundColor,
            bottomPadding = 8.dp,
        ) {
            CommonHeader(
                title = stringResource(R.string.kana_chart_title),
                onBack = onNavigateBack,
                backgroundColor = Color.Transparent,
                backdrop = activeBackdrop,
                backButtonSize = 48.dp,
                actions = {
                    val toggleFg = if (currentType == 0) {
                        if (isDark) SystemColors.IndigoDark else SystemColors.Indigo
                    } else {
                        if (isDark) SystemColors.Pink else SystemColors.Pink
                    }
                    FrostedLiquidGlassButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentType = if (currentType == 0) 1 else 0
                        },
                        backdrop = activeBackdrop,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        isInteractive = true,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(com.jian.nemo.core.designsystem.R.drawable.ic_swap_horiz_wght700),
                                contentDescription = stringResource(R.string.kana_btn_toggle_type),
                                modifier = Modifier
                                    .size(28.dp)
                                    .graphicsLayer { rotationZ = swapIconRotation.value },
                                tint = toggleFg
                            )
                            Text(
                                text = if (currentType == 0) stringResource(R.string.kana_tab_hiragana) else stringResource(R.string.kana_tab_katakana),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = toggleFg,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            )
        }

        // 3. 底部悬浮液态玻璃分段切换栏（仅在单栏模式下显示）
        if (!isWideTablet) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBarBottom + 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sections = listOf(
                    Triple("seion", stringResource(R.string.kana_quick_nav_seion), if (isDark) SystemColors.IndigoDark else SystemColors.Indigo),
                    Triple("dakuon", stringResource(R.string.kana_quick_nav_dakuon), if (isDark) SystemColors.GreenDark else SystemColors.Green),
                    Triple("yoon", stringResource(R.string.kana_quick_nav_yoon), if (isDark) SystemColors.PurpleDark else SystemColors.Purple)
                )
                sections.forEach { (sectionKey, label, sectionColor) ->
                    val isSelected = currentSection == sectionKey
                    val activeThemeColor = sectionColor

                    val selectedSurface = if (isDark) {
                        activeThemeColor.copy(alpha = 0.35f)
                    } else {
                        Color.White
                    }
                    val unselectedSurface = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.35f)

                    val textFg = if (isSelected) {
                        if (isDark) Color.White else activeThemeColor
                    } else {
                        if (isDark) Color.White.copy(alpha = 0.7f) else colorScheme.onSurfaceVariant
                    }

                    FrostedLiquidGlassButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentSection = sectionKey
                        },
                        backdrop = activeBackdrop,
                        surfaceColor = if (isSelected) selectedSurface else unselectedSurface,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        isInteractive = true,
                        modifier = Modifier.height(46.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(textFg)
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = textFg
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KanaSectionBlock(
    data: List<KanaCell?>,
    titleRes: Int,
    descRes: Int?,
    columnHeaders: List<String>,
    rowLabels: List<String>,
    accentColor: Color,
    textMain: Color,
    textSub: Color,
    isDark: Boolean,
    isKatakana: Boolean,
    kanaMorphProvider: () -> Float,
    playingAudioId: String?,
    playingCardBorder: BorderStroke,
    kanaStyleNormal: TextStyle,
    kanaStyleLong: TextStyle,
    romajiStyle: TextStyle,
    textMeasurer: TextMeasurer,
    density: Density,
    layoutDirection: LayoutDirection,
    onSpeak: (String, String) -> Unit,
    onHaptic: () -> Unit
) {
    val rows = remember(data) { data.chunked(5) }
    val cardSurfaceColor = if (isDark) MaterialTheme.colorScheme.surfaceContainer else Color.White
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val zebraColor = if (isDark) Color.White.copy(alpha = 0.03f) else Color.Black.copy(alpha = 0.025f)
    val transparentBorder = remember { BorderStroke(0.dp, Color.Transparent) }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(
            text = stringResource(titleRes),
            accentColor = accentColor,
            textMain = textMain,
            modifier = Modifier.padding(
                top = 8.dp,
                bottom = if (descRes != null) 4.dp else 8.dp
            )
        )

        if (descRes != null) {
            SectionSubtitle(
                text = stringResource(descRes),
                textSub = textSub,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Surface(
            shape = KanaSectionCardShape,
            color = cardSurfaceColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .softCardShadow(borderRadius = 24.dp, isDark = isDark)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Spacer(modifier = Modifier.width(28.dp))
                    columnHeaders.forEach { header ->
                        Text(
                            text = header,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = textSub,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .height(1.dp)
                        .background(dividerColor)
                )

                rows.forEachIndexed { rowIndex, row ->
                    val rowColor = getCategoryRowColor(rowIndex, isDark)
                    val rowBg = if (rowIndex % 2 == 1) zebraColor else Color.Transparent

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (rowBg != Color.Transparent) {
                                    Modifier
                                        .clip(KanaRowShape)
                                        .background(rowBg)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = rowLabels.getOrElse(rowIndex) { "" },
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = NotoSerifJP,
                            fontWeight = FontWeight.Bold,
                            color = rowColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(28.dp)
                        )
                        row.forEachIndexed { colIndex, cell ->
                            val kanaText = if (cell == null) "" else if (isKatakana) cell.katakana.orEmpty() else cell.hiragana
                            val cardAudioId = if (cell == null || cell.isEmpty || cell.isPlaceholder) "" else "kana_${kanaText.hashCode()}"
                            val isPlaying = playingAudioId != null && cardAudioId.isNotEmpty() && playingAudioId == cardAudioId
                            KanaCard(
                                modifier = Modifier.weight(1f),
                                cell = cell,
                                rowIndex = rowIndex,
                                colIndex = colIndex,
                                isKatakana = isKatakana,
                                kanaMorphProvider = kanaMorphProvider,
                                rowColor = rowColor,
                                textMain = textMain,
                                textSub = textSub,
                                isPlaying = isPlaying,
                                cardAudioId = cardAudioId,
                                defaultBorder = transparentBorder,
                                playingBorder = playingCardBorder,
                                kanaStyleNormal = kanaStyleNormal,
                                kanaStyleLong = kanaStyleLong,
                                romajiStyle = romajiStyle,
                                textMeasurer = textMeasurer,
                                density = density,
                                layoutDirection = layoutDirection,
                                onSpeak = onSpeak,
                                onHaptic = onHaptic
                            )
                        }
                        repeat(5 - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun SectionTitle(
    text: String,
    accentColor: Color,
    textMain: Color,
    modifier: Modifier = Modifier.padding(horizontal = 0.dp, vertical = 8.dp)
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 16.dp)
                .clip(KanaSectionAccentShape)
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = textMain
        )
    }
}

@Composable
private fun SectionSubtitle(
    text: String,
    textSub: Color,
    modifier: Modifier = Modifier.padding(horizontal = 0.dp, vertical = 2.dp)
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = textSub,
        modifier = modifier
    )
}


private val KanaPressSpec = spring(0.5f, 300f, 0.001f)
private val KanaPositionSpec = spring(0.5f, 300f, Offset.VisibilityThreshold)

private data class KanaTextCacheKey(
    val text: String,
    val fontSizeBits: Int,
    val fontWeight: Int,
    val density: Float,
    val fontScale: Float,
    val layoutDirection: LayoutDirection
)

private object KanaTextLayoutCache {
    private val cache = LruCache<KanaTextCacheKey, TextLayoutResult>(384)

    fun getOrMeasure(
        text: String,
        style: TextStyle,
        textMeasurer: TextMeasurer,
        density: Density,
        layoutDirection: LayoutDirection
    ): TextLayoutResult {
        val key = KanaTextCacheKey(
            text = text,
            fontSizeBits = style.fontSize.value.toRawBits(),
            fontWeight = style.fontWeight?.weight ?: 0,
            density = density.density,
            fontScale = density.fontScale,
            layoutDirection = layoutDirection
        )
        cache.get(key)?.let { return it }
        val measured = textMeasurer.measure(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
        cache.put(key, measured)
        return measured
    }
}

@Composable
private fun KanaCard(
    modifier: Modifier = Modifier,
    cell: KanaCell?,
    rowIndex: Int,
    colIndex: Int,
    isKatakana: Boolean,
    kanaMorphProvider: () -> Float,
    rowColor: Color,
    textMain: Color,
    textSub: Color,
    isPlaying: Boolean,
    cardAudioId: String,
    defaultBorder: BorderStroke,
    playingBorder: BorderStroke,
    kanaStyleNormal: TextStyle,
    kanaStyleLong: TextStyle,
    romajiStyle: TextStyle,
    textMeasurer: TextMeasurer,
    density: Density,
    layoutDirection: LayoutDirection,
    onSpeak: (String, String) -> Unit,
    onHaptic: () -> Unit
) {
    if (cell == null || cell.isEmpty || (isKatakana && cell.katakana == null)) {
        Spacer(modifier = modifier.aspectRatio(1f))
        return
    }

    val kanaText = if (isKatakana) cell.katakana.orEmpty() else cell.hiragana
    val hiraganaStyle = if (cell.hiragana.length > 2) kanaStyleLong else kanaStyleNormal
    val katakanaText = cell.katakana ?: cell.hiragana
    val katakanaStyle = if (katakanaText.length > 2) kanaStyleLong else kanaStyleNormal
    val hiraganaLayout = remember(cell.hiragana, hiraganaStyle, textMeasurer, density, layoutDirection) {
        KanaTextLayoutCache.getOrMeasure(cell.hiragana, hiraganaStyle, textMeasurer, density, layoutDirection)
    }
    val katakanaLayout = remember(katakanaText, katakanaStyle, textMeasurer, density, layoutDirection) {
        KanaTextLayoutCache.getOrMeasure(katakanaText, katakanaStyle, textMeasurer, density, layoutDirection)
    }
    val romajiLayout = remember(cell.romaji, romajiStyle, textMeasurer, density, layoutDirection) {
        KanaTextLayoutCache.getOrMeasure(cell.romaji, romajiStyle, textMeasurer, density, layoutDirection)
    }

    val bgColor: Color
    val textColor: Color
    val subTextColor: Color
    val activeBorder: BorderStroke
    val interactive: Boolean
    val speakText: String
    if (cell.isPlaceholder) {
        bgColor = Color.Transparent
        textColor = textMain.copy(alpha = 0.28f)
        subTextColor = textSub.copy(alpha = 0.28f)
        activeBorder = defaultBorder
        interactive = false
        speakText = ""
    } else if (isPlaying) {
        bgColor = rowColor
        textColor = Color.White
        subTextColor = Color.White.copy(alpha = 0.88f)
        activeBorder = playingBorder
        interactive = true
        speakText = remember(cell, isKatakana) { cell.speakText(isKatakana) }
    } else {
        bgColor = Color.Transparent
        textColor = textMain
        subTextColor = textSub
        activeBorder = defaultBorder
        interactive = true
        speakText = remember(cell, isKatakana) { cell.speakText(isKatakana) }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .kanaCardSurface(
                backgroundColor = bgColor,
                border = activeBorder,
                shape = KanaCardShape,
                hiraganaLayout = hiraganaLayout,
                katakanaLayout = katakanaLayout,
                isKatakana = isKatakana,
                rowIndex = rowIndex,
                colIndex = colIndex,
                kanaMorphProvider = kanaMorphProvider,
                romajiLayout = romajiLayout,
                kanaColor = textColor,
                romajiColor = subTextColor,
                interactive = interactive,
                accessibilityLabel = "$kanaText ${cell.romaji}",
                speakText = speakText,
                cardAudioId = cardAudioId,
                onSpeak = onSpeak,
                onHaptic = onHaptic
            )
    )
}

private fun Modifier.kanaCardSurface(
    backgroundColor: Color,
    border: BorderStroke,
    shape: Shape,
    hiraganaLayout: TextLayoutResult,
    katakanaLayout: TextLayoutResult,
    isKatakana: Boolean,
    rowIndex: Int,
    colIndex: Int,
    kanaMorphProvider: () -> Float,
    romajiLayout: TextLayoutResult,
    kanaColor: Color,
    romajiColor: Color,
    interactive: Boolean,
    accessibilityLabel: String,
    speakText: String,
    cardAudioId: String,
    onSpeak: (String, String) -> Unit,
    onHaptic: () -> Unit
): Modifier = this then KanaCardSurfaceElement(
    backgroundColor = backgroundColor,
    border = border,
    shape = shape,
    hiraganaLayout = hiraganaLayout,
    katakanaLayout = katakanaLayout,
    isKatakana = isKatakana,
    rowIndex = rowIndex,
    colIndex = colIndex,
    kanaMorphProvider = kanaMorphProvider,
    romajiLayout = romajiLayout,
    kanaColor = kanaColor,
    romajiColor = romajiColor,
    interactive = interactive,
    accessibilityLabel = accessibilityLabel,
    speakText = speakText,
    cardAudioId = cardAudioId,
    onSpeak = onSpeak,
    onHaptic = onHaptic
)

private data class KanaCardSurfaceElement(
    val backgroundColor: Color,
    val border: BorderStroke,
    val shape: Shape,
    val hiraganaLayout: TextLayoutResult,
    val katakanaLayout: TextLayoutResult,
    val isKatakana: Boolean,
    val rowIndex: Int,
    val colIndex: Int,
    val kanaMorphProvider: () -> Float,
    val romajiLayout: TextLayoutResult,
    val kanaColor: Color,
    val romajiColor: Color,
    val interactive: Boolean,
    val accessibilityLabel: String,
    val speakText: String,
    val cardAudioId: String,
    val onSpeak: (String, String) -> Unit,
    val onHaptic: () -> Unit
) : ModifierNodeElement<KanaCardSurfaceNode>() {
    override fun create(): KanaCardSurfaceNode = KanaCardSurfaceNode(
        backgroundColor = backgroundColor,
        border = border,
        shape = shape,
        hiraganaLayout = hiraganaLayout,
        katakanaLayout = katakanaLayout,
        isKatakana = isKatakana,
        rowIndex = rowIndex,
        colIndex = colIndex,
        kanaMorphProvider = kanaMorphProvider,
        romajiLayout = romajiLayout,
        kanaColor = kanaColor,
        romajiColor = romajiColor,
        interactive = interactive,
        accessibilityLabel = accessibilityLabel,
        speakText = speakText,
        cardAudioId = cardAudioId,
        onSpeak = onSpeak,
        onHaptic = onHaptic
    )

    override fun update(node: KanaCardSurfaceNode) {
        val geometryChanged = node.shape != shape ||
            node.border.width != border.width ||
            (node.border.brush is SolidColor) != (border.brush is SolidColor)
        val drawChanged = geometryChanged ||
            node.backgroundColor != backgroundColor ||
            node.border != border ||
            node.hiraganaLayout !== hiraganaLayout ||
            node.katakanaLayout !== katakanaLayout ||
            node.isKatakana != isKatakana ||
            node.rowIndex != rowIndex ||
            node.colIndex != colIndex ||
            node.kanaMorphProvider !== kanaMorphProvider ||
            node.romajiLayout !== romajiLayout ||
            node.kanaColor != kanaColor ||
            node.romajiColor != romajiColor
        val semanticsChanged = node.accessibilityLabel != accessibilityLabel ||
            node.interactive != interactive ||
            node.speakText != speakText ||
            node.cardAudioId != cardAudioId

        node.backgroundColor = backgroundColor
        node.border = border
        node.shape = shape
        node.hiraganaLayout = hiraganaLayout
        node.katakanaLayout = katakanaLayout
        node.isKatakana = isKatakana
        node.rowIndex = rowIndex
        node.colIndex = colIndex
        node.kanaMorphProvider = kanaMorphProvider
        node.romajiLayout = romajiLayout
        node.kanaColor = kanaColor
        node.romajiColor = romajiColor
        node.interactive = interactive
        node.accessibilityLabel = accessibilityLabel
        node.speakText = speakText
        node.cardAudioId = cardAudioId
        node.onSpeak = onSpeak
        node.onHaptic = onHaptic

        if (!interactive) {
            node.resetInteractionImmediate()
        }
        if (geometryChanged) {
            node.invalidateCaches()
        }
        if (drawChanged) {
            node.invalidateDraw()
        }
        if (semanticsChanged) {
            node.invalidateSemantics()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "kanaCardSurface"
        properties["accessibilityLabel"] = accessibilityLabel
        properties["interactive"] = interactive
    }
}

private class KanaCardSurfaceNode(
    var backgroundColor: Color,
    var border: BorderStroke,
    var shape: Shape,
    var hiraganaLayout: TextLayoutResult,
    var katakanaLayout: TextLayoutResult,
    var isKatakana: Boolean,
    var rowIndex: Int,
    var colIndex: Int,
    var kanaMorphProvider: () -> Float,
    var romajiLayout: TextLayoutResult,
    var kanaColor: Color,
    var romajiColor: Color,
    var interactive: Boolean,
    var accessibilityLabel: String,
    var speakText: String,
    var cardAudioId: String,
    var onSpeak: (String, String) -> Unit,
    var onHaptic: () -> Unit
) : DrawModifierNode, PointerInputModifierNode, SemanticsModifierNode, Modifier.Node() {

    override val shouldAutoInvalidate: Boolean = false

    private var cachedWidth = -1
    private var cachedHeight = -1
    private var cachedStrokeBits = 0
    private var cachedLayoutDirection: LayoutDirection? = null
    private var cachedDensity = Float.NaN
    private var cachedShape: Shape? = null
    private var cachedHasSolidBorder = false
    private var cachedHasVisibleBg = false
    private var clipPathDirty = true

    private var fillMask: ImageBitmap? = null
    private var borderMask: ImageBitmap? = null
    private var fallbackFillOutline: Outline? = null
    private var fallbackStrokeOutline: Outline? = null
    private var fallbackStroke: Stroke? = null
    private var fallbackHalfStroke = 0f
    private var cachedBgColor = Color.Unspecified
    private var fillColorFilter: ColorFilter? = null
    private var cachedBorderColor = Color.Unspecified
    private var borderColorFilter: ColorFilter? = null
    private var clipPath: Path? = null

    private var pressProgressAnim: Animatable<Float, AnimationVector1D>? = null
    private var positionAnim: Animatable<Offset, AnimationVector2D>? = null
    private var startPosition = Offset.Zero
    private var activePointerId: PointerId? = null
    private var activePointerIsStylus = false
    private var isStylusHovered = false
    private var pressCancelled = false
    private var pressAnimJob: Job? = null
    private var positionAnimJob: Job? = null
    private var highlightShaderInitialized = false
    private var highlightRuntimeShader: android.graphics.RuntimeShader? = null
    private var highlightShaderBrush: ShaderBrush? = null

    fun invalidateCaches() {
        cachedWidth = -1
        cachedHeight = -1
        clipPathDirty = true
    }

    fun resetInteractionImmediate() {
        val hadActiveAnim = activePointerId != null || pressProgressAnim != null || isStylusHovered
        activePointerId = null
        activePointerIsStylus = false
        isStylusHovered = false
        pressCancelled = false
        pressAnimJob?.cancel()
        positionAnimJob?.cancel()
        pressAnimJob = null
        positionAnimJob = null
        highlightShaderInitialized = false
        highlightRuntimeShader = null
        highlightShaderBrush = null
        if (hadActiveAnim) {
            pressProgressAnim = null
            positionAnim = null
            if (isAttached) {
                invalidateDraw()
            }
        }
    }

    override fun onDetach() {
        resetInteractionImmediate()
        pressAnimJob = null
        positionAnimJob = null
    }

    override fun SemanticsPropertyReceiver.applySemantics() {
        contentDescription = accessibilityLabel
        if (interactive) {
            role = Role.Button
            onClick {
                onHaptic()
                onSpeak(speakText, cardAudioId)
                true
            }
        }
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        if (!interactive) return

        if (pass == PointerEventPass.Main) {
            if (activePointerId == null) {
                val hoverStylus = pointerEvent.changes.firstOrNull {
                    !it.pressed && (it.type == PointerType.Stylus || it.type == PointerType.Eraser)
                }
                when (pointerEvent.type) {
                    PointerEventType.Enter, PointerEventType.Move -> {
                        if (hoverStylus != null && !isStylusHovered) {
                            isStylusHovered = true
                            invalidateDraw()
                        }
                    }
                    PointerEventType.Exit -> {
                        if (isStylusHovered) {
                            isStylusHovered = false
                            invalidateDraw()
                        }
                    }
                }
            }
            when (pointerEvent.type) {
                PointerEventType.Press -> {
                    if (activePointerId == null) {
                        val down = pointerEvent.changes.firstOrNull { !it.isConsumed && it.pressed } ?: return
                        activePointerId = down.id
                        activePointerIsStylus = down.type == PointerType.Stylus || down.type == PointerType.Eraser
                        isStylusHovered = false
                        pressCancelled = false
                        startPosition = down.position
                        val progressAnim = pressProgressAnim
                            ?: Animatable(0f, 0.001f).also { pressProgressAnim = it }
                        val posAnim = positionAnim
                            ?: Animatable(startPosition, Offset.VectorConverter, Offset.VisibilityThreshold)
                                .also { positionAnim = it }
                        pressAnimJob?.cancel()
                        positionAnimJob?.cancel()
                        pressAnimJob = coroutineScope.launch {
                            progressAnim.animateTo(1f, KanaPressSpec) {
                                invalidateDraw()
                            }
                        }
                        positionAnimJob = coroutineScope.launch {
                            posAnim.snapTo(startPosition)
                            invalidateDraw()
                        }
                        invalidateDraw()
                    }
                }
                PointerEventType.Move -> {
                    val pointerId = activePointerId ?: return
                    val change = pointerEvent.changes.firstOrNull { it.id == pointerId }
                    if (change == null || !change.pressed || change.isConsumed || !isInsideActiveBounds(change.position, bounds)) {
                        cancelActivePress()
                    } else if (!pressCancelled) {
                        val pos = change.position
                        positionAnimJob?.cancel()
                        positionAnimJob = coroutineScope.launch {
                            positionAnim?.snapTo(pos)
                            invalidateDraw()
                        }
                    }
                }
                PointerEventType.Release -> {
                    val pointerId = activePointerId ?: return
                    val change = pointerEvent.changes.firstOrNull { it.id == pointerId }
                    if (change == null) {
                        releaseActivePress()
                    } else if (!change.pressed) {
                        val shouldClick = !pressCancelled &&
                            !change.isConsumed &&
                            isInsideActiveBounds(change.position, bounds)
                        if (shouldClick) {
                            change.consume()
                            onHaptic()
                            onSpeak(speakText, cardAudioId)
                        }
                        releaseActivePress()
                    }
                }
                PointerEventType.Exit -> {
                    if (activePointerId != null) {
                        cancelActivePress()
                    } else if (isStylusHovered) {
                        isStylusHovered = false
                        invalidateDraw()
                    }
                }
            }
        } else if (pass == PointerEventPass.Final && activePointerId != null) {
            val pointerId = activePointerId
            val change = pointerEvent.changes.firstOrNull { it.id == pointerId }
            if (change != null && change.isConsumed && !pressCancelled && pointerEvent.type == PointerEventType.Move) {
                cancelActivePress()
            }
        }
    }

    override fun onCancelPointerInput() {
        if (activePointerId != null) {
            cancelActivePress()
        }
    }

    private fun isInsideBounds(pos: Offset, bounds: IntSize, marginPx: Float = 0f): Boolean {
        return pos.x >= -marginPx &&
            pos.y >= -marginPx &&
            pos.x <= bounds.width.toFloat() + marginPx &&
            pos.y <= bounds.height.toFloat() + marginPx
    }

    private fun isInsideActiveBounds(pos: Offset, bounds: IntSize): Boolean {
        val marginPx = if (activePointerIsStylus) with(requireDensity()) { 8.dp.toPx() } else 0f
        return isInsideBounds(pos, bounds, marginPx)
    }

    private fun cancelActivePress() {
        pressCancelled = true
        releaseActivePress()
    }

    private fun releaseActivePress() {
        activePointerId = null
        activePointerIsStylus = false
        val progressAnim = pressProgressAnim
        val posAnim = positionAnim
        if (progressAnim != null) {
            pressAnimJob?.cancel()
            pressAnimJob = coroutineScope.launch {
                progressAnim.animateTo(0f, KanaPressSpec) {
                    invalidateDraw()
                }
            }
        }
        if (posAnim != null) {
            positionAnimJob?.cancel()
            positionAnimJob = coroutineScope.launch {
                posAnim.animateTo(startPosition, KanaPositionSpec) {
                    invalidateDraw()
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val widthPx = size.width.roundToInt()
        val heightPx = size.height.roundToInt()
        if (widthPx <= 0 || heightPx <= 0) return

        val strokeWidthPx = if (border.width == Hairline) 1f else border.width.toPx()
        val strokeBits = strokeWidthPx.toRawBits()
        val solidBorderBrush = border.brush as? SolidColor
        val hasSolidBorder = solidBorderBrush != null
        val borderColor = solidBorderBrush?.value ?: Color.Transparent
        val hasVisibleBg = backgroundColor != Color.Transparent && backgroundColor.alpha > 0f

        val sizeOrEnvChanged =
            cachedWidth != widthPx ||
            cachedHeight != heightPx ||
            cachedLayoutDirection != layoutDirection ||
            cachedDensity != density ||
            cachedShape != shape

        if (
            sizeOrEnvChanged ||
            cachedStrokeBits != strokeBits ||
            cachedHasSolidBorder != hasSolidBorder ||
            cachedHasVisibleBg != hasVisibleBg
        ) {
            cachedWidth = widthPx
            cachedHeight = heightPx
            cachedStrokeBits = strokeBits
            cachedLayoutDirection = layoutDirection
            cachedDensity = density
            cachedShape = shape
            cachedHasSolidBorder = hasSolidBorder
            cachedHasVisibleBg = hasVisibleBg

            if (sizeOrEnvChanged) {
                clipPathDirty = true
            }

            val canUseMask = widthPx in 1..480 && heightPx in 1..480
            fillMask = if (hasVisibleBg && canUseMask) {
                resolveShapeFillMask(shape, widthPx, heightPx, layoutDirection, this)
            } else {
                null
            }
            borderMask = if (canUseMask && strokeWidthPx > 0f && hasSolidBorder && borderColor.alpha > 0f) {
                resolveShapeBorderMask(shape, widthPx, heightPx, strokeWidthPx, layoutDirection, this)
            } else {
                null
            }
            fallbackFillOutline = if (hasVisibleBg && fillMask == null) {
                shape.createOutline(size, layoutDirection, this@draw)
            } else {
                null
            }
            if (borderMask == null && strokeWidthPx > 0f && (!hasSolidBorder || borderColor.alpha > 0f)) {
                val halfStroke = strokeWidthPx / 2f
                val insetSize = Size(
                    width = (size.width - strokeWidthPx).coerceAtLeast(0f),
                    height = (size.height - strokeWidthPx).coerceAtLeast(0f)
                )
                fallbackHalfStroke = halfStroke
                fallbackStrokeOutline = if (insetSize.width > 0f && insetSize.height > 0f) {
                    shape.createOutline(insetSize, layoutDirection, this@draw)
                } else {
                    null
                }
                fallbackStroke = Stroke(width = strokeWidthPx)
            } else {
                fallbackHalfStroke = 0f
                fallbackStrokeOutline = null
                fallbackStroke = null
            }
        }

        if (cachedBgColor != backgroundColor) {
            cachedBgColor = backgroundColor
            fillColorFilter = if (backgroundColor != Color.Transparent && backgroundColor.alpha > 0f) {
                ColorFilter.tint(backgroundColor)
            } else {
                null
            }
        }
        if (cachedBorderColor != borderColor) {
            cachedBorderColor = borderColor
            borderColorFilter = if (borderColor != Color.Transparent && borderColor.alpha > 0f) {
                ColorFilter.tint(borderColor)
            } else {
                null
            }
        }

        val progress = pressProgressAnim?.value ?: 0f
        if (progress > 0f) {
            val width = size.width
            val height = size.height
            val scale = lerp(1f, 1f + 4f.dp.toPx() / height, progress)
            val maxOffset = size.minDimension
            val currentPos = positionAnim?.value ?: startPosition
            val delta = currentPos - startPosition
            val tx = maxOffset * tanh(0.05f * delta.x / maxOffset)
            val ty = maxOffset * tanh(0.05f * delta.y / maxOffset)
            val maxDragScale = 4f.dp.toPx() / height
            val offsetAngle = atan2(delta.y, delta.x)
            val sx = scale + maxDragScale * abs(cos(offsetAngle) * delta.x / size.maxDimension) * (width / height).fastCoerceAtMost(1f)
            val sy = scale + maxDragScale * abs(sin(offsetAngle) * delta.y / size.maxDimension) * (height / width).fastCoerceAtMost(1f)

            withTransform({
                translate(left = tx, top = ty)
                scale(scaleX = sx, scaleY = sy, pivot = center)
            }) {
                drawCardVisuals(widthPx, heightPx)
                val highlightPath = ensureClipPath()
                clipPath(highlightPath) {
                    drawPressedHighlight(progress, currentPos)
                }
            }
        } else {
            drawCardVisuals(widthPx, heightPx)
            if (isStylusHovered) {
                val hoverColor = Color.White.copy(alpha = 0.08f)
                val highlightPath = ensureClipPath()
                clipPath(highlightPath) {
                    drawRect(color = hoverColor, blendMode = BlendMode.Plus)
                }
            }
        }
    }

    private fun DrawScope.ensureClipPath(): Path {
        val existing = clipPath
        if (!clipPathDirty && existing != null) return existing
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = Path().apply { addOutline(outline) }
        clipPath = path
        clipPathDirty = false
        return path
    }

    private fun DrawScope.drawCardVisuals(widthPx: Int, heightPx: Int) {
        val dstSize = IntSize(widthPx, heightPx)
        val fMask = fillMask
        val fFilter = fillColorFilter
        if (fMask != null && fFilter != null) {
            drawImage(image = fMask, dstSize = dstSize, colorFilter = fFilter)
        } else if (backgroundColor != Color.Transparent && backgroundColor.alpha > 0f) {
            fallbackFillOutline?.let { outline ->
                drawOutline(outline = outline, color = backgroundColor)
            }
        }
        val bMask = borderMask
        val bFilter = borderColorFilter
        if (bMask != null && bFilter != null) {
            drawImage(image = bMask, dstSize = dstSize, colorFilter = bFilter)
        } else {
            val strokeOutline = fallbackStrokeOutline
            val stroke = fallbackStroke
            val solidBrush = border.brush as? SolidColor
            val hasVisibleBorder = solidBrush == null ||
                (solidBrush.value != Color.Transparent && solidBrush.value.alpha > 0f)
            if (strokeOutline != null && stroke != null && hasVisibleBorder) {
                translate(left = fallbackHalfStroke, top = fallbackHalfStroke) {
                    drawOutline(
                        outline = strokeOutline,
                        brush = border.brush,
                        style = stroke
                    )
                }
            }
        }

        val gapPx = 2.dp.toPx()
        val morph = kanaMorphProvider().fastCoerceIn(0f, 1f)
        val baseKanaHeight = maxOf(hiraganaLayout.size.height, katakanaLayout.size.height)
        val totalHeight = baseKanaHeight + gapPx + romajiLayout.size.height
        val topY = (size.height - totalHeight) * 0.5f
        val romajiX = (size.width - romajiLayout.size.width) * 0.5f

        if (morph <= 0.001f || morph >= 0.999f) {
            val activeLayout = if (morph >= 0.5f) katakanaLayout else hiraganaLayout
            val kanaX = (size.width - activeLayout.size.width) * 0.5f
            val kanaY = topY + (baseKanaHeight - activeLayout.size.height) * 0.5f
            drawText(
                textLayoutResult = activeLayout,
                color = kanaColor,
                topLeft = Offset(kanaX, kanaY)
            )
        } else {
            val toKatakana = isKatakana
            val fromLayout = if (toKatakana) hiraganaLayout else katakanaLayout
            val toLayout = if (toKatakana) katakanaLayout else hiraganaLayout
            val dirProgress = if (toKatakana) morph else (1f - morph)

            // 右上角切换按钮为波源，按对角线距离计算液态波阵面延迟
            val waveDelay = rowIndex.coerceAtMost(10) * 0.036f + (4 - colIndex).coerceIn(0, 4) * 0.032f
            val localT = ((dirProgress - waveDelay) / 0.512f).fastCoerceIn(0f, 1f)

            val outP = (localT / 0.44f).fastCoerceIn(0f, 1f)
            val outEase = if (outP < 0.5f) {
                4f * outP * outP * outP
            } else {
                val u = -2f * outP + 2f
                1f - (u * u * u) * 0.5f
            }
            val oldAlpha = (1f - outEase).fastCoerceIn(0f, 1f)
            if (oldAlpha > 0.01f) {
                val oldScale = 1f - 0.28f * outEase
                val oldOffsetY = -5.dp.toPx() * outEase
                val oldX = (size.width - fromLayout.size.width) * 0.5f
                val oldY = topY + (baseKanaHeight - fromLayout.size.height) * 0.5f
                val pivot = Offset(
                    x = oldX + fromLayout.size.width * 0.5f,
                    y = oldY + fromLayout.size.height * 0.5f
                )
                withTransform({
                    translate(top = oldOffsetY)
                    scale(scaleX = oldScale, scaleY = oldScale, pivot = pivot)
                }) {
                    drawText(
                        textLayoutResult = fromLayout,
                        color = kanaColor.copy(alpha = kanaColor.alpha * oldAlpha),
                        topLeft = Offset(oldX, oldY)
                    )
                }
            }

            val inP = ((localT - 0.16f) / 0.84f).fastCoerceIn(0f, 1f)
            if (inP > 0.001f) {
                val springValue = if (inP >= 1f) {
                    1f
                } else {
                    (1.0 - exp(-6.2 * inP) * cos(9.5 * inP)).toFloat()
                }
                val newAlpha = (inP * 1.6f).fastCoerceIn(0f, 1f)
                val newScale = 0.72f + 0.28f * springValue
                val newOffsetY = (1f - springValue) * 7.dp.toPx()
                val newX = (size.width - toLayout.size.width) * 0.5f
                val newY = topY + (baseKanaHeight - toLayout.size.height) * 0.5f
                val pivot = Offset(
                    x = newX + toLayout.size.width * 0.5f,
                    y = newY + toLayout.size.height * 0.5f
                )
                withTransform({
                    translate(top = newOffsetY)
                    scale(scaleX = newScale, scaleY = newScale, pivot = pivot)
                }) {
                    drawText(
                        textLayoutResult = toLayout,
                        color = kanaColor.copy(alpha = kanaColor.alpha * newAlpha),
                        topLeft = Offset(newX, newY)
                    )
                }
            }
        }

        drawText(
            textLayoutResult = romajiLayout,
            color = romajiColor,
            topLeft = Offset(romajiX, topY + baseKanaHeight + gapPx)
        )
    }

    private fun DrawScope.drawPressedHighlight(progress: Float, position: Offset) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!highlightShaderInitialized) {
                highlightShaderInitialized = true
                val shader = createInteractiveHighlightRuntimeShader()
                highlightRuntimeShader = shader
                highlightShaderBrush = shader?.let { ShaderBrush(it) }
            }
            val shader = highlightRuntimeShader
            val brush = highlightShaderBrush
            if (shader != null && brush != null) {
                drawRect(
                    color = Color.White.copy(alpha = 0.02f * progress),
                    blendMode = BlendMode.Plus
                )
                shader.setFloatUniform("size", size.width, size.height)
                shader.setColorUniform(
                    "color",
                    android.graphics.Color.valueOf(1f, 1f, 1f, 0.05f * progress).toArgb()
                )
                shader.setFloatUniform("radius", size.minDimension * 1.5f)
                shader.setFloatUniform(
                    "position",
                    position.x.fastCoerceIn(0f, size.width),
                    position.y.fastCoerceIn(0f, size.height)
                )
                drawRect(
                    brush = brush,
                    blendMode = BlendMode.Plus
                )
                return
            }
        }
        drawRect(
            color = Color.White.copy(alpha = 0.03f * progress),
            blendMode = BlendMode.Plus
        )
    }
}

private fun KanaCell.speakText(isKatakana: Boolean): String {
    val text = if (isKatakana) katakana ?: hiragana else hiragana
    return when (text) {
        "っ+k", "ッ+k" -> if (isKatakana) "ガッコウ" else "がっこう"
        "っ+s", "ッ+s" -> if (isKatakana) "カッサ" else "かっさ"
        "っ+t", "ッ+t" -> if (isKatakana) "キッテ" else "きって"
        "っ+p", "ッ+p" -> if (isKatakana) "カップ" else "かっぷ"
        else -> text
    }
}

private val seionData = listOf(
    KanaCell("あ", "ア", "a"), KanaCell("い", "イ", "i"), KanaCell("う", "ウ", "u"), KanaCell("え", "エ", "e"), KanaCell("お", "オ", "o"),
    KanaCell("か", "カ", "ka"), KanaCell("き", "キ", "ki"), KanaCell("く", "ク", "ku"), KanaCell("け", "ケ", "ke"), KanaCell("こ", "コ", "ko"),
    KanaCell("さ", "サ", "sa"), KanaCell("し", "シ", "shi"), KanaCell("す", "ス", "su"), KanaCell("せ", "セ", "se"), KanaCell("そ", "ソ", "so"),
    KanaCell("た", "タ", "ta"), KanaCell("ち", "チ", "chi"), KanaCell("つ", "ツ", "tsu"), KanaCell("て", "テ", "te"), KanaCell("と", "ト", "to"),
    KanaCell("な", "ナ", "na"), KanaCell("に", "ニ", "ni"), KanaCell("ぬ", "ヌ", "nu"), KanaCell("ね", "ネ", "ne"), KanaCell("の", "ノ", "no"),
    KanaCell("は", "ハ", "ha"), KanaCell("ひ", "ヒ", "hi"), KanaCell("ふ", "フ", "fu"), KanaCell("へ", "ヘ", "he"), KanaCell("ほ", "ホ", "ho"),
    KanaCell("ま", "マ", "ma"), KanaCell("み", "ミ", "mi"), KanaCell("む", "ム", "mu"), KanaCell("め", "メ", "me"), KanaCell("も", "モ", "mo"),
    KanaCell("や", "ヤ", "ya"), KanaCell("(い)", "(イ)", "(i)", isPlaceholder = true), KanaCell("ゆ", "ユ", "yu"), KanaCell("(え)", "(エ)", "(e)", isPlaceholder = true), KanaCell("よ", "ヨ", "yo"),
    KanaCell("ら", "ラ", "ra"), KanaCell("り", "リ", "ri"), KanaCell("る", "ル", "ru"), KanaCell("れ", "レ", "re"), KanaCell("ろ", "ロ", "ro"),
    KanaCell("わ", "ワ", "wa"), KanaCell("(い)", "(イ)", "(i)", isPlaceholder = true), KanaCell("(う)", "(ウ)", "(u)", isPlaceholder = true), KanaCell("(え)", "(エ)", "(e)", isPlaceholder = true), KanaCell("を", "ヲ", "wo"),
    KanaCell("ん", "ン", "n"), null, null, null, null
)

private val dakuonData = listOf(
    KanaCell("が", "ガ", "ga"), KanaCell("ぎ", "ギ", "gi"), KanaCell("ぐ", "グ", "gu"), KanaCell("げ", "ゲ", "ge"), KanaCell("ご", "ゴ", "go"),
    KanaCell("ざ", "ザ", "za"), KanaCell("じ", "ジ", "ji"), KanaCell("ず", "ズ", "zu"), KanaCell("ぜ", "ゼ", "ze"), KanaCell("ぞ", "ゾ", "zo"),
    KanaCell("だ", "ダ", "da"), KanaCell("ぢ", "ヂ", "ji"), KanaCell("づ", "ヅ", "zu"), KanaCell("で", "デ", "de"), KanaCell("ど", "ド", "do"),
    KanaCell("ば", "バ", "ba"), KanaCell("び", "ビ", "bi"), KanaCell("ぶ", "ブ", "bu"), KanaCell("べ", "ベ", "be"), KanaCell("ぼ", "ボ", "bo"),
    KanaCell("ぱ", "パ", "pa"), KanaCell("ぴ", "ピ", "pi"), KanaCell("ぷ", "プ", "pu"), KanaCell("ぺ", "ペ", "pe"), KanaCell("ぽ", "ポ", "po")
)

private val yoonData = listOf(
    KanaCell("きゃ", "キャ", "kya"), EP, KanaCell("きゅ", "キュ", "kyu"), EP, KanaCell("きょ", "キョ", "kyo"),
    KanaCell("しゃ", "シャ", "sha"), EP, KanaCell("しゅ", "シュ", "shu"), EP, KanaCell("しょ", "ショ", "sho"),
    KanaCell("ちゃ", "チャ", "cha"), EP, KanaCell("ちゅ", "チュ", "chu"), EP, KanaCell("ちょ", "チョ", "cho"),
    KanaCell("にゃ", "ニャ", "nya"), EP, KanaCell("にゅ", "ニュ", "nyu"), EP, KanaCell("にょ", "ニョ", "nyo"),
    KanaCell("ひゃ", "ヒャ", "hya"), EP, KanaCell("ひゅ", "ヒュ", "hyu"), EP, KanaCell("ひょ", "ヒョ", "hyo"),
    KanaCell("みゃ", "ミャ", "mya"), EP, KanaCell("みゅ", "ミュ", "myu"), EP, KanaCell("みょ", "ミョ", "myo"),
    KanaCell("りゃ", "リャ", "rya"), EP, KanaCell("りゅ", "リュ", "ryu"), EP, KanaCell("りょ", "リョ", "ryo"),
    KanaCell("ぎゃ", "ギャ", "gya"), EP, KanaCell("ぎゅ", "ギュ", "gyu"), EP, KanaCell("ぎょ", "ギョ", "gyo"),
    KanaCell("じゃ", "ジャ", "ja"), EP, KanaCell("じゅ", "ジュ", "ju"), EP, KanaCell("じょ", "ジョ", "jo"),
    KanaCell("びゃ", "ビャ", "bya"), EP, KanaCell("びゅ", "ビュ", "byu"), EP, KanaCell("びょ", "ビョ", "byo"),
    KanaCell("ぴゃ", "ピャ", "pya"), EP, KanaCell("ぴゅ", "ピュ", "pyu"), EP, KanaCell("ぴょ", "ピョ", "pyo")
)

// ==========================================
// Jetpack Compose Previews
// ==========================================

@Preview(name = "KanaChartHeader - 平假名模式", showBackground = true, backgroundColor = 0xFFF7F8FA)
@Composable
private fun KanaHeaderHiraganaPreview() {
    NemoTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            CommonHeader(
                title = "五十音",
                onBack = {},
                backgroundColor = Color.Transparent,
                backButtonSize = 48.dp,
                actions = {
                    FrostedLiquidGlassButton(
                        onClick = {},
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        isInteractive = true,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(com.jian.nemo.core.designsystem.R.drawable.ic_swap_horiz_wght700),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                tint = SystemColors.Indigo
                            )
                            Text(
                                text = "平假名",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = SystemColors.Indigo,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            )
        }
    }
}

@Preview(name = "KanaChartHeader - 片假名模式", showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun KanaHeaderKatakanaPreview() {
    NemoTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            CommonHeader(
                title = "五十音",
                onBack = {},
                backgroundColor = Color.Transparent,
                backButtonSize = 48.dp,
                actions = {
                    FrostedLiquidGlassButton(
                        onClick = {},
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        isInteractive = true,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(com.jian.nemo.core.designsystem.R.drawable.ic_swap_horiz_wght700),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                tint = SystemColors.Pink
                            )
                            Text(
                                text = "片假名",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = SystemColors.Pink,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            )
        }
    }
}



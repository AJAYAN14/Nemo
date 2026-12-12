package com.jian.nemo.feature.library.presentation.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.*
import com.jian.nemo.core.domain.model.Grammar
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.component.animation.NemoChasingDotsLoader
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.speaker.SpeakerButton
import com.jian.nemo.core.ui.component.srs.SrsStatusChip
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle
import com.jian.nemo.core.ui.modifier.softCardShadow
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.core.ui.component.ContentReportDialog
import com.jian.nemo.feature.library.R
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt

/**
 * 语法详情界面 (UI/UX Pro Max)
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GrammarDetailScreen(
    onNavigateBack: () -> Unit,
    viewModel: GrammarDetailViewModel = hiltViewModel()
) {
    val contextIds by viewModel.contextIds.collectAsState()
    val initialGrammar by viewModel.currentGrammar.collectAsState()
    val playingAudioId by viewModel.playingAudioId.collectAsState()
    val resetHour by viewModel.learningDayResetHour.collectAsState()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Reporting states
    val showReportDialog by viewModel.showReportDialog.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    // Swipe Navigation State
    val initialIndex = remember(contextIds, initialGrammar) {
        val index = contextIds.indexOf(initialGrammar?.id ?: -1)
        if (index >= 0) index else 0
    }

    val pagerState = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = initialIndex,
        pageCount = { if (contextIds.isEmpty()) 1 else contextIds.size }
    )

    androidx.compose.runtime.LaunchedEffect(initialIndex) {
        if (initialIndex > 0 && pagerState.currentPage == 0) {
            pagerState.scrollToPage(initialIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (contextIds.isEmpty()) {
            // Fallback
            if (initialGrammar != null) {
                GrammarDetailContent(
                    grammar = initialGrammar!!,
                    isDark = isDark,
                    playingAudioId = playingAudioId,
                    onPlayAudio = viewModel::playAudio,
                    onBack = onNavigateBack,
                    onReportClick = viewModel::openReportDialog,
                    resetHour = resetHour
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    NemoChasingDotsLoader()
                }
            }
        } else {
            androidx.compose.foundation.pager.HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val grammarId = contextIds[page]
                val grammar by remember(grammarId) { viewModel.getGrammarFlow(grammarId) }.collectAsState(initial = null)

                if (grammar != null) {
                    GrammarDetailContent(
                        grammar = grammar!!,
                        isDark = isDark,
                        playingAudioId = playingAudioId,
                        onPlayAudio = viewModel::playAudio,
                        onBack = onNavigateBack,
                        onReportClick = viewModel::openReportDialog,
                        resetHour = resetHour
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        NemoChasingDotsLoader()
                    }
                }
            }
        }

        // Result Snackbars
        NemoSnackbar(
            visible = successMessage != null,
            message = successMessage ?: "",
            type = NemoSnackbarType.SUCCESS,
            icon = Icons.Rounded.CheckCircle,
            onDismiss = { viewModel.clearSuccessMessage() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
        )

        NemoSnackbar(
            visible = errorMessage != null,
            message = errorMessage ?: "",
            type = NemoSnackbarType.ERROR,
            icon = Icons.Rounded.Report,
            onDismiss = { viewModel.clearErrorMessage() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
        )

        // Report Dialog
        if (showReportDialog) {
            val currentGrammarId = if (contextIds.isEmpty()) initialGrammar?.id else contextIds.getOrNull(pagerState.currentPage)
            ContentReportDialog(
                learningMode = LearningMode.Grammar,
                onDismiss = { viewModel.cancelReportDialog() },
                onConfirm = { errorType, desc -> currentGrammarId?.let { viewModel.reportContentError(it, errorType, desc) } }
            )
        }
    }
}

@Composable
private fun GrammarDetailContent(
    grammar: Grammar,
    isDark: Boolean,
    playingAudioId: String?,
    onPlayAudio: (String, String?) -> Unit,
    onBack: () -> Unit,
    onReportClick: () -> Unit,
    resetHour: Int = 4
) {
    val backdrop = rememberLayerBackdrop()
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    val isSoftTranslucent = LocalSettingIconStyle.current == SettingIconStyle.SOFT_TRANSLUCENT
    val accentColor = if (isDark) SystemColors.GreenDark else SystemColors.Green
    val connectionColor = if (isDark) SystemColors.BlueDark else SystemColors.Blue
    val notesColor = if (isDark) SystemColors.RedDark else SystemColors.Red
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    val (selectedUsageIndex, setSelectedUsageIndex) = androidx.compose.runtime.remember(grammar.id) {
        androidx.compose.runtime.mutableIntStateOf(0)
    }

    // 计算滚动过渡进度：前 90dp 范围内平滑淡入渐变遮罩并过渡
    val transitionDistancePx = with(density) { 90.dp.toPx() }
    val scrollProgress = (scrollState.value / transitionDistancePx).coerceIn(0f, 1f)
    val backgroundColor = if (isDark) MaterialTheme.colorScheme.background else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // === 1. 可滚动主体内容层 (挂载 layerBackdrop 用于背景折射采样) ===
        Column(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(backgroundColor)
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(top = 72.dp, bottom = 48.dp, start = 20.dp, end = 20.dp)
        ) {
            // === 1.1 专栏刊头眉标 ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.lib_grammar_detail_folio_prefix, grammar.rawId),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )

                grammar.grammarLevel?.let { level ->
                    val levelColor = when (level.uppercase()) {
                        "N5" -> if (isDark) SystemColors.GreenDark else SystemColors.Green
                        "N4" -> if (isDark) SystemColors.CyanDark else SystemColors.Cyan
                        "N3" -> if (isDark) SystemColors.IndigoDark else SystemColors.Indigo
                        "N2" -> if (isDark) SystemColors.OrangeDark else SystemColors.Orange
                        "N1" -> if (isDark) SystemColors.RedDark else SystemColors.Red
                        else -> accentColor
                    }
                    Text(
                        text = level,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = levelColor
                    )
                }
            }

            HorizontalDivider(color = dividerColor)

            // === 1.2 头条语法标题与朗读 ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    com.jian.nemo.core.ui.component.text.FuriganaText(
                        text = grammar.grammar ?: "",
                        baseTextStyle = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            lineHeight = 38.sp,
                            fontFamily = NotoSerifJP
                        ),
                        baseTextColor = MaterialTheme.colorScheme.onBackground,
                        furiganaTextColor = if (isDark) accentColor.copy(alpha = 0.85f) else accentColor.copy(alpha = 0.75f),
                        furiganaTextSize = 11.sp,
                        furiganaFontFamily = NotoSerifJP
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                val grammarAudioId = "grammar_${grammar.id}"
                val speakerBg = if (isSoftTranslucent) accentColor.copy(alpha = if (isDark) 0.18f else 0.12f) else accentColor
                val speakerTint = if (isSoftTranslucent) accentColor else Color.White
                SpeakerButton(
                    isPlaying = playingAudioId == grammarAudioId,
                    onClick = { onPlayAudio(grammar.grammar ?: "", grammarAudioId) },
                    size = 44.dp,
                    backgroundColor = speakerBg,
                    tint = speakerTint
                )
            }

            // === 1.3 多用法分节切换 ===
            val usages = grammar.usages
            if (usages.isNotEmpty()) {
                val safeIndex = selectedUsageIndex.coerceIn(0, usages.lastIndex)
                val currentUsage = usages[safeIndex]

                if (usages.size > 1) {
                    val usageListState = rememberLazyListState()
                    LaunchedEffect(safeIndex) {
                        usageListState.animateScrollToItem(safeIndex)
                    }

                    androidx.compose.foundation.lazy.LazyRow(
                        state = usageListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(usages.size) { idx ->
                            val usageItem = usages[idx]
                            val isSelected = idx == safeIndex
                            val tabTitle = usageItem.subtype?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.lib_grammar_detail_usage_title, idx + 1)
                            val prefix = "§${(idx + 1).toString().padStart(2, '0')}"

                            val chipContainerColor by animateColorAsState(
                                targetValue = if (isSelected) accentColor.copy(alpha = if (isDark) 0.18f else 0.12f) else Color.Transparent,
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                label = "usageChipBg_$idx"
                            )
                            val chipBorderColor by animateColorAsState(
                                targetValue = if (isSelected) accentColor.copy(alpha = 0.45f) else dividerColor,
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                label = "usageChipBorder_$idx"
                            )
                            val chipTextColor by animateColorAsState(
                                targetValue = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                label = "usageChipText_$idx"
                            )

                            Surface(
                                onClick = { setSelectedUsageIndex(idx) },
                                shape = Capsule(),
                                color = chipContainerColor,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = chipBorderColor
                                )
                            ) {
                                Text(
                                    text = "$prefix $tabTitle",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = chipTextColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = safeIndex to currentUsage,
                    transitionSpec = {
                        val isForward = targetState.first >= initialState.first
                        val enter = fadeIn(
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        ) + slideInHorizontally(
                            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                        ) { width ->
                            val offset = (width * 0.12f).roundToInt()
                            if (isForward) offset else -offset
                        }
                        val exit = fadeOut(
                            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                        ) + slideOutHorizontally(
                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                        ) { width ->
                            val offset = (width * 0.12f).roundToInt()
                            if (isForward) -offset else offset
                        }
                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    },
                    label = "grammarDetailUsageTransition"
                ) { (targetUsageIndex, targetUsage) ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // === 1.4 接续公式条 ===
                        if (targetUsage.connection.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.lib_grammar_detail_section_connection),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = connectionColor
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FormulaConnectionBox(
                                connectionText = targetUsage.connection.trim(),
                                accentColor = connectionColor,
                                isDark = isDark
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                        }

                        // === 1.5 意味与语感 ===
                        if (targetUsage.explanation.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.lib_grammar_detail_section_explanation),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accentColor
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            com.jian.nemo.core.ui.component.text.FuriganaText(
                                text = targetUsage.explanation,
                                baseTextStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 16.sp,
                                    lineHeight = 27.sp
                                ),
                                baseTextColor = MaterialTheme.colorScheme.onSurface,
                                furiganaTextColor = if (isDark) accentColor.copy(alpha = 0.75f) else accentColor.copy(alpha = 0.65f),
                                furiganaTextSize = 10.sp
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                        }

                        // === 1.6 编者提醒（注意事项边注） ===
                        if (!targetUsage.notes.isNullOrBlank()) {
                            EditorialNotesBox(
                                notes = targetUsage.notes!!.trim(),
                                notesColor = notesColor,
                                isDark = isDark
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                        }

                        // === 1.7 实战例句 ===
                        if (targetUsage.examples.isNotEmpty()) {
                            HorizontalDivider(color = dividerColor)
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.lib_grammar_detail_section_examples),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(R.string.lib_grammar_detail_examples_count, targetUsage.examples.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            targetUsage.examples.forEachIndexed { exIndex, example ->
                                GrammarExampleItem(
                                    sentence = example.sentence,
                                    translation = example.translation,
                                    source = example.source,
                                    isDark = isDark,
                                    playingAudioId = playingAudioId,
                                    onPlayAudio = onPlayAudio,
                                    grammarId = grammar.id,
                                    usageIndex = targetUsageIndex,
                                    exampleIndex = exIndex,
                                    accentColor = accentColor
                                )
                                if (exIndex < targetUsage.examples.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        color = dividerColor.copy(alpha = 0.65f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // === 1.8 版权页尾注 ===
            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = dividerColor)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.lib_grammar_detail_colophon, grammar.stability, grammar.repetitionCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
                Text(
                    text = stringResource(R.string.lib_grammar_detail_swipe_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            }
        }

        // === 3. 悬浮固定顶栏 (带柔和垂直渐变保护遮罩，读取 backdrop) ===
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            backgroundColor.copy(alpha = 0.95f * scrollProgress),
                            backgroundColor.copy(alpha = 0.75f * scrollProgress),
                            backgroundColor.copy(alpha = 0.35f * scrollProgress),
                            backgroundColor.copy(alpha = 0f)
                        )
                    )
                )
                .padding(bottom = 8.dp)
        ) {
            CommonHeader(
                title = "",
                onBack = onBack,
                backgroundColor = Color.Transparent,
                backdrop = backdrop,
                backButtonSize = 48.dp,
                centerContent = {
                    SrsStatusChip(
                        nextReviewDay = grammar.nextReviewDate,
                        repetitionCount = grammar.repetitionCount,
                        resetHour = resetHour,
                        backdrop = backdrop
                    )
                },
                actions = {
                    FrostedLiquidGlassButton(
                        onClick = onReportClick,
                        backdrop = backdrop,
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        isInteractive = true,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = stringResource(R.string.lib_grammar_detail_report_content_description),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormulaConnectionBox(
    connectionText: String,
    accentColor: Color,
    isDark: Boolean
) {
    val parts = remember(connectionText) {
        connectionText.split('＋', '+').map { it.trim() }.filter { it.isNotEmpty() }
    }
    val containerBg = if (isDark) accentColor.copy(alpha = 0.10f) else accentColor.copy(alpha = 0.06f)
    val borderColor = accentColor.copy(alpha = 0.22f)

    Surface(
        shape = RoundedRectangle(14.dp),
        color = containerBg,
        border = BorderStroke(0.8.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        FlowRow(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            parts.forEachIndexed { index, part ->
                val isLast = index == parts.lastIndex
                if (index > 0) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
                Surface(
                    shape = RoundedRectangle(8.dp),
                    color = if (isLast) accentColor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                    border = if (isLast) null else BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = part,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isLast) accentColor else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialNotesBox(
    notes: String,
    notesColor: Color,
    isDark: Boolean
) {
    val bgColor = if (isDark) notesColor.copy(alpha = 0.12f) else notesColor.copy(alpha = 0.06f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(bgColor, RoundedRectangle(12.dp))
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(notesColor, RoundedRectangle(2.dp))
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = notesColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.lib_grammar_detail_section_notes),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = notesColor
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            com.jian.nemo.core.ui.component.text.FuriganaText(
                text = notes,
                baseTextStyle = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                ),
                baseTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                furiganaTextColor = notesColor.copy(alpha = 0.75f),
                furiganaTextSize = 9.sp,
                furiganaFontFamily = NotoSerifJP
            )
        }
    }
}

@Composable
private fun GrammarExampleItem(
    sentence: String,
    translation: String,
    source: String?,
    isDark: Boolean,
    playingAudioId: String?,
    onPlayAudio: (String, String?) -> Unit,
    grammarId: Int,
    usageIndex: Int,
    exampleIndex: Int,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val exampleId = "grammar_${grammarId}_u${usageIndex}_e${exampleIndex}"
    val formattedIndex = (exampleIndex + 1).toString().padStart(2, '0')

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = formattedIndex,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Light,
                fontFamily = NotoSerifJP
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            com.jian.nemo.core.ui.component.text.FuriganaText(
                text = sentence,
                baseTextStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 26.sp,
                    fontFamily = NotoSerifJP
                ),
                baseTextColor = MaterialTheme.colorScheme.onBackground,
                furiganaTextColor = if (isDark) accentColor.copy(alpha = 0.85f) else accentColor.copy(alpha = 0.75f),
                furiganaTextSize = 9.sp,
                furiganaFontFamily = NotoSerifJP
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = translation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!source.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "— $source",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        SpeakerButton(
            isPlaying = playingAudioId == exampleId,
            onClick = { onPlayAudio(sentence, exampleId) },
            size = 40.dp,
            tint = accentColor
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "语法详情-浅色", showBackground = true)
@Composable
private fun GrammarDetailContentLightPreview() {
    NemoTheme(darkTheme = false) {
        GrammarDetailContent(
            grammar = Grammar(
                id = 10001,
                rawId = "N1_001",
                grammar = "～あっての",
                grammarLevel = "N1",
                usages = listOf(
                    com.jian.nemo.core.domain.model.GrammarUsage(
                        subtype = null,
                        connection = "名A＋（が）あっての＋名B",
                        explanation = "表示条件，“正因为有了A，才有B的存在”。",
                        notes = "①前项和后项是不同的名词。强调前项的助词「が」可以省略。\n②意思与「～があるからこそ」相同，“正因为……才……”。",
                        examples = listOf(
                            com.jian.nemo.core.domain.model.GrammarExample(
                                sentence = "山田監督は私の恩[おん]人[じん]です。今の私があるのも監督あってのことです。",
                                translation = "山田教练是我的恩人。正是因为有教练的帮助，才有今天的我。",
                                source = "2010年12月真题",
                                isDialog = false
                            ),
                            com.jian.nemo.core.domain.model.GrammarExample(
                                sentence = "つらい治療に耐え、病気を克[こく]服[ふく]することができたのは、家族の励ましがあってのことだ。",
                                translation = "我之所以能够克服治疗的痛苦，战胜病魔，正是因为有家人的支持和鼓励。",
                                source = "2007年真题",
                                isDialog = false
                            )
                        )
                    )
                ),
                repetitionCount = 4,
                stability = 14.0f
            ),
            isDark = false,
            playingAudioId = null,
            onPlayAudio = { _, _ -> },
            onBack = {},
            onReportClick = {}
        )
    }
}

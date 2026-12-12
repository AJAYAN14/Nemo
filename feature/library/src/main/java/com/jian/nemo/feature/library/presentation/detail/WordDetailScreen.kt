package com.jian.nemo.feature.library.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jian.nemo.core.designsystem.theme.*
import com.jian.nemo.core.domain.model.Word
import com.jian.nemo.core.ui.component.speaker.SpeakerButton
import com.jian.nemo.core.ui.component.ContentReportDialog
import com.jian.nemo.core.domain.model.LearningMode
import com.jian.nemo.core.ui.component.common.NemoSnackbar
import com.jian.nemo.core.ui.component.common.NemoSnackbarType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Report
import com.jian.nemo.core.ui.component.animation.NemoChasingDotsLoader
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.jian.nemo.feature.library.R
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.srs.SrsStatusChip

import com.jian.nemo.core.ui.modifier.softCardShadow
import com.jian.nemo.core.domain.repository.SettingIconStyle
import com.jian.nemo.core.ui.compositionlocal.LocalSettingIconStyle

/**
 * 单词详情界面 (UI/UX Pro Max)
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun WordDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToWordDetail: (Int) -> Unit = {},
    viewModel: WordDetailViewModel = hiltViewModel()
) {
    val contextIds by viewModel.contextIds.collectAsState()
    val initialWord by viewModel.currentWord.collectAsState()
    val playingAudioId by viewModel.playingAudioId.collectAsState()
    val resetHour by viewModel.learningDayResetHour.collectAsState()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Reporting states
    val showReportDialog by viewModel.showReportDialog.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    // Swipe Navigation State (Moved to outer scope for Reporting logic)
    val initialIndex = remember(contextIds, initialWord) {
        val index = contextIds.indexOf(initialWord?.id ?: -1)
        if (index >= 0) index else 0
    }

    val pagerState = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = initialIndex,
        pageCount = { if (contextIds.isEmpty()) 1 else contextIds.size }
    )

    // [FIX] 解决异步加载导致 initialPage 失效的问题
    // 当 initialIndex 从 0 变为有效值时，强制 Pager 跳转到正确位置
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
            // Fallback: Show initial word or loading while fetching context
            if (initialWord != null) {
                val relatedWords by remember(initialWord!!.id) { viewModel.getRelatedWordsFlow(initialWord!!.id) }.collectAsState(initial = emptyList())
                WordDetailContent(
                    word = initialWord!!,
                    isDark = isDark,
                    playingAudioId = playingAudioId,
                    onPlayAudio = viewModel::playAudio,
                    onBack = onNavigateBack,
                    onReportClick = viewModel::openReportDialog,
                    relatedWords = relatedWords,
                    onNavigateToWordDetail = onNavigateToWordDetail,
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
            // Swipe Navigation Enabled
            // Calculate initial page based on the starting word ID
            // (Calculation and pagerState moved to outer scope)

            androidx.compose.foundation.pager.HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val wordId = contextIds[page]
                // Fetch word for this specific page
                val word by remember(wordId) { viewModel.getWordFlow(wordId) }.collectAsState(initial = null)
                val relatedWords by remember(wordId) { viewModel.getRelatedWordsFlow(wordId) }.collectAsState(initial = emptyList())

                if (word != null) {
                    WordDetailContent(
                        word = word!!,
                        isDark = isDark,
                        playingAudioId = playingAudioId,
                        onPlayAudio = viewModel::playAudio,
                        onBack = onNavigateBack,
                        onReportClick = viewModel::openReportDialog,
                        relatedWords = relatedWords,
                        onNavigateToWordDetail = onNavigateToWordDetail,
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
            val currentWordId = if (contextIds.isEmpty()) initialWord?.id else contextIds.getOrNull(pagerState.currentPage)
            ContentReportDialog(
                learningMode = LearningMode.Word,
                onDismiss = { viewModel.cancelReportDialog() },
                onConfirm = { errorType, desc -> currentWordId?.let { viewModel.reportContentError(it, errorType, desc) } }
            )
        }
    }
}

@Composable
private fun WordDetailContent(
    word: Word,
    isDark: Boolean,
    playingAudioId: String?,
    onPlayAudio: (String, String?) -> Unit,
    onBack: () -> Unit,
    onReportClick: () -> Unit,
    relatedWords: List<com.jian.nemo.core.domain.model.RelatedWordItem> = emptyList(),
    onNavigateToWordDetail: (Int) -> Unit = {},
    resetHour: Int = 4
) {
    val backdrop = rememberLayerBackdrop()
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    val isSoftTranslucent = LocalSettingIconStyle.current == SettingIconStyle.SOFT_TRANSLUCENT
    val accentColor = if (isDark) SystemColors.BlueDark else SystemColors.Blue
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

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
            // === 1.1 刊头眉标 ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.lib_word_detail_folio_prefix, word.rawId),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val levelColor = when (word.level.uppercase()) {
                        "N5" -> if (isDark) SystemColors.GreenDark else SystemColors.Green
                        "N4" -> if (isDark) SystemColors.CyanDark else SystemColors.Cyan
                        "N3" -> if (isDark) SystemColors.IndigoDark else SystemColors.Indigo
                        "N2" -> if (isDark) SystemColors.OrangeDark else SystemColors.Orange
                        "N1" -> if (isDark) SystemColors.RedDark else SystemColors.Red
                        else -> accentColor
                    }
                    Text(
                        text = word.level,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = levelColor
                    )
                    word.pos?.takeIf { it.isNotBlank() }?.let { pos ->
                        Text(
                            text = "/",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                        Text(
                            text = pos,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = dividerColor)

            // === 1.2 头条主词条区 ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = word.japanese,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            fontFamily = NotoSerifJP
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (word.hiragana.isNotBlank() && word.hiragana != word.japanese) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = word.hiragana,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 1.5.sp,
                                fontFamily = NotoSerifJP
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                val wordAudioId = "word_${word.id}"
                val speakerBg = if (isSoftTranslucent) accentColor.copy(alpha = if (isDark) 0.18f else 0.12f) else accentColor
                val speakerTint = if (isSoftTranslucent) accentColor else Color.White
                SpeakerButton(
                    isPlaying = playingAudioId == wordAudioId,
                    onClick = { onPlayAudio(word.japanese, wordAudioId) },
                    size = 48.dp,
                    backgroundColor = speakerBg,
                    tint = speakerTint
                )
            }

            // === 1.3 核心释义导语（左侧强调竖线） ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(bottom = 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(accentColor, RoundedRectangle(2.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.padding(vertical = 2.dp)) {
                    Text(
                        text = stringResource(R.string.lib_word_detail_section_meaning),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = word.chinese,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 30.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // === 1.4 关联词索引 ===
            if (relatedWords.isNotEmpty()) {
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(14.dp))
                DetailSectionHeader(
                    title = stringResource(R.string.lib_word_detail_section_related_words)
                )
                Spacer(modifier = Modifier.height(10.dp))
                RelatedWordsSection(
                    relatedWords = relatedWords,
                    isDark = isDark,
                    onWordClick = onNavigateToWordDetail
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            // === 1.5 语境例句（左栏序号 + 引文排版） ===
            val examples = listOfNotNull(
                if (!word.example1.isNullOrBlank() && !word.gloss1.isNullOrBlank()) Triple(word.example1!!, word.gloss1!!, 1) else null,
                if (!word.example2.isNullOrBlank() && !word.gloss2.isNullOrBlank()) Triple(word.example2!!, word.gloss2!!, 2) else null,
                if (!word.example3.isNullOrBlank() && !word.gloss3.isNullOrBlank()) Triple(word.example3!!, word.gloss3!!, 3) else null
            )

            HorizontalDivider(color = dividerColor)
            Spacer(modifier = Modifier.height(14.dp))
            DetailSectionHeader(
                title = stringResource(R.string.lib_word_detail_section_examples),
                trailing = if (examples.isNotEmpty()) stringResource(R.string.lib_word_detail_examples_count, examples.size) else null
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (examples.isNotEmpty()) {
                examples.forEachIndexed { idx, (sentence, translation, index) ->
                    EditorialExampleRow(
                        sentence = sentence,
                        translation = translation,
                        isDark = isDark,
                        index = index,
                        playingAudioId = playingAudioId,
                        onPlayAudio = onPlayAudio,
                        wordId = word.id,
                        accentColor = accentColor
                    )
                    if (idx < examples.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = dividerColor.copy(alpha = 0.65f)
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.lib_word_detail_examples_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            // === 1.6 版权页尾注 ===
            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = dividerColor)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.lib_word_detail_colophon, word.stability, word.repetitionCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
                Text(
                    text = stringResource(R.string.lib_word_detail_swipe_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            }
        }

        // === 2. 悬浮固定顶栏 (带柔和垂直渐变保护遮罩，读取 backdrop) ===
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
                        nextReviewDay = word.nextReviewDate,
                        repetitionCount = word.repetitionCount,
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
                            contentDescription = stringResource(R.string.lib_word_detail_report_content_description),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun DetailSectionHeader(
    title: String,
    trailing: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun DetailTag(
    text: String,
    tagColor: Color,
    height: androidx.compose.ui.unit.Dp = 24.dp,
    horizontalPadding: androidx.compose.ui.unit.Dp = 10.dp,
    textStyle: androidx.compose.ui.text.TextStyle? = null
) {
    val isSoftTranslucent = LocalSettingIconStyle.current == SettingIconStyle.SOFT_TRANSLUCENT
    val containerBg = if (isSoftTranslucent) tagColor.copy(alpha = 0.14f) else tagColor
    val contentColor = if (isSoftTranslucent) tagColor else Color.White

    Surface(
        shape = Capsule(),
        color = containerBg,
        modifier = Modifier.height(height)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = horizontalPadding)
        ) {
            Text(
                text = text,
                style = (textStyle ?: MaterialTheme.typography.labelMedium).copy(fontWeight = FontWeight.SemiBold),
                color = contentColor
            )
        }
    }
}

@Composable
private fun EditorialExampleRow(
    sentence: String,
    translation: String,
    isDark: Boolean,
    index: Int,
    playingAudioId: String?,
    onPlayAudio: (String, String?) -> Unit,
    wordId: Int,
    accentColor: Color
) {
    val exampleId = "example_${wordId}_$index"
    val formattedIndex = index.toString().padStart(2, '0')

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
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 26.sp,
                    fontFamily = NotoSerifJP
                ),
                baseTextColor = MaterialTheme.colorScheme.onSurface,
                furiganaTextColor = if (isDark) accentColor.copy(alpha = 0.85f) else accentColor.copy(alpha = 0.75f),
                furiganaTextSize = 10.sp,
                furiganaFontFamily = NotoSerifJP
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = translation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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

@Composable
private fun RelatedWordsSection(
    relatedWords: List<com.jian.nemo.core.domain.model.RelatedWordItem>,
    isDark: Boolean,
    onWordClick: (Int) -> Unit
) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(relatedWords.size) { index ->
            val item = relatedWords[index]
            RelatedWordCard(
                item = item,
                isDark = isDark,
                onClick = { onWordClick(item.relatedWord.id) }
            )
        }
    }
}

@Composable
private fun RelatedWordCard(
    item: com.jian.nemo.core.domain.model.RelatedWordItem,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val tagColor = if (isDark) SystemColors.TealDark else SystemColors.Teal
    val containerColor = if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLowest

    Surface(
        shape = RoundedRectangle(14.dp),
        color = containerColor,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .width(156.dp)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.Start
        ) {
            DetailTag(
                text = item.relation.relationType,
                tagColor = tagColor,
                height = 20.dp,
                horizontalPadding = 8.dp,
                textStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = item.relatedWord.japanese,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSerifJP
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            if (item.relatedWord.hiragana.isNotEmpty() && item.relatedWord.hiragana != item.relatedWord.japanese) {
                Text(
                    text = item.relatedWord.hiragana,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = " ",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.relatedWord.chinese,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "单词详情-浅色", showBackground = true)
@Composable
private fun WordDetailContentLightPreview() {
    NemoTheme(darkTheme = false) {
        WordDetailContent(
            word = Word(
                id = 10001,
                rawId = "N1_0001",
                japanese = "相容れない",
                hiragana = "あいいれない",
                chinese = "不相容，势不两立",
                level = "N1",
                pos = "連語",
                example1 = "相[あ]い容[い]れない関[かん]係[けい]",
                gloss1 = "势不两立的关系",
                example2 = "両[りょう]者[しゃ]は相[あ]い容[い]れない。",
                gloss2 = "双方互不相容。",
                example3 = "性[せい]格[かく]が相[あ]い容[い]れない。",
                gloss3 = "性格不合。",
                repetitionCount = 5,
                stability = 14.2f
            ),
            isDark = false,
            playingAudioId = null,
            onPlayAudio = { _, _ -> },
            onBack = {},
            onReportClick = {}
        )
    }
}

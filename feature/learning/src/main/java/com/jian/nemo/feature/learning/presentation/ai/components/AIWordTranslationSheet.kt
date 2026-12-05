package com.jian.nemo.feature.learning.presentation.ai.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.shape.UnevenRoundedRectangle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.jian.nemo.feature.learning.R
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.domain.model.AIWordTranslation
import com.jian.nemo.core.ui.component.dialog.NemoWindowBlurBehind
import com.jian.nemo.core.ui.component.sheet.NemoPageBottomSheet
import com.jian.nemo.core.ui.component.speaker.SpeakerButton

private enum class TranslationState {
    NONE, LOADING, SUCCESS, ERROR
}

/**
 * AI 划词/点词翻译弹窗
 *
 * 手机端使用项目自适应高度页面抽屉 [NemoPageBottomSheet]，平板端使用居中弹窗，
 * 展示同构骨架屏加载态、成功态（假名、词性、释义、语法备注）及错误态。
 */
@Composable
fun AIWordTranslationSheet(
    showSheet: Boolean,
    translatingText: String,
    isTranslating: Boolean,
    translationResult: AIWordTranslation?,
    translationError: String?,
    onDismiss: () -> Unit,
    onSpeakWord: ((String) -> Unit)? = null,
    isSpeakingWord: Boolean = false
) {
    if (!showSheet) return

    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val isTablet = LocalConfiguration.current.screenWidthDp >= 600
    val borderColor = colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.45f)

    if (isTablet) {
        val dialogShape = RoundedRectangle(36.dp)
        val dialogBg = colorScheme.surface
        val dialogBorderColor = colorScheme.outline.copy(alpha = if (isDark) 0.6f else 0.3f)

        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            NemoWindowBlurBehind()

            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .then(
                            if (!isDark) {
                                Modifier.shadow(12.dp, dialogShape)
                            } else {
                                Modifier
                            }
                        )
                        .clip(dialogShape)
                        .background(dialogBg, dialogShape)
                        .border(1.dp, dialogBorderColor, dialogShape)
                ) {
                    TranslationSheetBody(
                        translatingText = translatingText,
                        isTranslating = isTranslating,
                        translationResult = translationResult,
                        translationError = translationError,
                        isDark = isDark,
                        borderColor = borderColor,
                        onSpeakWord = onSpeakWord,
                        isSpeakingWord = isSpeakingWord,
                        contentPadding = PaddingValues(24.dp)
                    )
                }
            }
        }
    } else {
        NemoPageBottomSheet(
            onDismissed = onDismiss,
            containerColor = colorScheme.surface,
            wrapContentHeight = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(top = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 4.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                )
                TranslationSheetBody(
                    translatingText = translatingText,
                    isTranslating = isTranslating,
                    translationResult = translationResult,
                    translationError = translationError,
                    isDark = isDark,
                    borderColor = borderColor,
                    onSpeakWord = onSpeakWord,
                    isSpeakingWord = isSpeakingWord,
                    contentPadding = PaddingValues(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 28.dp)
                )
            }
        }
    }
}

@Composable
private fun TranslationSheetBody(
    translatingText: String,
    isTranslating: Boolean,
    translationResult: AIWordTranslation?,
    translationError: String?,
    isDark: Boolean,
    borderColor: Color,
    onSpeakWord: ((String) -> Unit)?,
    isSpeakingWord: Boolean,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .padding(contentPadding)
    ) {
        Crossfade(
            targetState = when {
                isTranslating -> TranslationState.LOADING
                translationError != null -> TranslationState.ERROR
                translationResult != null -> TranslationState.SUCCESS
                else -> TranslationState.NONE
            },
            animationSpec = tween(durationMillis = 280),
            label = "translation_state_crossfade"
        ) { state ->
            when (state) {
                TranslationState.LOADING -> {
                    TranslationLoadingContent(
                        translatingText = translatingText,
                        borderColor = borderColor,
                        onSpeakWord = onSpeakWord,
                        isSpeakingWord = isSpeakingWord
                    )
                }
                TranslationState.ERROR -> {
                    TranslationErrorContent(translationError ?: "", isDark)
                }
                TranslationState.SUCCESS -> {
                    TranslationSuccessContent(
                        result = translationResult!!,
                        isDark = isDark,
                        borderColor = borderColor,
                        onSpeakWord = onSpeakWord,
                        isSpeakingWord = isSpeakingWord
                    )
                }
                TranslationState.NONE -> {
                    Spacer(Modifier.height(1.dp))
                }
            }
        }
    }
}

/**
 * 同构骨架屏加载态：与结果态结构 1:1 对齐，消除加载到结果的视觉跳变
 */
@Composable
private fun TranslationLoadingContent(
    translatingText: String,
    borderColor: Color,
    onSpeakWord: ((String) -> Unit)? = null,
    isSpeakingWord: Boolean = false
) {
    val colorScheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "translation_skeleton_shimmer")
    val shimmerOffset by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            colorScheme.surfaceContainerHigh,
            colorScheme.surfaceContainerHighest,
            colorScheme.surfaceContainerHigh
        ),
        start = Offset(shimmerOffset, 0f),
        end = Offset(shimmerOffset + 320f, 0f)
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SkeletonBlock(
                    brush = shimmerBrush,
                    modifier = Modifier
                        .width(72.dp)
                        .height(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = translatingText,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        ),
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    SkeletonBlock(
                        brush = shimmerBrush,
                        shape = CircleShape,
                        modifier = Modifier
                            .width(76.dp)
                            .height(22.dp)
                    )
                }
            }

            if (onSpeakWord != null) {
                Spacer(Modifier.width(12.dp))
                SpeakerButton(
                    isPlaying = isSpeakingWord,
                    onClick = { onSpeakWord(translatingText) },
                    tint = Color.White,
                    backgroundColor = colorScheme.primary,
                    size = 40.dp
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = borderColor)
        Spacer(Modifier.height(16.dp))

        SkeletonBlock(
            brush = shimmerBrush,
            modifier = Modifier
                .width(64.dp)
                .height(12.dp)
        )
        Spacer(Modifier.height(10.dp))
        SkeletonBlock(
            brush = shimmerBrush,
            modifier = Modifier
                .fillMaxWidth(0.58f)
                .height(20.dp)
        )
        Spacer(Modifier.height(14.dp))
        SkeletonBlock(
            brush = shimmerBrush,
            shape = RoundedRectangle(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
        )
    }
}

@Composable
private fun SkeletonBlock(
    brush: Brush,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedRectangle(8.dp)
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}


/**
 * 错误态
 */
@Composable
private fun TranslationErrorContent(errorMsg: String, isDark: Boolean) {
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = colorScheme.error,
            modifier = Modifier.size(40.dp)
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = errorMsg,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(16.dp))
    }
}

/**
 * 成功态：精美展示翻译结果
 */
@Composable
private fun TranslationSuccessContent(
    result: AIWordTranslation,
    isDark: Boolean,
    borderColor: Color,
    onSpeakWord: ((String) -> Unit)?,
    isSpeakingWord: Boolean = false
) {
    val colorScheme = MaterialTheme.colorScheme
    val orangeAccent = if (isDark) SystemColors.OrangeDark else SystemColors.Orange

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // 头部：假名 + 单词 + 词性胶囊 + 发音按钮
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (result.kana.isNotBlank() && result.kana != result.word) {
                    Text(
                        text = result.kana,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.5.sp
                        ),
                        color = colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = result.word,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        ),
                        color = colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (result.pos.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primaryContainer
                        ) {
                            Text(
                                text = result.pos,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (onSpeakWord != null) {
                Spacer(Modifier.width(12.dp))
                SpeakerButton(
                    isPlaying = isSpeakingWord,
                    onClick = { onSpeakWord(result.word) },
                    tint = Color.White,
                    backgroundColor = colorScheme.primary,
                    size = 40.dp
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        HorizontalDivider(color = borderColor)

        Spacer(Modifier.height(16.dp))

        // 中文释义区域
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                contentDescription = null,
                tint = orangeAccent,
                modifier = Modifier
                    .size(20.dp)
                    .padding(top = 2.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.learn_reading_sheet_meaning_title),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = result.meaning,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        lineHeight = 26.sp
                    ),
                    color = colorScheme.onSurface
                )
            }
        }

        // 语法备注区域（如有）
        if (result.note.isNotBlank()) {
            Spacer(Modifier.height(16.dp))

            Surface(
                color = colorScheme.surfaceContainerHigh,
                shape = RoundedRectangle(12.dp),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = orangeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = result.note,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private val PreviewSampleTranslation = AIWordTranslation(
    word = "買い物",
    kana = "かいもの",
    pos = "名詞・スル動詞",
    meaning = "购物；买东西",
    note = "「買い物をする」表示“购物、买东西”，文中以「一人で買い物をするのが少し大変そうです」出现。"
)

@Composable
private fun TranslationPreviewShell(
    isTablet: Boolean,
    isDark: Boolean,
    content: @Composable (borderColor: Color) -> Unit
) {
    NemoTheme(darkTheme = isDark) {
        val colorScheme = MaterialTheme.colorScheme
        val borderColor = colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.45f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorScheme.background)
                .padding(top = if (isTablet) 32.dp else 40.dp, bottom = if (isTablet) 32.dp else 0.dp),
            contentAlignment = if (isTablet) Alignment.Center else Alignment.BottomCenter
        ) {
            if (isTablet) {
                val dialogShape = RoundedRectangle(36.dp)
                val dialogBorderColor = colorScheme.outline.copy(alpha = if (isDark) 0.6f else 0.3f)
                Column(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .then(if (!isDark) Modifier.shadow(12.dp, dialogShape) else Modifier)
                        .clip(dialogShape)
                        .background(colorScheme.surface, dialogShape)
                        .border(1.dp, dialogBorderColor, dialogShape)
                        .padding(horizontal = 24.dp, vertical = 24.dp)
                ) {
                    content(borderColor)
                }
            } else {
                val sheetShape = UnevenRoundedRectangle(topStart = 28.dp, topEnd = 28.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(sheetShape)
                        .background(colorScheme.surface, sheetShape)
                        .padding(horizontal = 24.dp)
                        .padding(top = 12.dp, bottom = 32.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 16.dp)
                            .width(32.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                    )
                    content(borderColor)
                }
            }
        }
    }
}

@Preview(name = "手机抽屉 - 生成中", showBackground = true, widthDp = 390)
@Composable
private fun AIWordTranslationPhoneLoadingPreview() {
    TranslationPreviewShell(isTablet = false, isDark = false) { borderColor ->
        TranslationLoadingContent(translatingText = "買い物", borderColor = borderColor, onSpeakWord = {})
    }
}

@Preview(name = "手机抽屉 - 有内容", showBackground = true, widthDp = 390)
@Composable
private fun AIWordTranslationPhoneSuccessPreview() {
    TranslationPreviewShell(isTablet = false, isDark = false) { borderColor ->
        TranslationSuccessContent(
            result = PreviewSampleTranslation,
            isDark = false,
            borderColor = borderColor,
            onSpeakWord = {}
        )
    }
}

@Preview(name = "平板弹窗 - 生成中", showBackground = true, widthDp = 720)
@Composable
private fun AIWordTranslationTabletLoadingPreview() {
    TranslationPreviewShell(isTablet = true, isDark = false) { borderColor ->
        TranslationLoadingContent(translatingText = "買い物", borderColor = borderColor, onSpeakWord = {})
    }
}

@Preview(name = "平板弹窗 - 有内容(浅色)", showBackground = true, widthDp = 720)
@Composable
private fun AIWordTranslationTabletSuccessLightPreview() {
    TranslationPreviewShell(isTablet = true, isDark = false) { borderColor ->
        TranslationSuccessContent(
            result = PreviewSampleTranslation,
            isDark = false,
            borderColor = borderColor,
            onSpeakWord = {}
        )
    }
}

@Preview(name = "平板弹窗 - 有内容(深色)", showBackground = true, widthDp = 720)
@Composable
private fun AIWordTranslationTabletSuccessDarkPreview() {
    TranslationPreviewShell(isTablet = true, isDark = true) { borderColor ->
        TranslationSuccessContent(
            result = PreviewSampleTranslation,
            isDark = true,
            borderColor = borderColor,
            onSpeakWord = {}
        )
    }
}

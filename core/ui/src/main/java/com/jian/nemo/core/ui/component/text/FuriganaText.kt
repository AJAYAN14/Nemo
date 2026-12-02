package com.jian.nemo.core.ui.component.text

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.unit.sp

/**
 * 日语振假名组件 (Japanese Furigana Text)
 *
 * 特性：
 * 1. 支持 Group Ruby (整体注音)，完美支持"今日[きょう]"、"大人[おとな]"等熟字训。
 * 2. 简易禁则处理 (Kinsoku Shori)：防止句号、逗号单独出现在行首。
 * 3. 自动换行。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FuriganaText(
    text: String,
    modifier: Modifier = Modifier,
    baseTextStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    baseTextColor: Color = Color.Unspecified,
    furiganaTextSize: TextUnit = 10.sp,
    furiganaTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    furiganaFontFamily: FontFamily? = null
) {
    // 1. 解析
    val segments = remember(text) { parseFuriganaText(text) }
    val jaLocaleList = remember { LocaleList("ja") }
    val jaBaseTextStyle = remember(baseTextStyle, jaLocaleList) {
        baseTextStyle.copy(
            localeList = jaLocaleList,
            lineHeight = TextUnit.Unspecified,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }

    // 2. 布局
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
        maxItemsInEachRow = Int.MAX_VALUE
    ) {
        segments.forEach { segment ->
            when (segment) {
                is FuriganaSegment.Plain -> {
                    // 【针对日语优化】处理普通文本的换行与禁则
                    val charList = segment.text.toList()
                    var i = 0
                    while (i < charList.size) {
                        val currentChar = charList[i]
                        val nextChar = charList.getOrNull(i + 1)
                        val shouldGlue = nextChar != null && isKinsokuChar(nextChar)

                        if (shouldGlue) {
                            val glueText = "$currentChar$nextChar"
                            PlainTextUnit(
                                text = glueText,
                                baseTextStyle = jaBaseTextStyle,
                                baseTextColor = baseTextColor,
                                furiganaTextSize = furiganaTextSize
                            )
                            i += 2
                        } else {
                            PlainTextUnit(
                                text = currentChar.toString(),
                                baseTextStyle = jaBaseTextStyle,
                                baseTextColor = baseTextColor,
                                furiganaTextSize = furiganaTextSize
                            )
                            i++
                        }
                    }
                }
                is FuriganaSegment.Annotated -> {
                    // 【日语优化】采用 Group Ruby (整体注音)
                    RubyUnit(
                        furigana = segment.furigana,
                        kanji = segment.kanji,
                        baseTextStyle = jaBaseTextStyle,
                        baseTextColor = baseTextColor,
                        furiganaTextSize = furiganaTextSize,
                        furiganaTextColor = furiganaTextColor,
                        furiganaFontFamily = furiganaFontFamily
                    )
                }
            }
        }
    }
}

/**
 * 普通文本单元（不带振假名）
 * 使用固定高度的占位符确保与 RubyUnit 对齐
 */
@Composable
private fun PlainTextUnit(
    text: String,
    baseTextStyle: TextStyle,
    baseTextColor: Color,
    furiganaTextSize: TextUnit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        // 空占位符，高度与振假名一致，确保基线对齐
        Box(
            modifier = Modifier.height(furiganaTextSize.value.dp + 10.dp)
        )
        // 文字
        Text(
            text = text.toFullWidth(),
            style = baseTextStyle,
            color = baseTextColor
        )
    }
}

/**
 * 带振假名的文本单元
 */
@Composable
private fun RubyUnit(
    furigana: String,
    kanji: String,
    baseTextStyle: TextStyle,
    baseTextColor: Color,
    furiganaTextSize: TextUnit,
    furiganaTextColor: Color,
    furiganaFontFamily: FontFamily?
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        // 振假名 - 居中对齐
        Box(
            modifier = Modifier.height(furiganaTextSize.value.dp + 10.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = furigana,
                style = TextStyle(
                    fontSize = furiganaTextSize,
                    lineHeight = furiganaTextSize,
                    fontFamily = furiganaFontFamily,
                    color = furiganaTextColor,
                    textAlign = TextAlign.Center,
                    localeList = LocaleList("ja"),
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .wrapContentWidth(unbounded = true)
                    .offset(y = 3.dp)
            )
        }
        // 汉字 - 居中对齐
        Text(
            text = kanji.toFullWidth(),
            style = baseTextStyle,
            color = baseTextColor,
            textAlign = TextAlign.Center
        )
    }
}

// -------------------------------------------
// 辅助逻辑
// -------------------------------------------

sealed class FuriganaSegment {
    data class Plain(val text: String) : FuriganaSegment()
    data class Annotated(val kanji: String, val furigana: String) : FuriganaSegment()
}

/**
 * 判断是否为避头字符（不能出现在行首的字符）
 */
private fun isKinsokuChar(char: Char): Boolean {
    val kinsokuChars = "、。，．：；？！゛゜ー—‐／＼～｜…‥（）〔〕［］｛｝〈〉《》「」『』【】＋－±×÷＝＜＞∞°′″℃￥＄％＃＆＊＠§☆★○●◎◇"
    return kinsokuChars.contains(char)
}

fun parseFuriganaText(text: String): List<FuriganaSegment> {
    val result = mutableListOf<FuriganaSegment>()
    // 修正：支持匹配数字、CJK汉字、々、〇、〻、ヶ、平假名つ等注音块
    val pattern = Regex("""([0-9\u4E00-\u9FFF\u3400-\u4DBF\u3005\u3007\u303B\u30F6ヶつ]+)\[([^\]]+)]""")

    var lastIndex = 0
    pattern.findAll(text).forEach { matchResult ->
        val start = matchResult.range.first
        if (start > lastIndex) {
            result.add(FuriganaSegment.Plain(text.substring(lastIndex, start)))
        }
        val kanji = matchResult.groupValues[1]
        val furigana = matchResult.groupValues[2]
        result.add(FuriganaSegment.Annotated(kanji, furigana))
        lastIndex = matchResult.range.last + 1
    }

    if (lastIndex < text.length) {
        result.add(FuriganaSegment.Plain(text.substring(lastIndex)))
    }

    if (result.isEmpty() && text.isNotEmpty()) {
        result.add(FuriganaSegment.Plain(text))
    }

    return result
}

/**
 * 将字符串中的半角英数字转换为全角字符。
 * 全角数字在 Android 默认字体中具有与日文汉字完全一致的字高、行高与基线高度，
 * 消除高度落差。
 */
fun String.toFullWidth(): String {
    val builder = StringBuilder()
    for (char in this) {
        if (char in '0'..'9') {
            builder.append((char.code + 0xFEE0).toChar())
        } else {
            builder.append(char)
        }
    }
    return builder.toString()
}

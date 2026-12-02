package com.jian.nemo.core.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.theme.NotoSerifJP
import com.jian.nemo.core.domain.model.LearningBodyWeight
import com.jian.nemo.core.domain.model.LearningDisplaySettings
import com.jian.nemo.core.domain.model.LearningJapaneseFontStyle

val LearningDisplaySettings.resolvedJapaneseFontFamily: FontFamily?
    get() = when (japaneseFontStyle) {
        LearningJapaneseFontStyle.SERIF -> NotoSerifJP
        LearningJapaneseFontStyle.SANS_SERIF -> null
    }

val LearningDisplaySettings.resolvedTitleFontWeight: FontWeight
    get() = FontWeight(titleWeight.weightValue)

val LearningDisplaySettings.resolvedReadingFontWeight: FontWeight
    get() = FontWeight(readingWeight.weightValue)

val LearningDisplaySettings.resolvedWordMeaningFontWeight: FontWeight
    get() = when (meaningWeight) {
        LearningBodyWeight.LIGHTER -> FontWeight.Medium
        LearningBodyWeight.STANDARD -> FontWeight.Bold
        LearningBodyWeight.BOLD -> FontWeight.ExtraBold
    }

val LearningDisplaySettings.resolvedGrammarSubtypeFontWeight: FontWeight
    get() = when (meaningWeight) {
        LearningBodyWeight.LIGHTER -> FontWeight.Medium
        LearningBodyWeight.STANDARD -> FontWeight.Bold
        LearningBodyWeight.BOLD -> FontWeight.ExtraBold
    }

val LearningDisplaySettings.resolvedGrammarConnectionFontWeight: FontWeight
    get() = when (meaningWeight) {
        LearningBodyWeight.LIGHTER -> FontWeight.Normal
        LearningBodyWeight.STANDARD -> FontWeight.SemiBold
        LearningBodyWeight.BOLD -> FontWeight.Bold
    }

val LearningDisplaySettings.resolvedGrammarExplanationFontWeight: FontWeight
    get() = when (meaningWeight) {
        LearningBodyWeight.LIGHTER -> FontWeight.Light
        LearningBodyWeight.STANDARD -> FontWeight.Normal
        LearningBodyWeight.BOLD -> FontWeight.SemiBold
    }

val LearningDisplaySettings.resolvedGrammarTipsFontWeight: FontWeight
    get() = when (meaningWeight) {
        LearningBodyWeight.LIGHTER -> FontWeight.Normal
        LearningBodyWeight.STANDARD -> FontWeight.Medium
        LearningBodyWeight.BOLD -> FontWeight.Bold
    }

val LearningDisplaySettings.resolvedExampleFontWeight: FontWeight
    get() = FontWeight(exampleWeight.weightValue)

val LearningDisplaySettings.resolvedExampleGlossFontWeight: FontWeight
    get() = when (meaningWeight) {
        LearningBodyWeight.LIGHTER -> FontWeight.Normal
        LearningBodyWeight.STANDARD -> FontWeight.Normal
        LearningBodyWeight.BOLD -> FontWeight.Medium
    }

fun LearningDisplaySettings.resolvedLetterSpacing(baseSp: Float = 0f): TextUnit =
    (baseSp + letterSpacing.deltaSp).sp

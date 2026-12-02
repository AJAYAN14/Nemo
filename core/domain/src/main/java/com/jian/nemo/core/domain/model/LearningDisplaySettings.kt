package com.jian.nemo.core.domain.model

enum class LearningFontWeightOption(val weightValue: Int) {
    REGULAR(400),
    MEDIUM(500),
    SEMI_BOLD(600),
    BOLD(700),
    EXTRA_BOLD(800)
}

enum class LearningBodyWeight {
    LIGHTER,
    STANDARD,
    BOLD
}

enum class LearningJapaneseFontStyle {
    SERIF,
    SANS_SERIF
}

enum class LearningLetterSpacing(val deltaSp: Float) {
    TIGHT(-0.4f),
    STANDARD(0f),
    WIDE(0.8f)
}

/**
 * 学习界面字体与排版设置
 */
data class LearningDisplaySettings(
    val globalFontScale: Float = DEFAULT_SCALE,
    val wordTitleScale: Float = DEFAULT_SCALE,
    val readingScale: Float = DEFAULT_SCALE,
    val meaningScale: Float = DEFAULT_SCALE,
    val exampleScale: Float = DEFAULT_SCALE,
    val furiganaScale: Float = DEFAULT_SCALE,
    val lineSpacingScale: Float = DEFAULT_SCALE,
    val titleWeight: LearningFontWeightOption = LearningFontWeightOption.BOLD,
    val readingWeight: LearningFontWeightOption = LearningFontWeightOption.MEDIUM,
    val meaningWeight: LearningBodyWeight = LearningBodyWeight.STANDARD,
    val exampleWeight: LearningFontWeightOption = LearningFontWeightOption.REGULAR,
    val japaneseFontStyle: LearningJapaneseFontStyle = LearningJapaneseFontStyle.SERIF,
    val letterSpacing: LearningLetterSpacing = LearningLetterSpacing.STANDARD
) {
    val effectiveTitleScale: Float
        get() = (globalFontScale * wordTitleScale).coerceIn(0.75f, 1.45f)

    val effectiveReadingScale: Float
        get() = (globalFontScale * readingScale).coerceIn(0.75f, 1.60f)

    val effectiveMeaningScale: Float
        get() = (globalFontScale * meaningScale).coerceIn(0.75f, 1.60f)

    val effectiveExampleScale: Float
        get() = (globalFontScale * exampleScale).coerceIn(0.75f, 1.60f)

    val effectiveFuriganaScale: Float
        get() = (globalFontScale * exampleScale * furiganaScale).coerceIn(0.75f, 1.70f)

    val effectiveLabelScale: Float
        get() = globalFontScale.coerceIn(0.90f, 1.25f)

    val effectiveLineSpacingScale: Float
        get() = lineSpacingScale.coerceIn(MIN_LINE_SPACING_SCALE, MAX_LINE_SPACING_SCALE)

    val isDefault: Boolean
        get() = globalFontScale == DEFAULT_SCALE &&
            wordTitleScale == DEFAULT_SCALE &&
            readingScale == DEFAULT_SCALE &&
            meaningScale == DEFAULT_SCALE &&
            exampleScale == DEFAULT_SCALE &&
            furiganaScale == DEFAULT_SCALE &&
            lineSpacingScale == DEFAULT_SCALE &&
            titleWeight == LearningFontWeightOption.BOLD &&
            readingWeight == LearningFontWeightOption.MEDIUM &&
            meaningWeight == LearningBodyWeight.STANDARD &&
            exampleWeight == LearningFontWeightOption.REGULAR &&
            japaneseFontStyle == LearningJapaneseFontStyle.SERIF &&
            letterSpacing == LearningLetterSpacing.STANDARD

    fun sanitized(): LearningDisplaySettings = copy(
        globalFontScale = globalFontScale.coerceIn(MIN_GLOBAL_SCALE, MAX_GLOBAL_SCALE),
        wordTitleScale = wordTitleScale.coerceIn(MIN_ITEM_SCALE, MAX_TITLE_SCALE),
        readingScale = readingScale.coerceIn(MIN_ITEM_SCALE, MAX_ITEM_SCALE),
        meaningScale = meaningScale.coerceIn(MIN_ITEM_SCALE, MAX_ITEM_SCALE),
        exampleScale = exampleScale.coerceIn(MIN_ITEM_SCALE, MAX_ITEM_SCALE),
        furiganaScale = furiganaScale.coerceIn(MIN_FURIGANA_SCALE, MAX_ITEM_SCALE),
        lineSpacingScale = lineSpacingScale.coerceIn(MIN_LINE_SPACING_SCALE, MAX_LINE_SPACING_SCALE)
    )

    companion object {
        const val DEFAULT_SCALE = 1.0f
        const val MIN_GLOBAL_SCALE = 0.85f
        const val MAX_GLOBAL_SCALE = 1.35f
        const val MIN_ITEM_SCALE = 0.85f
        const val MAX_TITLE_SCALE = 1.35f
        const val MAX_ITEM_SCALE = 1.40f
        const val MIN_FURIGANA_SCALE = 0.80f
        const val MIN_LINE_SPACING_SCALE = 0.90f
        const val MAX_LINE_SPACING_SCALE = 1.30f
    }
}

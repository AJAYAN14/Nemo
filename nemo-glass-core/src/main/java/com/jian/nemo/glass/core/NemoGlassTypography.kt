package com.jian.nemo.glass.core

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Named variants in Apple's Text Styles and Dynamic Type design sheet. */
enum class GlassTextVariant {
    Regular,
    Emphasized,
    Italic,
    EmphasizedItalic,
}

/** Apple's semantic text styles; [variants] contains only variants present in the design sheet. */
enum class GlassTextStyle(
    val displayName: String,
    internal val tracking: Float,
    val variants: List<GlassTextVariant>,
) {
    LargeTitle("Large Title", 0.40f, listOf(GlassTextVariant.Regular, GlassTextVariant.Emphasized)),
    Title1("Title 1", 0.38f, listOf(GlassTextVariant.Regular, GlassTextVariant.Emphasized)),
    Title2("Title 2", -0.26f, listOf(GlassTextVariant.Regular, GlassTextVariant.Emphasized)),
    Title3("Title 3", -0.45f, listOf(GlassTextVariant.Regular, GlassTextVariant.Emphasized)),
    Headline("Headline", -0.43f, listOf(GlassTextVariant.Regular, GlassTextVariant.Italic)),
    Body("Body", -0.43f, GlassTextVariant.entries),
    Callout("Callout", -0.31f, GlassTextVariant.entries),
    Subheadline("Subheadline", -0.23f, GlassTextVariant.entries),
    Footnote("Footnote", -0.08f, GlassTextVariant.entries),
    Caption1("Caption 1", 0f, GlassTextVariant.entries),
    Caption2("Caption 2", 0.06f, GlassTextVariant.entries),
}

/** The complete 12-column Dynamic Type table, including the five accessibility categories. */
enum class GlassDynamicTypeSize(val displayName: String) {
    XSmall("xSmall"),
    Small("Small"),
    Medium("Medium"),
    Large("Large"),
    XLarge("xLarge"),
    XXLarge("xxLarge"),
    XXXLarge("xxxLarge"),
    AX1("AX1"),
    AX2("AX2"),
    AX3("AX3"),
    AX4("AX4"),
    AX5("AX5"),
}

/**
 * Apple semantic presets. Regular properties are convenient defaults; use [get] for emphasis
 * and italic variants. Fonts are supplied by the host and are never bundled by Glasmio.
 */
@Immutable
class NemoGlassTextStyles internal constructor(
    private val styles: Map<Pair<GlassTextStyle, GlassTextVariant>, TextStyle>,
) {
    operator fun get(
        style: GlassTextStyle,
        variant: GlassTextVariant = GlassTextVariant.Regular,
    ): TextStyle = requireNotNull(styles[style to variant]) {
        "${style.displayName} has no $variant variant in the source design."
    }

    val largeTitle: TextStyle get() = get(GlassTextStyle.LargeTitle)
    val title1: TextStyle get() = get(GlassTextStyle.Title1)
    val title2: TextStyle get() = get(GlassTextStyle.Title2)
    val title3: TextStyle get() = get(GlassTextStyle.Title3)
    val headline: TextStyle get() = get(GlassTextStyle.Headline)
    val body: TextStyle get() = get(GlassTextStyle.Body)
    val callout: TextStyle get() = get(GlassTextStyle.Callout)
    val subheadline: TextStyle get() = get(GlassTextStyle.Subheadline)
    val footnote: TextStyle get() = get(GlassTextStyle.Footnote)
    val caption1: TextStyle get() = get(GlassTextStyle.Caption1)
    val caption2: TextStyle get() = get(GlassTextStyle.Caption2)

    internal fun resizeMaterialTypography(source: Typography): Typography {
        fun TextStyle.resized(role: GlassTextStyle): TextStyle {
            val preset = get(role)
            return copy(
                fontSize = preset.fontSize,
                lineHeight = preset.lineHeight,
                letterSpacing = preset.letterSpacing,
            )
        }
        return source.copy(
            displayLarge = source.displayLarge.resized(GlassTextStyle.LargeTitle),
            displayMedium = source.displayMedium.resized(GlassTextStyle.Title1),
            displaySmall = source.displaySmall.resized(GlassTextStyle.Title2),
            headlineLarge = source.headlineLarge.resized(GlassTextStyle.LargeTitle),
            headlineMedium = source.headlineMedium.resized(GlassTextStyle.Title1),
            headlineSmall = source.headlineSmall.resized(GlassTextStyle.Title2),
            titleLarge = source.titleLarge.resized(GlassTextStyle.Title3),
            titleMedium = source.titleMedium.resized(GlassTextStyle.Headline),
            titleSmall = source.titleSmall.resized(GlassTextStyle.Subheadline),
            bodyLarge = source.bodyLarge.resized(GlassTextStyle.Body),
            bodyMedium = source.bodyMedium.resized(GlassTextStyle.Subheadline),
            bodySmall = source.bodySmall.resized(GlassTextStyle.Footnote),
            labelLarge = source.labelLarge.resized(GlassTextStyle.Body),
            labelMedium = source.labelMedium.resized(GlassTextStyle.Caption1),
            labelSmall = source.labelSmall.resized(GlassTextStyle.Caption2),
        )
    }
}

/** Default Large-category values in sp, following the host's Android font scaling. */
fun nemoGlassTextStyles(
    fontFamily: FontFamily = FontFamily.Default,
    letterSpacing: TextUnit = TextUnit.Unspecified,
): NemoGlassTextStyles =
    buildTextStyles(null, fontFamily, dynamicTypeSize = null, density = null, letterSpacing = letterSpacing)

/**
 * An explicit Apple category in logical points. [density] is required so Android's fontScale
 * (including nonlinear scaling) is inverted once, rather than applied on top of the category.
 */
fun nemoGlassTextStyles(
    fontFamily: FontFamily,
    dynamicTypeSize: GlassDynamicTypeSize,
    density: Density,
    letterSpacing: TextUnit = TextUnit.Unspecified,
): NemoGlassTextStyles = buildTextStyles(null, fontFamily, dynamicTypeSize, density, letterSpacing)

/**
 * Inherits each role's font family and platform settings from [typography].
 * Null [dynamicTypeSize] follows Android accessibility scaling; an explicit category replaces it
 * for these presets only and does not change the density or scaling of the surrounding UI.
 */
@Composable
fun rememberNemoGlassTextStyles(
    dynamicTypeSize: GlassDynamicTypeSize? = null,
    typography: Typography = MaterialTheme.typography,
    letterSpacing: TextUnit = TextUnit.Unspecified,
): NemoGlassTextStyles {
    val density = LocalDensity.current
    return remember(typography, dynamicTypeSize, density, letterSpacing) {
        buildTextStyles(typography, FontFamily.Default, dynamicTypeSize, density, letterSpacing)
    }
}

val LocalNemoGlassTextStyles = staticCompositionLocalOf { nemoGlassTextStyles() }
val LocalNemoGlassLetterSpacing = staticCompositionLocalOf { TextUnit.Unspecified }

internal fun Typography.withLetterSpacing(letterSpacing: TextUnit): Typography {
    if (letterSpacing.isUnspecified) return this
    fun TextStyle.tracked() = copy(letterSpacing = letterSpacing)
    return copy(
        displayLarge = displayLarge.tracked(), displayMedium = displayMedium.tracked(), displaySmall = displaySmall.tracked(),
        headlineLarge = headlineLarge.tracked(), headlineMedium = headlineMedium.tracked(), headlineSmall = headlineSmall.tracked(),
        titleLarge = titleLarge.tracked(), titleMedium = titleMedium.tracked(), titleSmall = titleSmall.tracked(),
        bodyLarge = bodyLarge.tracked(), bodyMedium = bodyMedium.tracked(), bodySmall = bodySmall.tracked(),
        labelLarge = labelLarge.tracked(), labelMedium = labelMedium.tracked(), labelSmall = labelSmall.tracked(),
    )
}

private fun buildTextStyles(
    typography: Typography?,
    fontFamily: FontFamily,
    dynamicTypeSize: GlassDynamicTypeSize?,
    density: Density?,
    letterSpacing: TextUnit,
): NemoGlassTextStyles {
    val category = dynamicTypeSize ?: GlassDynamicTypeSize.Large
    fun Float.textUnit() = if (dynamicTypeSize == null) sp else {
        requireNotNull(density) { "An explicit Dynamic Type size requires the host density." }
        with(density) { dp.toSp() }
    }
    return NemoGlassTextStyles(buildMap {
        for (role in GlassTextStyle.entries) {
            val (size, leading) = dynamicTypeMetrics[category.ordinal][role.ordinal]
            val source = if (typography == null) TextStyle(fontFamily = fontFamily) else when (role) {
                GlassTextStyle.LargeTitle -> typography.headlineLarge
                GlassTextStyle.Title1 -> typography.headlineMedium
                GlassTextStyle.Title2 -> typography.headlineSmall
                GlassTextStyle.Title3 -> typography.titleLarge
                GlassTextStyle.Headline -> typography.titleMedium
                GlassTextStyle.Body, GlassTextStyle.Callout -> typography.bodyLarge
                GlassTextStyle.Subheadline -> typography.bodyMedium
                GlassTextStyle.Footnote -> typography.bodySmall
                GlassTextStyle.Caption1 -> typography.labelMedium
                GlassTextStyle.Caption2 -> typography.labelSmall
            }
            for (variant in role.variants) {
                val italic = variant == GlassTextVariant.Italic ||
                    variant == GlassTextVariant.EmphasizedItalic ||
                    (role == GlassTextStyle.Callout && variant == GlassTextVariant.Emphasized)
                val emphasized = variant == GlassTextVariant.Emphasized ||
                    variant == GlassTextVariant.EmphasizedItalic || role == GlassTextStyle.Headline
                val weight = when {
                    !emphasized -> 400
                    italic -> 591 // Source variable-font axis is 590.7999878; Compose weights are integers.
                    role == GlassTextStyle.LargeTitle || role == GlassTextStyle.Title1 ||
                        role == GlassTextStyle.Title2 -> 700
                    else -> 590
                }
                put(role to variant, source.copy(
                    fontSize = size.toFloat().textUnit(),
                    lineHeight = leading.toFloat().textUnit(),
                    letterSpacing = if (letterSpacing.isUnspecified) role.tracking.textUnit() else letterSpacing,
                    fontWeight = FontWeight(weight),
                    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                    // Keep first/last-line font extents: a host font can exceed the nominal
                    // design leading. Trimming those bounds could clip glyphs or fallback scripts.
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Proportional,
                        trim = LineHeightStyle.Trim.None,
                    ),
                ))
            }
        }
    })
}

// Figma 0:2194 / 5418:17465 / 5418:27121. Rows follow GlassDynamicTypeSize;
// columns follow GlassTextStyle. Values are exact font-size/line-height pairs.
// In particular, Title 3 is 43/51 in both AX3 and AX4 in the supplied Apple sheet.
private val dynamicTypeMetrics = arrayOf(
    arrayOf(31 to 38, 25 to 31, 19 to 23, 17 to 22, 14 to 19, 14 to 19, 13 to 18, 12 to 16, 12 to 16, 11 to 13, 11 to 13), // xSmall
    arrayOf(32 to 38, 26 to 31, 20 to 23, 18 to 22, 15 to 19, 15 to 19, 14 to 18, 13 to 16, 12 to 16, 11 to 13, 11 to 13), // Small
    arrayOf(33 to 40, 27 to 33, 21 to 28, 19 to 24, 16 to 21, 16 to 21, 15 to 20, 14 to 19, 12 to 16, 11 to 13, 11 to 13), // Medium
    arrayOf(34 to 41, 28 to 34, 22 to 28, 20 to 25, 17 to 22, 17 to 22, 16 to 21, 15 to 20, 13 to 18, 12 to 16, 11 to 13), // Large (Default)
    arrayOf(36 to 43, 30 to 36, 24 to 30, 22 to 28, 19 to 24, 19 to 24, 18 to 23, 17 to 22, 15 to 20, 14 to 19, 13 to 18), // xLarge
    arrayOf(38 to 46, 32 to 39, 26 to 32, 24 to 30, 21 to 26, 21 to 26, 20 to 24, 19 to 24, 17 to 22, 16 to 21, 15 to 20), // xxLarge
    arrayOf(40 to 48, 34 to 41, 28 to 34, 26 to 32, 23 to 29, 23 to 29, 22 to 28, 21 to 28, 19 to 24, 18 to 23, 17 to 22), // xxxLarge
    arrayOf(44 to 52, 38 to 46, 34 to 41, 31 to 38, 28 to 34, 28 to 34, 26 to 32, 25 to 31, 23 to 29, 22 to 28, 20 to 25), // AX1
    arrayOf(48 to 57, 43 to 51, 43 to 51, 37 to 44, 33 to 40, 33 to 40, 32 to 39, 30 to 37, 27 to 33, 26 to 32, 24 to 30), // AX2
    arrayOf(52 to 61, 48 to 57, 44 to 52, 43 to 51, 40 to 48, 40 to 48, 38 to 46, 36 to 43, 33 to 40, 32 to 39, 29 to 35), // AX3
    arrayOf(56 to 66, 53 to 62, 50 to 59, 43 to 51, 47 to 56, 47 to 56, 44 to 52, 42 to 50, 38 to 46, 37 to 44, 34 to 41), // AX4
    arrayOf(60 to 70, 58 to 68, 56 to 66, 55 to 65, 53 to 62, 53 to 62, 51 to 60, 49 to 58, 44 to 52, 43 to 51, 40 to 48), // AX5
)

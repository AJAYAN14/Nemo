package com.jian.nemo.glass.core

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle

/** Every rounded surface uses the same continuous curvature, including Material fallbacks. */
@Immutable
data class NemoGlassShapes(
    val extraSmall: CornerBasedShape = ContinuousRoundedRectangle(8.dp),
    val small: CornerBasedShape = ContinuousRoundedRectangle(16.dp),
    val medium: CornerBasedShape = ContinuousRoundedRectangle(26.dp),
    val large: CornerBasedShape = ContinuousRoundedRectangle(38.dp),
    val extraLarge: CornerBasedShape = ContinuousRoundedRectangle(44.dp),
) {
    fun materialShapes() = Shapes(extraSmall, small, medium, large, extraLarge)
}

@Immutable
data class NemoGlassSpacing(
    val compact: Dp = 8.dp,
    val regular: Dp = 16.dp,
    val section: Dp = 32.dp,
)

/** Shared motion defaults; specialized migrated interactions retain their reference physics. */
object NemoGlassMotion {
    fun <T> spring() = spring<T>(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)
}

val LocalNemoGlassShapes = staticCompositionLocalOf { NemoGlassShapes() }
val LocalNemoGlassSpacing = staticCompositionLocalOf { NemoGlassSpacing() }

fun nemoGlassTypography(fontFamily: FontFamily = FontFamily.Default): Typography {
    val text = nemoGlassTextStyles(fontFamily)
    return Typography(
        displayLarge = text[GlassTextStyle.LargeTitle, GlassTextVariant.Emphasized],
        displayMedium = text[GlassTextStyle.Title1, GlassTextVariant.Emphasized],
        displaySmall = text[GlassTextStyle.Title2, GlassTextVariant.Emphasized],
        headlineLarge = text[GlassTextStyle.LargeTitle, GlassTextVariant.Emphasized],
        headlineMedium = text[GlassTextStyle.Title1, GlassTextVariant.Emphasized],
        headlineSmall = text[GlassTextStyle.Title2, GlassTextVariant.Emphasized],
        titleLarge = text[GlassTextStyle.Title3, GlassTextVariant.Emphasized],
        titleMedium = text.headline,
        titleSmall = text[GlassTextStyle.Subheadline, GlassTextVariant.Emphasized],
        bodyLarge = text.body,
        bodyMedium = text.subheadline,
        bodySmall = text.footnote,
        labelLarge = text[GlassTextStyle.Body, GlassTextVariant.Emphasized],
        labelMedium = text.caption1,
        labelSmall = text.caption2,
    )
}

fun nemoGlassColorScheme(
    isDark: Boolean,
    accent: Color = if (isDark) Color(0xFF0091FF) else Color(0xFF0088FF),
): ColorScheme {
    val colors = defaultGlassColors(isDark, accent)
    return if (isDark) darkColorScheme(
        primary = accent, onPrimary = Color.White, background = colors.groupedBackground,
        onBackground = colors.content, surface = colors.elevatedBackground,
        onSurface = colors.content, onSurfaceVariant = colors.secondaryContent,
        error = colors.destructive, outlineVariant = colors.separator,
    ) else lightColorScheme(
        primary = accent, onPrimary = Color.White, background = colors.groupedBackground,
        onBackground = colors.content, surface = colors.elevatedBackground,
        onSurface = colors.content, onSurfaceVariant = colors.secondaryContent,
        error = colors.destructive, outlineVariant = colors.separator,
    )
}

@Composable
fun NemoGlassTheme(
    isDark: Boolean = isSystemInDarkTheme(),
    colorScheme: ColorScheme = remember(isDark) { nemoGlassColorScheme(isDark) },
    typography: Typography = nemoGlassTypography(),
    colors: GlassColors = defaultGlassColors(isDark, colorScheme.primary),
    appearance: GlassAppearance = GlassAppearance(),
    dimensions: GlassDimensions = GlassDimensions(),
    shapes: NemoGlassShapes = NemoGlassShapes(),
    spacing: NemoGlassSpacing = NemoGlassSpacing(),
    dynamicTypeSize: GlassDynamicTypeSize? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    content: @Composable () -> Unit,
) {
    ProvideNemoGlassDisplayCutoutFix()
    val textStyles = rememberNemoGlassTextStyles(dynamicTypeSize, typography, letterSpacing)
    val sizedTypography = if (dynamicTypeSize == null) typography
        else textStyles.resizeMaterialTypography(typography)
    val materialTypography = remember(sizedTypography, letterSpacing) { sizedTypography.withLetterSpacing(letterSpacing) }
    val materialShapes = remember(shapes) { shapes.materialShapes() }
    CompositionLocalProvider(
        LocalGlassColors provides colors,
        LocalGlassAppearance provides appearance,
        LocalGlassDimensions provides dimensions,
        LocalNemoGlassShapes provides shapes,
        LocalNemoGlassSpacing provides spacing,
        LocalNemoGlassTextStyles provides textStyles,
        LocalNemoGlassLetterSpacing provides letterSpacing,
        LocalContentColor provides colors.content,
    ) {
        MaterialTheme(colorScheme, materialShapes, materialTypography, content)
    }
}

object NemoGlassTheme {
    @Composable @ReadOnlyComposable
    fun letterSpacing(fallback: TextUnit): TextUnit = LocalNemoGlassLetterSpacing.current.let {
        if (it.isUnspecified) fallback else it
    }
    val colors: GlassColors @Composable @ReadOnlyComposable get() = LocalGlassColors.current
    val appearance: GlassAppearance @Composable @ReadOnlyComposable get() = LocalGlassAppearance.current
    val dimensions: GlassDimensions @Composable @ReadOnlyComposable get() = LocalGlassDimensions.current
    val shapes: NemoGlassShapes @Composable @ReadOnlyComposable get() = LocalNemoGlassShapes.current
    val spacing: NemoGlassSpacing @Composable @ReadOnlyComposable get() = LocalNemoGlassSpacing.current
    val typography: Typography @Composable @ReadOnlyComposable get() = MaterialTheme.typography
    val textStyles: NemoGlassTextStyles @Composable @ReadOnlyComposable get() = LocalNemoGlassTextStyles.current
}

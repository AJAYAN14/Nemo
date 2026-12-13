package com.jian.nemo.glass.icons

import android.graphics.Typeface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

val LocalNemoGlassSymbolTypeface = staticCompositionLocalOf<Typeface?> { null }
val LocalGlassToolbarSymbols = staticCompositionLocalOf { false }

@Immutable
data class GlassIconSymbol(
    val name: String,
    val codePoint: Int = 0,
    val vector: ImageVector? = null,
) {
    companion object {
        val Search = GlassIconSymbol("magnifyingglass", vector = Icons.Rounded.Search)
        val Home = GlassIconSymbol("house.fill", vector = Icons.Rounded.Home)
        val BarChart = GlassIconSymbol("chart.bar.fill", vector = Icons.Rounded.BarChart)
        val Interests = GlassIconSymbol("square.grid.2x2.fill", vector = Icons.Rounded.Interests)
        val Account = GlassIconSymbol("person.crop.circle.fill", vector = Icons.Rounded.AccountCircle)
    }
}

@Composable
fun GlassSymbolIcon(
    symbol: GlassIconSymbol,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    fontSize: TextUnit = TextUnit.Unspecified,
    weight: FontWeight? = null,
    fontFeatureSettings: String? = null,
    fitGlyphToBounds: Boolean = false,
) {
    val vector = symbol.vector ?: Icons.Rounded.Home
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = vector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

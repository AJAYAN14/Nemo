package com.kyant.backdrop.backdrops

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import com.kyant.backdrop.Backdrop
import com.jian.nemo.glass.engine.render.backdrops.LayerBackdrop as NemoGlassLayerBackdrop
import com.jian.nemo.glass.engine.render.backdrops.rememberLayerBackdrop as rememberNemoGlassLayerBackdrop

private val DefaultOnDraw: ContentDrawScope.() -> Unit = { drawContent() }

@Composable
fun rememberLayerBackdrop(
    graphicsLayer: GraphicsLayer = rememberGraphicsLayer(),
    onDraw: ContentDrawScope.() -> Unit = DefaultOnDraw
): LayerBackdrop {
    val glass = if (onDraw === DefaultOnDraw) {
        rememberNemoGlassLayerBackdrop(graphicsLayer = graphicsLayer)
    } else {
        rememberNemoGlassLayerBackdrop(graphicsLayer = graphicsLayer, onDraw = onDraw)
    }
    return remember(glass, onDraw) {
        LayerBackdrop(glass, onDraw)
    }
}

@Stable
class LayerBackdrop internal constructor(
    val glassBackdrop: NemoGlassLayerBackdrop,
    internal val onDraw: ContentDrawScope.() -> Unit
) : Backdrop {

    val graphicsLayer: GraphicsLayer
        get() = glassBackdrop.graphicsLayer

    internal var layerCoordinates: LayoutCoordinates? by mutableStateOf(null)

    override val isCoordinatesDependent: Boolean = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        with(glassBackdrop) {
            drawBackdrop(density, coordinates, layerBlock)
        }
    }
}

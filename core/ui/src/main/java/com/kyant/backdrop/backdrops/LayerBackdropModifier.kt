package com.kyant.backdrop.backdrops

import androidx.compose.ui.Modifier
import com.jian.nemo.glass.engine.render.backdrops.layerBackdrop as nemoGlassLayerBackdrop

fun Modifier.layerBackdrop(
    backdrop: LayerBackdrop,
    enabled: Boolean = true
): Modifier = if (enabled) {
    this.nemoGlassLayerBackdrop(backdrop.glassBackdrop, reuseContent = true)
} else {
    this
}

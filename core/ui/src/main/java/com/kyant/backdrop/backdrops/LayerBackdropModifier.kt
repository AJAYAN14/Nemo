package com.kyant.backdrop.backdrops

import androidx.compose.ui.Modifier
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop as glasmioLayerBackdrop

fun Modifier.layerBackdrop(
    backdrop: LayerBackdrop,
    enabled: Boolean = true
): Modifier = if (enabled) {
    this.glasmioLayerBackdrop(backdrop.glasmioBackdrop, reuseContent = true)
} else {
    this
}

package com.kyant.backdrop.backdrops

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import com.jian.nemo.core.ui.animation.rememberIsTransitionSettled
import com.jian.nemo.glass.engine.render.backdrops.conditionalLayerBackdrop

fun Modifier.layerBackdrop(
    backdrop: LayerBackdrop,
    enabled: Boolean = true
): Modifier = if (enabled) {
    composed {
        val isTransitionSettled = rememberIsTransitionSettled()
        conditionalLayerBackdrop(
            backdrop = backdrop.glassBackdrop,
            captureEnabled = isTransitionSettled,
            reuseContent = true
        )
    }
} else {
    this
}

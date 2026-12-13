/*
 * Copyright 2025 Kyant
 * Copyright 2026 Glasmio contributors
 * SPDX-License-Identifier: Apache-2.0
 *
 * Adapted from AndroidLiquidGlass 2.0.1 generic capture/effect infrastructure.
 * Modified for Glasmio's owned namespace and Android material renderer.
 */

package com.jian.nemo.glass.engine.render.effects

import androidx.compose.ui.graphics.RenderEffect
import com.jian.nemo.glass.engine.render.BackdropEffectScope
import com.jian.nemo.glass.engine.render.RuntimeShader
import com.jian.nemo.glass.engine.render.internal.RuntimeShaderEffect
import com.jian.nemo.glass.engine.render.internal.chain
import com.jian.nemo.glass.engine.render.isRenderEffectSupported
import com.jian.nemo.glass.engine.render.isRuntimeShaderSupported

fun BackdropEffectScope.effect(effect: RenderEffect) {
    if (!isRenderEffectSupported()) return

    renderEffect = renderEffect.chain(effect)
}

fun BackdropEffectScope.runtimeShaderEffect(
    key: String,
    shaderString: String,
    uniformShaderName: String,
    block: RuntimeShader.() -> Unit
) {
    if (!isRuntimeShaderSupported()) return

    val effect =
        RuntimeShaderEffect(
            runtimeShader = obtainRuntimeShader(key, shaderString).apply(block),
            uniformShaderName = uniformShaderName
        )
    renderEffect = renderEffect.chain(effect)
}

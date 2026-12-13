package com.jian.nemo.glass.core

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/** Controls horizontal hardware-safe spacing without changing vertical insets or sidebar space. */
val LocalNemoGlassHorizontalSafeAreaEnabled = compositionLocalOf { true }

/**
 * Drawing-safe insets that follow [LocalNemoGlassHorizontalSafeAreaEnabled].
 *
 * Disabling horizontal safety leaves status/navigation-bar and IME spacing on the vertical axis
 * unchanged. Provide the local around a screen or app to update its glass surfaces together.
 */
val WindowInsets.Companion.nemoGlassSafeDrawing: WindowInsets
    @Composable
    get() = if (LocalNemoGlassHorizontalSafeAreaEnabled.current) {
        safeDrawing
    } else {
        safeDrawing.only(WindowInsetsSides.Vertical)
    }

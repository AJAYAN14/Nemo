package com.jian.nemo.core.ui.component.dialog

import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/**
 * 统一的弹窗背景纯色暗化遮罩配置（不启用窗口模糊）。
 */
@Composable
fun NemoWindowBlurBehind(
    blurBehindRadiusPx: Int = 0,
    dimAmount: Float = 0.36f,
) {
    val view = LocalView.current
    DisposableEffect(view, dimAmount) {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            val attrs = window.attributes
            attrs.dimAmount = dimAmount.coerceIn(0f, 1f)
            window.attributes = attrs
        }
        onDispose {
            if (window != null) {
                try {
                    val attrs = window.attributes
                    attrs.dimAmount = 0f
                    window.attributes = attrs
                } catch (_: Exception) {
                }
            }
        }
    }
}

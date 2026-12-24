package com.jian.nemo.core.ui.component.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.jian.nemo.core.designsystem.theme.NemoPrimary
import com.jian.nemo.core.domain.repository.ToggleStyle
import com.jian.nemo.core.ui.component.surface.NemoSolidToggle

/**
 * 自适应开关控件，统一渲染为纯实色非玻璃物理开关。
 */
@Composable
fun NemoAdaptiveToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    style: ToggleStyle = ToggleStyle.LIQUID_GLASS,
    enabled: Boolean = true,
    activeColor: Color = NemoPrimary,
) {
    when (style) {
        ToggleStyle.LIQUID_GLASS -> {
            NemoSolidToggle(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
                accentColor = activeColor,
            )
        }
        ToggleStyle.GOOEY -> {
            NemoGooeyToggle(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = modifier,
                enabled = enabled,
                activeColor = activeColor,
            )
        }
    }
}

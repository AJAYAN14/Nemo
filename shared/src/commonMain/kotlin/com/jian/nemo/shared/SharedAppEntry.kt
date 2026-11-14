package com.jian.nemo.shared

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.screenBackground

/**
 * 跨平台 Nemo 应用共享顶层入口。
 *
 * @param modifier 外部布局修饰符。
 */
@Composable
fun SharedAppEntry(
    modifier: Modifier = Modifier
) {
    NemoTheme {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.screenBackground
        ) {
            SharedRootView()
        }
    }
}

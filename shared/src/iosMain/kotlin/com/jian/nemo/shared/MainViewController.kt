package com.jian.nemo.shared

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/**
 * 暴露给 iOS 宿主的 Compose UIViewController 入口。
 */
fun MainViewController(): UIViewController = ComposeUIViewController {
    SharedAppEntry()
}

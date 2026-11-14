package com.jian.nemo.shared.ui.navigation

/**
 * 跨平台共享主控导航 Tab 定义。
 *
 * @property route 路由标识
 * @property title 展示标题
 */
enum class SharedNavigationTab(
    val route: String,
    val title: String
) {
    LEARNING("learning", "学习"),
    LIBRARY("library", "词库"),
    STATISTICS("statistics", "统计"),
    SETTINGS("settings", "设置")
}

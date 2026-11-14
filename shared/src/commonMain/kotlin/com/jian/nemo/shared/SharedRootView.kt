package com.jian.nemo.shared

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.jian.nemo.shared.ui.components.SharedBottomBar
import com.jian.nemo.shared.ui.navigation.SharedNavigationTab
import com.jian.nemo.shared.ui.tab.SharedLearningTab
import com.jian.nemo.shared.ui.tab.SharedLibraryTab
import com.jian.nemo.shared.ui.tab.SharedSettingsTab
import com.jian.nemo.shared.ui.tab.SharedStatisticsTab

/**
 * 跨平台共享根主控视图。
 *
 * @param modifier 外部布局修饰符。
 */
@Composable
fun SharedRootView(
    modifier: Modifier = Modifier
) {
    var currentTab by remember { mutableStateOf(SharedNavigationTab.LEARNING) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            SharedBottomBar(
                currentTab = currentTab,
                onTabSelected = { newTab -> currentTab = newTab }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                SharedNavigationTab.LEARNING -> SharedLearningTab()
                SharedNavigationTab.LIBRARY -> SharedLibraryTab()
                SharedNavigationTab.STATISTICS -> SharedStatisticsTab()
                SharedNavigationTab.SETTINGS -> SharedSettingsTab()
            }
        }
    }
}

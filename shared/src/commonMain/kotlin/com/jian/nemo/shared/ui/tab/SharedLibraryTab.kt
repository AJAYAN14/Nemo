package com.jian.nemo.shared.ui.tab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoPrimary
import com.jian.nemo.core.designsystem.theme.NemoSecondary
import com.jian.nemo.core.designsystem.theme.NemoWarning

/**
 * 跨平台共享词库大厅页面。
 *
 * @param modifier 外部布局修饰符。
 */
@Composable
fun SharedLibraryTab(
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        Text(
            text = "知识库大厅",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "JLPT 官方标准分级词库与语法书",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(18.dp))

        LibraryLevelCard(level = "N5", title = "入门基础核心词", count = "650 词", progress = "95%", badgeColor = NemoSecondary)
        Spacer(modifier = Modifier.height(10.dp))
        LibraryLevelCard(level = "N4", title = "初级进阶词汇", count = "1200 词", progress = "68%", badgeColor = NemoPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        LibraryLevelCard(level = "N3", title = "中级常用表达", count = "1800 词", progress = "42%", badgeColor = NemoWarning)
        Spacer(modifier = Modifier.height(10.dp))
        LibraryLevelCard(level = "N2", title = "商务与日常高频", count = "2500 词", progress = "18%", badgeColor = NemoPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        LibraryLevelCard(level = "N1", title = "高级学术与专业表达", count = "3200 词", progress = "5%", badgeColor = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LibraryLevelCard(
    level: String,
    title: String,
    count: String,
    progress: String,
    badgeColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedRectangle(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedRectangle(10.dp))
                    .background(badgeColor.copy(alpha = 0.15f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = level,
                    color = badgeColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(modifier = Modifier.padding(start = 14.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = count,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = progress,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = badgeColor
        )
    }
}

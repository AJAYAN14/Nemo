package com.jian.nemo.feature.learning.presentation.components.srs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.screenBackground
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.ui.component.surface.NemoSolidButton

/**
 * SRS 评分按钮组件
 *
 * @param label 评分标签 (如 "重来", "良好")
 * @param time 间隔时间 (如 "< 1m", "4d")
 * @param color 按钮文字主题色
 * @param containerColor 按钮容器底色
 * @param onClick 点击回调
 */
@Composable
fun SRSRatingButton(
    label: String,
    time: String,
    color: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    NemoSolidButton(
        onClick = onClick,
        backgroundColor = containerColor,
        shape = RoundedRectangle(16.dp),
        elevation = 0.dp,
        contentPadding = PaddingValues(0.dp),
        enabled = enabled,
        modifier = modifier.height(56.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            Text(
                text = time,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = color.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun SRSRatingButtonsPreviewContent() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.screenBackground)
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        SRSActionArea(
            isAnswerShown = true,
            ratingIntervals = mapOf(
                1 to "< 1m",
                3 to "10m",
                4 to "1d",
                5 to "4d"
            ),
            onShowAnswer = {},
            onRate = {}
        )
    }
}

@Preview(name = "SRS 评分按钮 · 浅色", showBackground = true, widthDp = 390)
@Composable
private fun SRSRatingButtonsLightPreview() {
    NemoTheme(darkTheme = false) {
        SRSRatingButtonsPreviewContent()
    }
}

@Preview(name = "SRS 评分按钮 · 深色", showBackground = true, widthDp = 390)
@Composable
private fun SRSRatingButtonsDarkPreview() {
    NemoTheme(darkTheme = true) {
        SRSRatingButtonsPreviewContent()
    }
}

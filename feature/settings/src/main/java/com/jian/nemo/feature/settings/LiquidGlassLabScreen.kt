package com.jian.nemo.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.theme.NemoElevationLevel
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.SettingsPalette
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.common.TopProgressiveBlurContainer
import com.jian.nemo.core.ui.component.surface.NemoColoredSolidButton
import com.jian.nemo.core.ui.component.surface.NemoSegmentedControl
import com.jian.nemo.core.ui.component.surface.NemoSolidSlider
import com.jian.nemo.core.ui.component.surface.NemoSolidSurfaceCard
import com.jian.nemo.core.ui.component.surface.NemoSolidToggle
import com.jian.nemo.core.ui.component.surface.NemoTonalButton
import com.jian.nemo.feature.settings.components.SettingsSectionTitle
import kotlin.math.roundToInt

/**
 * 实色组件画廊，集中预览 Nemo 实色分层表面、按钮、分段器、开关与滑块。
 */
@Composable
fun LiquidGlassLabScreen(
    onNavigateBack: () -> Unit,
    isEmbedded: Boolean = false
) {
    val backgroundColor = MaterialTheme.colorScheme.screenBackground
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var selectedSegment by remember { mutableIntStateOf(0) }
    var primaryToggle by remember { mutableStateOf(true) }
    var accentToggle by remember { mutableStateOf(false) }
    var sliderProgress by remember { mutableFloatStateOf(0.65f) }
    var steppedSliderValue by remember { mutableFloatStateOf(2f) }
    var tapCount by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusBarTop + 60.dp + 16.dp,
                bottom = navBarBottom + if (isEmbedded) 104.dp else 40.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                ) {
                    SettingsSectionTitle(
                        text = "实色分层卡片",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    NemoSolidSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevationLevel = NemoElevationLevel.E1,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "NemoSolidSurfaceCard · E1",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "采用 G2 连续曲率圆角、纯实色容器与分层柔和投影，提供清晰的前后景层次。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    NemoSolidSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevationLevel = NemoElevationLevel.E2,
                        onClick = { tapCount++ },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = SystemColors.Orange,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "可交互实色卡片 · E2",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "点击体验弹性按压反馈",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "$tapCount",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                ) {
                    SettingsSectionTitle(
                        text = "实色按钮与动作控件",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    NemoSolidSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NemoTonalButton(
                                    onClick = { tapCount++ },
                                    shape = Capsule(),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_liquid_lab_btn_frosted),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                NemoTonalButton(
                                    onClick = onNavigateBack,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = com.jian.nemo.core.designsystem.R.drawable.ic_arrow_back_rounded_wght700),
                                        contentDescription = stringResource(R.string.settings_liquid_lab_btn_back),
                                        tint = LocalContentColor.current,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            NemoColoredSolidButton(
                                onClick = { tapCount++ },
                                containerColor = SettingsPalette.BackupGlassTint,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_liquid_lab_btn_colored_blue),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            NemoColoredSolidButton(
                                onClick = { tapCount++ },
                                containerColor = SettingsPalette.LiquidOrange,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_liquid_lab_btn_colored_orange),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                ) {
                    SettingsSectionTitle(
                        text = "分段控制、开关与滑块",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    NemoSolidSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            NemoSegmentedControl(
                                items = listOf("基础", "标准", "高对比"),
                                selectedIndex = selectedSegment,
                                onSelectedIndexChange = { selectedSegment = it },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = SystemColors.Blue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "品牌主色开关",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                NemoSolidToggle(
                                    checked = primaryToggle,
                                    onCheckedChange = { primaryToggle = it },
                                    accentColor = SystemColors.Blue
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "暖橙强调开关",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                NemoSolidToggle(
                                    checked = accentToggle,
                                    onCheckedChange = { accentToggle = it },
                                    accentColor = SystemColors.Orange
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "连续实色滑块",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${(sliderProgress * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                NemoSolidSlider(
                                    value = sliderProgress,
                                    onValueChange = { sliderProgress = it },
                                    activeColor = MaterialTheme.colorScheme.primary
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "步进吸附滑块",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "档位 ${steppedSliderValue.roundToInt()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SystemColors.Green
                                    )
                                }
                                NemoSolidSlider(
                                    value = steppedSliderValue,
                                    onValueChange = { steppedSliderValue = it },
                                    valueRange = 0f..4f,
                                    steps = 3,
                                    activeColor = SystemColors.Green
                                )
                            }
                        }
                    }
                }
            }
        }

        TopProgressiveBlurContainer(
            backgroundColor = backgroundColor,
            bottomPadding = 8.dp,
        ) {
            CommonHeader(
                title = stringResource(R.string.settings_liquid_lab_title),
                onBack = onNavigateBack,
                backgroundColor = Color.Transparent,
                backButtonSize = 48.dp,
                showBackButton = !isEmbedded
            )
        }
    }
}

@Preview(
    name = "实色组件画廊 · 浅色",
    showBackground = true,
    widthDp = 412,
    heightDp = 915
)
@Composable
private fun LiquidGlassLabScreenLightPreview() {
    NemoTheme(darkTheme = false) {
        LiquidGlassLabScreen(onNavigateBack = {})
    }
}

@Preview(
    name = "实色组件画廊 · 深色",
    showBackground = true,
    widthDp = 412,
    heightDp = 915
)
@Composable
private fun LiquidGlassLabScreenDarkPreview() {
    NemoTheme(darkTheme = true) {
        LiquidGlassLabScreen(onNavigateBack = {})
    }
}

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
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lens
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.SettingsPalette
import com.jian.nemo.core.designsystem.theme.UiPalette
import com.jian.nemo.core.designsystem.theme.screenBackground
import com.jian.nemo.core.ui.component.common.CommonHeader
import com.jian.nemo.core.ui.component.liquid.ClearLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.ColoredLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.component.liquid.Ios27GlassButtonStyle
import com.jian.nemo.core.ui.component.liquid.Ios27LiquidGlassButton
import com.jian.nemo.feature.settings.components.PremiumCard
import com.jian.nemo.feature.settings.components.SettingsSectionTitle
import com.jian.nemo.feature.settings.components.SquircleSettingItem
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

private const val LAB_GROUP_COUNT = 6
private const val LAB_ITEMS_PER_GROUP = 4

private val LabSampleIcons = listOf(
    Icons.Rounded.AutoAwesome,
    Icons.Rounded.Palette,
    Icons.Rounded.Layers,
    Icons.Rounded.BlurOn,
    Icons.Rounded.Tune,
    Icons.Rounded.Lens,
    Icons.Rounded.Contrast,
    Icons.Rounded.Opacity,
    Icons.Rounded.Gradient,
    Icons.Rounded.Science,
    Icons.Rounded.Visibility,
    Icons.Rounded.TouchApp
)

private val LabSampleColors = listOf(
    SettingsPalette.LiquidBlueGradEnd,
    SettingsPalette.LiquidOrange,
    SettingsPalette.LiquidGreen,
    SettingsPalette.LiquidPinkGradStart,
    SettingsPalette.LiquidPurpleGradEnd,
    SettingsPalette.LiquidCyanGradStart,
    SettingsPalette.LiquidAmberGradStart,
    SettingsPalette.BackupGlassTint
)

/**
 * 液态玻璃实验室 (Liquid Glass Lab Screen)
 *
 * 底层使用统一规范的分组长列表作为 backdrop 采样源，
 * 上层固定悬浮各款标准液态玻璃按钮，上下滑动即可直观对比折射、模糊与外缘线效果。
 */
@Composable
fun LiquidGlassLabScreen(
    onNavigateBack: () -> Unit,
    isEmbedded: Boolean = false
) {
    val backdrop = rememberLayerBackdrop()
    val backgroundColor = MaterialTheme.colorScheme.screenBackground
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // 1. 底层统一规范长列表（被 backdrop 采样源录制）
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusBarTop + 60.dp + 16.dp,
                bottom = navBarBottom + if (isEmbedded) 104.dp else 40.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            items(LAB_GROUP_COUNT) { groupIndex ->
                Column(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                ) {
                    SettingsSectionTitle(
                        text = stringResource(
                            R.string.settings_liquid_lab_format_section_title,
                            groupIndex + 1
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    PremiumCard {
                        for (itemIndex in 0 until LAB_ITEMS_PER_GROUP) {
                            val globalIndex = groupIndex * LAB_ITEMS_PER_GROUP + itemIndex
                            SquircleSettingItem(
                                icon = LabSampleIcons[globalIndex % LabSampleIcons.size],
                                iconColor = LabSampleColors[globalIndex % LabSampleColors.size],
                                title = stringResource(
                                    R.string.settings_liquid_lab_format_item_title,
                                    globalIndex + 1
                                ),
                                subtitle = stringResource(
                                    R.string.settings_liquid_lab_format_item_subtitle,
                                    groupIndex + 1
                                ),
                                clickable = false,
                                showDivider = itemIndex < LAB_ITEMS_PER_GROUP - 1
                            )
                        }
                    }
                }
            }
        }

        // 2. 固定悬浮对照按钮阵列（空白处不拦截手势，可自由滑动底层列表）
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(
                    top = statusBarTop + 60.dp + 8.dp,
                    bottom = navBarBottom + if (isEmbedded) 88.dp else 16.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                shape = RoundedRectangle(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_liquid_lab_label_drag_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ClearLiquidGlassButton(
                onClick = {},
                backdrop = backdrop,
                shape = Capsule(),
                modifier = Modifier.height(48.dp)
            ) {
                BasicText(
                    stringResource(R.string.settings_liquid_lab_btn_clear),
                    style = TextStyle(
                        MaterialTheme.colorScheme.onSurface,
                        15f.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            FrostedLiquidGlassButton(
                onClick = {},
                backdrop = backdrop,
                surfaceColor = Color.White.copy(alpha = 0.3f),
                shape = Capsule(),
                modifier = Modifier.height(48.dp)
            ) {
                BasicText(
                    stringResource(R.string.settings_liquid_lab_btn_frosted),
                    style = TextStyle(Color.Black, 15f.sp, fontWeight = FontWeight.Medium)
                )
            }

            ColoredLiquidGlassButton(
                onClick = {},
                backdrop = backdrop,
                tint = SettingsPalette.BackupGlassTint,
                surfaceColor = Color.Unspecified,
                shape = Capsule(),
                modifier = Modifier.height(48.dp)
            ) {
                BasicText(
                    stringResource(R.string.settings_liquid_lab_btn_colored_blue),
                    style = TextStyle(Color.White, 15f.sp, fontWeight = FontWeight.Medium)
                )
            }

            ColoredLiquidGlassButton(
                onClick = {},
                backdrop = backdrop,
                tint = SettingsPalette.LiquidOrange,
                surfaceColor = Color.Unspecified,
                shape = Capsule(),
                modifier = Modifier.height(48.dp)
            ) {
                BasicText(
                    stringResource(R.string.settings_liquid_lab_btn_colored_orange),
                    style = TextStyle(Color.White, 15f.sp, fontWeight = FontWeight.Medium)
                )
            }

            FrostedLiquidGlassButton(
                onClick = {},
                backdrop = backdrop,
                surfaceColor = Color.White.copy(alpha = 0.3f),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = com.jian.nemo.core.designsystem.R.drawable.ic_arrow_back_ios_wght700),
                    contentDescription = stringResource(R.string.settings_liquid_lab_btn_back),
                    tint = Color.Black,
                    modifier = Modifier.size(26.dp)
                )
            }

            Ios27LiquidGlassButton(
                onClick = {},
                backdrop = backdrop,
                style = Ios27GlassButtonStyle.Filled,
                shape = Capsule(),
                modifier = Modifier.height(48.dp)
            ) {
                BasicText(
                    stringResource(R.string.settings_liquid_lab_btn_ios27_filled),
                    style = TextStyle(
                        MaterialTheme.colorScheme.onSurface,
                        15f.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Ios27LiquidGlassButton(
                onClick = {},
                backdrop = backdrop,
                style = Ios27GlassButtonStyle.Prominent,
                shape = Capsule(),
                modifier = Modifier.height(48.dp)
            ) {
                BasicText(
                    stringResource(R.string.settings_liquid_lab_btn_ios27_prominent),
                    style = TextStyle(
                        UiPalette.PureWhite,
                        15f.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Ios27LiquidGlassButton(
                onClick = {},
                backdrop = backdrop,
                style = Ios27GlassButtonStyle.Filled,
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(R.string.settings_liquid_lab_btn_ios27_icon),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 3. 悬浮顶栏（带垂直渐变保护遮罩，读取 backdrop）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            backgroundColor.copy(alpha = 0.60f),
                            backgroundColor.copy(alpha = 0.35f),
                            backgroundColor.copy(alpha = 0.10f),
                            backgroundColor.copy(alpha = 0f)
                        )
                    )
                )
                .padding(bottom = 8.dp)
        ) {
            CommonHeader(
                title = stringResource(R.string.settings_liquid_lab_title),
                onBack = onNavigateBack,
                backgroundColor = Color.Transparent,
                backdrop = backdrop,
                backButtonSize = 48.dp,
                showBackButton = !isEmbedded
            )
        }
    }
}

@Preview(
    name = "液态玻璃实验室 · 浅色",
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
    name = "液态玻璃实验室 · 深色",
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

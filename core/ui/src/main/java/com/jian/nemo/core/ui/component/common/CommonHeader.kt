package com.jian.nemo.core.ui.component.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jian.nemo.core.ui.R
import com.jian.nemo.core.ui.component.liquid.FrostedLiquidGlassButton
import com.jian.nemo.core.ui.modifier.softCardShadow
import com.kyant.backdrop.Backdrop

/**
 * 通用带返回按钮的顶部栏组件
 *
 * 符合 Material Design 3 TopAppBar 规范
 * 适用于需要返回功能的界面，已自动处理状态栏padding
 *
 * [Important Note / 注意事项]:
 * 本组件内部使用了 `Modifier.statusBarsPadding()`。
 * 如果父容器（如 Scaffold）已经处理了 windowInsets 或 paddingValues，
 * 请务必移除父容器传递给本组件的 top padding，否则会导致双重 padding，
 * 使 Title 看起来位置偏下。
 *
 * @param title 标题文本
 * @param onBack 返回按钮回调
 * @param backgroundColor 背景颜色，默认为透明
 * @param actions 可选的右侧操作按钮
 * @param backdrop 背景采样源 (可选，用于透镜物理折射)
 * @param backButtonSize 返回按钮尺寸
 */
@Composable
fun CommonHeader(
    title: String,
    onBack: () -> Unit,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    avatarUrl: String? = null,
    username: String? = null,
    onAvatarClick: (() -> Unit)? = null,
    centerContent: @Composable (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null,
    backdrop: Backdrop? = null,
    backButtonSize: Dp = 48.dp,
    chromaticAberration: Boolean = false,
    showBackButton: Boolean = true
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = backButtonSize + 12.dp)
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 左侧：返回按钮 + 标题
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (showBackButton) {
                        FrostedLiquidGlassButton(
                            onClick = onBack,
                            backdrop = backdrop,
                            shape = CircleShape,
                            hasLens = true,
                            chromaticAberration = chromaticAberration,
                            contentPadding = PaddingValues(0.dp),
                            isInteractive = true,
                            modifier = Modifier.size(backButtonSize)
                        ) {
                            Icon(
                                painter = painterResource(id = com.jian.nemo.core.designsystem.R.drawable.ic_arrow_back_rounded_wght700),
                                contentDescription = stringResource(R.string.core_common_btn_back),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(backButtonSize * (26f / 48f))
                            )
                        }
                    }

                    if (centerContent == null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = if (showBackButton) 8.dp else 4.dp)
                        )
                    }
                }

                // 中间自定义内容（若指定）
                if (centerContent != null) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        centerContent()
                    }
                }

                // 右侧：Actions 与头像
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    actions?.invoke(this)

                    if (username != null) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clickable(enabled = onAvatarClick != null, onClick = { onAvatarClick?.invoke() }),
                            contentAlignment = Alignment.Center
                        ) {
                            com.jian.nemo.core.ui.component.AvatarImage(
                                username = username,
                                avatarPath = avatarUrl,
                                size = 36.dp,
                                borderWidth = 1.dp,
                                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.jian.nemo.core.ui.component.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jian.nemo.core.designsystem.theme.NemoElevationLevel
import com.jian.nemo.core.ui.R
import com.jian.nemo.core.ui.component.AvatarImage
import com.jian.nemo.core.ui.component.surface.NemoTonalButton

/**
 * 通用带返回按钮的实色轻拟态顶部栏组件。
 *
 * 自动处理状态栏 padding，支持共享顶栏托管与实色圆形 Tonal 返回按钮。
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
    backdrop: Any? = null,
    backButtonSize: Dp = 48.dp,
    chromaticAberration: Boolean = false,
    showBackButton: Boolean = true,
    showBottomDivider: Boolean = false,
    leadingGroups: List<SharedHeaderGroup> = emptyList(),
    trailingGroups: List<SharedHeaderGroup> = emptyList(),
) {
    val hasStructuredTrailing = trailingGroups.any { it.actions.isNotEmpty() }
    val hasTrailingActions = hasStructuredTrailing || actions != null || username != null
    val sharedActionsContent: (@Composable RowScope.() -> Unit)? = if (!hasStructuredTrailing && (actions != null || username != null)) {
        {
            actions?.invoke(this)
            if (username != null) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clickable(enabled = onAvatarClick != null, onClick = { onAvatarClick?.invoke() }),
                    contentAlignment = Alignment.Center,
                ) {
                    AvatarImage(
                        username = username,
                        avatarPath = avatarUrl,
                        size = 36.dp,
                        borderWidth = 1.dp,
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
            }
        }
    } else {
        null
    }

    val sharedEntryId = rememberRegisterSharedHeaderEntry(
        showBackButton = showBackButton,
        onBack = onBack,
        backdrop = backdrop,
        backButtonSize = backButtonSize,
        chromaticAberration = chromaticAberration,
        leadingGroups = leadingGroups,
        trailingGroups = trailingGroups,
        hasActions = hasTrailingActions,
        actionsContent = sharedActionsContent,
    )
    val isSharedHosted = sharedEntryId != null
    val sharedController = LocalSharedHeaderController.current
    val sharedActionsWidthDp = with(LocalDensity.current) {
        val widthPx = if (sharedEntryId != null) {
            sharedController?.trailingWidthPxFor(sharedEntryId) ?: 0
        } else {
            0
        }
        widthPx.toDp()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor),
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = backButtonSize + 12.dp)
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    if (showBackButton) {
                        if (isSharedHosted) {
                            Spacer(modifier = Modifier.size(backButtonSize))
                        } else {
                            NemoTonalButton(
                                onClick = onBack,
                                shape = CircleShape,
                                elevationLevel = NemoElevationLevel.None,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(backButtonSize),
                            ) {
                                Icon(
                                    painter = painterResource(
                                        id = com.jian.nemo.core.designsystem.R.drawable.ic_arrow_back_rounded_wght700,
                                    ),
                                    contentDescription = stringResource(R.string.core_common_btn_back),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(backButtonSize * (26f / 48f)),
                                )
                            }
                        }
                    }

                    if (centerContent == null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = if (showBackButton) 10.dp else 4.dp),
                        )
                    }
                }

                if (centerContent != null) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        centerContent()
                    }
                }

                if (isSharedHosted) {
                    if (hasTrailingActions && sharedActionsWidthDp > 0.dp) {
                        Spacer(modifier = Modifier.width(sharedActionsWidthDp))
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        actions?.invoke(this)

                        if (username != null) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable(enabled = onAvatarClick != null, onClick = { onAvatarClick?.invoke() }),
                                contentAlignment = Alignment.Center,
                            ) {
                                AvatarImage(
                                    username = username,
                                    avatarPath = avatarUrl,
                                    size = 36.dp,
                                    borderWidth = 1.dp,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                )
                            }
                        }
                    }
                }
            }
            if (showBottomDivider) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                )
            }
        }
    }
}

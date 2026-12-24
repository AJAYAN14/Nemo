package com.jian.nemo.core.ui.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.theme.NemoCorner
import com.jian.nemo.core.designsystem.theme.NemoElevationLevel
import com.jian.nemo.core.designsystem.theme.NemoSurfaceLevel
import com.jian.nemo.core.designsystem.theme.nemoElasticPress
import com.jian.nemo.core.designsystem.theme.nemoSurfaceBorder
import com.jian.nemo.core.designsystem.theme.nemoSurfaceShadow

/**
 * 纯实色分层卡片容器，采用 G2 连续曲率大圆角与柔和多层投影。
 */
@Composable
fun NemoSolidSurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = NemoCorner.cardShape(),
    containerColor: Color = NemoSurfaceLevel.Card.colorOf(MaterialTheme.colorScheme),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    elevationLevel: NemoElevationLevel = NemoElevationLevel.E1,
    showBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .nemoSurfaceShadow(shape = shape, level = elevationLevel)
            .clip(shape)
            .background(containerColor)
            .then(if (showBorder) Modifier.nemoSurfaceBorder(shape = shape) else Modifier)
            .then(clickModifier),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * 通用实色按钮，按压采用 ElasticPress 物理弹性膨胀。
 */
@Composable
fun NemoSolidButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = Capsule(),
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    elevation: Dp = 0.dp,
    useSoftShadow: Boolean = false,
    showBorder: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val effectiveContainerColor = if (enabled) backgroundColor else backgroundColor.copy(alpha = 0.45f)
    val effectiveContentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.38f)
    val shadowLevel = when {
        elevation >= 8.dp -> NemoElevationLevel.Dock
        elevation > 0.dp || useSoftShadow -> NemoElevationLevel.E1
        else -> NemoElevationLevel.None
    }

    Row(
        modifier = modifier
            .nemoElasticPress(enabled = enabled, maxGrowthDp = 16.dp)
            .nemoSurfaceShadow(shape = shape, level = shadowLevel, enabled = enabled)
            .clip(shape)
            .background(effectiveContainerColor)
            .then(if (showBorder) Modifier.nemoSurfaceBorder(shape = shape) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides effectiveContentColor) {
            content()
        }
    }
}

/**
 * 实色轻拟态按钮，默认无阴影无边框，按压时以弹性膨胀反馈。
 */
@Composable
fun NemoTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    containerColor: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    elevationLevel: NemoElevationLevel = NemoElevationLevel.None,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val resolvedContainer = containerColor ?: if (isDark) {
        colorScheme.surfaceContainerHigh
    } else {
        colorScheme.surface
    }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .nemoElasticPress(enabled = enabled, maxGrowthDp = 16.dp)
            .nemoSurfaceShadow(
                shape = shape,
                level = elevationLevel,
                isDark = isDark,
                enabled = enabled,
            )
            .clip(shape)
            .background(if (enabled) resolvedContainer else resolvedContainer.copy(alpha = 0.5f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) contentColor else contentColor.copy(alpha = 0.38f),
        ) {
            content()
        }
    }
}

/**
 * 实色强调填充按钮。
 */
@Composable
fun NemoColoredSolidButton(
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = Capsule(),
    elevationLevel: NemoElevationLevel = NemoElevationLevel.None,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .nemoElasticPress(enabled = enabled, maxGrowthDp = 16.dp)
            .nemoSurfaceShadow(shape = shape, level = elevationLevel, enabled = enabled)
            .clip(shape)
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.38f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) contentColor else contentColor.copy(alpha = 0.55f),
        ) {
            content()
        }
    }
}

package com.jian.nemo.core.ui.component.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoCorner
import com.jian.nemo.core.designsystem.theme.NemoElevationLevel
import com.jian.nemo.core.designsystem.theme.SystemColors
import com.jian.nemo.core.ui.component.popup.NemoAnchoredPopup
import com.jian.nemo.core.ui.component.popup.NemoPopupMenuAnchor
import com.jian.nemo.core.ui.component.popup.NemoPopupMenuDivider
import com.jian.nemo.core.ui.component.popup.NemoPopupMenuSectionLabel
import com.jian.nemo.core.ui.component.popup.NemoPopupPlacement
import com.jian.nemo.core.ui.component.popup.NemoPopupTokens
import com.jian.nemo.core.ui.component.surface.NemoMenuItemRecord
import com.jian.nemo.core.ui.component.surface.NemoSolidToggle
import com.jian.nemo.core.ui.component.surface.NemoTonalButton

val LocalLiquidMenuAnchorBounds = compositionLocalOf<MutableState<Rect?>> {
    mutableStateOf(null)
}

val LocalLiquidMenuContainerCoordinates = compositionLocalOf<MutableState<LayoutCoordinates?>> {
    mutableStateOf(null)
}

internal val MenuPressedFillLight = NemoPopupTokens.PressedFillLight
internal val MenuPressedFillDark = NemoPopupTokens.PressedFillDark

@Composable
fun NemoNativeLiquidMenuTrigger(
    items: List<NemoMenuItemRecord>,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 48.dp,
    colorScheme: String = "auto",
    menuWidth: Dp? = null,
    alignment: String = "auto",
    glass: Boolean = false,
    restingInOverlay: Boolean = true,
    iconColor: Int? = null,
    openOnLongPress: Boolean = true,
    onSelect: (item: NemoMenuItemRecord, index: Int) -> Unit = { _, _ -> },
    onLongSelect: ((item: NemoMenuItemRecord, index: Int) -> Unit)? = null,
    onOpenChange: (Boolean) -> Unit = {},
    onActiveChange: ((Boolean) -> Unit)? = null,
    contentWithOpen: (@Composable (openMenu: () -> Unit) -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val placement = if (alignment == "start") {
        NemoPopupPlacement.OverAnchorStart
    } else {
        NemoPopupPlacement.OverAnchorEnd
    }
    NemoPopupMenuAnchor(
        items = items,
        modifier = modifier.size(buttonSize),
        menuWidth = menuWidth,
        iconColor = iconColor,
        bareSource = false,
        placement = placement,
        onSelect = onSelect,
        onOpenChange = onOpenChange,
        onActiveChange = onActiveChange,
        contentWithOpen = contentWithOpen,
        content = content,
    )
}

@Composable
fun NemoNativeLiquidCapsuleMenuTrigger(
    items: List<NemoMenuItemRecord>,
    modifier: Modifier = Modifier,
    colorScheme: String = "auto",
    menuWidth: Dp? = null,
    alignment: String = "end",
    glass: Boolean = false,
    openOnLongPress: Boolean = true,
    onSelect: (item: NemoMenuItemRecord, index: Int) -> Unit = { _, _ -> },
    onLongSelect: ((item: NemoMenuItemRecord, index: Int) -> Unit)? = null,
    onOpenChange: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val placement = if (alignment == "start") {
        NemoPopupPlacement.OverAnchorStart
    } else {
        NemoPopupPlacement.OverAnchorEnd
    }
    NemoPopupMenuAnchor(
        items = items,
        modifier = modifier,
        menuWidth = menuWidth,
        iconColor = null,
        bareSource = true,
        placement = placement,
        onSelect = onSelect,
        onOpenChange = onOpenChange,
        onActiveChange = null,
        contentWithOpen = null,
        content = content,
    )
}

@Composable
fun NemoLiquidMenuButton(
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Any? = null,
    buttonSize: Dp = 48.dp,
    enableHaptic: Boolean = true,
    chromaticAberration: Boolean = false,
    content: (@Composable () -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val anchorBoundsState = LocalLiquidMenuAnchorBounds.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(buttonSize)
            .onGloballyPositioned { coordinates ->
                val bounds = coordinates.boundsInRoot()
                if (anchorBoundsState.value != bounds) {
                    anchorBoundsState.value = bounds
                }
            },
    ) {
        NemoTonalButton(
            onClick = {
                if (enableHaptic) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            },
            shape = CircleShape,
            elevationLevel = NemoElevationLevel.None,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(buttonSize),
        ) {
            if (content != null) {
                content()
            } else {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
fun NemoLiquidMenuOverlay(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Any? = null,
    menuWidth: Dp = 240.dp,
    estimatedHeight: Dp = 320.dp,
    blurRadius: Dp = 0.dp,
    refractionHeightRatio: Float = 0f,
    refractionAmountRatio: Float = 0f,
    anchorBounds: Rect? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val resolvedAnchor = anchorBounds ?: LocalLiquidMenuAnchorBounds.current.value
    NemoAnchoredPopup(
        expanded = isVisible,
        onDismissRequest = onDismiss,
        menuWidth = menuWidth,
        anchorInRoot = resolvedAnchor,
        content = content,
    )
}

@Composable
fun NemoLiquidMenuDivider(modifier: Modifier = Modifier) {
    NemoPopupMenuDivider(modifier = modifier)
}

@Composable
fun NemoLiquidMenuLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    NemoPopupMenuSectionLabel(text = text, modifier = modifier)
}

@Composable
fun NemoLiquidMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    checked: Boolean? = null,
    reservesCheck: Boolean = false,
    leadingIcon: ImageVector? = null,
    iconColor: Color? = null,
    trailingText: String? = null,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    keepOpen: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val destructiveColor = if (isDark) SystemColors.RedDark else SystemColors.Red
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressedFill = if (isDark) MenuPressedFillDark else MenuPressedFillLight

    val baseColor = if (isDestructive) destructiveColor else colorScheme.onSurface
    val contentColor = if (enabled) baseColor else baseColor.copy(alpha = 0.30f)
    val effectiveIconColor = when {
        !enabled -> baseColor.copy(alpha = 0.30f)
        isDestructive -> destructiveColor
        else -> iconColor ?: colorScheme.onSurface
    }
    val hasTrailingCheck = checked == true

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedRectangle(NemoPopupTokens.ItemRadiusDp.dp))
            .background(if (isPressed && enabled) pressedFill else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(
                start = 12.dp,
                top = NemoPopupTokens.ItemVerticalPaddingDp.dp,
                end = if (hasTrailingCheck) 8.dp else 12.dp,
                bottom = NemoPopupTokens.ItemVerticalPaddingDp.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = effectiveIconColor,
                modifier = Modifier.size(NemoPopupTokens.ItemIconSizeDp.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.sp,
                fontWeight = FontWeight.Normal,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (enabled) {
                        colorScheme.onSurfaceVariant
                    } else {
                        colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingText,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        if (hasTrailingCheck) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(NemoPopupTokens.SubmenuArrowSizeDp.dp),
            )
        }
    }
}

@Composable
fun NemoLiquidMenuToggleItem(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    iconColor: Color? = null,
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressedFill = if (isDark) MenuPressedFillDark else MenuPressedFillLight

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedRectangle(NemoCorner.Md))
            .background(if (isPressed && enabled) pressedFill else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = iconColor ?: colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = if (enabled) colorScheme.onSurface else colorScheme.onSurface.copy(alpha = 0.30f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        NemoSolidToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
fun NemoLiquidMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Any? = null,
    menuWidth: Dp = 240.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    NemoAnchoredPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        menuWidth = menuWidth,
        content = content,
    )
}

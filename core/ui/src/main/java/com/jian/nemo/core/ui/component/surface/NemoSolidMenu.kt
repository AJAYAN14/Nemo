package com.jian.nemo.core.ui.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.launch
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoCorner
import com.jian.nemo.core.designsystem.theme.NemoElevationLevel
import com.jian.nemo.core.ui.component.common.MenuPressedFillDark
import com.jian.nemo.core.ui.component.common.MenuPressedFillLight
import com.jian.nemo.core.ui.component.popup.NemoAnchoredPopup
import com.jian.nemo.core.ui.component.popup.NemoPopupMenuDivider
import com.jian.nemo.core.ui.component.popup.NemoPopupTokens

/**
 * 纯实色菜单记录项模型
 */
data class NemoMenuItemRecord(
    val id: String = "",
    val title: String = "",
    val subtitle: String? = null,
    val icon: String? = null,
    val iconPath: String? = null,
    val iconSlot: Int? = null,
    val checked: Boolean? = null,
    val destructive: Boolean = false,
    val disabled: Boolean = false,
    val keepOpen: Boolean = false,
    val supportsLongPress: Boolean = false,
    val separator: Boolean = false,
    val heading: Boolean = false,
    val iconColor: Int? = null,
    val children: List<NemoMenuItemRecord> = emptyList(),
    val compact: Boolean = false,
)

/**
 * 纯实色下拉菜单项模型
 */
data class NemoSolidMenuItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector? = null,
    val iconTint: Color? = null,
    val selected: Boolean = false,
    val isDestructive: Boolean = false,
    val enabled: Boolean = true,
    val hasDividerBefore: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * 实色大圆角下拉菜单，支持锚点形变展开、单层宽阴影、按压灰底高亮与跨行滑动选单。
 */
@Composable
fun NemoSolidDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<NemoSolidMenuItem>,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    minWidth: Dp = 216.dp,
    maxWidth: Dp = 280.dp,
    anchorBounds: Rect? = null,
    sourceSnapshot: ImageBitmap? = null,
    onRenderingChanged: ((Boolean) -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val pressedFill = if (isDark) MenuPressedFillDark else MenuPressedFillLight
    val haptic = LocalHapticFeedback.current
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    NemoAnchoredPopup(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        minWidth = minWidth,
        maxWidth = maxWidth,
        anchorInRoot = anchorBounds,
        sourceSnapshot = sourceSnapshot,
        onRenderingChanged = { rendering ->
            onRenderingChanged?.invoke(rendering)
            if (!rendering) {
                val action = pendingAction
                pendingAction = null
                action?.invoke()
            }
        },
        extraOffsetX = offset.x,
        extraOffsetY = offset.y,
    ) {
        val rowBounds = remember(items) { mutableStateMapOf<Int, Rect>() }
        var pressedIndex by remember(expanded) { mutableIntStateOf(-1) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(items) {
                    awaitPointerEventScope {
                        var pointerId: Long? = null
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            if (pointerId == null) {
                                val down = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                                    ?: continue
                                pointerId = down.id.value
                                val hit = rowBounds.entries.firstOrNull { (_, r) ->
                                    r.contains(down.position)
                                }?.key ?: -1
                                pressedIndex = if (hit in items.indices && items[hit].enabled) hit else -1
                                down.consume()
                            } else {
                                val change = event.changes.firstOrNull { it.id.value == pointerId }
                                    ?: continue
                                if (change.pressed) {
                                    val hit = rowBounds.entries.firstOrNull { (_, r) ->
                                        r.contains(change.position)
                                    }?.key ?: -1
                                    val nextHit = if (hit in items.indices && items[hit].enabled) hit else -1
                                    if (nextHit != pressedIndex) {
                                        if (nextHit >= 0) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        pressedIndex = nextHit
                                    }
                                    change.consume()
                                } else {
                                    val up = change.changedToUpIgnoreConsumed()
                                    val chosen = pressedIndex
                                    pointerId = null
                                    pressedIndex = -1
                                    if (up && chosen in items.indices && items[chosen].enabled) {
                                        val action = items[chosen].onClick
                                        if (sourceSnapshot != null) {
                                            pendingAction = action
                                            onDismissRequest()
                                        } else {
                                            onDismissRequest()
                                            action()
                                        }
                                    }
                                    change.consume()
                                }
                            }
                        }
                    }
                },
        ) {
            items.forEachIndexed { index, item ->
                if (item.hasDividerBefore && index > 0) {
                    NemoPopupMenuDivider()
                }
                val baseColor = if (item.isDestructive) colorScheme.error else colorScheme.onSurface
                val itemContentColor = if (item.enabled) baseColor else baseColor.copy(alpha = 0.30f)
                val isPressed = pressedIndex == index

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            rowBounds[index] = coords.boundsInParent()
                        }
                        .clip(RoundedRectangle(NemoCorner.Md))
                        .background(if (isPressed) pressedFill else Color.Transparent)
                        .padding(
                            start = 12.dp,
                            top = 9.dp,
                            end = if (item.selected) 8.dp else 12.dp,
                            bottom = 9.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.icon != null) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = if (item.enabled) (item.iconTint ?: itemContentColor) else itemContentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            letterSpacing = 0.sp,
                            fontWeight = FontWeight.Normal,
                            color = itemContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!item.subtitle.isNullOrBlank()) {
                            Text(
                                text = item.subtitle,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                letterSpacing = 0.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (item.enabled) {
                                    colorScheme.onSurfaceVariant
                                } else {
                                    colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (item.selected) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = itemContentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 圆形实色 Tonal 菜单触发器按钮。
 */
@Composable
fun NemoSolidMenuTrigger(
    items: List<NemoSolidMenuItem>,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 44.dp,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
) {
    var expanded by remember { mutableStateOf(false) }
    var isPopupRendering by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf<Rect?>(null) }
    var sourceSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    val captureLayer = rememberGraphicsLayer()
    val captureScope = rememberCoroutineScope()

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            anchorBounds = coords.boundsInRoot()
        },
    ) {
        Box(
            modifier = Modifier.drawWithContent {
                captureLayer.record { this@drawWithContent.drawContent() }
                if (!isPopupRendering) drawLayer(captureLayer)
            },
        ) {
            NemoTonalButton(
                onClick = {
                    captureScope.launch {
                        sourceSnapshot = runCatching { captureLayer.toImageBitmap() }.getOrNull()
                        expanded = true
                    }
                },
                modifier = Modifier.size(buttonSize),
                shape = CircleShape,
                contentColor = iconTint,
                elevationLevel = NemoElevationLevel.None,
                contentPadding = PaddingValues(0.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        NemoSolidDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            items = items,
            anchorBounds = anchorBounds,
            sourceSnapshot = sourceSnapshot,
            onRenderingChanged = { rendering ->
                isPopupRendering = rendering
                if (!rendering) sourceSnapshot = null
            },
        )
    }
}

/**
 * 胶囊形实色菜单触发器按钮，适用于筛选、排序等带文字的下拉入口。
 */
@Composable
fun NemoSolidCapsuleMenuTrigger(
    label: String,
    items: List<NemoSolidMenuItem>,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    var expanded by remember { mutableStateOf(false) }
    var isPopupRendering by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf<Rect?>(null) }
    var sourceSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    val captureLayer = rememberGraphicsLayer()
    val captureScope = rememberCoroutineScope()

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            anchorBounds = coords.boundsInRoot()
        },
    ) {
        Box(
            modifier = Modifier.drawWithContent {
                captureLayer.record { this@drawWithContent.drawContent() }
                if (!isPopupRendering) drawLayer(captureLayer)
            },
        ) {
            NemoTonalButton(
                onClick = {
                    captureScope.launch {
                        sourceSnapshot = runCatching { captureLayer.toImageBitmap() }.getOrNull()
                        expanded = true
                    }
                },
                shape = Capsule(),
                contentColor = contentColor,
                elevationLevel = NemoElevationLevel.None,
                modifier = Modifier.defaultMinSize(minHeight = 38.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (trailingIcon != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = contentColor.copy(alpha = 0.72f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        NemoSolidDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            items = items,
            anchorBounds = anchorBounds,
            sourceSnapshot = sourceSnapshot,
            onRenderingChanged = { rendering ->
                isPopupRendering = rendering
                if (!rendering) sourceSnapshot = null
            },
        )
    }
}

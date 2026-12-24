package com.jian.nemo.core.ui.component.popup

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoElevationLevel
import com.jian.nemo.core.designsystem.theme.NemoSurfaceLevel
import com.jian.nemo.core.ui.component.surface.NemoMenuItemRecord
import com.jian.nemo.core.ui.component.surface.NemoTonalButton
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private data class PopupMenuStep(
    val index: Int,
    val itemTopPx: Float,
    val itemHeightPx: Float,
    val cardWidthPx: Float,
)

private data class PopupMenuLevel(
    val items: List<NemoMenuItemRecord>,
    val owner: NemoMenuItemRecord?,
    val step: PopupMenuStep?,
    val topPx: Float,
    val fromWidthPx: Float,
    val minWidthPx: Float,
    val maxWidthPx: Float,
)

private const val MENU_HEADER_INDEX = -1

/**
 * 统一菜单锚点触发器：直接管理源按钮定位、离屏快照、同帧隐藏与多级子菜单弹出。
 */
@Composable
fun NemoPopupMenuAnchor(
    items: List<NemoMenuItemRecord>,
    modifier: Modifier = Modifier,
    menuWidth: Dp? = null,
    iconColor: Int? = null,
    bareSource: Boolean = false,
    placement: NemoPopupPlacement = NemoPopupPlacement.OverAnchorEnd,
    onSelect: (item: NemoMenuItemRecord, index: Int) -> Unit = { _, _ -> },
    onOpenChange: (Boolean) -> Unit = {},
    onActiveChange: ((Boolean) -> Unit)? = null,
    onAnchorBoundsChanged: ((Rect) -> Unit)? = null,
    contentWithOpen: (@Composable (openMenu: () -> Unit) -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    var isPopupRendering by remember { mutableStateOf(false) }
    var anchorInRoot by remember { mutableStateOf<Rect?>(null) }
    var sourceSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var pendingPickedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val captureLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val pressedFill = if (isDark) NemoPopupTokens.PressedFillDark else NemoPopupTokens.PressedFillLight
    val containerColor = NemoSurfaceLevel.floatingOf(colorScheme).colorOf(colorScheme)
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val cardInsetPx = with(density) { NemoPopupTokens.CardInsetDp.dp.toPx() }
    val menuMinWidthPx = with(density) { NemoPopupTokens.MinWidthDp.dp.toPx() }
    val menuMaxWidthPx = with(density) { NemoPopupTokens.MaxWidthDp.dp.toPx() }
    val fixedMenuWidthPx = menuWidth?.let { with(density) { it.toPx() } }
    val shadowBlurPx = with(density) { NemoPopupTokens.ShadowBlurDp.dp.toPx() }
    val shadowOffsetYPx = with(density) { NemoPopupTokens.ShadowOffsetYDp.dp.toPx() }

    val path = remember { mutableStateListOf<PopupMenuStep>() }
    var folding by remember { mutableStateOf(false) }
    var unfoldValue by remember { mutableFloatStateOf(1f) }
    var unfoldVelocity by remember { mutableFloatStateOf(0f) }
    var springJob by remember { mutableStateOf<Job?>(null) }
    var toggledIds by remember { mutableStateOf(emptySet<String>()) }

    fun setOpen(open: Boolean) {
        if (expanded != open) {
            if (open) {
                path.clear()
                folding = false
                unfoldValue = 1f
                unfoldVelocity = 0f
                springJob?.cancel()
                toggledIds = emptySet()
                pendingPickedAction = null
                scope.launch {
                    sourceSnapshot = runCatching { captureLayer.toImageBitmap() }.getOrNull()
                    expanded = true
                    onOpenChange(true)
                }
            } else {
                expanded = false
                onOpenChange(false)
            }
        }
    }

    fun animateUnfold(
        target: Float,
        stiffness: Float,
        dampingRatio: Float,
        onFinished: () -> Unit,
    ) {
        springJob?.cancel()
        val fromVal = unfoldValue
        val fromVel = unfoldVelocity
        springJob = scope.launch {
            var startNanos = 0L
            while (true) {
                var done = false
                withFrameNanos { frameNanos ->
                    if (startNanos == 0L) startNanos = frameNanos
                    val t = ((frameNanos - startNanos) / 1e9f).coerceAtLeast(0f)
                    val v = evalPopupSpring(t, stiffness, dampingRatio, fromVal, target, fromVel)
                    val vel = evalPopupSpringVelocity(t, stiffness, dampingRatio, fromVal, target, fromVel)
                    unfoldValue = v
                    unfoldVelocity = vel
                    if (t > 0.05f && abs(v - target) < 0.001f && abs(vel) < 0.01f) {
                        done = true
                    }
                }
                if (done) break
            }
            unfoldValue = target
            unfoldVelocity = 0f
            onFinished()
        }
    }

    fun pushSubmenu(index: Int, itemTopPx: Float, itemHeightPx: Float, cardWidthPx: Float) {
        folding = false
        path.add(
            PopupMenuStep(
                index = index,
                itemTopPx = itemTopPx,
                itemHeightPx = itemHeightPx,
                cardWidthPx = cardWidthPx,
            ),
        )
        unfoldValue = 0f
        unfoldVelocity = 0f
        animateUnfold(
            target = 1f,
            stiffness = NemoPopupTokens.UnfoldStiffness,
            dampingRatio = NemoPopupTokens.UnfoldDampingRatio,
        ) {
            if (!folding) unfoldValue = 1f
        }
    }

    fun popSubmenu() {
        if (path.isEmpty() || folding) return
        folding = true
        animateUnfold(
            target = 0f,
            stiffness = NemoPopupTokens.FoldStiffness,
            dampingRatio = 1f,
        ) {
            if (!folding || path.isEmpty()) return@animateUnfold
            folding = false
            path.removeAt(path.lastIndex)
            unfoldValue = 1f
        }
    }

    fun toggleTopSubmenu() {
        if (!folding) {
            popSubmenu()
            return
        }
        folding = false
        animateUnfold(
            target = 1f,
            stiffness = NemoPopupTokens.UnfoldStiffness,
            dampingRatio = NemoPopupTokens.UnfoldDampingRatio,
        ) {
            if (!folding) unfoldValue = 1f
        }
    }

    fun selectRecord(item: NemoMenuItemRecord, index: Int) {
        if (item.keepOpen) {
            val key = item.id.ifEmpty { "${item.title}_$index" }
            toggledIds = if (key in toggledIds) toggledIds - key else toggledIds + key
            onSelect(item, index)
            return
        }
        if (sourceSnapshot != null) {
            pendingPickedAction = { onSelect(item, index) }
            setOpen(false)
        } else {
            setOpen(false)
            onSelect(item, index)
        }
    }

    fun isRecordChecked(item: NemoMenuItemRecord, index: Int): Boolean {
        val key = item.id.ifEmpty { "${item.title}_$index" }
        return (item.checked == true) != (key in toggledIds)
    }

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            val bounds = coords.boundsInRoot()
            anchorInRoot = bounds
            onAnchorBoundsChanged?.invoke(bounds)
        },
        contentAlignment = Alignment.Center,
    ) {
        if (contentWithOpen != null && content != null) {
            contentWithOpen { setOpen(true) }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        captureLayer.record {
                            this@drawWithContent.drawContent()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        } else {
            Box(
                modifier = Modifier.drawWithContent {
                    captureLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    if (!isPopupRendering) {
                        drawLayer(captureLayer)
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                if (contentWithOpen != null) {
                    contentWithOpen { setOpen(true) }
                } else if (bareSource) {
                    Box(
                        modifier = Modifier.clickable { setOpen(true) },
                        contentAlignment = Alignment.Center,
                    ) {
                        content?.invoke()
                    }
                } else {
                    NemoTonalButton(
                        onClick = { setOpen(true) },
                        shape = CircleShape,
                        elevationLevel = NemoElevationLevel.None,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.matchParentSize(),
                    ) {
                        if (content != null) {
                            content()
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = null,
                                tint = iconColor?.let { Color(it) } ?: colorScheme.onSurface,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        }

        val levels = buildList {
            val rootMin = fixedMenuWidthPx ?: menuMinWidthPx
            val rootMax = fixedMenuWidthPx ?: menuMaxWidthPx
            add(
                PopupMenuLevel(
                    items = items,
                    owner = null,
                    step = null,
                    topPx = 0f,
                    fromWidthPx = rootMin,
                    minWidthPx = rootMin,
                    maxWidthPx = rootMax,
                ),
            )
            for (step in path) {
                val parent = last()
                if (step.index !in parent.items.indices) break
                val owner = parent.items[step.index]
                if (owner.children.isEmpty()) break
                val fromWidth = max(step.cardWidthPx, parent.minWidthPx)
                val minW = fromWidth * NemoPopupTokens.LevelWidthScale
                add(
                    PopupMenuLevel(
                        items = owner.children,
                        owner = owner,
                        step = step,
                        topPx = max(0f, step.itemTopPx - cardInsetPx),
                        fromWidthPx = fromWidth,
                        minWidthPx = minW,
                        maxWidthPx = max(minW, menuMaxWidthPx),
                    ),
                )
            }
        }
        val topIndex = levels.lastIndex
        val hasSubmenu = topIndex > 0

        NemoAnchoredPopup(
            expanded = expanded,
            onDismissRequest = {
                if (hasSubmenu) popSubmenu() else setOpen(false)
            },
            menuWidth = menuWidth,
            minWidth = NemoPopupTokens.MinWidthDp.dp,
            maxWidth = NemoPopupTokens.MaxWidthDp.dp,
            placement = placement,
            anchorInRoot = anchorInRoot,
            sourceSnapshot = sourceSnapshot,
            bareSource = bareSource,
            platterSuppressed = hasSubmenu,
            applyCardPadding = false,
            onRenderingChanged = { rendering ->
                isPopupRendering = rendering
                onActiveChange?.invoke(rendering)
                if (!rendering) {
                    sourceSnapshot = null
                    path.clear()
                    folding = false
                    unfoldValue = 1f
                    unfoldVelocity = 0f
                    springJob?.cancel()
                    val action = pendingPickedAction
                    pendingPickedAction = null
                    action?.invoke()
                }
            },
        ) {
            val levelShadowPaint = remember {
                AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    style = AndroidPaint.Style.FILL
                }
            }

            Box(contentAlignment = Alignment.TopEnd) {
                levels.forEachIndexed { levelIdx, level ->
                    val depth = topIndex - levelIdx
                    val receding = depth > 0
                    val step = if (receding) null else level.step
                    val settled = unfoldValue.coerceIn(0f, 1f)
                    val widthT = if (step == null) 1f else (settled / NemoPopupTokens.WidthSpan).coerceIn(0f, 1f)
                    val distance = if (receding) depth - 1 + settled else 0f
                    val levelScale = max(0f, 1f - NemoPopupTokens.LevelScaleStep * distance)
                    val shadowDepth = when {
                        receding -> max(NemoPopupTokens.MinShadow, 1f - distance * NemoPopupTokens.LevelShadowStep)
                        step == null -> 1f
                        else -> settled
                    }
                    val dimAlpha = min(0.4f, NemoPopupTokens.LevelFadeStep * distance)
                    val coveredIndex = if (levelIdx < topIndex) path[levelIdx].index else null
                    val pivotY = if (levelIdx < topIndex) path[levelIdx].itemTopPx - level.topPx else 0f
                    val curMinWidthDp = with(density) { lerp(level.fromWidthPx, level.minWidthPx, widthT).toDp() }
                    val curMaxWidthDp = with(density) { lerp(level.fromWidthPx, level.maxWidthPx, widthT).toDp() }
                    val topOffsetDp = with(density) { level.topPx.toDp() }
                    val grow = if (step == null) 1f else unfoldValue
                    val levelCardRadiusPx = with(density) { NemoPopupTokens.CardRadiusDp.dp.toPx() }
                    val levelItemRadiusPx = with(density) { NemoPopupTokens.ItemRadiusDp.dp.toPx() }
                    val cardRadiusPx = if (step == null) {
                        levelCardRadiusPx
                    } else {
                        max(0f, lerp(levelItemRadiusPx, levelCardRadiusPx, grow))
                    }

                    val rowBounds = remember(levelIdx, level.items) { mutableStateMapOf<Int, Rect>() }
                    var cardWidthPx by remember(levelIdx) { mutableFloatStateOf(0f) }
                    var cardHeightPx by remember(levelIdx) { mutableFloatStateOf(0f) }
                    var pressedIndex by remember(expanded, levelIdx, topIndex) { mutableIntStateOf(Int.MIN_VALUE) }
                    var dwellJob by remember(levelIdx) { mutableStateOf<Job?>(null) }
                    var landed by remember(levelIdx) { mutableStateOf(false) }

                    Box(
                        modifier = Modifier
                            .padding(top = topOffsetDp)
                            .width(IntrinsicSize.Max)
                            .widthIn(min = curMinWidthDp, max = curMaxWidthDp)
                            .onSizeChanged {
                                cardWidthPx = it.width.toFloat()
                                cardHeightPx = it.height.toFloat()
                            }
                            .graphicsLayer {
                                scaleX = levelScale
                                scaleY = levelScale
                                transformOrigin = TransformOrigin(
                                    pivotFractionX = 1f,
                                    pivotFractionY = if (cardHeightPx > 0f) (pivotY / cardHeightPx).coerceIn(0f, 1f) else 0f,
                                )
                            }
                            .then(
                                if (receding) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { popSubmenu() },
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .drawWithContent {
                                val fullBounds = Rect(0f, 0f, size.width, size.height)
                                val activeRect = if (step == null) {
                                    fullBounds
                                } else {
                                    val originTop = step.itemTopPx - level.topPx
                                    val itemRect = Rect(
                                        left = cardInsetPx,
                                        top = originTop,
                                        right = (size.width - cardInsetPx).coerceAtLeast(cardInsetPx + 1f),
                                        bottom = originTop + step.itemHeightPx,
                                    )
                                    Rect(
                                        left = lerp(itemRect.left, fullBounds.left, grow),
                                        top = lerp(itemRect.top, fullBounds.top, grow),
                                        right = lerp(itemRect.right, fullBounds.right, grow),
                                        bottom = lerp(itemRect.bottom, fullBounds.bottom, grow),
                                    )
                                }
                                val rDp = with(density) { cardRadiusPx.toDp() }.coerceAtLeast(0.dp)
                                val localShape = RoundedRectangle(rDp)
                                    .createOutline(
                                        Size(activeRect.width.coerceAtLeast(1f), activeRect.height.coerceAtLeast(1f)),
                                        layoutDirection,
                                        this,
                                    )
                                    .asPopupPath()
                                val cardPath = Path().apply {
                                    addPath(localShape, Offset(activeRect.left, activeRect.top))
                                }

                                if (hasSubmenu) {
                                    if (shadowDepth > 0.005f) {
                                        val baseAlpha = if (isDark) NemoPopupTokens.ShadowAlphaDark else NemoPopupTokens.ShadowAlphaLight
                                        clipPath(cardPath, clipOp = ClipOp.Difference) {
                                            drawIntoCanvas { canvas ->
                                                levelShadowPaint.color = Color.Black
                                                    .copy(alpha = (baseAlpha * shadowDepth).coerceIn(0f, 1f))
                                                    .toArgb()
                                                levelShadowPaint.maskFilter = BlurMaskFilter(shadowBlurPx, BlurMaskFilter.Blur.NORMAL)
                                                canvas.nativeCanvas.save()
                                                canvas.nativeCanvas.translate(0f, shadowOffsetYPx)
                                                canvas.nativeCanvas.drawPath(cardPath.asAndroidPath(), levelShadowPaint)
                                                canvas.nativeCanvas.restore()
                                                levelShadowPaint.maskFilter = null
                                            }
                                        }
                                    }
                                    drawPath(path = cardPath, color = containerColor)
                                }

                                clipPath(cardPath, clipOp = ClipOp.Intersect) {
                                    this@drawWithContent.drawContent()
                                    if (dimAlpha > 0.001f) {
                                        drawPath(path = cardPath, color = colorScheme.surface.copy(alpha = dimAlpha))
                                    }
                                }
                            },
                    ) {
                        val isActiveLevel = !receding
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(NemoPopupTokens.CardInsetDp.dp)
                                .verticalScroll(rememberScrollState())
                                .then(
                                    if (!isActiveLevel) {
                                        Modifier
                                    } else {
                                        Modifier.pointerInput(level.items, level.owner, folding) {
                                            awaitPointerEventScope {
                                                var pointerId: Long? = null

                                                fun hitRow(pos: Offset): Int {
                                                    val key = rowBounds.entries.firstOrNull { (_, r) ->
                                                        r.contains(pos)
                                                    }?.key ?: return Int.MIN_VALUE
                                                    if (key == MENU_HEADER_INDEX) return MENU_HEADER_INDEX
                                                    if (key in level.items.indices) {
                                                        val rec = level.items[key]
                                                        if (!rec.disabled && !rec.separator && !rec.heading) {
                                                            return key
                                                        }
                                                    }
                                                    return Int.MIN_VALUE
                                                }

                                                fun scheduleDwell(hit: Int) {
                                                    dwellJob?.cancel()
                                                    landed = false
                                                    val togglesSub = when {
                                                        hit == MENU_HEADER_INDEX -> !folding
                                                        hit in level.items.indices -> level.items[hit].children.isNotEmpty()
                                                        else -> false
                                                    }
                                                    if (!togglesSub) return
                                                    dwellJob = scope.launch {
                                                        delay(NemoPopupTokens.DwellMs)
                                                        if (pressedIndex != hit) return@launch
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        if (hit == MENU_HEADER_INDEX) {
                                                            toggleTopSubmenu()
                                                        } else {
                                                            val rect = rowBounds[hit]
                                                            pushSubmenu(
                                                                index = hit,
                                                                itemTopPx = (rect?.top ?: 0f) + cardInsetPx + level.topPx,
                                                                itemHeightPx = rect?.height ?: 0f,
                                                                cardWidthPx = cardWidthPx.coerceAtLeast(menuMinWidthPx),
                                                            )
                                                        }
                                                        pressedIndex = MENU_HEADER_INDEX
                                                        landed = true
                                                    }
                                                }

                                                while (true) {
                                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                                    if (pointerId == null) {
                                                        val down = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                                                            ?: continue
                                                        pointerId = down.id.value
                                                        val hit = hitRow(down.position)
                                                        pressedIndex = hit
                                                        scheduleDwell(hit)
                                                        down.consume()
                                                    } else {
                                                        val change = event.changes.firstOrNull { it.id.value == pointerId }
                                                            ?: continue
                                                        if (change.pressed) {
                                                            val hit = hitRow(change.position)
                                                            if (hit != pressedIndex) {
                                                                if (hit != Int.MIN_VALUE) {
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                                pressedIndex = hit
                                                                scheduleDwell(hit)
                                                            }
                                                            change.consume()
                                                        } else {
                                                            val up = change.changedToUpIgnoreConsumed()
                                                            val chosen = pressedIndex
                                                            val wasLanded = landed
                                                            dwellJob?.cancel()
                                                            landed = false
                                                            pointerId = null
                                                            pressedIndex = Int.MIN_VALUE
                                                            if (up && !wasLanded) {
                                                                if (chosen == MENU_HEADER_INDEX) {
                                                                    toggleTopSubmenu()
                                                                } else if (chosen in level.items.indices) {
                                                                    val item = level.items[chosen]
                                                                    if (item.children.isNotEmpty()) {
                                                                        val rect = rowBounds[chosen]
                                                                        pushSubmenu(
                                                                            index = chosen,
                                                                            itemTopPx = (rect?.top ?: 0f) + cardInsetPx + level.topPx,
                                                                            itemHeightPx = rect?.height ?: 0f,
                                                                            cardWidthPx = cardWidthPx.coerceAtLeast(menuMinWidthPx),
                                                                        )
                                                                    } else if (!item.disabled && !item.separator && !item.heading) {
                                                                        selectRecord(item, chosen)
                                                                    }
                                                                }
                                                            }
                                                            change.consume()
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                ),
                        ) {
                            if (level.owner != null) {
                                val owner = level.owner
                                val arrowDeg = if (isActiveLevel) unfoldValue.coerceIn(0f, 1f) * 90f else 90f
                                NemoPopupMenuRow(
                                    item = owner,
                                    isChecked = false,
                                    isPressed = isActiveLevel && pressedIndex == MENU_HEADER_INDEX,
                                    pressedFill = pressedFill,
                                    arrowRotationDeg = arrowDeg,
                                    modifier = Modifier.onGloballyPositioned { coords ->
                                        rowBounds[MENU_HEADER_INDEX] = coords.boundsInParent()
                                    },
                                )
                                val subItemsAlpha = if (isActiveLevel) popupSpan(unfoldValue, 0.05f, 0.4f) else 1f
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { alpha = subItemsAlpha },
                                ) {
                                    NemoPopupMenuDivider()
                                    level.items.forEachIndexed { index, item ->
                                        when {
                                            item.separator -> NemoPopupMenuDivider()
                                            item.heading -> NemoPopupMenuSectionLabel(text = item.title)
                                            else -> {
                                                NemoPopupMenuRow(
                                                    item = item,
                                                    isChecked = isRecordChecked(item, index),
                                                    isPressed = isActiveLevel && pressedIndex == index,
                                                    pressedFill = pressedFill,
                                                    modifier = Modifier
                                                        .graphicsLayer { alpha = if (index == coveredIndex) 0f else 1f }
                                                        .onGloballyPositioned { coords ->
                                                            rowBounds[index] = coords.boundsInParent()
                                                        },
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                level.items.forEachIndexed { index, item ->
                                    when {
                                        item.separator -> NemoPopupMenuDivider()
                                        item.heading -> NemoPopupMenuSectionLabel(text = item.title)
                                        else -> {
                                            NemoPopupMenuRow(
                                                item = item,
                                                isChecked = isRecordChecked(item, index),
                                                isPressed = isActiveLevel && pressedIndex == index,
                                                pressedFill = pressedFill,
                                                modifier = Modifier
                                                    .graphicsLayer { alpha = if (index == coveredIndex) 0f else 1f }
                                                    .onGloballyPositioned { coords ->
                                                        rowBounds[index] = coords.boundsInParent()
                                                    },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun NemoPopupMenuDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(NemoPopupTokens.DividerHeightDp.dp),
        contentAlignment = Alignment.Center,
    ) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
            thickness = 1.dp,
        )
    }
}

@Composable
internal fun NemoPopupMenuSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NemoPopupMenuRow(
    item: NemoMenuItemRecord,
    isChecked: Boolean,
    isPressed: Boolean,
    pressedFill: Color,
    modifier: Modifier = Modifier,
    arrowRotationDeg: Float = 0f,
) {
    val colorScheme = MaterialTheme.colorScheme
    val baseColor = if (item.destructive) colorScheme.error else colorScheme.onSurface
    val foregroundColor = if (item.disabled) baseColor.copy(alpha = 0.30f) else baseColor
    val iconVector = resolvePopupRecordIcon(item.icon)
    val hasSubItems = item.children.isNotEmpty()
    val hasTrailing = hasSubItems || isChecked

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedRectangle(NemoPopupTokens.ItemRadiusDp.dp))
            .background(if (isPressed) pressedFill else Color.Transparent)
            .padding(
                start = 12.dp,
                top = NemoPopupTokens.ItemVerticalPaddingDp.dp,
                end = if (hasTrailing) 8.dp else 12.dp,
                bottom = NemoPopupTokens.ItemVerticalPaddingDp.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconVector != null) {
            val iconTint = when {
                item.disabled -> foregroundColor
                item.destructive -> colorScheme.error
                item.iconColor != null -> Color(item.iconColor)
                else -> foregroundColor
            }
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(NemoPopupTokens.ItemIconSizeDp.dp),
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
                color = foregroundColor,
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
                    color = if (item.disabled) {
                        colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                    } else {
                        colorScheme.onSurfaceVariant
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (hasSubItems) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = foregroundColor,
                modifier = Modifier
                    .size(NemoPopupTokens.SubmenuArrowSizeDp.dp)
                    .rotate(arrowRotationDeg),
            )
        } else if (isChecked) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = foregroundColor,
                modifier = Modifier.size(NemoPopupTokens.SubmenuArrowSizeDp.dp),
            )
        }
    }
}

private fun resolvePopupRecordIcon(iconName: String?): ImageVector? = when (iconName) {
    "info" -> Icons.Rounded.Info
    "calendar" -> Icons.Rounded.CalendarMonth
    "trash" -> Icons.Rounded.DeleteOutline
    "report" -> Icons.Rounded.ReportProblem
    "volume" -> Icons.Rounded.VolumeUp
    "clock" -> Icons.Rounded.Schedule
    "flip" -> Icons.Rounded.Flip
    "pencil" -> Icons.Rounded.Edit
    "grid" -> Icons.Rounded.GridView
    "moon" -> Icons.Rounded.DarkMode
    "sun" -> Icons.Rounded.LightMode
    "folder" -> Icons.Rounded.Folder
    "filter" -> Icons.Rounded.FilterList
    "heart" -> Icons.Rounded.Favorite
    "pause" -> Icons.Rounded.Pause
    else -> null
}

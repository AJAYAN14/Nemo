package com.jian.nemo.feature.learning.presentation.components.common

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.LearningPalette
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBackground
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCardDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceSubcardDark
import com.jian.nemo.core.ui.modifier.softCardShadow
import com.jian.nemo.feature.learning.R
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private const val MIN_SAMPLE_DISTANCE_SQ = 2.25f
private const val PRESSURE_VARIATION_THRESHOLD = 0.03f

private data class StrokePoint(
    val offset: Offset,
    val pressure: Float
)

private data class SmoothSegment(
    val start: Offset,
    val end: Offset,
    val width: Float
)

private data class WhiteboardStroke(
    val points: List<StrokePoint>,
    val color: Color,
    val baseWidth: Float,
    val maxWidth: Float,
    val bounds: Rect,
    val uniformPath: Path?,
    val segments: List<SmoothSegment>
)

private sealed interface WhiteboardUndoEntry {
    data object AddLastStroke : WhiteboardUndoEntry
    data class RestoreSnapshot(val previousStrokes: List<WhiteboardStroke>) : WhiteboardUndoEntry
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NemoWhiteboard(
    wordId: Int,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 8f,
    selectedColorIndex: Int = 0,
    onSelectColorIndex: (Int) -> Unit = {},
    onClose: (() -> Unit)? = null
) {
    val strokes = remember(wordId) { mutableStateListOf<WhiteboardStroke>() }
    val undoStack = remember(wordId) { mutableStateListOf<WhiteboardUndoEntry>() }
    val currentPoints = remember(wordId) { mutableListOf<StrokePoint>() }

    // 仅笔防误触与橡皮擦状态在学习会话内跨卡片保留
    var isStylusOnlyMode by remember { mutableStateOf(false) }
    var isEraserMode by remember { mutableStateOf(false) }
    var isColorPaletteExpanded by remember(wordId) { mutableStateOf(false) }

    var currentStrokeUsesPressure by remember(wordId) { mutableStateOf(false) }
    var hoverPosition by remember(wordId) { mutableStateOf<Offset?>(null) }
    var hoverIsEraser by remember(wordId) { mutableStateOf(false) }
    var drawTrigger by remember(wordId) { mutableIntStateOf(0) }

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val penColors = remember(isDarkTheme) {
        if (isDarkTheme) {
            listOf(
                LearningPalette.WhiteboardPenPearlWhite,
                LearningPalette.WhiteboardPenNeonRed,
                LearningPalette.WhiteboardPenNeonBlue,
                LearningPalette.WhiteboardPenMintGreen
            )
        } else {
            listOf(
                LearningPalette.WhiteboardPenInkBlack,
                LearningPalette.WhiteboardPenPureRed,
                LearningPalette.WhiteboardPenLakeBlue,
                LearningPalette.WhiteboardPenGrassGreen
            )
        }
    }
    val safeColorIndex = selectedColorIndex.coerceIn(0, penColors.lastIndex)
    val currentColor = penColors[safeColorIndex]
    val latestColor by rememberUpdatedState(currentColor)
    val latestStrokeWidth by rememberUpdatedState(strokeWidth)

    val boardBg = if (isDarkTheme) NemoSurfaceCardDark else Color.White
    val toolbarBg = if (isDarkTheme) NemoSurfaceSubcardDark.copy(alpha = 0.9f) else NemoSurfaceBackground.copy(alpha = 0.9f)
    val iconTint = if (isDarkTheme) NemoSurfaceBackground else LearningPalette.WhiteboardIconDark
    val iconBtnBg = if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f)
    val activeBtnBg = MaterialTheme.colorScheme.primary
    val activeIconTint = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = modifier
            .fillMaxSize()
            .softCardShadow(borderRadius = 24.dp, isDark = isDarkTheme)
            .clip(RoundedRectangle(24.dp))
            .background(boardBg)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .drawDotGridBackground(isDarkTheme = isDarkTheme)
                .pointerInput(wordId) {
                    var activePointerId: PointerId? = null
                    var activeIsStylus = false
                    var activeIsEraser = false
                    var lastFilteredPressure = 1f
                    var lastEraserPos: Offset? = null
                    var preEraseSnapshot: List<WhiteboardStroke>? = null
                    var hasErasedAny = false

                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val baseWidth = latestStrokeWidth
                            val eraserRadius = (baseWidth * 2.2f).coerceAtLeast(18f)

                            if (activePointerId == null) {
                                // 处理悬停预览事件
                                val hoverChange = event.changes.firstOrNull {
                                    !it.pressed && (it.type == PointerType.Stylus || it.type == PointerType.Eraser)
                                }
                                when (event.type) {
                                    PointerEventType.Enter, PointerEventType.Move -> {
                                        if (hoverChange != null) {
                                            hoverPosition = hoverChange.position
                                            hoverIsEraser = isEraserMode ||
                                                hoverChange.type == PointerType.Eraser ||
                                                event.buttons.isSecondaryPressed ||
                                                event.buttons.isTertiaryPressed
                                            drawTrigger++
                                        }
                                    }
                                    PointerEventType.Exit -> {
                                        if (hoverPosition != null) {
                                            hoverPosition = null
                                            drawTrigger++
                                        }
                                    }
                                }

                                // 尝试捕获新的落笔指针
                                val down = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                                    ?: continue
                                val isStylusPointer = down.type == PointerType.Stylus ||
                                    down.type == PointerType.Eraser

                                if (isStylusPointer) {
                                    isStylusOnlyMode = true
                                } else if (isStylusOnlyMode) {
                                    // 仅笔防误触模式下忽略手指与手掌触控
                                    continue
                                }

                                down.consume()
                                isColorPaletteExpanded = false
                                activePointerId = down.id
                                activeIsStylus = down.type == PointerType.Stylus
                                activeIsEraser = isEraserMode ||
                                    down.type == PointerType.Eraser ||
                                    event.buttons.isSecondaryPressed ||
                                    event.buttons.isTertiaryPressed

                                if (activeIsEraser) {
                                    preEraseSnapshot = strokes.toList()
                                    hasErasedAny = false
                                    lastEraserPos = down.position
                                    hoverPosition = down.position
                                    hoverIsEraser = true
                                    if (eraseStrokesAlongSegment(strokes, down.position, down.position, eraserRadius)) {
                                        hasErasedAny = true
                                    }
                                } else {
                                    hoverPosition = null
                                    hoverIsEraser = false
                                    currentPoints.clear()
                                    val initialPressure = normalizeStylusPressure(
                                        rawPressure = down.pressure,
                                        previousFiltered = null,
                                        isStylus = activeIsStylus
                                    )
                                    lastFilteredPressure = initialPressure
                                    currentStrokeUsesPressure = activeIsStylus && down.pressure > 0f
                                    currentPoints.add(StrokePoint(down.position, initialPressure))
                                }
                                drawTrigger++
                            } else {
                                // 当手指书写过程中突然有电容笔落笔，立即丢弃手指误触轨迹并切换由电容笔接管
                                val incomingStylusDown = if (!activeIsStylus) {
                                    event.changes.firstOrNull {
                                        it.changedToDownIgnoreConsumed() &&
                                            (it.type == PointerType.Stylus || it.type == PointerType.Eraser)
                                    }
                                } else {
                                    null
                                }
                                if (incomingStylusDown != null) {
                                    if (activeIsEraser && hasErasedAny) {
                                        preEraseSnapshot?.let { snapshot ->
                                            strokes.clear()
                                            strokes.addAll(snapshot)
                                        }
                                    }
                                    currentPoints.clear()
                                    preEraseSnapshot = null
                                    hasErasedAny = false
                                    lastEraserPos = null
                                    isStylusOnlyMode = true
                                    isColorPaletteExpanded = false
                                    incomingStylusDown.consume()

                                    activePointerId = incomingStylusDown.id
                                    activeIsStylus = true
                                    activeIsEraser = isEraserMode ||
                                        incomingStylusDown.type == PointerType.Eraser ||
                                        event.buttons.isSecondaryPressed ||
                                        event.buttons.isTertiaryPressed

                                    if (activeIsEraser) {
                                        preEraseSnapshot = strokes.toList()
                                        hasErasedAny = false
                                        lastEraserPos = incomingStylusDown.position
                                        hoverPosition = incomingStylusDown.position
                                        hoverIsEraser = true
                                        if (eraseStrokesAlongSegment(
                                                strokes,
                                                incomingStylusDown.position,
                                                incomingStylusDown.position,
                                                eraserRadius
                                            )
                                        ) {
                                            hasErasedAny = true
                                        }
                                    } else {
                                        hoverPosition = null
                                        hoverIsEraser = false
                                        val initialPressure = normalizeStylusPressure(
                                            rawPressure = incomingStylusDown.pressure,
                                            previousFiltered = null,
                                            isStylus = true
                                        )
                                        lastFilteredPressure = initialPressure
                                        currentStrokeUsesPressure = incomingStylusDown.pressure > 0f
                                        currentPoints.add(StrokePoint(incomingStylusDown.position, initialPressure))
                                    }
                                    drawTrigger++
                                    continue
                                }

                                val change = event.changes.firstOrNull { it.id == activePointerId }
                                if (change == null) {
                                    // 异常中断时重置当前未完成状态
                                    if (activeIsEraser && hasErasedAny) {
                                        preEraseSnapshot?.let {
                                            undoStack.add(WhiteboardUndoEntry.RestoreSnapshot(it))
                                        }
                                    }
                                    currentPoints.clear()
                                    activePointerId = null
                                    preEraseSnapshot = null
                                    lastEraserPos = null
                                    hoverPosition = null
                                    drawTrigger++
                                    continue
                                }

                                if (activeIsEraser) {
                                    change.consume()
                                    var prevPos = lastEraserPos ?: change.position
                                    change.historical.forEach { hist ->
                                        if (eraseStrokesAlongSegment(strokes, prevPos, hist.position, eraserRadius)) {
                                            hasErasedAny = true
                                        }
                                        prevPos = hist.position
                                    }
                                    if (eraseStrokesAlongSegment(strokes, prevPos, change.position, eraserRadius)) {
                                        hasErasedAny = true
                                    }
                                    lastEraserPos = change.position
                                    hoverPosition = if (change.pressed) change.position else null

                                    if (!change.pressed) {
                                        if (hasErasedAny) {
                                            preEraseSnapshot?.let {
                                                undoStack.add(WhiteboardUndoEntry.RestoreSnapshot(it))
                                            }
                                        }
                                        activePointerId = null
                                        preEraseSnapshot = null
                                        lastEraserPos = null
                                    }
                                    drawTrigger++
                                } else {
                                    change.consume()
                                    val historicalList = change.historical
                                    val startPressure = lastFilteredPressure
                                    val endPressure = change.pressure
                                    val totalSteps = historicalList.size + 1
                                    historicalList.forEachIndexed { idx, hist ->
                                        val t = (idx + 1).toFloat() / totalSteps.toFloat()
                                        val interpolatedRaw = if (endPressure > 0f) {
                                            startPressure + (endPressure - startPressure) * t
                                        } else {
                                            0f
                                        }
                                        lastFilteredPressure = appendSamplePoint(
                                            target = currentPoints,
                                            offset = hist.position,
                                            rawPressure = interpolatedRaw,
                                            previousFiltered = lastFilteredPressure,
                                            isStylus = activeIsStylus,
                                            forceAppend = false
                                        )
                                    }
                                    lastFilteredPressure = appendSamplePoint(
                                        target = currentPoints,
                                        offset = change.position,
                                        rawPressure = endPressure,
                                        previousFiltered = lastFilteredPressure,
                                        isStylus = activeIsStylus,
                                        forceAppend = !change.pressed
                                    )
                                    if (activeIsStylus && endPressure > 0f) {
                                        currentStrokeUsesPressure = true
                                    }

                                    if (!change.pressed) {
                                        if (currentPoints.isNotEmpty()) {
                                            strokes.add(
                                                buildWhiteboardStroke(
                                                    points = currentPoints.toList(),
                                                    color = latestColor,
                                                    baseWidth = baseWidth,
                                                    allowPressureVariation = currentStrokeUsesPressure
                                                )
                                            )
                                            undoStack.add(WhiteboardUndoEntry.AddLastStroke)
                                        }
                                        currentPoints.clear()
                                        activePointerId = null
                                    }
                                    drawTrigger++
                                }
                            }
                        }
                    }
                }
        ) {
            drawTrigger.let { }

            strokes.forEach { stroke ->
                drawCompletedStroke(stroke)
            }

            if (currentPoints.isNotEmpty()) {
                drawLiveStroke(
                    points = currentPoints,
                    color = currentColor,
                    baseWidth = strokeWidth,
                    allowPressureVariation = currentStrokeUsesPressure
                )
            }

            hoverPosition?.let { pos ->
                drawHoverCursor(
                    center = pos,
                    isEraser = hoverIsEraser,
                    penColor = currentColor,
                    strokeWidth = strokeWidth,
                    isDarkTheme = isDarkTheme
                )
            }
        }

        // 顶部左侧工具栏 (关闭按钮 + 仅电容笔防误触开关)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onClose != null) {
                WhiteboardActionButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_hide_whiteboard),
                    iconTint = iconTint,
                    backgroundColor = iconBtnBg,
                    onClick = onClose
                )
            }
            WhiteboardActionButton(
                icon = if (isStylusOnlyMode) Icons.Rounded.Draw else Icons.Rounded.TouchApp,
                contentDescription = stringResource(R.string.action_toggle_stylus_only),
                iconTint = if (isStylusOnlyMode) activeIconTint else iconTint,
                backgroundColor = if (isStylusOnlyMode) activeBtnBg else iconBtnBg,
                onClick = { isStylusOnlyMode = !isStylusOnlyMode }
            )
        }

        // 顶部右侧工具栏 (橡皮擦模式 + 撤销 + 清空)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WhiteboardActionButton(
                icon = Icons.Rounded.AutoFixNormal,
                contentDescription = stringResource(R.string.action_toggle_eraser_mode),
                iconTint = if (isEraserMode) activeIconTint else iconTint,
                backgroundColor = if (isEraserMode) activeBtnBg else iconBtnBg,
                onClick = { isEraserMode = !isEraserMode }
            )
            if (strokes.isNotEmpty() || currentPoints.isNotEmpty() || undoStack.isNotEmpty()) {
                WhiteboardActionButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = stringResource(R.string.action_undo_whiteboard),
                    iconTint = iconTint,
                    backgroundColor = iconBtnBg,
                    onClick = {
                        if (currentPoints.isNotEmpty()) {
                            currentPoints.clear()
                        } else if (undoStack.isNotEmpty()) {
                            when (val entry = undoStack.removeAt(undoStack.lastIndex)) {
                                WhiteboardUndoEntry.AddLastStroke -> {
                                    if (strokes.isNotEmpty()) {
                                        strokes.removeAt(strokes.lastIndex)
                                    }
                                }
                                is WhiteboardUndoEntry.RestoreSnapshot -> {
                                    strokes.clear()
                                    strokes.addAll(entry.previousStrokes)
                                }
                            }
                        }
                        drawTrigger++
                    }
                )
            }
            if (strokes.isNotEmpty() || currentPoints.isNotEmpty()) {
                WhiteboardActionButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_clear_whiteboard),
                    iconTint = iconTint,
                    backgroundColor = iconBtnBg,
                    onClick = {
                        if (strokes.isNotEmpty()) {
                            undoStack.add(WhiteboardUndoEntry.RestoreSnapshot(strokes.toList()))
                        }
                        strokes.clear()
                        currentPoints.clear()
                        drawTrigger++
                    }
                )
            }
        }

        // 顶部折叠式颜色选择器 (悬浮层防止窄屏展开时被两侧按钮遮挡)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(2f)
                .padding(top = 12.dp)
                .animateContentSize(animationSpec = tween(250))
                .clip(Capsule())
                .background(toolbarBg, Capsule())
                .whiteboardTap(key = isColorPaletteExpanded) {
                    if (!isColorPaletteExpanded) {
                        isColorPaletteExpanded = true
                    }
                }
                .padding(
                    horizontal = if (isColorPaletteExpanded) 10.dp else 6.dp,
                    vertical = 4.dp
                ),
            horizontalArrangement = Arrangement.spacedBy(if (isColorPaletteExpanded) 6.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isColorPaletteExpanded) {
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(currentColor)
                            .border(
                                width = 1.5.dp,
                                color = if (isDarkTheme) Color.White.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.15f),
                                shape = CircleShape
                            )
                    )
                }
            } else {
                penColors.forEachIndexed { index, color ->
                    val isSelected = index == safeColorIndex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .whiteboardTap(key = index) {
                                onSelectColorIndex(index)
                                isEraserMode = false
                                isColorPaletteExpanded = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.1f),
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }
        }
    }
}

private fun normalizeStylusPressure(
    rawPressure: Float,
    previousFiltered: Float?,
    isStylus: Boolean
): Float {
    if (!isStylus) return 1f
    val clamped = if (rawPressure > 0f) rawPressure.coerceIn(0.05f, 1.2f) else (previousFiltered ?: 1f)
    return if (previousFiltered == null) clamped else previousFiltered * 0.45f + clamped * 0.55f
}

private fun appendSamplePoint(
    target: MutableList<StrokePoint>,
    offset: Offset,
    rawPressure: Float,
    previousFiltered: Float,
    isStylus: Boolean,
    forceAppend: Boolean
): Float {
    val filteredPressure = normalizeStylusPressure(rawPressure, previousFiltered, isStylus)
    val last = target.lastOrNull()
    if (last != null && !forceAppend) {
        val dx = offset.x - last.offset.x
        val dy = offset.y - last.offset.y
        if (dx * dx + dy * dy < MIN_SAMPLE_DISTANCE_SQ) {
            return filteredPressure
        }
    }
    target.add(StrokePoint(offset = offset, pressure = filteredPressure))
    return filteredPressure
}

private fun resolvedPressureWidth(baseWidth: Float, pressure: Float): Float {
    val clamped = pressure.coerceIn(0f, 1.2f)
    return baseWidth * (0.45f + 0.95f * clamped)
}

private fun buildWhiteboardStroke(
    points: List<StrokePoint>,
    color: Color,
    baseWidth: Float,
    allowPressureVariation: Boolean
): WhiteboardStroke {
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    var minP = Float.POSITIVE_INFINITY
    var maxP = Float.NEGATIVE_INFINITY

    points.forEach { pt ->
        minX = min(minX, pt.offset.x)
        minY = min(minY, pt.offset.y)
        maxX = max(maxX, pt.offset.x)
        maxY = max(maxY, pt.offset.y)
        minP = min(minP, pt.pressure)
        maxP = max(maxP, pt.pressure)
    }

    val hasVariation = allowPressureVariation &&
        points.size >= 2 &&
        (maxP - minP) > PRESSURE_VARIATION_THRESHOLD
    val maxStrokeWidth = if (hasVariation) {
        resolvedPressureWidth(baseWidth, maxP)
    } else {
        baseWidth
    }

    val uniformPath = if (!hasVariation && points.size >= 2) {
        buildSmoothPath(points)
    } else {
        null
    }
    val segments = if (hasVariation && points.size >= 2) {
        buildPressureSegments(points, baseWidth)
    } else {
        emptyList()
    }

    return WhiteboardStroke(
        points = points,
        color = color,
        baseWidth = baseWidth,
        maxWidth = maxStrokeWidth,
        bounds = Rect(minX, minY, maxX, maxY),
        uniformPath = uniformPath,
        segments = segments
    )
}

private fun buildSmoothPath(points: List<StrokePoint>): Path {
    return Path().apply {
        moveTo(points.first().offset.x, points.first().offset.y)
        if (points.size == 2) {
            lineTo(points[1].offset.x, points[1].offset.y)
            return@apply
        }
        for (i in 1 until points.lastIndex) {
            val current = points[i].offset
            val next = points[i + 1].offset
            val midX = (current.x + next.x) * 0.5f
            val midY = (current.y + next.y) * 0.5f
            quadraticTo(current.x, current.y, midX, midY)
        }
        val last = points.last().offset
        lineTo(last.x, last.y)
    }
}

private fun buildPressureSegments(
    points: List<StrokePoint>,
    baseWidth: Float
): List<SmoothSegment> {
    val result = ArrayList<SmoothSegment>(points.size * 2)
    var prevAnchor = points.first().offset
    var prevPressure = points.first().pressure

    for (i in 1 until points.size) {
        val control = points[i].offset
        val controlPressure = points[i].pressure
        val isLast = i == points.lastIndex
        val endAnchor = if (isLast) {
            control
        } else {
            val next = points[i + 1].offset
            Offset((control.x + next.x) * 0.5f, (control.y + next.y) * 0.5f)
        }
        val endPressure = if (isLast) {
            controlPressure
        } else {
            (controlPressure + points[i + 1].pressure) * 0.5f
        }

        val chordDx = endAnchor.x - prevAnchor.x
        val chordDy = endAnchor.y - prevAnchor.y
        val chordLen = sqrt(chordDx * chordDx + chordDy * chordDy)
        val steps = if (isLast || chordLen < 4f) {
            1
        } else {
            ceil((chordLen / 6f).toDouble()).toInt().coerceIn(2, 4)
        }

        var stepStart = prevAnchor
        for (step in 1..steps) {
            val t = step.toFloat() / steps.toFloat()
            val stepEnd = if (isLast || steps == 1) {
                endAnchor
            } else {
                val inv = 1f - t
                Offset(
                    x = inv * inv * prevAnchor.x + 2f * inv * t * control.x + t * t * endAnchor.x,
                    y = inv * inv * prevAnchor.y + 2f * inv * t * control.y + t * t * endAnchor.y
                )
            }
            val p = prevPressure + (endPressure - prevPressure) * t
            result.add(
                SmoothSegment(
                    start = stepStart,
                    end = stepEnd,
                    width = resolvedPressureWidth(baseWidth, p)
                )
            )
            stepStart = stepEnd
        }

        prevAnchor = endAnchor
        prevPressure = endPressure
    }
    return result
}

private fun Modifier.drawDotGridBackground(
    isDarkTheme: Boolean
): Modifier = drawWithCache {
    val spacingPx = 24.dp.toPx()
    val dotDiameterPx = 2.dp.toPx()
    val dotColor = if (isDarkTheme) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.12f)
    }
    val minMargin = spacingPx * 0.5f
    val points = if (size.width >= minMargin * 2f && size.height >= minMargin * 2f) {
        val cols = ((size.width - minMargin * 2f) / spacingPx).toInt() + 1
        val rows = ((size.height - minMargin * 2f) / spacingPx).toInt() + 1
        val startX = (size.width - (cols - 1) * spacingPx) * 0.5f
        val startY = (size.height - (rows - 1) * spacingPx) * 0.5f
        buildList(cols * rows) {
            for (row in 0 until rows) {
                val y = startY + row * spacingPx
                for (col in 0 until cols) {
                    add(Offset(startX + col * spacingPx, y))
                }
            }
        }
    } else {
        emptyList()
    }

    onDrawBehind {
        if (points.isNotEmpty()) {
            drawPoints(
                points = points,
                pointMode = PointMode.Points,
                color = dotColor,
                strokeWidth = dotDiameterPx,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawCompletedStroke(stroke: WhiteboardStroke) {
    if (stroke.points.isEmpty()) return
    if (stroke.points.size == 1) {
        val radius = resolvedPressureWidth(stroke.baseWidth, stroke.points.first().pressure) * 0.5f
        drawCircle(
            color = stroke.color,
            radius = radius.coerceAtLeast(1.5f),
            center = stroke.points.first().offset
        )
        return
    }

    stroke.uniformPath?.let { path ->
        drawPath(
            path = path,
            color = stroke.color,
            style = Stroke(
                width = stroke.baseWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        return
    }

    stroke.segments.forEach { seg ->
        drawLine(
            color = stroke.color,
            start = seg.start,
            end = seg.end,
            strokeWidth = seg.width,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawLiveStroke(
    points: List<StrokePoint>,
    color: Color,
    baseWidth: Float,
    allowPressureVariation: Boolean
) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        val width = if (allowPressureVariation) {
            resolvedPressureWidth(baseWidth, points.first().pressure)
        } else {
            baseWidth
        }
        drawCircle(
            color = color,
            radius = (width * 0.5f).coerceAtLeast(1.5f),
            center = points.first().offset
        )
        return
    }

    if (!allowPressureVariation) {
        drawPath(
            path = buildSmoothPath(points),
            color = color,
            style = Stroke(
                width = baseWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        return
    }

    buildPressureSegments(points, baseWidth).forEach { seg ->
        drawLine(
            color = color,
            start = seg.start,
            end = seg.end,
            strokeWidth = seg.width,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawHoverCursor(
    center: Offset,
    isEraser: Boolean,
    penColor: Color,
    strokeWidth: Float,
    isDarkTheme: Boolean
) {
    if (isEraser) {
        val radius = (strokeWidth * 2.2f).coerceAtLeast(18f)
        val borderColor = if (isDarkTheme) Color.White.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.55f)
        drawCircle(
            color = borderColor.copy(alpha = 0.1f),
            radius = radius,
            center = center
        )
        drawCircle(
            color = borderColor,
            radius = radius,
            center = center,
            style = Stroke(width = 2f)
        )
    } else {
        val radius = (strokeWidth * 0.65f).coerceAtLeast(5f)
        drawCircle(
            color = penColor.copy(alpha = 0.28f),
            radius = radius,
            center = center
        )
        drawCircle(
            color = penColor.copy(alpha = 0.85f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.6f)
        )
    }
}

private fun eraseStrokesAlongSegment(
    strokes: MutableList<WhiteboardStroke>,
    segStart: Offset,
    segEnd: Offset,
    eraserRadius: Float
): Boolean {
    if (strokes.isEmpty()) return false
    var removedAny = false
    val iterator = strokes.listIterator(strokes.size)
    while (iterator.hasPrevious()) {
        val stroke = iterator.previous()
        if (isEraserHitStroke(stroke, segStart, segEnd, eraserRadius)) {
            iterator.remove()
            removedAny = true
        }
    }
    return removedAny
}

private fun isEraserHitStroke(
    stroke: WhiteboardStroke,
    segStart: Offset,
    segEnd: Offset,
    eraserRadius: Float
): Boolean {
    val hitRadius = eraserRadius + stroke.maxWidth * 0.5f
    val hitRadiusSq = hitRadius * hitRadius
    val segMinX = min(segStart.x, segEnd.x) - hitRadius
    val segMaxX = max(segStart.x, segEnd.x) + hitRadius
    val segMinY = min(segStart.y, segEnd.y) - hitRadius
    val segMaxY = max(segStart.y, segEnd.y) + hitRadius

    val b = stroke.bounds
    if (b.right < segMinX || b.left > segMaxX || b.bottom < segMinY || b.top > segMaxY) {
        return false
    }

    val pts = stroke.points
    if (pts.isEmpty()) return false
    if (pts.size == 1) {
        return distancePointToSegmentSq(pts.first().offset, segStart, segEnd) <= hitRadiusSq
    }

    for (i in 0 until pts.lastIndex) {
        val a = pts[i].offset
        val c = pts[i + 1].offset
        if (segmentsMinDistanceSq(segStart, segEnd, a, c) <= hitRadiusSq) {
            return true
        }
    }
    return false
}

private fun distancePointToSegmentSq(p: Offset, a: Offset, b: Offset): Float {
    val abX = b.x - a.x
    val abY = b.y - a.y
    val lenSq = abX * abX + abY * abY
    if (lenSq <= 1e-6f) {
        val dx = p.x - a.x
        val dy = p.y - a.y
        return dx * dx + dy * dy
    }
    val t = (((p.x - a.x) * abX + (p.y - a.y) * abY) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * abX
    val projY = a.y + t * abY
    val dx = p.x - projX
    val dy = p.y - projY
    return dx * dx + dy * dy
}

private fun segmentsMinDistanceSq(a1: Offset, a2: Offset, b1: Offset, b2: Offset): Float {
    if (segmentsIntersect(a1, a2, b1, b2)) return 0f
    val d1 = distancePointToSegmentSq(a1, b1, b2)
    val d2 = distancePointToSegmentSq(a2, b1, b2)
    val d3 = distancePointToSegmentSq(b1, a1, a2)
    val d4 = distancePointToSegmentSq(b2, a1, a2)
    return min(min(d1, d2), min(d3, d4))
}

private fun segmentsIntersect(p1: Offset, p2: Offset, q1: Offset, q2: Offset): Boolean {
    fun cross(a: Offset, b: Offset, c: Offset): Float {
        return (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
    }

    val d1 = cross(q1, q2, p1)
    val d2 = cross(q1, q2, p2)
    val d3 = cross(p1, p2, q1)
    val d4 = cross(p1, p2, q2)

    if (((d1 > 0f && d2 < 0f) || (d1 < 0f && d2 > 0f)) &&
        ((d3 > 0f && d4 < 0f) || (d3 < 0f && d4 > 0f))
    ) {
        return true
    }
    return (abs(d1) < 1e-4f && onSegment(q1, p1, q2)) ||
        (abs(d2) < 1e-4f && onSegment(q1, p2, q2)) ||
        (abs(d3) < 1e-4f && onSegment(p1, q1, p2)) ||
        (abs(d4) < 1e-4f && onSegment(p1, q2, p2))
}

private fun onSegment(a: Offset, p: Offset, b: Offset): Boolean {
    return p.x in min(a.x, b.x)..max(a.x, b.x) &&
        p.y in min(a.y, b.y)..max(a.y, b.y)
}

@Composable
private fun WhiteboardActionButton(
    icon: ImageVector,
    contentDescription: String,
    iconTint: Color,
    backgroundColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .whiteboardTap(onTap = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun Modifier.whiteboardTap(
    key: Any? = Unit,
    slopTolerancePx: Float = 48f,
    onTap: () -> Unit
): Modifier {
    val latestOnTap by rememberUpdatedState(onTap)
    return pointerInput(key) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            val startPos = down.position
            var lastPos = startPos
            var cancelled = false
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null) {
                    cancelled = true
                    break
                }
                lastPos = change.position
                if (!change.pressed) {
                    change.consume()
                    break
                }
                change.consume()
            }
            if (!cancelled) {
                val dx = lastPos.x - startPos.x
                val dy = lastPos.y - startPos.y
                val insideBounds = lastPos.x >= -16f &&
                    lastPos.x <= size.width + 16f &&
                    lastPos.y >= -16f &&
                    lastPos.y <= size.height + 16f
                if (insideBounds || (dx * dx + dy * dy) <= slopTolerancePx * slopTolerancePx) {
                    latestOnTap()
                }
            }
        }
    }
}

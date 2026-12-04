package com.jian.nemo.feature.learning.presentation.components.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import com.jian.nemo.core.ui.modifier.softCardShadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jian.nemo.core.designsystem.theme.LearningPalette
import com.jian.nemo.core.designsystem.theme.NemoSurfaceBackground
import com.jian.nemo.core.designsystem.theme.NemoSurfaceCardDark
import com.jian.nemo.core.designsystem.theme.NemoSurfaceSubcardDark
import com.jian.nemo.feature.learning.R

// 包含颜色信息的数据类
data class ColoredPath(
    val path: Path,
    val color: Color
)

@Composable
fun NemoWhiteboard(
    wordId: Int,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 8f,
    selectedColorIndex: Int = 0,
    onSelectColorIndex: (Int) -> Unit = {},
    onClose: (() -> Unit)? = null
) {
    // 每次切换单词（wordId 变化）时，自动清空画板
    val paths = remember(wordId) { mutableStateListOf<ColoredPath>() }
    
    // 强制使用深/浅色模式自适应配置，模拟真实画板
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // 预设笔刷颜色 (根据深浅色模式自适应)
    val penColors = remember(isDarkTheme) {
        if (isDarkTheme) {
            listOf(
                LearningPalette.WhiteboardPenPearlWhite, // 珍珠白 (默认)
                LearningPalette.WhiteboardPenNeonRed,    // 霓虹红
                LearningPalette.WhiteboardPenNeonBlue,   // 霓虹蓝
                LearningPalette.WhiteboardPenMintGreen   // 薄荷绿
            )
        } else {
            listOf(
                LearningPalette.WhiteboardPenInkBlack,   // 墨黑 (默认)
                LearningPalette.WhiteboardPenPureRed,    // 正红
                LearningPalette.WhiteboardPenLakeBlue,   // 湖蓝
                LearningPalette.WhiteboardPenGrassGreen  // 草绿
            )
        }
    }
    val safeColorIndex = selectedColorIndex.coerceIn(0, penColors.lastIndex)
    val currentColor = penColors[safeColorIndex]

    // 当前正在绘制的路径
    var currentPath by remember(wordId) { mutableStateOf<Path?>(null) }
    
    // 用于触发重绘的 State (仅触发 Draw 阶段，不触发 Recomposition，极大提升跟手性)
    var drawTrigger by remember(wordId) { mutableIntStateOf(0) }

    // 背景与工具栏暗色适配
    val boardBg = if (isDarkTheme) NemoSurfaceCardDark else Color.White
    val toolbarBg = if (isDarkTheme) NemoSurfaceSubcardDark.copy(alpha = 0.9f) else NemoSurfaceBackground.copy(alpha = 0.9f)
    val iconTint = if (isDarkTheme) NemoSurfaceBackground else LearningPalette.WhiteboardIconDark
    val iconBtnBg = if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f)
    var isColorPaletteExpanded by remember(wordId) { mutableStateOf(false) }
    
    // 绘制样式
    val drawStyle = Stroke(
        width = strokeWidth,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )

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
                .pointerInput(wordId) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            isColorPaletteExpanded = false
                            currentPath = Path().apply {
                                moveTo(offset.x, offset.y)
                            }
                            drawTrigger++
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            currentPath?.lineTo(change.position.x, change.position.y)
                            drawTrigger++ // 通知 Canvas 重新绘制
                        },
                        onDragEnd = {
                            currentPath?.let {
                                paths.add(ColoredPath(path = it, color = currentColor))
                            }
                            currentPath = null
                        },
                        onDragCancel = {
                            currentPath = null
                        }
                    )
                }
        ) {
            // 读取 drawTrigger，使其与当前绘制作用域绑定
            drawTrigger.let { }

            // 绘制已经完成的路径
            paths.forEach { coloredPath ->
                drawPath(
                    path = coloredPath.path,
                    color = coloredPath.color,
                    style = drawStyle
                )
            }
            // 绘制当前正在滑动的路径
            currentPath?.let { path ->
                drawPath(
                    path = path,
                    color = currentColor,
                    style = drawStyle
                )
            }
        }

        // 顶部左侧工具栏 (退出/隐藏按钮)
        if (onClose != null) {
            WhiteboardActionButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.action_hide_whiteboard),
                iconTint = iconTint,
                backgroundColor = iconBtnBg,
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            )
        }

        // 顶部右侧工具栏 (撤销最后一笔 + 清空按钮)
        if (paths.isNotEmpty() || currentPath != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WhiteboardActionButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = stringResource(R.string.action_undo_whiteboard),
                    iconTint = iconTint,
                    backgroundColor = iconBtnBg,
                    onClick = {
                        if (currentPath != null) {
                            currentPath = null
                        } else if (paths.isNotEmpty()) {
                            paths.removeAt(paths.lastIndex)
                        }
                        drawTrigger++
                    }
                )
                WhiteboardActionButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_clear_whiteboard),
                    iconTint = iconTint,
                    backgroundColor = iconBtnBg,
                    onClick = {
                        paths.clear()
                        currentPath = null
                        drawTrigger++
                    }
                )
            }
        }

        // 顶部工具栏 (无涟漪折叠式颜色选择器：兼容平板电容笔轻点)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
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

package com.jian.nemo.feature.test.presentation.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import com.jian.nemo.core.designsystem.R as DesignR
import com.jian.nemo.core.ui.component.liquid.LiquidButton
import com.jian.nemo.feature.test.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val LEVEL_ALL_KEY = "ALL"


/**
 * BottomSheet 选择器组件 - UI/UX Pro Max 风格
 *
 * 统一采用 Grid (Column + Row) + Squircle Chips 设计
 */



/**
 * 题目数量选择器
 */
@Composable
fun QuestionCountSelector(
    options: List<Int>,
    currentValue: Int,
    onSelect: (Int) -> Unit,
    onCustom: () -> Unit,
    onCancel: () -> Unit
) {
    SelectorHeader(stringResource(R.string.test_sheet_title_question_count), onClose = onCancel)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {


        val formatQuestionCount = stringResource(R.string.test_settings_format_question_count)
        val allOptionsWithCustom = options.map { it to String.format(formatQuestionCount, it) }

        // Split into chunks of 3 for grid layout
        allOptionsWithCustom.chunked(3).forEach { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowOptions.forEach { (count, label) ->
                    PremiumSelectorChip(
                        text = label,
                        selected = count == currentValue,
                        onClick = { onSelect(count) },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Fill empty space if last row is incomplete
                if (rowOptions.size < 3) {
                    repeat(3 - rowOptions.size) {
                       Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Custom button as a separate full-width row
        PremiumCustomChip(onClick = onCustom)
    }

    Spacer(modifier = Modifier.height(16.dp))
}

/**
 * 时间限制选择器
 */
@Composable
fun TimeLimitSelector(
    options: List<Int>,
    currentValue: Int,
    onSelect: (Int) -> Unit,
    onCustom: () -> Unit,
    onCancel: () -> Unit
) {
    SelectorHeader(stringResource(R.string.test_sheet_title_time_limit), onClose = onCancel)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {


        val unlimitedText = stringResource(R.string.test_settings_time_limit_unlimited)
        val minutesFormat = stringResource(R.string.test_settings_time_limit_minutes_format)
        val displayOptions = options.map {
            it to if (it == 0) unlimitedText else String.format(minutesFormat, it)
        }

        displayOptions.chunked(3).forEach { rowOptions ->
             Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowOptions.forEach { (minutes, label) ->
                    PremiumSelectorChip(
                        text = label,
                        selected = minutes == currentValue,
                        onClick = { onSelect(minutes) },
                        modifier = Modifier.weight(1f)
                    )
                }
                 if (rowOptions.size < 3) {
                    repeat(3 - rowOptions.size) {
                       Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        PremiumCustomChip(onClick = onCustom)
    }
    Spacer(modifier = Modifier.height(16.dp))
}

/**
 * 题目来源选择器 (双行信息列表抽屉)
 */
@Composable
fun QuestionSourceSelector(
    options: List<SingleSelectOptionItem<String>>,
    currentValue: String,
    onSelect: (String) -> Unit,
    onCancel: () -> Unit
) {
    SingleSelectBottomSheet(
        title = stringResource(R.string.test_sheet_title_question_source),
        options = options,
        selectedKey = currentValue,
        onConfirm = onSelect,
        onDismiss = onCancel
    )
}

/**
 * 测试内容类型选择器 (双行信息列表抽屉)
 */
@Composable
fun ContentTypeSelector(
    options: List<SingleSelectOptionItem<String>>,
    currentValue: String,
    onSelect: (String) -> Unit,
    onCancel: () -> Unit
) {
    SingleSelectBottomSheet(
        title = stringResource(R.string.test_sheet_title_content_type),
        options = options,
        selectedKey = currentValue,
        onConfirm = onSelect,
        onDismiss = onCancel
    )
}

/**
 * 错题移除阈值选择器 (双行信息列表抽屉)
 */
@Composable
fun WrongAnswerRemovalSelector(
    options: List<SingleSelectOptionItem<Int>>,
    currentValue: Int,
    onSelect: (Int) -> Unit,
    onCancel: () -> Unit
) {
    SingleSelectBottomSheet(
        title = stringResource(R.string.test_sheet_title_removal_threshold),
        options = options,
        selectedKey = currentValue,
        onConfirm = onSelect,
        onDismiss = onCancel
    )
}



// ===== Common Components =====

@Composable
private fun SelectorHeader(title: String, onClose: (() -> Unit)? = null) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // 顶部居中 Pull Indicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
            )
        }

        // 标题栏：主标题靠左 + 右上角关闭图标
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 0.dp, top = 4.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    letterSpacing = (-0.4).sp,
                    lineHeight = 26.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            if (onClose != null) {
                LiquidButton(
                    onClick = onClose,
                    backgroundColor = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    elevation = 0.dp,
                    highlight = true,
                    isInteractive = true,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        painter = painterResource(id = DesignR.drawable.ic_google_close_rounded_bold),
                        contentDescription = stringResource(R.string.test_sheet_cd_close),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumSelectorChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        shape = RoundedRectangle(16.dp), // Squircle-ish
        color = containerColor,
        modifier = modifier.height(48.dp) // Fixed height for consistency
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium, // Larger font
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun PremiumCustomChip(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedRectangle(16.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
        modifier = Modifier
            .height(48.dp)
            .fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = stringResource(R.string.test_sheet_btn_custom),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * 题型数量行组件 - 卡片式设计
 */
@Composable
private fun QuestionTypeCountRow(
    typeName: String,
    typeKey: String,
    count: Int,
    isSupported: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Surface(
        color = if (isSupported) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        shape = RoundedRectangle(26.dp), // 对齐 PremiumCard 圆角
        border = BorderStroke(
            width = 0.5.dp,
            color = if (isSupported && count > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
        ),
        shadowElevation = if (isSupported && count > 0) 4.dp else 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 🏷️ 左侧描述区
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = typeName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold, // 强化标题感
                    color = if (isSupported) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (typeKey == "card_matching" && isSupported) {
                    Text(
                        text = stringResource(R.string.test_sheet_card_matching_group_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }

                if (!isSupported) {
                    val reasonText = when (typeKey) {
                        "typing" -> stringResource(R.string.test_sheet_reason_typing_unsupported)
                        "card_matching" -> stringResource(R.string.test_sheet_reason_matching_unsupported)
                        else -> stringResource(R.string.test_sheet_reason_general_unsupported)
                    }
                    Text(
                        text = reasonText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.alpha(0.7f)
                    )
                }
            }

            // 🔢 右侧步进器 - Flat Capsule 风格
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = RoundedRectangle(14.dp),
                modifier = Modifier.height(38.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDecrease,
                        enabled = isSupported && count > 0,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.test_sheet_cd_decrease),
                            tint = if (count > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = "$count",
                        modifier = Modifier.widthIn(min = 34.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        fontWeight = FontWeight.Black,
                        color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    IconButton(
                        onClick = onIncrease,
                        enabled = isSupported,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.test_sheet_cd_increase),
                            tint = if (isSupported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 等级选择器内容
 */
@Composable
fun LevelSelector(
    title: String,
    allLevels: List<String>,
    selectedLevels: List<String>,
    availableLevels: List<Pair<String, Int>>,
    needsRestriction: Boolean,
    emptyMessage: String,
    isAllSelected: Boolean, // 由外部 ViewModel 控制逻辑
    onLevelToggle: (String) -> Unit,
    onLevelExclusive: (String) -> Unit, // 新增：仅选此项
    onSelectAll: () -> Unit,
    onDismiss: () -> Unit,
    snackbarAction: (String) -> Unit
) {
    SelectorHeader(title, onClose = onDismiss)

    // 数据量统计
    val totalCount = remember(availableLevels) { availableLevels.sumOf { it.second } }
    // 本地化提示文字，避免在非 @Composable 回调中直接调用 stringResource
    val levelNotAvailableMsg = stringResource(R.string.test_sheet_level_no_available_content)

    // 合并“全部”选项到网格中，总共 6 个项目 (全部, N5, N4, N3, N2, N1)
    val displayLevels = remember(allLevels) { listOf(LEVEL_ALL_KEY) + allLevels }
    val rows = remember(displayLevels) { displayLevels.chunked(2) }

    // 等级网格 (双列布局，刚好 3 行)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {


        rows.forEachIndexed { rowIndex, rowLevels ->
            androidx.compose.runtime.key(rowIndex) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowLevels.forEach { levelKey ->
                        androidx.compose.runtime.key(levelKey) {
                            if (levelKey == LEVEL_ALL_KEY) {
                                PremiumLevelChip(
                                    level = stringResource(R.string.test_settings_levels_all),
                                    count = totalCount,
                                    isSelected = isAllSelected,
                                    isAvailable = true,
                                    onClick = onSelectAll,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                val isSelected = selectedLevels.contains(levelKey)
                                val isAvailable = remember(needsRestriction, availableLevels, levelKey) {
                                    if (needsRestriction) {
                                        availableLevels.any { it.first == levelKey }
                                    } else {
                                        true
                                    }
                                }
                                val count = remember(availableLevels, levelKey) {
                                    availableLevels.find { it.first == levelKey }?.second ?: 0
                                }

                                PremiumLevelChip(
                                    level = levelKey,
                                    count = count,
                                    isSelected = isSelected,
                                    isAvailable = isAvailable,
                                    onClick = {
                                        if (!isAvailable) {
                                            snackbarAction(levelNotAvailableMsg)
                                        } else {
                                            onLevelToggle(levelKey)
                                        }
                                    },
                                    onLongClick = {
                                        if (isAvailable) {
                                            onLevelExclusive(levelKey)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (rowLevels.size < 2) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(24.dp))

    // 完成按钮使用主色强调
    Button(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedRectangle(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Text(stringResource(R.string.test_common_btn_confirm), fontWeight = FontWeight.Bold, color = Color.White)
    }
}

/**
 * 现代等级选择卡片 (多选风格)
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PremiumLevelChip(
    level: String,
    count: Int,
    isSelected: Boolean,
    isAvailable: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val targetContainerColor = when {
        !isAvailable -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    }

    val targetContentColor = when {
        !isAvailable -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        isSelected -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }

    val containerColor by androidx.compose.animation.animateColorAsState(
        targetValue = targetContainerColor,
        label = "chip_container_color"
    )
    val contentColor by androidx.compose.animation.animateColorAsState(
        targetValue = targetContentColor,
        label = "chip_content_color"
    )

    Surface(
        shape = RoundedRectangle(16.dp),
        color = containerColor,
        modifier = modifier
            .height(64.dp)
            .alpha(if (isAvailable) 1f else 0.6f)
            .clip(RoundedRectangle(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = level,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = contentColor
                )
                Text(
                    text = if (isAvailable) stringResource(R.string.test_sheet_format_words_count, count) else stringResource(R.string.test_sheet_level_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(16.dp)
                )
            }
        }
    }
}

/**
 * 取消按钮（通用）
 */
@Composable
fun CancelButton(onClick: () -> Unit) {
    Text(
        text = stringResource(R.string.test_sheet_btn_cancel),
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        textAlign = TextAlign.Center
    )
}

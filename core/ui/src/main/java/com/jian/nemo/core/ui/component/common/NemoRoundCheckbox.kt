package com.jian.nemo.core.ui.component.common

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.jian.nemo.core.ui.R
import com.jian.nemo.core.ui.component.common.stylusButtonEnhancement
import com.jian.nemo.core.ui.component.common.stylusHoverOverlay
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Nemo 统一规范的圆底对勾单选/多选指示器 (实心圆底白勾)
 *
 * - 选中状态：主题色（或自定义高亮色）实心圆底 + 白色 Check 对勾
 * - 未选状态：灰色轮廓空心圆圈（无对勾，灰色外边框，内部透明）
 *
 * @param checked 是否选中
 * @param modifier 外部修饰符
 * @param onCheckedChange 选中状态切换回调，为空时作为展示指示器使用，不消费点击事件
 * @param checkedColor 选中时的填充与边框颜色（默认 MaterialTheme 主题色）
 * @param uncheckedBorderColor 未选中时的轮廓边框颜色
 * @param size 控件整体外径（默认 22.dp，阅读理解等紧凑场景可设为 18.dp）
 * @param checkSize 内部白色对勾图标尺寸（默认 14.dp，紧凑场景可设为 12.dp）
 * @param borderWidth 未选中时的边框线宽（默认 1.5.dp）
 */
@Composable
fun NemoRoundCheckbox(
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    checkedColor: Color = MaterialTheme.colorScheme.primary,
    uncheckedBorderColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
    size: Dp = 22.dp,
    checkSize: Dp = 14.dp,
    borderWidth: Dp = 1.5.dp
) {
    val easeOut = remember { CubicBezierEasing(0f, 0f, 0.58f, 1f) }
    val checkProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 150, easing = easeOut),
        label = "nemoRoundCheckboxProgress"
    )
    val checkPath = remember { Path() }
    val drawnPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    val checkedDesc = stringResource(R.string.core_ui_checkbox_cd_checked)
    val uncheckedDesc = stringResource(R.string.core_ui_checkbox_cd_unchecked)
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var isStylusHovered by remember(onCheckedChange != null) { mutableStateOf(false) }
    val hoverProgress by animateFloatAsState(
        targetValue = if (onCheckedChange != null && isStylusHovered) 1f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "nemoRoundCheckboxStylusHover"
    )
    val interactionModifier = if (onCheckedChange != null) {
        Modifier
            .stylusButtonEnhancement(
                enabled = true,
                onHoverChange = { isStylusHovered = it },
                onStylusTap = { onCheckedChange(!checked) },
                marginDp = 12.dp
            )
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange
            )
    } else {
        Modifier.semantics {
            contentDescription = if (checked) checkedDesc else uncheckedDesc
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .then(interactionModifier)
            .stylusHoverOverlay(
                shape = CircleShape,
                hoverProgress = hoverProgress,
                isDarkTheme = isDarkTheme
            )
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = this.size.minDimension
            val radius = s / 2f
            val borderPx = borderWidth.toPx()

            if (checkProgress < 1f) {
                drawCircle(
                    color = uncheckedBorderColor.copy(alpha = uncheckedBorderColor.alpha * (1f - checkProgress)),
                    radius = (radius - borderPx / 2f).coerceAtLeast(0f),
                    style = Stroke(width = borderPx),
                )
            }
            if (checkProgress > 0f) {
                drawCircle(
                    color = checkedColor.copy(alpha = checkedColor.alpha * checkProgress),
                    radius = radius,
                )
                checkPath.reset()
                checkPath.moveTo(s * 0.22f, s * 0.52f)
                checkPath.lineTo(s * 0.42f, s * 0.72f)
                checkPath.lineTo(s * 0.78f, s * 0.30f)

                pathMeasure.setPath(checkPath, false)
                drawnPath.reset()
                pathMeasure.getSegment(0f, pathMeasure.length * checkProgress, drawnPath, true)

                drawPath(
                    path = drawnPath,
                    color = Color.White,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Square,
                        join = StrokeJoin.Miter,
                    ),
                )
            }
        }
    }
}

@Preview(name = "NemoRoundCheckbox - Light Mode", showBackground = true)
@Composable
private fun NemoRoundCheckboxPreview() {
    MaterialTheme {
        Surface {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NemoRoundCheckbox(checked = true)
                Spacer(modifier = Modifier.width(16.dp))
                NemoRoundCheckbox(checked = false)
            }
        }
    }
}

@Preview(name = "NemoRoundCheckbox - Dark Mode", showBackground = true)
@Composable
private fun NemoRoundCheckboxDarkPreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NemoRoundCheckbox(checked = true)
                Spacer(modifier = Modifier.width(16.dp))
                NemoRoundCheckbox(checked = false)
            }
        }
    }
}

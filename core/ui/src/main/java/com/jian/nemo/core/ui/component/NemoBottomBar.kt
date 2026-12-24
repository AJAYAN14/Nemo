package com.jian.nemo.core.ui.component

import android.view.HapticFeedbackConstants
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.jian.nemo.core.designsystem.shape.Capsule
import com.jian.nemo.core.designsystem.theme.NemoBottomBarInactiveDark
import com.jian.nemo.core.designsystem.theme.NemoBottomBarInactiveLight
import com.jian.nemo.core.designsystem.theme.NemoElevationLevel
import com.jian.nemo.core.designsystem.theme.NemoSurfaceLevel
import com.jian.nemo.core.designsystem.theme.NemoTheme
import com.jian.nemo.core.designsystem.theme.nemoSurfaceShadow
import com.jian.nemo.core.domain.model.User
import com.jian.nemo.core.ui.R
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sqrt

private const val DOCK_BAR_HEIGHT_DP = 62f
private const val DOCK_BAR_PADDING_DP = 4f
private const val DOCK_EDGE_MARGIN_DP = 21f
private const val DOCK_SHADOW_ROOM_DP = 8f
private const val DOCK_MAX_ITEM_EXTENT_DP = 86f
private const val DOCK_MIN_CELL_DP = 54f
private const val DOCK_TITLE_ROOM_DP = 12f
private const val DOCK_CROWDED_OVERLAP_DP = 20f
private const val DOCK_MIN_FOUR_LENS_DP = 94f
private const val DOCK_ICON_SIZE_DP = 28f
private const val DOCK_LABEL_INSET_DP = 2f
private const val DOCK_LABEL_SIZE_SP = 10f
private const val DOCK_MIN_LABEL_SIZE_SP = 9f
private const val DOCK_LENS_GROWTH_DP = 8f
private const val DOCK_LENS_MAGNIFY = 0.16f
private const val DOCK_LIFT_SNAP = 0.975f
private const val DOCK_LIFT_RELEASE = 0.04f
private const val DOCK_JELLY_SPEED = 3f
private const val DOCK_JELLY_STRETCH = 0.2f
private const val DOCK_JELLY_BRAKE = 25f
private const val DOCK_JELLY_SQUASH = 0.15f
private const val DOCK_JELLY_ASPECT = 1.4f
private const val DOCK_OVERDRAG = 0.35f
private const val DOCK_PULL_LIMIT = 7f / 32f
private const val DOCK_PULL_STRETCH = 0.5f
private const val DOCK_FLING_PROJECTION_SEC = 0.100f

private data class DockSpread(
    val rest: Float,
    val reach: Float,
    val most: Float,
    val loose: Float,
    val slack: Float,
)

private val FiveSpread = DockSpread(
    rest = 8.25f,
    reach = 34f,
    most = 20f,
    loose = 22f,
    slack = 78f,
)

private fun fourSpread(shortTitles: Boolean) = DockSpread(
    rest = if (shortTitles) 40f / 3f else 28f / 3f,
    reach = 40f,
    most = 22f,
    loose = 28f,
    slack = 82f,
)

private class DockLayout(
    val insetDp: Float,
    val cellsDp: List<Float>,
    val lensesDp: List<Float>,
) {
    val centersDp: List<Float> = buildList(cellsDp.size) {
        var start = insetDp
        for (cell in cellsDp) {
            add(start + cell / 2f)
            start += cell
        }
    }

    private val last: Int get() = cellsDp.lastIndex

    fun pitchAt(position: Float): Float {
        if (last < 1) return cellsDp.firstOrNull() ?: 1f
        val index = kotlin.math.floor(position).toInt().coerceIn(0, last - 1)
        return centersDp[index + 1] - centersDp[index]
    }

    fun centerAt(position: Float): Float {
        if (cellsDp.isEmpty()) return 0f
        if (last < 1) return centersDp.first() + position * pitchAt(0f)
        val index = kotlin.math.floor(position).toInt().coerceIn(0, last - 1)
        return centersDp[index] + (position - index) * pitchAt(position)
    }

    fun lensAt(position: Float): Float {
        if (cellsDp.isEmpty()) return 0f
        val clamped = position.coerceIn(0f, last.toFloat())
        val index = kotlin.math.floor(clamped).toInt()
        if (index >= last) return lensesDp[last]
        return lerp(lensesDp[index], lensesDp[index + 1], clamped - index)
    }

    fun indexAtDx(dxDp: Float): Int {
        var end = insetDp
        for (index in 0 until last) {
            end += cellsDp[index]
            if (dxDp < end) return index
        }
        return last.coerceAtLeast(0)
    }

    fun positionOfDx(dxDp: Float): Float {
        if (cellsDp.isEmpty()) return 0f
        var index = 0
        while (index < last - 1 && dxDp > centersDp[index + 1]) {
            index++
        }
        val pitch = pitchAt(index.toFloat()).coerceAtLeast(1f)
        return index + (dxDp - centersDp[index]) / pitch
    }

    companion object {
        fun even(spanDp: Float, count: Int, lensDp: Float): DockLayout {
            if (count <= 1) {
                return DockLayout(
                    insetDp = DOCK_BAR_PADDING_DP,
                    cellsDp = if (count == 1) listOf(max(spanDp - DOCK_BAR_PADDING_DP * 2f, 0f)) else emptyList(),
                    lensesDp = if (count == 1) listOf(spanDp) else emptyList(),
                )
            }
            val overlap = (lensDp * count - spanDp) / (count - 1)
            return DockLayout(
                insetDp = overlap / 2f,
                cellsDp = List(count) { max(lensDp - overlap, 0f) },
                lensesDp = List(count) { lensDp },
            )
        }

        fun titled(spanDp: Float, roomsDp: List<Float>, overlapDp: Float): DockLayout {
            val room = max(spanDp - overlapDp, 0f)
            val total = roomsDp.sum()
            val cells = if (total <= room && total > 0f) {
                roomsDp.map { it * room / total }
            } else {
                squeeze(roomsDp, room)
            }
            return DockLayout(
                insetDp = overlapDp / 2f,
                cellsDp = cells,
                lensesDp = cells.map { it + overlapDp },
            )
        }

        private fun squeeze(rooms: List<Float>, room: Float): List<Float> {
            val floor = min(room / rooms.size, DOCK_ICON_SIZE_DP + DOCK_LABEL_INSET_DP * 2f)
            val wide = rooms.sortedDescending()
            var cut = 0f
            var taken = 0f
            for (count in 1..wide.size) {
                taken += wide[count - 1]
                cut = (taken - (room - (wide.size - count) * floor)) / count
                if (count == wide.size || wide[count] - cut <= floor) break
            }
            return rooms.map { max(it - cut, floor) }
        }

        fun compute(spanDp: Float, titleWidthsDp: List<Float>): DockLayout {
            val count = titleWidthsDp.size
            if (count <= 3) {
                return even(
                    spanDp = spanDp,
                    count = count,
                    lensDp = (spanDp + DOCK_BAR_PADDING_DP * 2f * (count - 1)) / max(count, 1),
                )
            }
            val widest = titleWidthsDp.maxOrNull() ?: 0f
            val rooms = titleWidthsDp.map { max(DOCK_MIN_CELL_DP, it + DOCK_TITLE_ROOM_DP) }
            val shortTitles = widest + DOCK_TITLE_ROOM_DP <= DOCK_MIN_CELL_DP
            val spread = if (count == 4) fourSpread(shortTitles) else FiveSpread
            val wanted = rooms.sum()
            if (spanDp < wanted + spread.slack) {
                return titled(spanDp, rooms, DOCK_CROWDED_OVERLAP_DP)
            }
            val lens = max(
                (spanDp + spread.rest * (count - 1)) / count,
                widest + spread.reach,
            )
            if ((lens * count - spanDp) / (count - 1) > spread.most) {
                return titled(spanDp, rooms, spread.loose)
            }
            return even(
                spanDp = spanDp,
                count = count,
                lensDp = if (count == 4 && shortTitles) max(lens, DOCK_MIN_FOUR_LENS_DP) else lens,
            )
        }
    }
}

private data class SpringParams(val k: Float, val c: Float) {
    companion object {
        fun withDampingRatio(stiffness: Float, ratio: Float): SpringParams {
            val c = 2f * ratio * sqrt(stiffness)
            return SpringParams(k = stiffness, c = c)
        }

        fun withDurationAndBounce(durationSec: Float, bounce: Float = 0f): SpringParams {
            val omega = (2.0 * PI / durationSec).toFloat()
            val k = omega * omega
            val ratio = (1f - bounce).coerceAtLeast(0.05f)
            return withDampingRatio(k, ratio)
        }
    }
}

private val TrackSpring = SpringParams.withDurationAndBounce(0.120f, 0f)
private val PressSpring = SpringParams.withDampingRatio(311f, 0.593f)
private val FollowSpring = SpringParams.withDampingRatio(1024f, 0.9f)
private val LiftSpring = SpringParams.withDurationAndBounce(0.250f, 0f)
private val TravelSpring = SpringParams.withDurationAndBounce(0.400f, 0.15f)
private val JellySpring = SpringParams.withDampingRatio(100f, 0.4f)

private class PhysicsChannel(initial: Float) {
    var value by mutableFloatStateOf(initial)
    var velocity = 0f
    var acceleration = 0f
    var target = initial
    var params = TravelSpring

    fun springTo(newTarget: Float, newParams: SpringParams) {
        target = newTarget
        params = newParams
    }

    fun step(dt: Float) {
        val a = params.k * (target - value) - params.c * velocity
        acceleration = a
        velocity += a * dt
        value += velocity * dt
    }

    fun isSettled(posEps: Float = 0.001f, velEps: Float = 0.005f): Boolean =
        abs(target - value) < posEps && abs(velocity) < velEps

    fun snapToTarget() {
        value = target
        velocity = 0f
        acceleration = 0f
    }
}

private fun rubberBand(overshoot: Float, limit: Float): Float {
    val pull = 1f - 1f / (abs(overshoot) * 0.55f / limit + 1f)
    return limit * pull * sign(overshoot)
}

private fun saturate(value: Float): Float = 1f - 2f / (exp(2f * value) + 1f)

/**
 * 悬浮胶囊导航栏：
 * - 动态测量标签宽度并在紧凑/均匀布局之间自适应切换，支持超宽字号自动缩放
 * - 6 通道 4ms 子步长弹簧物理（lens / lift / jelly / swell / stretch），含加速拉伸与刹车压扁
 * - 双遍 ClipPath 逐像素着色，胶囊抬起时内部图标与标题按 1 + 0.16 * lift 放大
 */
@Composable
fun NemoBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    hazeState: Any? = null,
    backdrop: Any? = null,
    glassBackdrop: Any? = null,
    enableBackdrop: Boolean = false,
    onInteractionChanged: ((Boolean) -> Unit)? = null,
    user: User? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDarkTheme = colorScheme.surface.luminance() < 0.5f
    val view = LocalView.current
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val scope = rememberCoroutineScope()

    val currentRouteState by rememberUpdatedState(currentRoute)
    val currentOnNavigateState by rememberUpdatedState(onNavigate)
    val currentOnInteractionChanged by rememberUpdatedState(onInteractionChanged)

    val tabsCount = BottomNavItem.entries.size
    val lastIndex = (tabsCount - 1).coerceAtLeast(0)
    var lastValidIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedIndex = remember(currentRoute) {
        val matchedIndex = BottomNavItem.entries.indexOfFirst { it.route == currentRoute }
        if (matchedIndex >= 0) {
            lastValidIndex = matchedIndex
            matchedIndex
        } else {
            lastValidIndex
        }
    }

    var activeTabIndex by rememberSaveable { mutableIntStateOf(selectedIndex) }

    val lensCh = remember { PhysicsChannel(selectedIndex.toFloat()) }
    val liftCh = remember { PhysicsChannel(0f) }
    val jellyCh = remember { PhysicsChannel(0f) }
    val swellCh = remember { PhysicsChannel(0f) }
    val stretchCh = remember { PhysicsChannel(0f) }

    var pointerDown by remember { mutableStateOf(false) }
    var dropping by remember { mutableStateOf(false) }
    var simWake by remember { mutableIntStateOf(0) }

    fun wake() {
        simWake++
    }

    LaunchedEffect(selectedIndex) {
        activeTabIndex = selectedIndex
        if (!pointerDown && abs(lensCh.target - selectedIndex.toFloat()) > 0.001f) {
            lensCh.springTo(selectedIndex.toFloat(), TravelSpring)
            wake()
        }
    }

    LaunchedEffect(simWake, pointerDown) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastNanos) / 1e9f).coerceIn(0f, 0.05f)
                }
                lastNanos = frameNanos

                val steps = ceil(dt / 0.004f).toInt().coerceAtLeast(1)
                val h = dt / steps
                for (i in 0 until steps) {
                    lensCh.step(h)
                    val v = lensCh.velocity
                    val braking = max(0f, -lensCh.acceleration * sign(v))
                    val jellyTarget =
                        DOCK_JELLY_STRETCH * saturate(abs(v) / DOCK_JELLY_SPEED) -
                            DOCK_JELLY_SQUASH * saturate(braking / DOCK_JELLY_BRAKE)
                    jellyCh.springTo(jellyTarget, JellySpring)
                    jellyCh.step(h)

                    if (dropping && !pointerDown &&
                        liftCh.value >= DOCK_LIFT_SNAP &&
                        abs(lensCh.target - lensCh.value) <= DOCK_LIFT_RELEASE
                    ) {
                        dropping = false
                        liftCh.springTo(0f, LiftSpring)
                    }
                    liftCh.step(h)
                    swellCh.step(h)
                    stretchCh.step(h)
                }
            }

            val allSettled = !pointerDown && !dropping &&
                lensCh.isSettled(0.001f, 0.005f) &&
                liftCh.isSettled(0.001f, 0.005f) &&
                jellyCh.isSettled(0.003f, 0.01f) &&
                swellCh.isSettled(0.001f, 0.005f) &&
                stretchCh.isSettled(0.001f, 0.005f)
            if (allSettled) {
                lensCh.snapToTarget()
                liftCh.snapToTarget()
                jellyCh.snapToTarget()
                swellCh.snapToTarget()
                stretchCh.snapToTarget()
                break
            }
        }
    }

    val tabAnimProgresses = remember(tabsCount) { List(tabsCount) { Animatable(1f) } }
    var lastAnimatedTabIndex by remember { mutableIntStateOf(selectedIndex) }
    LaunchedEffect(activeTabIndex) {
        if (activeTabIndex != lastAnimatedTabIndex) {
            lastAnimatedTabIndex = activeTabIndex
            val targetAnim = tabAnimProgresses[activeTabIndex]
            scope.launch {
                targetAnim.snapTo(0f)
                targetAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = LinearEasing),
                )
            }
        }
    }

    var hasEverBeenVisible by remember { mutableStateOf(visible) }
    if (visible && !hasEverBeenVisible) {
        hasEverBeenVisible = true
    }
    if (!hasEverBeenVisible) return

    val visibilityProgress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "nemoBottomBarVisibility",
    )
    if (!visible && visibilityProgress <= 0.001f) return

    val floatingSurface = NemoSurfaceLevel.floatingOf(colorScheme)
    val dockContainerColor = floatingSurface.colorOf(colorScheme)
    val lensBaseColor = if (isDarkTheme) {
        colorScheme.surfaceContainerHighest
    } else {
        colorScheme.background
    }
    val inactiveColor = if (isDarkTheme) NemoBottomBarInactiveDark else NemoBottomBarInactiveLight
    val activeColor = colorScheme.primary

    val textMeasurer = rememberTextMeasurer()
    val baseLabelStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.Medium,
        fontSize = DOCK_LABEL_SIZE_SP.sp,
        lineHeight = 12.sp,
    )
    val tabTitles = BottomNavItem.entries.map { stringResource(it.titleRes) }
    val titleWidthsDp = remember(tabTitles, baseLabelStyle, density) {
        tabTitles.map { title ->
            val measuredPx = textMeasurer.measure(text = title, style = baseLabelStyle, maxLines = 1).size.width
            with(density) { measuredPx.toDp().value }
        }
    }

    val barHeightDp = (DOCK_BAR_HEIGHT_DP + (density.fontScale * DOCK_LABEL_SIZE_SP - DOCK_LABEL_SIZE_SP))
        .coerceAtLeast(DOCK_BAR_HEIGHT_DP).dp
    val barMaxWidthDp = (tabsCount * DOCK_MAX_ITEM_EXTENT_DP + DOCK_BAR_PADDING_DP * 4f).dp
    val barPaddingPx = with(density) { DOCK_BAR_PADDING_DP.dp.toPx() }
    val lensGrowthPx = with(density) { DOCK_LENS_GROWTH_DP.dp.toPx() }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomMarginDp = maxOf(DOCK_EDGE_MARGIN_DP.dp, navBarBottom)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = visibilityProgress
                translationY = (1f - visibilityProgress) * with(density) { 48.dp.toPx() }
            }
            .padding(
                start = DOCK_EDGE_MARGIN_DP.dp,
                end = DOCK_EDGE_MARGIN_DP.dp,
                top = DOCK_SHADOW_ROOM_DP.dp,
                bottom = bottomMarginDp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = barMaxWidthDp)
                .fillMaxWidth()
                .height(barHeightDp),
        ) {
            val barWidthDpVal = maxWidth.value
            val barHeightDpVal = maxHeight.value
            val barWidthPx = with(density) { maxWidth.toPx() }
            val innerWidthDp = (barWidthDpVal - DOCK_BAR_PADDING_DP * 2f).coerceAtLeast(1f)
            val innerHeightPx = with(density) { (barHeightDpVal - DOCK_BAR_PADDING_DP * 2f).coerceAtLeast(1f).dp.toPx() }

            val layout = remember(innerWidthDp, titleWidthsDp) {
                DockLayout.compute(innerWidthDp, titleWidthsDp)
            }
            val labelScale = remember(layout, titleWidthsDp) {
                var scale = 1f
                titleWidthsDp.forEachIndexed { index, width ->
                    val room = (layout.cellsDp[index] - DOCK_LABEL_INSET_DP * 2f).coerceAtLeast(1f)
                    if (width > room) {
                        scale = min(scale, room / width)
                    }
                }
                max(scale, DOCK_MIN_LABEL_SIZE_SP / DOCK_LABEL_SIZE_SP)
            }

            fun positionOf(localX: Float): Float {
                val dxPx = if (isRtl) barWidthPx - localX else localX
                val dxDp = with(density) { (dxPx - barPaddingPx).toDp().value }
                val raw = layout.positionOfDx(dxDp)
                return when {
                    raw < 0f -> rubberBand(raw, DOCK_OVERDRAG)
                    raw > lastIndex -> lastIndex + rubberBand(raw - lastIndex, DOCK_OVERDRAG)
                    else -> raw
                }
            }

            fun indexAt(position: Float): Int =
                layout.indexAtDx(layout.centerAt(position)).coerceIn(0, lastIndex)

            fun currentLensRect(): Rect {
                val lift = liftCh.value
                val stretch = jellyCh.value
                val growth = lensGrowthPx * 2f * lift
                val baseLensPx = with(density) { layout.lensAt(lensCh.value).dp.toPx() }
                val w = ((baseLensPx + growth) * (1f + stretch)).coerceAtLeast(1f)
                val h = ((innerHeightPx + growth) * (1f - stretch * DOCK_JELLY_ASPECT)).coerceAtLeast(1f)
                val cx = barPaddingPx + with(density) { layout.centerAt(lensCh.value).dp.toPx() }
                val drawCx = if (isRtl) barWidthPx - cx else cx
                return Rect(
                    left = drawCx - w / 2f,
                    top = barPaddingPx + (innerHeightPx - h) / 2f,
                    right = drawCx + w / 2f,
                    bottom = barPaddingPx + (innerHeightPx + h) / 2f,
                )
            }

            val barLongestSideDp = max(barWidthDpVal, barHeightDpVal).coerceAtLeast(1f)
            val swellGrowth = min(0.25f, 16f / barLongestSideDp)
            val swell = 1f + swellGrowth * swellCh.value
            val pullPx = with(density) { stretchCh.value.dp.toPx() }
            val barScaleX = swell * (1f + abs(pullPx) / max(barWidthPx, 1f) * DOCK_PULL_STRETCH)
            val barScaleY = swell

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = barScaleX
                        scaleY = barScaleY
                        translationX = pullPx
                    }
                    .pointerInput(tabsCount, barWidthPx, isRtl, layout) {
                        awaitPointerEventScope {
                            var activePointerId: Long? = null
                            var pressedIndex: Int? = null
                            var pressX = 0f
                            var dragging = false
                            var velocityTracker: VelocityTracker? = null

                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                if (activePointerId == null) {
                                    val down = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                                        ?: continue
                                    activePointerId = down.id.value
                                    pressX = down.position.x
                                    dragging = false
                                    dropping = false
                                    pointerDown = true
                                    currentOnInteractionChanged?.invoke(true)
                                    velocityTracker = VelocityTracker().apply {
                                        addPosition(down.uptimeMillis, down.position)
                                    }

                                    val pos = positionOf(down.position.x)
                                    val idx = indexAt(pos)
                                    pressedIndex = idx
                                    swellCh.springTo(1f, PressSpring)
                                    liftCh.springTo(1f, LiftSpring)
                                    lensCh.springTo(idx.toFloat(), TravelSpring)
                                    wake()
                                    down.consume()
                                } else {
                                    val change = event.changes.firstOrNull { it.id.value == activePointerId }
                                    if (change == null) continue

                                    if (change.pressed) {
                                        velocityTracker?.addPosition(change.uptimeMillis, change.position)
                                        if (!dragging && abs(change.position.x - pressX) >= touchSlop) {
                                            dragging = true
                                        }
                                        if (dragging) {
                                            val overshootPx = change.position.x - change.position.x.coerceIn(0f, barWidthPx)
                                            val overshootDp = with(density) { overshootPx.toDp().value }
                                            stretchCh.springTo(
                                                rubberBand(overshootDp, min(barWidthDpVal, barHeightDpVal) * DOCK_PULL_LIMIT),
                                                TrackSpring,
                                            )
                                            val pos = positionOf(change.position.x)
                                            lensCh.springTo(pos, FollowSpring)
                                            val idx = indexAt(pos)
                                            if (idx != pressedIndex) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                pressedIndex = idx
                                            }
                                            wake()
                                        }
                                        change.consume()
                                    } else {
                                        val committed = change.changedToUpIgnoreConsumed()
                                        var finalIdx = pressedIndex ?: activeTabIndex
                                        if (committed && dragging && velocityTracker != null) {
                                            val vxPx = velocityTracker.calculateVelocity().x
                                            val pitchPx = with(density) { layout.pitchAt(lensCh.target).dp.toPx() }.coerceAtLeast(1f)
                                            val dir = if (isRtl) -1f else 1f
                                            val lead = (vxPx / pitchPx) * dir * DOCK_FLING_PROJECTION_SEC
                                            val flung = (lensCh.target + lead).roundToInt()
                                                .coerceIn(finalIdx - 1, finalIdx + 1)
                                                .coerceIn(0, lastIndex)
                                            if (flung != finalIdx) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                finalIdx = flung
                                            }
                                        }

                                        activePointerId = null
                                        pressedIndex = null
                                        velocityTracker = null
                                        pointerDown = false
                                        dragging = false
                                        dropping = true
                                        currentOnInteractionChanged?.invoke(false)

                                        val targetIdx = if (committed) finalIdx else activeTabIndex
                                        lensCh.springTo(targetIdx.toFloat(), TravelSpring)
                                        swellCh.springTo(0f, PressSpring)
                                        stretchCh.springTo(0f, PressSpring)
                                        if (liftCh.value >= DOCK_LIFT_SNAP &&
                                            abs(lensCh.target - lensCh.value) <= DOCK_LIFT_RELEASE
                                        ) {
                                            dropping = false
                                            liftCh.springTo(0f, LiftSpring)
                                        }
                                        wake()

                                        if (committed && targetIdx != activeTabIndex) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            activeTabIndex = targetIdx
                                            val targetRoute = BottomNavItem.entries[targetIdx].route
                                            if (targetRoute != currentRouteState) {
                                                currentOnNavigateState(targetRoute)
                                            }
                                        }
                                        change.consume()
                                    }
                                }
                            }
                        }
                    },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .nemoSurfaceShadow(shape = Capsule(), level = NemoElevationLevel.Dock, isDark = isDarkTheme)
                        .clip(Capsule())
                        .background(dockContainerColor),
                )

                val lensRect = currentLensRect()
                val liftedClamped = liftCh.value.coerceIn(0f, 1f)
                val lensColor = colorScheme.onSurface.copy(alpha = 0.08f * liftedClamped)
                    .compositeOver(lensBaseColor)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = lensColor,
                        topLeft = lensRect.topLeft,
                        size = lensRect.size,
                        cornerRadius = CornerRadius(lensRect.height / 2f, lensRect.height / 2f),
                    )
                }

                val insetDp = (DOCK_BAR_PADDING_DP + layout.insetDp).dp
                val magScale = 1f + DOCK_LENS_MAGNIFY * liftCh.value

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val r = currentLensRect()
                            val clipP = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = r,
                                        cornerRadius = CornerRadius(r.height / 2f, r.height / 2f),
                                    ),
                                )
                            }
                            clipPath(clipP, clipOp = ClipOp.Difference) {
                                this@drawWithContent.drawContent()
                            }
                        },
                ) {
                    DockItemsRow(
                        cellWidthsDp = layout.cellsDp,
                        horizontalInsetDp = insetDp,
                        labelScale = labelScale,
                        tint = inactiveColor,
                        tabAnimProgresses = tabAnimProgresses,
                        user = user,
                        primaryColor = activeColor,
                        isInsideLens = false,
                        contentScale = 1f,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val r = currentLensRect()
                            val clipP = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = r,
                                        cornerRadius = CornerRadius(r.height / 2f, r.height / 2f),
                                    ),
                                )
                            }
                            clipPath(clipP, clipOp = ClipOp.Intersect) {
                                this@drawWithContent.drawContent()
                            }
                        },
                ) {
                    DockItemsRow(
                        cellWidthsDp = layout.cellsDp,
                        horizontalInsetDp = insetDp,
                        labelScale = labelScale,
                        tint = activeColor,
                        tabAnimProgresses = tabAnimProgresses,
                        user = user,
                        primaryColor = activeColor,
                        isInsideLens = true,
                        contentScale = magScale,
                    )
                }
            }
        }
    }
}

@Composable
private fun DockItemsRow(
    cellWidthsDp: List<Float>,
    horizontalInsetDp: androidx.compose.ui.unit.Dp,
    labelScale: Float,
    tint: Color,
    tabAnimProgresses: List<Animatable<Float, *>>,
    user: User?,
    primaryColor: Color,
    isInsideLens: Boolean,
    contentScale: Float,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalInsetDp, vertical = DOCK_BAR_PADDING_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BottomNavItem.entries.forEachIndexed { index, item ->
            val tabTitle = stringResource(item.titleRes)
            val iconAnimProgress = tabAnimProgresses[index].value
            val cellWidthDp = (cellWidthsDp.getOrElse(index) { DOCK_MIN_CELL_DP }).dp
            Box(
                modifier = Modifier
                    .width(cellWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = contentScale
                        scaleY = contentScale
                    }
                    .padding(start = DOCK_LABEL_INSET_DP.dp, end = DOCK_LABEL_INSET_DP.dp, bottom = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    if (item == BottomNavItem.SETTINGS && user != null) {
                        val avatarScale = avatarBounceScale(iconAnimProgress)
                        AvatarImage(
                            username = user.username,
                            avatarPath = user.avatarUrl,
                            size = DOCK_ICON_SIZE_DP.dp,
                            borderWidth = if (isInsideLens) 1.5.dp else 0.dp,
                            borderColor = if (isInsideLens) primaryColor else Color.Transparent,
                            modifier = Modifier.graphicsLayer {
                                scaleX = avatarScale
                                scaleY = avatarScale
                            },
                        )
                    } else {
                        AnimatedBottomNavIcon(
                            item = item,
                            progress = iconAnimProgress,
                            contentDescription = if (isInsideLens) null else tabTitle,
                            tint = tint,
                            modifier = Modifier.size(DOCK_ICON_SIZE_DP.dp),
                        )
                    }
                    Text(
                        text = tabTitle,
                        color = tint,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = (DOCK_LABEL_SIZE_SP * labelScale).sp,
                            lineHeight = 12.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private val HomeRoundedFilledIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Rounded.Home.Filled",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f,
    ).addPath(
        pathData = PathParser().parsePathString(
            "M160,760L160,400Q160,381 168.5,364Q177,347 192,336L432,156Q453,140 480,140Q507,140 528,156L768,336Q783,347 791.5,364Q800,381 800,400L800,760Q800,793 776.5,816.5Q753,840 720,840L600,840Q583,840 571.5,828.5Q560,817 560,800L560,600Q560,583 548.5,571.5Q537,560 520,560L440,560Q423,560 411.5,571.5Q400,583 400,600L400,800Q400,817 388.5,828.5Q377,840 360,840L240,840Q207,840 183.5,816.5Q160,793 160,760Z",
        ).toNodes(),
        fill = SolidColor(Color.White),
    ).build()
}

enum class BottomNavItem(
    val route: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector,
) {
    LEARNING(
        route = "learning",
        titleRes = R.string.core_bottombar_tab_learning,
        icon = HomeRoundedFilledIcon,
    ),
    PROGRESS(
        route = "progress",
        titleRes = R.string.core_bottombar_tab_progress,
        icon = Icons.Rounded.BarChart,
    ),
    TEST(
        route = "test",
        titleRes = R.string.core_bottombar_tab_test,
        icon = Icons.Rounded.Interests,
    ),
    SETTINGS(
        route = "settings",
        titleRes = R.string.core_bottombar_tab_settings,
        icon = Icons.Rounded.AccountCircle,
    ),
}

/**
 * 平板横屏左侧垂直实色悬浮胶囊导航栏
 */
@Composable
fun NemoNavigationRail(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    user: User? = null,
) {
    if (!visible) return

    val colorScheme = MaterialTheme.colorScheme
    val isDarkTheme = colorScheme.surface.luminance() < 0.5f
    val view = LocalView.current

    val floatingLevel = NemoSurfaceLevel.floatingOf(colorScheme)
    val containerColor = floatingLevel.colorOf(colorScheme)
    val indicatorColor = if (isDarkTheme) {
        colorScheme.surfaceContainerHighest
    } else {
        colorScheme.background
    }
    val railInactiveColor = if (isDarkTheme) NemoBottomBarInactiveDark else NemoBottomBarInactiveLight

    val selectedIndex = remember(currentRoute) {
        BottomNavItem.entries.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    }

    val railAnimScope = rememberCoroutineScope()
    val railTabAnimProgresses = remember { List(BottomNavItem.entries.size) { Animatable(1f) } }
    var lastRailAnimatedIndex by remember { mutableIntStateOf(selectedIndex) }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex != lastRailAnimatedIndex) {
            lastRailAnimatedIndex = selectedIndex
            val targetAnim = railTabAnimProgresses[selectedIndex]
            railAnimScope.launch {
                targetAnim.snapTo(0f)
                targetAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = LinearEasing),
                )
            }
        }
    }

    val tabItemHeight = 56.dp
    val railVerticalPadding = 6.dp
    val railHorizontalPadding = 4.dp
    val railWidth = 66.dp
    val pillWidth = 58.dp

    val indicatorOffsetY by animateDpAsState(
        targetValue = tabItemHeight * selectedIndex,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 247f),
        label = "rail_indicator_offset",
    )

    Box(
        modifier = modifier.fillMaxHeight(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(railWidth)
                .wrapContentHeight()
                .nemoSurfaceShadow(shape = Capsule(), level = NemoElevationLevel.Dock, isDark = isDarkTheme)
                .clip(Capsule())
                .background(containerColor),
        ) {
            Box(
                modifier = Modifier
                    .padding(
                        top = railVerticalPadding,
                        start = railHorizontalPadding,
                        end = railHorizontalPadding,
                    )
                    .offset(y = indicatorOffsetY)
                    .width(pillWidth)
                    .height(tabItemHeight)
                    .clip(Capsule())
                    .background(indicatorColor),
            )

            Column(
                modifier = Modifier.padding(
                    vertical = railVerticalPadding,
                    horizontal = railHorizontalPadding,
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                BottomNavItem.entries.forEachIndexed { index, item ->
                    val isSelected = index == selectedIndex
                    val tabTitle = stringResource(item.titleRes)
                    val contentColor = if (isSelected) colorScheme.primary else railInactiveColor

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(tabItemHeight)
                            .clip(Capsule())
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onNavigate(item.route)
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            val railAnimProgress = railTabAnimProgresses[index].value
                            if (item == BottomNavItem.SETTINGS && user != null) {
                                val avatarScale = avatarBounceScale(railAnimProgress)
                                AvatarImage(
                                    username = user.username,
                                    avatarPath = user.avatarUrl,
                                    size = 22.dp,
                                    borderWidth = if (isSelected) 1.5.dp else 0.dp,
                                    borderColor = if (isSelected) colorScheme.primary else Color.Transparent,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = avatarScale
                                        scaleY = avatarScale
                                    },
                                )
                            } else {
                                AnimatedBottomNavIcon(
                                    item = item,
                                    progress = railAnimProgress,
                                    contentDescription = tabTitle,
                                    tint = contentColor,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Text(
                                text = tabTitle,
                                color = contentColor,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 10.sp,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedBottomNavIcon(
    item: BottomNavItem,
    progress: Float,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val homePath = remember { buildHomeBodyPath() }
    val trianglePath = remember { buildInterestsTrianglePath() }
    val heartPath = remember { buildInterestsHeartPath() }
    val shoulderPath = remember { buildProfileShoulderPath() }

    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = semanticsModifier) {
        val unit = size.minDimension / 24f
        val dx = (size.width - unit * 24f) / 2f
        val dy = (size.height - unit * 24f) / 2f

        withTransform({
            translate(left = dx, top = dy)
            scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero)
            scale(scaleX = 1.08f, scaleY = 1.08f, pivot = Offset(12f, 12f))
        }) {
            when (item) {
                BottomNavItem.LEARNING -> drawAnimatedHomeIcon(progress, tint, homePath)
                BottomNavItem.PROGRESS -> drawAnimatedProgressIcon(progress, tint)
                BottomNavItem.TEST -> drawAnimatedTestIcon(progress, tint, trianglePath, heartPath)
                BottomNavItem.SETTINGS -> drawAnimatedProfileIcon(progress, tint, shoulderPath)
            }
        }
    }
}

private fun DrawScope.drawAnimatedHomeIcon(progress: Float, tint: Color, homePath: Path) {
    val t = progress.coerceIn(0f, 1f)
    val bodyScaleX = sampleKeyframes(t, 0f to 1f, 0.18f to 1.10f, 0.46f to 0.95f, 0.72f to 1.03f, 1f to 1f)
    val bodyScaleY = sampleKeyframes(t, 0f to 1f, 0.18f to 0.88f, 0.46f to 1.09f, 0.72f to 0.97f, 1f to 1f)
    val bodyShiftY = sampleKeyframes(t, 0f to 0f, 0.18f to 1.3f, 0.46f to -2.4f, 0.72f to 0.6f, 1f to 0f)
    val bodyRotation = sampleKeyframes(t, 0f to 0f, 0.18f to -3f, 0.46f to 4f, 0.72f to -1.5f, 1f to 0f)

    withTransform({
        translate(left = 0f, top = bodyShiftY)
        rotate(degrees = bodyRotation, pivot = Offset(12f, 21f))
        scale(scaleX = bodyScaleX, scaleY = bodyScaleY, pivot = Offset(12f, 21f))
    }) {
        drawPath(path = homePath, color = tint)
        drawPath(
            path = homePath,
            color = tint,
            style = Stroke(width = 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

private fun DrawScope.drawAnimatedProgressIcon(progress: Float, tint: Color) {
    val t = progress.coerceIn(0f, 1f)
    val bars = arrayOf(
        Triple(4.0f, 10.0f, 0.00f),
        Triple(9.9f, 4.0f, 0.11f),
        Triple(15.8f, 13.0f, 0.22f),
    )
    for ((left, top, delay) in bars) {
        val localT = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
        val barScaleY = sampleKeyframes(localT, 0f to 1f, 0.20f to 0.34f, 0.56f to 1.22f, 0.78f to 0.93f, 1f to 1f)
        val height = 20f - top
        withTransform({
            scale(scaleX = 1f, scaleY = barScaleY, pivot = Offset(left + 2.1f, 20f))
        }) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(left, top),
                size = Size(4.2f, height),
                cornerRadius = CornerRadius(2.1f, 2.1f),
            )
            drawRoundRect(
                color = tint,
                topLeft = Offset(left, top),
                size = Size(4.2f, height),
                cornerRadius = CornerRadius(2.1f, 2.1f),
                style = Stroke(width = 0.6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

private fun DrawScope.drawAnimatedTestIcon(progress: Float, tint: Color, trianglePath: Path, heartPath: Path) {
    val t = progress.coerceIn(0f, 1f)
    val s0 = sampleKeyframes(t, 0f to 1f, 0.25f to 0.84f, 0.62f to 1.14f, 1f to 1f)
    val d0 = sampleKeyframes(t, 0f to 0f, 0.25f to -1.4f, 0.62f to 0.5f, 1f to 0f)
    withTransform({
        translate(left = d0, top = d0)
        scale(scaleX = s0, scaleY = s0, pivot = Offset(7.2f, 7.2f))
    }) {
        drawCircle(color = tint, radius = 3.7f, center = Offset(7.2f, 7.2f))
    }

    val t1 = ((t - 0.08f) / 0.92f).coerceIn(0f, 1f)
    val s1 = sampleKeyframes(t1, 0f to 1f, 0.25f to 0.82f, 0.62f to 1.15f, 1f to 1f)
    val dx1 = sampleKeyframes(t1, 0f to 0f, 0.25f to 1.5f, 0.62f to -0.4f, 1f to 0f)
    val dy1 = sampleKeyframes(t1, 0f to 0f, 0.25f to -1.4f, 0.62f to 0.4f, 1f to 0f)
    val r1 = sampleKeyframes(t1, 0f to 0f, 0.25f to 24f, 0.62f to -10f, 1f to 0f)
    withTransform({
        translate(left = dx1, top = dy1)
        rotate(degrees = r1, pivot = Offset(16.8f, 8.2f))
        scale(scaleX = s1, scaleY = s1, pivot = Offset(16.8f, 8.2f))
    }) {
        drawPath(path = trianglePath, color = tint)
    }

    val t2 = ((t - 0.14f) / 0.86f).coerceIn(0f, 1f)
    val s2 = sampleKeyframes(t2, 0f to 1f, 0.25f to 0.82f, 0.62f to 1.14f, 1f to 1f)
    val dx2 = sampleKeyframes(t2, 0f to 0f, 0.25f to -1.4f, 0.62f to 0.4f, 1f to 0f)
    val dy2 = sampleKeyframes(t2, 0f to 0f, 0.25f to 1.4f, 0.62f to -0.4f, 1f to 0f)
    val r2 = sampleKeyframes(t2, 0f to 0f, 0.25f to -26f, 0.62f to 10f, 1f to 0f)
    withTransform({
        translate(left = dx2, top = dy2)
        rotate(degrees = r2, pivot = Offset(7.2f, 16.7f))
        scale(scaleX = s2, scaleY = s2, pivot = Offset(7.2f, 16.7f))
    }) {
        drawRoundRect(
            color = tint,
            topLeft = Offset(3.7f, 13.2f),
            size = Size(7f, 7f),
            cornerRadius = CornerRadius(2f, 2f),
        )
    }

    val t3 = ((t - 0.20f) / 0.80f).coerceIn(0f, 1f)
    val s3 = sampleKeyframes(t3, 0f to 1f, 0.25f to 0.80f, 0.62f to 1.18f, 1f to 1f)
    val d3 = sampleKeyframes(t3, 0f to 0f, 0.25f to 1.4f, 0.62f to -0.4f, 1f to 0f)
    val r3 = sampleKeyframes(t3, 0f to 0f, 0.25f to 20f, 0.62f to -8f, 1f to 0f)
    withTransform({
        translate(left = d3, top = d3)
        rotate(degrees = r3, pivot = Offset(16.8f, 17.2f))
        scale(scaleX = s3, scaleY = s3, pivot = Offset(16.8f, 17.2f))
    }) {
        drawPath(path = heartPath, color = tint)
    }
}

private fun DrawScope.drawAnimatedProfileIcon(progress: Float, tint: Color, shoulderPath: Path) {
    val t = progress.coerceIn(0f, 1f)
    val ringScale = sampleKeyframes(t, 0f to 1f, 0.22f to 0.92f, 0.55f to 1.07f, 0.80f to 0.98f, 1f to 1f)
    val headScale = sampleKeyframes(t, 0f to 1f, 0.22f to 0.92f, 0.52f to 1.14f, 0.76f to 0.97f, 1f to 1f)
    val headShiftY = sampleKeyframes(t, 0f to 0f, 0.22f to 1.2f, 0.52f to -2.1f, 0.76f to 0.5f, 1f to 0f)
    val shoulderScale = sampleKeyframes(t, 0f to 1f, 0.25f to 0.96f, 0.58f to 1.06f, 1f to 1f)
    val shoulderShiftY = sampleKeyframes(t, 0f to 0f, 0.25f to 1.1f, 0.58f to -1.1f, 1f to 0f)

    withTransform({ scale(scaleX = ringScale, scaleY = ringScale, pivot = Offset(12f, 12f)) }) {
        drawCircle(
            color = tint,
            radius = 9.2f,
            center = Offset(12f, 12f),
            style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
    withTransform({
        translate(left = 0f, top = headShiftY)
        scale(scaleX = headScale, scaleY = headScale, pivot = Offset(12f, 9.2f))
    }) {
        drawCircle(color = tint, radius = 3.1f, center = Offset(12f, 9.2f))
    }
    withTransform({
        translate(left = 0f, top = shoulderShiftY)
        scale(scaleX = shoulderScale, scaleY = shoulderScale, pivot = Offset(12f, 20.7f))
    }) {
        drawPath(path = shoulderPath, color = tint)
    }
}

private fun avatarBounceScale(progress: Float): Float {
    val t = progress.coerceIn(0f, 1f)
    return sampleKeyframes(t, 0f to 1f, 0.22f to 0.90f, 0.54f to 1.10f, 0.80f to 0.98f, 1f to 1f)
}

private fun sampleKeyframes(t: Float, vararg frames: Pair<Float, Float>): Float {
    if (frames.isEmpty()) return 0f
    if (t <= frames.first().first) return frames.first().second
    if (t >= frames.last().first) return frames.last().second
    for (i in 0 until frames.lastIndex) {
        val (t0, v0) = frames[i]
        val (t1, v1) = frames[i + 1]
        if (t in t0..t1) {
            val rawFraction = if (t1 > t0) (t - t0) / (t1 - t0) else 1f
            val eased = FastOutSlowInEasing.transform(rawFraction)
            return lerp(v0, v1, eased)
        }
    }
    return frames.last().second
}

private fun buildHomeBodyPath(): Path = Path().apply {
    moveTo(4f, 19f)
    lineTo(4f, 10f)
    cubicTo(4f, 9.52f, 4.21f, 9.08f, 4.56f, 8.78f)
    lineTo(10.8f, 3.9f)
    cubicTo(11.51f, 3.35f, 12.49f, 3.35f, 13.2f, 3.9f)
    lineTo(19.44f, 8.78f)
    cubicTo(19.79f, 9.08f, 20f, 9.52f, 20f, 10f)
    lineTo(20f, 19f)
    cubicTo(20f, 20.1f, 19.1f, 21f, 18f, 21f)
    lineTo(15f, 21f)
    cubicTo(14.45f, 21f, 14f, 20.55f, 14f, 20f)
    lineTo(14f, 15.2f)
    cubicTo(14f, 14.54f, 13.46f, 14f, 12.8f, 14f)
    lineTo(11.2f, 14f)
    cubicTo(10.54f, 14f, 10f, 14.54f, 10f, 15.2f)
    lineTo(10f, 20f)
    cubicTo(10f, 20.55f, 9.55f, 21f, 9f, 21f)
    lineTo(6f, 21f)
    cubicTo(4.9f, 21f, 4f, 20.1f, 4f, 19f)
    close()
}

private fun buildInterestsTrianglePath(): Path = Path().apply {
    moveTo(16.8f, 3.8f)
    lineTo(20.3f, 9.8f)
    cubicTo(20.7f, 10.45f, 20.23f, 11.25f, 19.48f, 11.25f)
    lineTo(14.12f, 11.25f)
    cubicTo(13.37f, 11.25f, 12.9f, 10.45f, 13.3f, 9.8f)
    lineTo(16.8f, 3.8f)
    close()
}

private fun buildInterestsHeartPath(): Path = Path().apply {
    moveTo(16.8f, 20.3f)
    cubicTo(16.55f, 20.3f, 16.32f, 20.2f, 16.14f, 20.04f)
    lineTo(14.08f, 18.14f)
    cubicTo(13.18f, 17.32f, 13.18f, 15.92f, 14.08f, 15.1f)
    cubicTo(14.88f, 14.36f, 16.09f, 14.44f, 16.8f, 15.22f)
    cubicTo(17.51f, 14.44f, 18.72f, 14.36f, 19.52f, 15.1f)
    cubicTo(20.42f, 15.92f, 20.42f, 17.32f, 19.52f, 18.14f)
    lineTo(17.46f, 20.04f)
    cubicTo(17.28f, 20.2f, 17.05f, 20.3f, 16.8f, 20.3f)
    close()
}

private fun buildProfileShoulderPath(): Path = Path().apply {
    moveTo(6.6f, 18.3f)
    cubicTo(7.6f, 15.8f, 9.6f, 14.5f, 12f, 14.5f)
    cubicTo(14.4f, 14.5f, 16.4f, 15.8f, 17.4f, 18.3f)
    cubicTo(15.9f, 19.8f, 14.05f, 20.7f, 12f, 20.7f)
    cubicTo(9.95f, 20.7f, 8.1f, 19.8f, 6.6f, 18.3f)
    close()
}

@Preview(name = "NemoBottomBar - 浅色模式", showBackground = true, widthDp = 412, heightDp = 120)
@Composable
private fun NemoBottomBarLightPreview() {
    NemoTheme(darkTheme = false) {
        NemoBottomBar(currentRoute = BottomNavItem.LEARNING.route, onNavigate = {})
    }
}

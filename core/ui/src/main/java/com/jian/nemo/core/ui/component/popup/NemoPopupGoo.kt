package com.jian.nemo.core.ui.component.popup

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

internal fun popupSpan(value: Float, begin: Float, end: Float): Float =
    ((value - begin) / (end - begin)).coerceIn(0f, 1f)

/**
 * 二阶弹簧解析解（质量 m = 1，支持欠阻尼与临界阻尼及任意初速度）
 */
internal fun evalPopupSpring(
    t: Float,
    stiffness: Float,
    dampingRatio: Float,
    from: Float,
    to: Float,
    velocity: Float = 0f,
): Float {
    if (t <= 0f) return from
    val omega0 = sqrt(stiffness)
    val x0 = from - to
    return if (dampingRatio < 1f) {
        val omegaD = omega0 * sqrt(1f - dampingRatio * dampingRatio)
        val decay = exp(-dampingRatio * omega0 * t)
        val c2 = (velocity + dampingRatio * omega0 * x0) / omegaD
        to + decay * (x0 * cos(omegaD * t) + c2 * sin(omegaD * t))
    } else {
        val decay = exp(-omega0 * t)
        to + decay * (x0 + (velocity + omega0 * x0) * t)
    }
}

internal fun evalPopupSpringVelocity(
    t: Float,
    stiffness: Float,
    dampingRatio: Float,
    from: Float,
    to: Float,
    velocity: Float = 0f,
): Float {
    if (t <= 0f) return velocity
    val omega0 = sqrt(stiffness)
    val x0 = from - to
    return if (dampingRatio < 1f) {
        val omegaD = omega0 * sqrt(1f - dampingRatio * dampingRatio)
        val decay = exp(-dampingRatio * omega0 * t)
        val c2 = (velocity + dampingRatio * omega0 * x0) / omegaD
        decay * (
            (-dampingRatio * omega0 * x0 + omegaD * c2) * cos(omegaD * t) +
                (-dampingRatio * omega0 * c2 - omegaD * x0) * sin(omegaD * t)
            )
    } else {
        val decay = exp(-omega0 * t)
        val c2 = velocity + omega0 * x0
        decay * (c2 - omega0 * (x0 + c2 * t))
    }
}

internal fun popupRiseAndFall(time: Float, peak: Float, sharpness: Float): Float {
    if (time <= 0f) return 0f
    val x = time / peak
    return (x.toDouble().pow(sharpness.toDouble()) * exp((sharpness * (1f - x)).toDouble())).toFloat()
}

internal data class PopupPlatterFrame(
    val platter: Rect,
    val radiusPx: Float,
    val droplet: Rect?,
    val blendPx: Float,
    val sourceOpacity: Float,
    val sourceBlurDp: Float,
    val fillMix: Float,
    val contentScale: Float,
    val contentReveal: Float,
    val contentBlurDp: Float,
    val shadowStrength: Float,
    val isSettled: Boolean,
)

internal fun Outline.asPopupPath(): Path = when (this) {
    is Outline.Generic -> path
    is Outline.Rounded -> Path().apply { addRoundRect(roundRect) }
    is Outline.Rectangle -> Path().apply { addRect(rect) }
}

internal fun dropAnchorOf(
    control: Rect,
    bareSource: Boolean,
    bareMarginHPx: Float,
    bareMarginVPx: Float,
): Rect = if (!bareSource) {
    control
} else {
    Rect(
        left = control.left - bareMarginHPx,
        top = control.top - bareMarginVPx,
        right = control.right + bareMarginHPx,
        bottom = control.bottom + bareMarginVPx,
    )
}

internal fun glyphRectInDroplet(
    droplet: Rect,
    control: Rect,
    drop: Rect,
    bareSource: Boolean,
): Rect {
    if (!bareSource || drop.width <= 0f || drop.height <= 0f) return droplet
    val w = droplet.width * control.width / drop.width
    val h = droplet.height * control.height / drop.height
    return Rect(
        left = droplet.center.x - w / 2f,
        top = droplet.center.y - h / 2f,
        right = droplet.center.x + w / 2f,
        bottom = droplet.center.y + h / 2f,
    )
}

internal fun computeOpeningFrame(
    timeSec: Float,
    cardW: Float,
    cardH: Float,
    anchor: Rect,
    density: Density,
): PopupPlatterFrame {
    val cardRadiusPx = with(density) { NemoPopupTokens.CardRadiusDp.dp.toPx() }
    if (timeSec >= NemoPopupTokens.OpenDurationSec) {
        return PopupPlatterFrame(
            platter = Rect(0f, 0f, cardW, cardH),
            radiusPx = cardRadiusPx,
            droplet = null,
            blendPx = 0f,
            sourceOpacity = 0f,
            sourceBlurDp = 0f,
            fillMix = 1f,
            contentScale = 1f,
            contentReveal = 1f,
            contentBlurDp = 0f,
            shadowStrength = 1f,
            isSettled = true,
        )
    }
    val dp30Px = with(density) { 30.dp.toPx() }
    val dp23Px = with(density) { 23.dp.toPx() }
    val dropletBlendPx = with(density) { NemoPopupTokens.DropletBlendDp.dp.toPx() }
    val rimDepthPx = with(density) { NemoPopupTokens.RimDepthDp.dp.toPx() }

    val progress = evalPopupSpring(timeSec, stiffness = 400f, dampingRatio = 0.754f, from = 0f, to = 1f)
    val settled = progress.coerceIn(0f, 1f)
    val cornersSpring = evalPopupSpring(
        max(0f, timeSec - NemoPopupTokens.CornersDelaySec),
        stiffness = 324f,
        dampingRatio = 0.75f,
        from = 1f,
        to = 0f,
    )
    val scale = lerp(NemoPopupTokens.PlatterInControl * anchor.minDimension / cardW, 1f, progress)
    val height = lerp(cardW, cardH, progress)
    val toCard = cardH / 2f - anchor.center.y
    val distance = abs(toCard)
    val dip = sign(toCard) *
        (min(1f, distance / dp30Px) * dp23Px + 0.124f * distance) *
        popupRiseAndFall(timeSec, 0.098f, 3.3f)
    val beyondFactor = (1f - progress).coerceIn(0f, 1f)
    val beyondW = max(0f, anchor.width - anchor.height) * beyondFactor
    val beyondH = max(0f, anchor.height - anchor.width) * beyondFactor
    val cx = lerp(anchor.center.x, cardW / 2f, progress)
    val cy = lerp(anchor.center.y, cardH / 2f, progress) + dip
    val platterW = max(1f, cardW * scale + beyondW)
    val platterH = max(1f, height * scale + beyondH)
    val platter = Rect(
        left = cx - platterW / 2f,
        top = cy - platterH / 2f,
        right = cx + platterW / 2f,
        bottom = cy + platterH / 2f,
    )
    val corners = cardRadiusPx + cardW * NemoPopupTokens.CornersReachPerWidth * cornersSpring
    val radiusPx = max(0f, min(height / 2f, corners) * scale)

    val dropExtentScale = lerp(1f, NemoPopupTokens.DropletShare, progress)
    val dropW = max(1f, anchor.width * dropExtentScale)
    val dropH = max(1f, anchor.height * dropExtentScale)
    val inset = anchor.maxDimension * NemoPopupTokens.DropletShare / 2f + dropletBlendPx + rimDepthPx
    val cardRect = Rect(0f, 0f, cardW, cardH)
    val innerLeft = cardRect.left + inset
    val innerTop = cardRect.top + inset
    val innerRight = cardRect.right - inset
    val innerBottom = cardRect.bottom - inset
    val sunkX = lerp(anchor.center.x, cardRect.center.x, NemoPopupTokens.DropletShare)
    val sunkY = lerp(anchor.center.y, cardRect.center.y, NemoPopupTokens.DropletShare)
    val targetX = if (innerLeft >= innerRight) cardRect.center.x else sunkX.coerceIn(innerLeft, innerRight)
    val targetY = if (innerTop >= innerBottom) cardRect.center.y else sunkY.coerceIn(innerTop, innerBottom)
    val dropCx = lerp(anchor.center.x, targetX, progress)
    val dropCy = lerp(anchor.center.y, targetY, progress)
    val droplet = Rect(
        left = dropCx - dropW / 2f,
        top = dropCy - dropH / 2f,
        right = dropCx + dropW / 2f,
        bottom = dropCy + dropH / 2f,
    )

    val under = min(1f, settled / NemoPopupTokens.GlyphUnderAt)
    val baseBlur = NemoPopupTokens.OpenContentBlurDp * (1f - settled)
    val bumpBlur = NemoPopupTokens.OpenBlurBumpDp * popupRiseAndFall(timeSec, 0.069f, 2.1f)
    val blurDp = sqrt(baseBlur * baseBlur + bumpBlur * bumpBlur)
    return PopupPlatterFrame(
        platter = platter,
        radiusPx = radiusPx,
        droplet = droplet,
        blendPx = dropletBlendPx,
        sourceOpacity = (1f - under).coerceIn(0f, 1f),
        sourceBlurDp = NemoPopupTokens.OpenContentBlurDp * under,
        fillMix = settled,
        contentScale = (platterW / cardW).coerceAtLeast(0.05f),
        contentReveal = settled,
        contentBlurDp = blurDp,
        shadowStrength = settled,
        isSettled = false,
    )
}

internal fun computeReturnFrame(
    timeSec: Float,
    cardW: Float,
    cardH: Float,
    anchor: Rect,
    startFrame: PopupPlatterFrame?,
    density: Density,
): PopupPlatterFrame {
    val cardRadiusPx = with(density) { NemoPopupTokens.CardRadiusDp.dp.toPx() }
    val dp22Px = with(density) { 22.dp.toPx() }
    val dp19Px = with(density) { 19.dp.toPx() }
    val dropletBlendPx = with(density) { NemoPopupTokens.DropletBlendDp.dp.toPx() }

    val from = startFrame?.platter ?: Rect(0f, 0f, cardW, cardH)
    val fromRadius = startFrame?.radiusPx ?: cardRadiusPx
    val startReveal = startFrame?.contentReveal ?: 1f
    val fromDroplet = startFrame?.droplet ?: run {
        val dw = anchor.width * NemoPopupTokens.DropletShare
        val dh = anchor.height * NemoPopupTokens.DropletShare
        val dcx = lerp(anchor.center.x, from.center.x, NemoPopupTokens.DropletShare)
        val dcy = lerp(anchor.center.y, from.center.y, NemoPopupTokens.DropletShare)
        Rect(dcx - dw / 2f, dcy - dh / 2f, dcx + dw / 2f, dcy + dh / 2f)
    }

    val ringing = 1f - NemoPopupTokens.EaseIn.transform(((timeSec - 0.4f) / 0.1f).coerceIn(0f, 1f))
    val springVal = evalPopupSpring(timeSec, stiffness = 165f, dampingRatio = 0.8f, from = 0f, to = 1f)
    val progress = 1f + (springVal - 1f) * ringing
    val toCard = from.center.y - anchor.center.y
    val away = sign(toCard)
    val dip = min(0.21f * abs(toCard), dp22Px) * popupRiseAndFall(timeSec, 0.072f, 2.4f)
    val lift = min(0.25f * abs(toCard), dp19Px) * popupRiseAndFall(timeSec, 0.176f, 4.9f)
    val scale = lerp(
        1f,
        NemoPopupTokens.PlatterInControl * anchor.minDimension / max(from.width, from.height).coerceAtLeast(1f),
        progress,
    )
    val clampedP = progress.coerceIn(0f, 1f)
    val beyondW = max(0f, anchor.width - anchor.height) * clampedP
    val beyondH = max(0f, anchor.height - anchor.width) * clampedP
    val cx = lerp(from.center.x, anchor.center.x, progress)
    val cy = lerp(from.center.y, anchor.center.y, progress) + away * dip * ringing
    val platterW = max(1f, from.width * scale + beyondW)
    val platterH = max(1f, lerp(from.height, from.width, progress) * scale + beyondH)
    val platter = Rect(
        left = cx - platterW / 2f,
        top = cy - platterH / 2f,
        right = cx + platterW / 2f,
        bottom = cy + platterH / 2f,
    )
    val radiusPx = max(0f, lerp(fromRadius, from.width / 2f, progress) * scale)

    val dropCx = lerp(fromDroplet.center.x, anchor.center.x, progress)
    val dropCy = lerp(fromDroplet.center.y, anchor.center.y, progress) - away * lift * ringing
    val dropW = max(1f, lerp(fromDroplet.width, anchor.width, progress))
    val dropH = max(1f, lerp(fromDroplet.height, anchor.height, progress))
    val droplet = Rect(
        left = dropCx - dropW / 2f,
        top = dropCy - dropH / 2f,
        right = dropCx + dropW / 2f,
        bottom = dropCy + dropH / 2f,
    )

    val normT = (timeSec / NemoPopupTokens.ReturnDurationSec).coerceIn(0f, 1f)
    val absorbed = when {
        normT <= 0.6f -> 0f
        normT >= 0.9f -> 1f
        else -> NemoPopupTokens.EaseInOut.transform((normT - 0.6f) / 0.3f)
    }
    val blendPx = dropletBlendPx * min(1f, timeSec / 0.05f) * (1f - absorbed)
    val reveal = startReveal *
        (1f - NemoPopupTokens.EaseOut.transform((timeSec / NemoPopupTokens.DropletContentOutSec).coerceIn(0f, 1f)))
    val remaining = (1f - progress).coerceIn(0f, 1f)
    val sourceOpacity = lerp(
        0.2f,
        1f,
        NemoPopupTokens.DropletGlyphCurve.transform((timeSec / NemoPopupTokens.DropletGlyphInSec).coerceIn(0f, 1f)),
    )
    val contentScale = min(platterW / cardW, platterH / cardH).coerceAtLeast(0.05f)
    return PopupPlatterFrame(
        platter = platter,
        radiusPx = radiusPx,
        droplet = droplet,
        blendPx = blendPx,
        sourceOpacity = sourceOpacity,
        sourceBlurDp = 0f,
        fillMix = remaining,
        contentScale = contentScale,
        contentReveal = reveal,
        contentBlurDp = NemoPopupTokens.MaxContentBlurDp * (1f - reveal),
        shadowStrength = remaining,
        isSettled = false,
    )
}

internal fun computeFallbackCloseFrame(
    shrinkProgress: Float,
    cardW: Float,
    cardH: Float,
    anchor: Rect,
    density: Density,
): PopupPlatterFrame {
    val cardRadiusPx = with(density) { NemoPopupTokens.CardRadiusDp.dp.toPx() }
    val s = lerp(1f, NemoPopupTokens.DismissScale, shrinkProgress)
    val originX = anchor.center.x.coerceIn(0f, cardW)
    val originY = anchor.center.y.coerceIn(0f, cardH)
    val scaledW = cardW * s
    val scaledH = cardH * s
    val left = originX - originX * s
    val top = originY - originY * s
    val alpha = (1f - shrinkProgress).coerceIn(0f, 1f)
    return PopupPlatterFrame(
        platter = Rect(left, top, left + scaledW, top + scaledH),
        radiusPx = cardRadiusPx * s,
        droplet = null,
        blendPx = 0f,
        sourceOpacity = 0f,
        sourceBlurDp = 0f,
        fillMix = 1f,
        contentScale = s,
        contentReveal = alpha,
        contentBlurDp = 0f,
        shadowStrength = alpha,
        isSettled = false,
    )
}

private fun roundedDistance(rect: Rect, radius: Float, point: Offset): Float {
    val round = min(radius, rect.minDimension / 2f)
    val qx = abs(point.x - rect.center.x) - rect.width / 2f + round
    val qy = abs(point.y - rect.center.y) - rect.height / 2f + round
    return hypot(max(qx, 0f), max(qy, 0f)) + min(max(qx, qy), 0f) - round
}

private fun pillDistance(pill: Rect, point: Offset): Float =
    roundedDistance(pill, pill.minDimension / 2f, point)

private fun smoothMin(a: Float, b: Float, blend: Float): Float {
    val h = (0.5f + 0.5f * (b - a) / blend).coerceIn(0f, 1f)
    return lerp(b, a, h) - blend * h * (1f - h)
}

private fun gooPairDepth(a: Rect, radius: Float, b: Rect, blend: Float): Float {
    val outermost = max(
        max(roundedDistance(a, radius, b.topLeft), roundedDistance(a, radius, b.topRight)),
        max(roundedDistance(a, radius, b.bottomLeft), roundedDistance(a, radius, b.bottomRight)),
    )
    return -outermost - blend
}

private enum class GooReach { Deep, Flowing, Clear }

private fun offChord(from: Offset, to: Offset, point: Offset): Float {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val length = hypot(dx, dy)
    val ox = point.x - from.x
    val oy = point.y - from.y
    return if (length == 0f) hypot(ox, oy) else abs(ox * dy - oy * dx) / length
}

private fun douglasPeucker(points: List<Offset>, tolerance: Float): List<Offset> {
    if (points.size < 3) return points
    val kept = BooleanArray(points.size)
    kept[0] = true
    kept[points.lastIndex] = true
    fun split(from: Int, to: Int) {
        var farthest = 0f
        var at = -1
        for (index in (from + 1) until to) {
            val off = offChord(points[from], points[to], points[index])
            if (off > farthest) {
                farthest = off
                at = index
            }
        }
        if (at >= 0 && farthest > tolerance) {
            kept[at] = true
            split(from, at)
            split(at, to)
        }
    }
    split(0, points.lastIndex)
    return buildList {
        for (i in points.indices) {
            if (kept[i]) add(points[i])
        }
    }
}

private fun gooBridge(
    a: Rect,
    radius: Float,
    b: Rect,
    blend: Float,
    minStep: Float,
    turns: Int,
    tolerance: Float,
): Path? {
    if (blend <= 0f || b.isEmpty) return null
    fun toA(p: Offset) = roundedDistance(a, radius, p)
    fun field(p: Offset) = smoothMin(toA(p), pillDistance(b, p), blend)

    val center = b.center
    val limit = b.maxDimension / 2f + a.maxDimension + blend

    fun reach(dir: Offset): Offset {
        var inside = 0f
        var distance = 0f
        while (distance < limit) {
            val pt = Offset(center.x + dir.x * distance, center.y + dir.y * distance)
            val platter = toA(pt)
            if (platter < -blend) return pt
            val depth = smoothMin(platter, pillDistance(b, pt), blend)
            if (depth >= 0f) {
                var outside = distance
                repeat(4) {
                    val mid = (inside + outside) / 2f
                    val mpt = Offset(center.x + dir.x * mid, center.y + dir.y * mid)
                    if (field(mpt) < 0f) inside = mid else outside = mid
                }
                break
            }
            inside = distance
            distance += max(minStep, min(-depth, platter + blend))
        }
        return Offset(center.x + dir.x * inside, center.y + dir.y * inside)
    }

    val ends = arrayOfNulls<Offset>(turns)
    val depths = FloatArray(turns)

    fun reachOf(turn: Int): GooReach {
        val d = depths[turn % turns]
        return when {
            d < -blend -> GooReach.Deep
            d < blend -> GooReach.Flowing
            else -> GooReach.Clear
        }
    }

    fun cast(turn: Int) {
        val angle = turn.toFloat() / turns * (2f * PI.toFloat())
        val end = reach(Offset(cos(angle), sin(angle)))
        ends[turn] = end
        depths[turn] = toA(end)
    }

    fun skip(from: Int, to: Int) {
        for (turn in (from + 1) until to) {
            if (ends[turn] == null) depths[turn] = depths[from]
        }
    }

    fun refine(from: Int, to: Int) {
        if (to - from < 2) return
        val alike = reachOf(from) == reachOf(to)
        if (alike && reachOf(from) != GooReach.Flowing) {
            skip(from, to)
            return
        }
        val middle = (from + to) / 2
        cast(middle)
        if (alike &&
            reachOf(middle) == reachOf(from) &&
            offChord(ends[from]!!, ends[to % turns]!!, ends[middle]!!) <= tolerance
        ) {
            skip(from, to)
            return
        }
        refine(from, middle)
        refine(middle, to)
    }

    val seedTurns = 4
    var t = 0
    while (t < turns) {
        cast(t)
        t += seedTurns
    }
    t = 0
    while (t < turns) {
        refine(t, t + seedTurns)
        t += seedTurns
    }

    val flows = BooleanArray(turns) { depths[it] < blend }
    if (!flows.any { it }) return null

    fun isDeep(turn: Int) = depths[turn] < -blend
    val firstClear = flows.indexOfFirst { !it }.let { if (it >= 0) it else 0 }
    val path = Path()
    val fan = ArrayList<Int>()

    fun closeFan() {
        if (fan.size > 1) {
            val rim = ArrayList<Offset>(fan.size)
            for (index in fan.indices) {
                val turn = fan[index]
                val end = ends[turn] ?: continue
                if (index == 0 ||
                    index == fan.lastIndex ||
                    !isDeep(fan[index - 1]) ||
                    !isDeep(turn) ||
                    !isDeep(fan[index + 1])
                ) {
                    rim.add(end)
                }
            }
            val simplified = douglasPeucker(rim, tolerance)
            if (simplified.isNotEmpty()) {
                path.moveTo(center.x, center.y)
                for (pt in simplified) {
                    path.lineTo(pt.x, pt.y)
                }
                path.close()
            }
        }
        fan.clear()
    }

    for (index in 0..turns) {
        val turn = (firstClear + index) % turns
        if (flows[turn]) {
            fan.add(turn)
        } else {
            closeFan()
        }
    }
    closeFan()
    return path
}

internal fun buildPopupGooPairOutline(
    a: Rect,
    radiusPx: Float,
    b: Rect,
    blendPx: Float,
    density: Density,
    layoutDirection: LayoutDirection,
): Path {
    val radiusDp = with(density) { radiusPx.toDp() }.coerceAtLeast(0.dp)
    val localA = RoundedRectangle(radiusDp)
        .createOutline(Size(a.width, a.height), layoutDirection, density)
        .asPopupPath()
    val platter = Path().apply { addPath(localA, Offset(a.left, a.top)) }

    if (b.isEmpty) return platter
    if (gooPairDepth(a, radiusPx, b, blendPx) >= 0f) return platter

    val pillRadiusPx = b.minDimension / 2f
    val pillRadiusDp = with(density) { pillRadiusPx.toDp() }.coerceAtLeast(0.dp)
    val localB = RoundedRectangle(pillRadiusDp)
        .createOutline(Size(b.width, b.height), layoutDirection, density)
        .asPopupPath()
    val pill = Path().apply { addPath(localB, Offset(b.left, b.top)) }

    if (gooPairDepth(b, pillRadiusPx, a, blendPx) >= 0f) return pill

    val bridge = gooBridge(
        a = a,
        radius = radiusPx,
        b = b,
        blend = blendPx,
        minStep = 0.5f * density.density,
        turns = 128,
        tolerance = 0.05f * density.density,
    )
    val combined = Path.combine(PathOperation.Union, platter, pill)
    return if (bridge == null) combined else Path.combine(PathOperation.Union, combined, bridge)
}

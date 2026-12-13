package com.jian.nemo.core.ui.component.liquid.menu.overlay

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import com.jian.nemo.core.ui.component.liquid.menu.NemoGlassMenuView
import com.jian.nemo.core.ui.component.liquid.menu.content.GlassMenuContent
import com.jian.nemo.core.ui.component.liquid.menu.content.GlassRow
import com.jian.nemo.core.ui.component.liquid.menu.records.GlassMenuItemRecord
import com.jian.nemo.core.ui.component.liquid.menu.motion.GlassAbsorbConfig
import com.jian.nemo.core.ui.component.liquid.menu.motion.GlassJelly
import com.jian.nemo.core.ui.component.liquid.menu.motion.GlassMorphTuning
import com.jian.nemo.core.ui.component.liquid.menu.motion.GlassMotion
import com.jian.nemo.core.ui.component.liquid.menu.motion.GlassShrinkConfig
import com.jian.nemo.core.ui.component.liquid.menu.motion.GlassSpring
import com.jian.nemo.core.ui.component.liquid.menu.motion.GlassSpringSpec
import com.jian.nemo.core.ui.component.liquid.menu.render.GlassRenderer
import com.jian.nemo.core.ui.component.liquid.menu.render.GlassSurfaceState
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal class GlassMenuSession(
    private val overlay: GlassMenuOverlay,
    val anchor: NemoGlassMenuView,
    private val density: Float,
    private val supportsGlass: Boolean,
    through: RectF?,
    private val windowWidth: Int,
    private val windowHeight: Int,
    private val insets: Rect
) {
    private val motion = GlassMotion()
    private val content = GlassMenuContent(overlay.context, density) { slot -> anchor.iconView(slot) }
    private val target = RectF()
    private val source = RectF()
    private val throughRect = RectF()
    private val state = GlassSurfaceState()
    private val rowsNode: RenderNode? = if (supportsGlass) RenderNode("GlassMenu.rows") else null
    private var rowsDirty = true
    private val shown = RectF()
    private val captureBounds = RectF()
    private var lockedFieldStep = 0f

    private val plateTop = GlassSpring(0.25f, 8f)
    private val plateHeight = GlassSpring(0.25f, 8f)
    private val plateAlpha = GlassSpring(0.004f, 0.05f)
    private val jelly = GlassJelly()
    private val plateRect = RectF()
    private val plateNode: RenderNode? = if (supportsGlass) RenderNode("GlassMenu.plate") else null
    private var plateVisible = false
    private var activeRow: GlassRow? = null

    private var scroll = 0f
    private var maximumScroll = 0f
    private var touchStartX = 0f
    private var touchStartY = 0f
    private var touchStartScroll = 0f
    private var scrolling = false
    private var touchInside = false
    private var anchorLongPressDrag = false
    private var animating = true
    private var dismissOnUp = false
    private var longPressTriggered = false
    private val longPressRunnable = Runnable {
        if (!touchInside || scrolling) return@Runnable
        val row = activeRow ?: return@Runnable
        if (!row.selectable || !row.item.supportsLongPress || anchor.onItemLongSelect == null) return@Runnable
        longPressTriggered = true
        overlay.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        anchor.notifyLongSelect(row.item, row.index)
        overlay.requestClose()
    }
    private val availableWidth: Float
    private val maximumHeight: Float
    private val opensAbove: Boolean
    private val opensFromRight: Boolean

    var expanded = true
        private set
    val hasOpenSubmenu: Boolean
        get() = subOpen

    private var subContent: GlassMenuContent? = null
    private var subParentId: String? = null
    private var subOpen = false
    private val subProgress = GlassSpring(0.002f, 0.05f)
    private val subTarget = RectF()
    private val subShown = RectF()
    private val subCaptureBounds = RectF()
    private val subState = GlassSurfaceState()
    private val subRowsNode: RenderNode? = if (supportsGlass) RenderNode("GlassMenu.subRows") else null
    private val subPlateNode: RenderNode? = if (supportsGlass) RenderNode("GlassMenu.subPlate") else null
    private var subRowsDirty = true
    private var subScroll = 0f
    private var subMaximumScroll = 0f
    private var subActiveRow: GlassRow? = null
    private val subPlateTop = GlassSpring(0.25f, 8f)
    private val subPlateHeight = GlassSpring(0.25f, 8f)
    private val subPlateAlpha = GlassSpring(0.004f, 0.05f)
    private val subPlateRect = RectF()
    private var subPlateVisible = false
    private var subTouchInside = false
    private var subDismissOnUp = false
    private var subScrolling = false
    private var subTouchStartX = 0f
    private var subTouchStartY = 0f
    private var subTouchStartScroll = 0f
    private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val subRenderer: GlassRenderer? = if (supportsGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        GlassRenderer(density)
    } else null

    val needsFrame: Boolean
        get() = animating || !plateAlpha.isSettled || !plateTop.isSettled || !plateHeight.isSettled ||
            !jelly.isSettled || !subProgress.isSettled || !subPlateAlpha.isSettled ||
            !subPlateTop.isSettled || !subPlateHeight.isSettled

    init {
        val margin = 16f * density
        availableWidth = windowWidth - margin * 2f
        content.dark = anchor.isDark()
        content.setItems(anchor.items, anchor.menuWidth, availableWidth, anchor.fontFamily)
        overlay.anchorRect(anchor, source)
        throughRect.set(through ?: source)

        val top = insets.top.toFloat()
        val bottom = windowHeight - insets.bottom.toFloat()
        maximumHeight = bottom - top - margin
        val height = min(content.height, maximumHeight)
        maximumScroll = max(content.height - height, 0f)
        val width = content.width
        val alignment = anchor.alignment
        opensFromRight = alignment == "end" || alignment == "auto" && throughRect.centerX() > windowWidth / 2f
        val left = when {
            alignment == "center" -> throughRect.centerX() - width / 2f
            opensFromRight -> source.right - width
            else -> source.left
        }.coerceIn(margin, max(windowWidth - width - margin, margin))
        val roomBelow = bottom - source.top
        val roomAbove = source.bottom - top
        opensAbove = roomBelow < height && roomAbove > roomBelow
        val menuTop = (if (opensAbove) source.bottom - height else source.top)
            .coerceIn(top, max(bottom - height, top))
        target.set(left, menuTop, left + width, menuTop + height)
        updateCaptureBounds()

        motion.initialize(
            source, target, CornerRadius * density, density, throughRect, anchor.followsPress,
            GlassMorphTuning(
                shrink = GlassShrinkConfig(duration = 0.21f, scale = 0.25f),
                absorb = GlassAbsorbConfig(duration = 0.35f, damping = 0.8f)
            )
        )
        motion.retarget(true)
        plateAlpha.reset(0f)
        plateTop.reset(0f)
        plateHeight.reset(0f)
    }

    fun refreshItems() {
        if (!expanded) return
        content.setItems(anchor.items, anchor.menuWidth, availableWidth, anchor.fontFamily)
        val height = min(content.height, maximumHeight)
        maximumScroll = max(content.height - height, 0f)
        scroll = min(scroll, maximumScroll)
        activeRow = null
        plateVisible = false
        plateAlpha.reset(0f)
        rowsDirty = true
        if (height != target.height() || content.width != target.width()) {
            val left = if (opensFromRight) target.right - content.width else target.left
            val top = if (opensAbove) target.bottom - height else target.top
            target.set(left, top, left + content.width, top + height)
            updateCaptureBounds()
            motion.updateTarget(target, CornerRadius * density)
            animating = true
        }
        if (subOpen) {
            val updatedChildren = anchor.items.firstOrNull { it.id == subParentId }?.children
            if (updatedChildren != null && updatedChildren.isNotEmpty()) {
                updateSubmenuContent(updatedChildren)
            } else {
                closeSubmenu()
            }
        }
        overlay.requestFrame()
        overlay.invalidate()
    }

    fun refreshColorScheme() {
        val nextDark = anchor.isDark()
        var changed = false
        if (content.dark != nextDark) {
            content.dark = nextDark
            rowsDirty = true
            changed = true
        }
        subContent?.let { sc ->
            if (sc.dark != nextDark) {
                sc.dark = nextDark
                subRowsDirty = true
                changed = true
            }
        }
        if (changed) {
            overlay.invalidate()
        }
    }

    fun reopen() {
        expanded = true
        animating = true
        rowsDirty = true
        subOpen = false
        subProgress.reset(0f)
        content.setItems(anchor.items, anchor.menuWidth, availableWidth, anchor.fontFamily)
        motion.retarget(true)
    }

    fun close() {
        expanded = false
        animating = true
        subOpen = false
        subParentId = null
        subProgress.target(0f, SubmenuSpring)
        subPlateVisible = false
        subPlateAlpha.target(0f, PlateFade)
        plateVisible = false
        plateAlpha.target(0f, PlateFade)
        jelly.release()
        overlay.anchorRect(anchor, source)
        motion.updateSource(source, if (throughRect.isEmpty) source else throughRect)
        motion.retarget(false)
    }

    fun tick(seconds: Float): Boolean {
        val settled = if (animating) motion.advanceBy(seconds) else true
        if (settled) animating = false
        plateTop.advance(seconds)
        plateHeight.advance(seconds)
        plateAlpha.advance(seconds)
        jelly.advance(seconds)
        subProgress.advance(seconds)
        subPlateTop.advance(seconds)
        subPlateHeight.advance(seconds)
        subPlateAlpha.advance(seconds)
        return settled && !expanded && subProgress.isSettled
    }

    private fun updateCaptureBounds() {
        captureBounds.set(source)
        captureBounds.union(target)
        captureBounds.inset(-CaptureMargin * density, -CaptureMargin * density)
        lockedFieldStep = max(
            NeckSigma * density / FieldCellsPerSigma,
            max(captureBounds.width(), captureBounds.height()) / FieldCells
        )
    }

    fun fillBackdropClipBounds(out: RectF) {
        out.set(captureBounds)
        if (subProgress.value > 0.001f && !subCaptureBounds.isEmpty) {
            out.union(subCaptureBounds)
        }
    }

    private fun liveBounds(out: RectF) {
        out.set(motion.frame.bounds)
        jelly.deformMenu(out, if (opensFromRight) -1f else 1f, if (opensAbove) -1f else 1f, density, anchor.config.jelly)
    }

    fun draw(canvas: Canvas, backdrop: RenderNode, limits: Rect) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val subP = subProgress.value.coerceIn(0f, 1f)

        val frame = motion.frame
        liveBounds(shown)
        state.incoming.set(shown)
        state.captureBounds.set(captureBounds)
        state.lockedFieldStep = lockedFieldStep
        state.radiusX = frame.radiusX
        state.radiusY = frame.radiusY
        val isSecondaryActive = anchor.glass && (!expanded || frame.sourceOpacity > 0.001f || frame.smoothing > 0.5f)
        state.hasSource = isSecondaryActive
        state.source.set(frame.sourceLobe)
        val swell = anchor.jelly.swell(anchor.height.toFloat(), density, anchor.triggerConfig.jelly) - 1f
        state.source.inset(-state.source.width() * swell / 2f, -state.source.height() * swell / 2f)
        state.sourceRadius = min(state.source.width(), state.source.height()) / 2f
        state.smoothing = frame.smoothing
        state.lensHeight = frame.lensHeight
        state.lensAmount = frame.lensAmount
        state.materialProgress = frame.contentProgress
        state.surfaceOpacity = if (anchor.glass) 1f else frame.contentProgress
        state.dark = content.dark
        state.config = anchor.config
        state.trigger = anchor.triggerConfig
        applyLight(frame.contentProgress)
        val renderer = anchor.renderer(density)
        renderer.prepare(state)
        renderer.drawGlass(canvas, backdrop, state, limits)

        val rows = recordRows() ?: return
        val width = target.width()
        val height = target.height()
        val zoom = frame.contentZoom
        rows.setPivotX(0f)
        rows.setPivotY(0f)
        rows.setScaleX(shown.width() / width * zoom)
        rows.setScaleY(shown.height() / height * zoom)
        rows.setTranslationX(shown.left + shown.width() * 0.5f * (1f - zoom))
        rows.setTranslationY(shown.top + shown.height() * 0.5f * (1f - zoom))
        rows.setAlpha(frame.rowsOpacity * (1f - 0.35f * subP))
        val morphBlur = anchor.config.morphBlur
        rows.setRenderEffect(blur(frame.contentBlur * morphBlur / max(min(rows.scaleX, rows.scaleY), MinimumRowsScale)))

        val trigger = anchor.recordContent()
        val lobe = state.source
        val sourceZoom = frame.sourceZoom
        val triggerWidth = max(anchor.width, 1)
        val triggerHeight = max(anchor.height, 1)
        trigger.setPivotX(triggerWidth / 2f)
        trigger.setPivotY(triggerHeight / 2f)
        trigger.setScaleX(lobe.width() / triggerWidth * sourceZoom)
        trigger.setScaleY(lobe.height() / triggerHeight * sourceZoom)
        trigger.setTranslationX(lobe.centerX() - triggerWidth / 2f)
        trigger.setTranslationY(lobe.centerY() - triggerHeight / 2f)
        trigger.setAlpha(frame.sourceOpacity)
        trigger.setRenderEffect(blur(frame.sourceBlur))

        val plate = recordPlate()
        if (plate != null) {
            plate.setPivotX(0f)
            plate.setPivotY(0f)
            plate.setScaleX(rows.scaleX)
            plate.setScaleY(rows.scaleY)
            plate.setTranslationX(rows.translationX)
            plate.setTranslationY(rows.translationY)
            plate.setAlpha(frame.rowsOpacity)
        }
        renderer.drawForeground(canvas, state, animating, frame.portalBlur * morphBlur) { recording ->
            if (anchor.glass && frame.sourceOpacity > 0.001f) recording.drawRenderNode(trigger)
            if (frame.rowsOpacity > 0.001f) {
                if (plate != null) recording.drawRenderNode(plate)
                recording.drawRenderNode(rows)
            }
        }
        if (!anchor.glass && frame.sourceOpacity > 0.001f) canvas.drawRenderNode(trigger)

        if (subP > 0.001f) {
            dimPaint.color = Color.argb((subP * 72f).toInt(), 0, 0, 0)
            canvas.drawRect(limits, dimPaint)
            drawSubmenu(canvas, backdrop, limits, subP)
        }
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun drawSubmenu(canvas: Canvas, backdrop: RenderNode, limits: Rect, subP: Float) {
        val sc = subContent ?: return
        val w = subTarget.width()
        val h = subTarget.height()
        if (w <= 0f || h <= 0f) return
        val scale = 0.86f + 0.14f * subP
        val cx = subTarget.right - w * 0.15f
        val cy = subTarget.top + 12f * density
        subShown.set(
            cx - (cx - subTarget.left) * scale,
            cy - (cy - subTarget.top) * scale,
            cx + (subTarget.right - cx) * scale,
            cy + (subTarget.bottom - cy) * scale
        )
        subState.incoming.set(subShown)
        subState.captureBounds.set(subCaptureBounds)
        subState.lockedFieldStep = lockedFieldStep
        subState.radiusX = CornerRadius * density * scale
        subState.radiusY = CornerRadius * density * scale
        subState.hasSource = false
        subState.smoothing = 0f
        subState.lensHeight = 0f
        subState.lensAmount = 0f
        subState.materialProgress = subP
        subState.surfaceOpacity = subP
        subState.dark = sc.dark
        subState.config = anchor.config
        subState.trigger = anchor.triggerConfig
        subState.pressX = 0f
        subState.pressY = 0f
        subState.pressRadius = 0f
        subState.poolGain = 0f
        subState.pressLift = 0f
        subState.rimLift = 0f

        val sr = subRenderer ?: return
        sr.prepare(subState)
        sr.drawGlass(canvas, backdrop, subState, limits)

        val rows = recordSubRows(sc) ?: return
        rows.setPivotX(0f)
        rows.setPivotY(0f)
        rows.setScaleX(subShown.width() / w)
        rows.setScaleY(subShown.height() / h)
        rows.setTranslationX(subShown.left)
        rows.setTranslationY(subShown.top)
        rows.setAlpha(subP)
        rows.setRenderEffect(null)

        val plate = recordSubPlate(sc)
        if (plate != null) {
            plate.setPivotX(0f)
            plate.setPivotY(0f)
            plate.setScaleX(rows.scaleX)
            plate.setScaleY(rows.scaleY)
            plate.setTranslationX(rows.translationX)
            plate.setTranslationY(rows.translationY)
            plate.setAlpha(subP)
        }
        sr.drawForeground(canvas, subState, false, 0f) { recording ->
            if (plate != null) recording.drawRenderNode(plate)
            recording.drawRenderNode(rows)
        }
    }

    private fun blur(radius: Float): RenderEffect? =
        if (radius > 0.01f) RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.DECAL) else null

    private fun applyLight(progress: Float) {
        val shine = anchor.config.shine
        val glow = jelly.glowValue * shine * progress
        if (glow > anchor.jelly.glowValue * (1f - progress)) {
            state.pressX = jelly.lightPositionX
            state.pressY = jelly.lightPositionY
            state.pressRadius = MenuLightRadius * density
            state.poolGain = MenuPool * glow
            state.pressLift = MenuLift * glow
            state.rimLift = MenuRimLift * glow
        } else {
            anchor.applyLight(state, source, 1f - progress)
        }
    }

    private fun recordRows(): RenderNode? {
        val node = rowsNode ?: return null
        val width = max(target.width().toInt(), 1)
        val height = max(target.height().toInt(), 1)
        if (rowsDirty || !node.hasDisplayList()) {
            rowsDirty = false
            node.setPosition(0, 0, width, height)
            content.draw(node.beginRecording(width, height), scroll)
            node.endRecording()
        }
        return node
    }

    private fun recordPlate(): RenderNode? {
        val node = plateNode ?: return null
        if (plateAlpha.value <= 0.001f) return null
        val width = max(target.width().toInt(), 1)
        val height = max(target.height().toInt(), 1)
        node.setPosition(0, 0, width, height)
        val recording = node.beginRecording(width, height)
        updatePlateRect()
        content.drawPlate(
            recording, plateRect, plateAlpha.value, jelly.lightPositionX - target.left,
            anchor.config.highlightOpacity, anchor.config.shine
        )
        node.endRecording()
        return node
    }

    private fun updatePlateRect() {
        val top = plateTop.value - scroll
        plateRect.set(PlateInset * density, top, target.width() - PlateInset * density, top + plateHeight.value)
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun recordSubRows(sc: GlassMenuContent): RenderNode? {
        val node = subRowsNode ?: return null
        val w = max(subTarget.width().toInt(), 1)
        val h = max(subTarget.height().toInt(), 1)
        if (subRowsDirty || !node.hasDisplayList()) {
            subRowsDirty = false
            node.setPosition(0, 0, w, h)
            sc.draw(node.beginRecording(w, h), subScroll)
            node.endRecording()
        }
        return node
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun recordSubPlate(sc: GlassMenuContent): RenderNode? {
        val node = subPlateNode ?: return null
        if (subPlateAlpha.value <= 0.001f) return null
        val w = max(subTarget.width().toInt(), 1)
        val h = max(subTarget.height().toInt(), 1)
        node.setPosition(0, 0, w, h)
        val recording = node.beginRecording(w, h)
        val top = subPlateTop.value - subScroll
        subPlateRect.set(PlateInset * density, top, subTarget.width() - PlateInset * density, top + subPlateHeight.value)
        sc.drawPlate(
            recording, subPlateRect, subPlateAlpha.value, subPlateRect.centerX(),
            anchor.config.highlightOpacity, 0f
        )
        node.endRecording()
        return node
    }

    private fun openSubmenu(parentRow: GlassRow) {
        val items = parentRow.item.children
        if (items.isEmpty()) return
        subParentId = parentRow.item.id
        val sc = subContent ?: GlassMenuContent(overlay.context, density).also { subContent = it }
        sc.dark = content.dark
        sc.setItems(items, null, min(availableWidth, 230f * density), anchor.fontFamily)

        val margin = 16f * density
        val topInset = insets.top.toFloat()
        val bottomInset = windowHeight - insets.bottom.toFloat()
        val subW = sc.width
        val subH = min(sc.height, maximumHeight)
        subMaximumScroll = max(sc.height - subH, 0f)
        subScroll = 0f

        val subLeft = (target.right - subW - 4f * density).coerceIn(margin, max(windowWidth - subW - margin, margin))
        val anchorRowTop = target.top + parentRow.rect.top - scroll
        val subTop = anchorRowTop.coerceIn(topInset, max(bottomInset - subH, topInset))
        subTarget.set(subLeft, subTop, subLeft + subW, subTop + subH)
        subCaptureBounds.set(subTarget)
        subCaptureBounds.inset(-CaptureMargin * density, -CaptureMargin * density)

        subActiveRow = null
        subPlateVisible = false
        subPlateAlpha.reset(0f)
        subRowsDirty = true
        subOpen = true
        highlight(null, immediate = false)
        subProgress.target(1f, SubmenuSpring)
        overlay.hapticTick()
        overlay.requestFrame()
        overlay.invalidate()
    }

    private fun updateSubmenuContent(items: List<GlassMenuItemRecord>) {
        val sc = subContent ?: return
        sc.dark = content.dark
        sc.setItems(items, null, min(availableWidth, 230f * density), anchor.fontFamily)
        val subH = min(sc.height, maximumHeight)
        subMaximumScroll = max(sc.height - subH, 0f)
        subScroll = min(subScroll, subMaximumScroll)
        subRowsDirty = true
        val bottomInset = windowHeight - insets.bottom.toFloat()
        val topInset = insets.top.toFloat()
        val subTop = subTarget.top.coerceIn(topInset, max(bottomInset - subH, topInset))
        subTarget.set(subTarget.left, subTop, subTarget.left + sc.width, subTop + subH)
        subCaptureBounds.set(subTarget)
        subCaptureBounds.inset(-CaptureMargin * density, -CaptureMargin * density)
    }

    fun closeSubmenu() {
        if (!subOpen) return
        subOpen = false
        subParentId = null
        subActiveRow = null
        subPlateVisible = false
        subPlateAlpha.target(0f, PlateFade)
        subProgress.target(0f, SubmenuSpring)
        overlay.requestFrame()
        overlay.invalidate()
    }

    fun drawFallback(canvas: Canvas) {
        val subP = subProgress.value.coerceIn(0f, 1f)
        val mainSave = if (subP > 0.001f) {
            val s = canvas.save()
            val scale = 1f - 0.08f * subP
            canvas.scale(scale, scale, target.centerX(), target.centerY())
            s
        } else -1

        val frame = motion.frame
        liveBounds(shown)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (content.dark) Color.rgb(30, 30, 32) else Color.rgb(245, 245, 247)
            alpha = (255 * frame.contentProgress).toInt()
        }
        val radius = min(frame.radiusX, frame.radiusY)
        canvas.drawRoundRect(shown, radius, radius, paint)
        val save = canvas.saveLayerAlpha(shown, (255 * frame.contentProgress).toInt())
        canvas.clipRect(shown)
        canvas.translate(shown.left, shown.top)
        canvas.scale(shown.width() / target.width(), shown.height() / target.height())
        updatePlateRect()
        content.drawPlate(canvas, plateRect, plateAlpha.value, plateRect.centerX(), anchor.config.highlightOpacity, 0f)
        content.draw(canvas, scroll)
        canvas.restoreToCount(save)
        if (mainSave >= 0) canvas.restoreToCount(mainSave)

        if (subP > 0.001f) {
            val sc = subContent ?: return
            dimPaint.color = Color.argb((subP * 56f).toInt(), 0, 0, 0)
            canvas.drawRect(0f, 0f, windowWidth.toFloat(), windowHeight.toFloat(), dimPaint)
            val w = subTarget.width()
            val scale = 0.86f + 0.14f * subP
            val cx = subTarget.right - w * 0.15f
            val cy = subTarget.top + 12f * density
            subShown.set(
                cx - (cx - subTarget.left) * scale,
                cy - (cy - subTarget.top) * scale,
                cx + (subTarget.right - cx) * scale,
                cy + (subTarget.bottom - cy) * scale
            )
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (sc.dark) Color.rgb(30, 30, 32) else Color.rgb(245, 245, 247)
                alpha = (255 * subP).toInt()
            }
            val subR = CornerRadius * density * scale
            canvas.drawRoundRect(subShown, subR, subR, subPaint)
            val subSave = canvas.saveLayerAlpha(subShown, (255 * subP).toInt())
            canvas.clipRect(subShown)
            canvas.translate(subShown.left, subShown.top)
            canvas.scale(subShown.width() / subTarget.width(), subShown.height() / subTarget.height())
            val top = subPlateTop.value - subScroll
            subPlateRect.set(PlateInset * density, top, subTarget.width() - PlateInset * density, top + subPlateHeight.value)
            sc.drawPlate(canvas, subPlateRect, subPlateAlpha.value, subPlateRect.centerX(), anchor.config.highlightOpacity, 0f)
            sc.draw(canvas, subScroll)
            canvas.restoreToCount(subSave)
        }
    }

    fun beginAnchorLongPressDrag() {
        anchorLongPressDrag = true
        touchInside = true
        dismissOnUp = false
        scrolling = false
        longPressTriggered = false
        touchStartX = throughRect.centerX()
        touchStartY = throughRect.centerY()
        touchStartScroll = scroll
    }

    private fun MotionEvent.isStylusTool(): Boolean {
        if (pointerCount <= 0) return false
        val index = actionIndex.coerceIn(0, pointerCount - 1)
        val toolType = getToolType(index)
        return toolType == MotionEvent.TOOL_TYPE_STYLUS || toolType == MotionEvent.TOOL_TYPE_ERASER
    }

    fun onHover(event: MotionEvent) {
        if (!expanded || touchInside || subTouchInside || anchorLongPressDrag) return
        val x = event.x
        val y = event.y
        if (subOpen) {
            val sc = subContent ?: return
            when (event.actionMasked) {
                MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE -> {
                    val row = if (subTarget.contains(x, y)) {
                        sc.rowAt(x - subTarget.left, y - subTarget.top + subScroll)
                    } else {
                        null
                    }
                    highlightSub(row, immediate = false, emitHaptic = false)
                }
                MotionEvent.ACTION_HOVER_EXIT -> {
                    highlightSub(null, immediate = false, emitHaptic = false)
                }
            }
            return
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER, MotionEvent.ACTION_HOVER_MOVE -> {
                val row = if (target.contains(x, y)) {
                    content.rowAt(x - target.left, y - target.top + scroll)
                } else {
                    null
                }
                highlight(row, immediate = false, emitHaptic = false)
            }
            MotionEvent.ACTION_HOVER_EXIT -> {
                highlight(null, immediate = false, emitHaptic = false)
            }
        }
    }

    fun onTouch(event: MotionEvent) {
        if (subOpen) {
            onSubTouch(event)
            return
        }
        val x = event.x
        val y = event.y
        val isStylus = event.isStylusTool()
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                anchorLongPressDrag = false
                touchInside = target.contains(x, y)
                dismissOnUp = !touchInside
                touchStartX = x
                touchStartY = y
                touchStartScroll = scroll
                scrolling = false
                longPressTriggered = false
                if (touchInside) {
                    jelly.down(x, y)
                    val r = rowFor(x, y)
                    highlight(r, immediate = true)
                    if (r?.selectable == true && r.item.supportsLongPress && anchor.onItemLongSelect != null) {
                        overlay.postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (anchorLongPressDrag) {
                    if (target.contains(x, y)) {
                        jelly.move(x, y)
                        highlight(rowFor(x, y), immediate = false)
                    } else {
                        highlight(null, immediate = false)
                    }
                    return
                }
                if (!touchInside) return
                val dx = x - touchStartX
                val dy = y - touchStartY
                val slop = (if (isStylus) StylusLongPressCancelSlop else TouchLongPressCancelSlop) * density
                if (abs(dx) > slop || abs(dy) > slop) {
                    overlay.removeCallbacks(longPressRunnable)
                }
                val scrollThreshold = (if (isStylus) StylusScrollThreshold else TouchScrollThreshold) * density
                if (maximumScroll > 0f && (scrolling || abs(dy) > scrollThreshold)) {
                    overlay.removeCallbacks(longPressRunnable)
                    if (!scrolling) {
                        highlight(null, immediate = false)
                        jelly.releaseDrag()
                    }
                    scrolling = true
                    scroll = (touchStartScroll - dy).coerceIn(0f, maximumScroll)
                    rowsDirty = true
                    overlay.invalidate()
                    return
                }
                jelly.move(x, y)
                val targetRow = rowFor(x, y)
                if (targetRow !== activeRow) {
                    overlay.removeCallbacks(longPressRunnable)
                }
                highlight(targetRow, immediate = false)
            }
            MotionEvent.ACTION_UP -> {
                overlay.removeCallbacks(longPressRunnable)
                jelly.release()
                if (anchorLongPressDrag) {
                    anchorLongPressDrag = false
                    val row = content.rowAt(x - target.left, y - target.top + scroll)
                    if (row != null) {
                        select(row.index)
                    } else {
                        highlight(null, immediate = false)
                    }
                    return
                }
                if (longPressTriggered) {
                    longPressTriggered = false
                    highlight(null, immediate = false)
                    return
                }
                val exactRow = content.rowAt(x - target.left, y - target.top + scroll)
                val dx = x - touchStartX
                val dy = y - touchStartY
                val tapSlop = StylusTapReleaseSlop * density
                val row = exactRow ?: if (isStylus && dx * dx + dy * dy <= tapSlop * tapSlop) {
                    rowFor(x, y)
                } else {
                    null
                }
                when {
                    dismissOnUp -> overlay.requestClose()
                    row != null && !scrolling -> select(row.index)
                    else -> highlight(null, immediate = false)
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                overlay.removeCallbacks(longPressRunnable)
                anchorLongPressDrag = false
                longPressTriggered = false
                jelly.release()
                highlight(null, immediate = false)
            }
        }
    }

    private fun rowFor(x: Float, y: Float): GlassRow? =
        content.nearestRow(x - target.left, y - target.top + scroll, ScrubSlack * density)

    private fun highlight(row: GlassRow?, immediate: Boolean, emitHaptic: Boolean = true) {
        if (row === activeRow) return
        val hadRow = activeRow != null
        activeRow = row
        if (row == null) {
            plateVisible = false
            plateAlpha.target(0f, PlateFade)
        } else {
            if (!plateVisible && !hadRow) {
                plateTop.reset(row.rect.top)
                plateHeight.reset(row.rect.height())
            } else {
                plateTop.target(row.rect.top, PlateSlide)
                plateHeight.target(row.rect.height(), PlateSlide)
                if (emitHaptic) overlay.hapticTick()
            }
            plateVisible = true
            if (immediate) plateAlpha.reset(1f) else plateAlpha.target(1f, PlateFade)
        }
    }

    private fun onSubTouch(event: MotionEvent) {
        val sc = subContent ?: return
        val x = event.x
        val y = event.y
        val isStylus = event.isStylusTool()
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                subTouchInside = subTarget.contains(x, y)
                subDismissOnUp = !subTouchInside
                subTouchStartX = x
                subTouchStartY = y
                subTouchStartScroll = subScroll
                subScrolling = false
                if (subTouchInside) {
                    val r = sc.nearestRow(x - subTarget.left, y - subTarget.top + subScroll, ScrubSlack * density)
                    highlightSub(r, immediate = true)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (!subTouchInside) return
                val dy = y - subTouchStartY
                val scrollThreshold = (if (isStylus) StylusScrollThreshold else TouchScrollThreshold) * density
                if (subMaximumScroll > 0f && (subScrolling || abs(dy) > scrollThreshold)) {
                    if (!subScrolling) {
                        highlightSub(null, immediate = false)
                    }
                    subScrolling = true
                    subScroll = (subTouchStartScroll - dy).coerceIn(0f, subMaximumScroll)
                    subRowsDirty = true
                    overlay.invalidate()
                    return
                }
                val r = sc.nearestRow(x - subTarget.left, y - subTarget.top + subScroll, ScrubSlack * density)
                highlightSub(r, immediate = false)
            }
            MotionEvent.ACTION_UP -> {
                val exactRow = sc.rowAt(x - subTarget.left, y - subTarget.top + subScroll)
                val dx = x - subTouchStartX
                val dy = y - subTouchStartY
                val tapSlop = StylusTapReleaseSlop * density
                val row = exactRow ?: if (isStylus && dx * dx + dy * dy <= tapSlop * tapSlop) {
                    sc.nearestRow(x - subTarget.left, y - subTarget.top + subScroll, ScrubSlack * density)
                } else {
                    null
                }
                when {
                    subDismissOnUp -> closeSubmenu()
                    row != null && !subScrolling -> selectSubRow(row)
                    else -> highlightSub(null, immediate = false)
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                highlightSub(null, immediate = false)
            }
        }
    }

    private fun highlightSub(row: GlassRow?, immediate: Boolean, emitHaptic: Boolean = true) {
        if (row === subActiveRow) return
        val hadRow = subActiveRow != null
        subActiveRow = row
        if (row == null) {
            subPlateVisible = false
            subPlateAlpha.target(0f, PlateFade)
        } else {
            if (!subPlateVisible && !hadRow) {
                subPlateTop.reset(row.rect.top)
                subPlateHeight.reset(row.rect.height())
            } else {
                subPlateTop.target(row.rect.top, PlateSlide)
                subPlateHeight.target(row.rect.height(), PlateSlide)
                if (emitHaptic) overlay.hapticTick()
            }
            subPlateVisible = true
            if (immediate) subPlateAlpha.reset(1f) else subPlateAlpha.target(1f, PlateFade)
        }
    }

    private fun selectSubRow(row: GlassRow) {
        if (!row.selectable) return
        anchor.notifySelect(row.item, row.index)
        if (row.item.keepOpen) {
            highlightSub(null, immediate = false)
        } else {
            closeSubmenu()
        }
    }

    fun select(index: Int) {
        val row = content.rows.firstOrNull { it.index == index }?.takeIf { it.selectable } ?: return
        if (row.item.children.isNotEmpty()) {
            openSubmenu(row)
            return
        }
        anchor.notifySelect(row.item, row.index)
        if (row.item.keepOpen) {
            highlight(null, immediate = false)
        } else {
            overlay.requestClose()
        }
    }

    fun rowIndexAt(x: Float, y: Float): Int = content.rowAt(x - target.left, y - target.top + scroll)?.index ?: -1

    fun accessibleRows(): List<GlassRow> = if (expanded) content.rows.filter { !it.isSeparator } else emptyList()

    fun screenRect(row: GlassRow?): Rect {
        val rect = row?.rect ?: return Rect(0, 0, 1, 1)
        return Rect(
            (target.left + rect.left).toInt(), (target.top + rect.top - scroll).toInt(),
            (target.left + rect.right).toInt(), (target.top + rect.bottom - scroll).toInt()
        )
    }

    fun release() {
        overlay.removeCallbacks(longPressRunnable)
        rowsNode?.discardDisplayList()
        plateNode?.discardDisplayList()
        subRowsNode?.discardDisplayList()
        subPlateNode?.discardDisplayList()
    }

    private companion object {
        const val CornerRadius = 34f
        const val PlateInset = 8f
        const val ScrubSlack = 24f
        const val TouchLongPressCancelSlop = 8f
        const val StylusLongPressCancelSlop = 14f
        const val TouchScrollThreshold = 10f
        const val StylusScrollThreshold = 18f
        const val StylusTapReleaseSlop = 14f
        const val CaptureMargin = 48f
        const val MinimumRowsScale = 0.25f
        const val NeckSigma = 20f
        const val FieldCellsPerSigma = 4f
        const val FieldCells = 64f
        const val MenuLightRadius = 80f
        const val MenuLift = 0.018f
        const val MenuPool = 0.03f
        const val MenuRimLift = 0.12f
        val PlateSlide = GlassSpringSpec(0.85f, 0.13f)
        val PlateFade = GlassSpringSpec(1f, 0.14f)
        val SubmenuSpring = GlassSpringSpec(0.86f, 0.22f)
    }
}

package com.jian.nemo.core.ui.component.liquid.menu

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.RectF
import android.graphics.RenderNode
import android.os.Build
import android.os.SystemClock
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import com.jian.nemo.core.ui.component.liquid.menu.motion.GlassJelly
import com.jian.nemo.core.ui.component.liquid.menu.overlay.GlassMenuOverlay
import com.jian.nemo.core.ui.component.liquid.menu.records.GlassMenuItemRecord
import com.jian.nemo.core.ui.component.liquid.menu.render.GlassMaterialConfig
import com.jian.nemo.core.ui.component.liquid.menu.render.GlassRenderer
import com.jian.nemo.core.ui.component.liquid.menu.render.GlassSurfaceState
import com.jian.nemo.core.ui.component.liquid.menu.render.GlassTriggerConfig
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class NemoGlassMenuView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    var onItemSelect: ((item: GlassMenuItemRecord, index: Int) -> Unit)? = null
    var onItemLongSelect: ((item: GlassMenuItemRecord, index: Int) -> Unit)? = null
    var onMenuOpenChange: ((open: Boolean) -> Unit)? = null
    var onMenuActiveChange: ((active: Boolean) -> Unit)? = null

    private var overlay: GlassMenuOverlay? = null
    private var glassRenderer: Any? = null
    private var contentNode: Any? = null
    private var menuActive = false
    val isMenuActive get() = menuActive
    private val density = resources.displayMetrics.density
    internal val jelly = GlassJelly()
    private var pressX = 0f
    private var pressY = 0f
    private var pressTime = 0L
    internal val placement = RectF()
    internal var placementAlpha = -1f

    internal var triggerConfig = GlassTriggerConfig()
        set(value) {
            field = value
            overlay?.invalidate()
        }
    internal var config = GlassMaterialConfig()
        set(value) {
            field = value
            overlay?.invalidate()
        }

    internal val surfaceState = GlassSurfaceState()
    var items: List<GlassMenuItemRecord> = emptyList()
        set(value) {
            field = value
            overlay?.menuSession?.takeIf { it.anchor === this }?.refreshItems()
        }
    var glass = true
        set(value) {
            field = value
            refreshDrawing()
        }
    var restingInOverlay = true
        set(value) {
            if (field != value) {
                field = value
                isClickable = value
                isFocusable = value
                refreshDrawing()
            }
        }
    var iconColor: Int? = null
        set(value) {
            if (field != value) {
                field = value
                refreshDrawing()
            }
        }
    var cornerRadius: Float? = null
        set(value) {
            field = value
            overlay?.invalidate()
        }
    var colorScheme = "auto"
        set(value) {
            if (field != value) {
                field = value
                overlay?.menuSession?.takeIf { it.anchor === this }?.refreshColorScheme()
                refreshDrawing()
            }
        }
    var menuWidth: Float? = null
    var fontFamily: String? = null
    var alignment = "auto"
    var openOnPress = false
    var openOnLongPress = false
    private var longPressOpened = false
    private var longPressDownX = 0f
    private var longPressDownY = 0f
    private val touchSlop by lazy { ViewConfiguration.get(context).scaledTouchSlop.toFloat() }
    private val longPressRunnable = Runnable {
        if (!openOnLongPress || menuActive || !isAttachedToWindow || items.isEmpty()) return@Runnable
        longPressOpened = true
        parent?.requestDisallowInterceptTouchEvent(true)
        if (!restingInOverlay) {
            val now = SystemClock.uptimeMillis()
            val cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
            super.dispatchTouchEvent(cancel)
            cancel.recycle()
        }
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        open()
        overlay?.beginAnchorLongPressDrag()
    }
    var isTransitionSettled: Boolean = true
        set(value) {
            if (field != value) {
                field = value
                refreshDrawing()
            }
        }

    private val supportsGlass get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    internal val drawsGlass get() = glass && supportsGlass && restingInOverlay
    private val overlayDrawsChildren get() = supportsGlass && overlay != null && ((glass && restingInOverlay) || menuActive) && effectiveAlpha() > 0f

    init {
        setWillNotDraw(false)
        isClickable = true
        isFocusable = true
    }

    override fun performClick(): Boolean {
        super.performClick()
        if (restingInOverlay && !menuActive) {
            open()
        }
        return true
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val root = rootView as? ViewGroup ?: return
        overlay = GlassMenuOverlay.obtain(root).also { it.register(this) }
        refreshDrawing()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        longPressOpened = false
        overlay?.unregister(this)
        overlay = null
        val wasActive = menuActive
        menuActive = false
        if (wasActive) onMenuActiveChange?.invoke(false)
        if (supportsGlass) releaseGraphics()
        super.onDetachedFromWindow()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun releaseGraphics() {
        (glassRenderer as? GlassRenderer)?.release()
        glassRenderer = null
        (contentNode as? RenderNode)?.discardDisplayList()
        contentNode = null
    }

    private fun refreshDrawing() {
        invalidate()
        overlay?.invalidate()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (longPressOpened) {
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    overlay?.forwardTouchFromAnchor(this, event)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    overlay?.forwardTouchFromAnchor(this, event)
                    longPressOpened = false
                    parent?.requestDisallowInterceptTouchEvent(false)
                    if (drawsGlass) {
                        jelly.release()
                        overlay?.requestFrame()
                    }
                }
            }
            return true
        }
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            pressX = event.x
            pressY = event.y
            pressTime = SystemClock.uptimeMillis()
            longPressDownX = event.x
            longPressDownY = event.y
            longPressOpened = false
            removeCallbacks(longPressRunnable)
            if (openOnLongPress && !openOnPress && !menuActive && items.isNotEmpty()) {
                postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
            }
        } else if (event.actionMasked == MotionEvent.ACTION_MOVE) {
            val index = event.actionIndex.coerceIn(0, (event.pointerCount - 1).coerceAtLeast(0))
            val toolType = if (event.pointerCount > 0) event.getToolType(index) else MotionEvent.TOOL_TYPE_UNKNOWN
            val isStylus = toolType == MotionEvent.TOOL_TYPE_STYLUS || toolType == MotionEvent.TOOL_TYPE_ERASER
            val effectiveSlop = if (isStylus) max(touchSlop, 14f * density) else touchSlop
            if (hypot(event.x - longPressDownX, event.y - longPressDownY) > effectiveSlop) {
                removeCallbacks(longPressRunnable)
            }
        } else if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            removeCallbacks(longPressRunnable)
        }
        if (drawsGlass) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    jelly.down(event.x, event.y)
                    overlay?.requestFrame()
                    if (openOnPress && !menuActive) {
                        open()
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    jelly.move(event.x, event.y)
                    overlay?.requestFrame()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    jelly.release()
                    overlay?.requestFrame()
                }
            }
        }
        return super.dispatchTouchEvent(event)
    }

    internal fun applyLight(state: GlassSurfaceState, origin: RectF, opacity: Float) {
        val glow = jelly.glowValue * opacity * triggerConfig.shine
        state.pressX = origin.left + jelly.lightPositionX
        state.pressY = origin.top + jelly.lightPositionY
        state.pressRadius = LightRadius * density
        state.poolGain = LightPool * glow
        state.pressLift = LightLift * glow
        state.rimLift = LightRimLift * glow
    }

    internal fun iconView(slot: Int): View? = null

    private val dotPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
    }

    private fun drawDefaultEllipsis(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val dotRadius = 3.6f * density
        val spacing = 8.5f * density
        dotPaint.color = iconColor ?: if (isDark()) android.graphics.Color.WHITE else android.graphics.Color.rgb(28, 28, 30)
        canvas.drawCircle(cx - spacing, cy, dotRadius, dotPaint)
        canvas.drawCircle(cx, cy, dotRadius, dotPaint)
        canvas.drawCircle(cx + spacing, cy, dotRadius, dotPaint)
    }

    private val restingBackgroundPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
    }
    private val restingStrokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!glass || !restingInOverlay || overlayDrawsChildren) return

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val radius = cornerRadiusPx(placement.apply { set(0f, 0f, w, h) })
        val isDark = isDark()

        restingBackgroundPaint.color = if (isDark) {
            android.graphics.Color.argb((255 * 0.15f).toInt(), 255, 255, 255)
        } else {
            android.graphics.Color.argb((255 * 0.30f).toInt(), 255, 255, 255)
        }
        canvas.drawRoundRect(0f, 0f, w, h, radius, radius, restingBackgroundPaint)

        restingStrokePaint.strokeWidth = 0.75f * density
        restingStrokePaint.color = if (isDark) {
            android.graphics.Color.argb((255 * 0.15f).toInt(), 255, 255, 255)
        } else {
            android.graphics.Color.argb((255 * 0.20f).toInt(), 255, 255, 255)
        }
        val inset = restingStrokePaint.strokeWidth / 2f
        canvas.drawRoundRect(inset, inset, w - inset, h - inset, radius - inset, radius - inset, restingStrokePaint)
    }

    override fun dispatchDraw(canvas: Canvas) {
        if (overlayDrawsChildren || !restingInOverlay) return
        if (childCount == 0) {
            drawDefaultEllipsis(canvas)
        }
        super.dispatchDraw(canvas)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    internal fun recordContent(): RenderNode {
        val node = contentNode as? RenderNode ?: RenderNode("GlassMenu.trigger").also { contentNode = it }
        val w = maxOf(width, 1)
        val h = maxOf(height, 1)
        node.setPosition(0, 0, w, h)
        node.setPivotX(w / 2f)
        node.setPivotY(h / 2f)
        node.setScaleX(1f)
        node.setScaleY(1f)
        node.setTranslationX(0f)
        node.setTranslationY(0f)
        node.setRenderEffect(null)
        val recording = node.beginRecording(w, h)
        if (childCount == 0 || !restingInOverlay) {
            drawDefaultEllipsis(recording)
        } else {
            super.dispatchDraw(recording)
        }
        node.endRecording()
        return node
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    internal fun renderer(pixelDensity: Float): GlassRenderer =
        glassRenderer as? GlassRenderer ?: GlassRenderer(pixelDensity, pixelDensity * FieldStep).also { glassRenderer = it }

    internal fun isDark(): Boolean = when (colorScheme) {
        "dark" -> true
        "light" -> false
        else -> resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    internal fun cornerRadiusPx(bounds: RectF): Float {
        val capsule = min(bounds.width(), bounds.height()) / 2f
        return min(cornerRadius?.times(density) ?: capsule, capsule)
    }

    internal fun effectiveAlpha(): Float {
        if (!isTransitionSettled && !menuActive && overlay?.menuSession?.anchor !== this) {
            return 0f
        }
        var result = 1f
        var current: View? = this
        while (current != null) {
            result *= current.alpha
            current = current.parent as? View
        }
        return result
    }

    fun open(x: Double? = null, y: Double? = null, width: Double? = null, height: Double? = null) {
        val target = overlay ?: return
        if (items.isEmpty() || this.width == 0 || this.height == 0) return
        if (menuActive && target.menuSession?.expanded == true) return
        val pressed = if (followsPress) pressedRect(target) else null
        val through = pressed ?: if (x != null && y != null && width != null && height != null) {
            RectF(
                (x * density).toFloat(), (y * density).toFloat(),
                ((x + width) * density).toFloat(), ((y + height) * density).toFloat()
            )
        } else null
        menuActive = true
        onMenuActiveChange?.invoke(true)
        performHapticFeedback(HapticFeedbackConstants.TEXT_HANDLE_MOVE)
        target.open(this, through)
        invalidate()
    }

    fun beginLongPressFromHost() {
        if (menuActive || items.isEmpty() || !isAttachedToWindow) return
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        open()
        overlay?.beginAnchorLongPressDrag()
    }

    fun moveLongPressFromHost(localX: Float, localY: Float) {
        overlay?.forwardActionFromAnchor(this, MotionEvent.ACTION_MOVE, localX, localY)
    }

    fun endLongPressFromHost(localX: Float, localY: Float, canceled: Boolean) {
        overlay?.forwardActionFromAnchor(
            this,
            if (canceled) MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP,
            localX,
            localY
        )
    }

    internal val followsPress get() = false

    private fun pressedRect(target: GlassMenuOverlay): RectF? {
        if (SystemClock.uptimeMillis() - pressTime > PressMemory) return null
        val bounds = RectF()
        target.anchorRect(this, bounds)
        val half = min(bounds.height() / 2f, PressRadius * density)
        val centerX = (bounds.left + pressX).coerceIn(bounds.left + half, bounds.right - half)
        val centerY = (bounds.top + pressY).coerceIn(bounds.top + half, bounds.bottom - half)
        return RectF(centerX - half, centerY - half, centerX + half, centerY + half)
    }

    fun close() {
        overlay?.takeIf { it.menuSession?.anchor === this }?.requestClose()
    }

    internal fun notifySelect(item: GlassMenuItemRecord, index: Int) {
        onItemSelect?.invoke(item, index)
    }

    internal fun notifyLongSelect(item: GlassMenuItemRecord, index: Int) {
        onItemLongSelect?.invoke(item, index)
    }

    internal fun notifyOpenChange(open: Boolean) {
        onMenuOpenChange?.invoke(open)
    }

    internal fun onSessionFinished() {
        menuActive = false
        onMenuActiveChange?.invoke(false)
        invalidate()
    }

    private companion object {
        const val FieldStep = 4f
        const val PressMemory = 1000L
        const val PressRadius = 22f
        const val LightRadius = 38f
        const val LightLift = 0.055f
        const val LightPool = 0.07f
        const val LightRimLift = 0.3f
    }
}

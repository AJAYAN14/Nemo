package com.jian.nemo.core.ui.component.popup

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.Shader
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.jian.nemo.core.designsystem.shape.RoundedRectangle
import com.jian.nemo.core.designsystem.theme.NemoSurfaceLevel
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class NemoPopupPlacement {
    OverAnchorEnd,
    OverAnchorStart,
}

@Stable
internal class NemoPopupEntry(
    val id: Long,
    expanded: Boolean,
    anchorInRoot: Rect?,
    sourceSnapshot: ImageBitmap?,
    val sourceColor: Color?,
    val bareSource: Boolean,
    val placement: NemoPopupPlacement,
    val menuWidth: Dp?,
    val minWidth: Dp,
    val maxWidth: Dp,
    val extraOffsetX: Dp,
    val extraOffsetY: Dp,
    val applyCardPadding: Boolean,
    platterSuppressed: Boolean,
    onDismissRequest: () -> Unit,
    onRenderingChanged: ((Boolean) -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    var isExpanded by mutableStateOf(expanded)
    var anchorInRoot by mutableStateOf(anchorInRoot)
    var sourceSnapshot by mutableStateOf(sourceSnapshot)
    var platterSuppressed by mutableStateOf(platterSuppressed)
    var onDismissRequest by mutableStateOf(onDismissRequest)
    var onRenderingChanged by mutableStateOf(onRenderingChanged)
    var content by mutableStateOf(content)
}

@Stable
class NemoPopupHostController {
    private val idGenerator = AtomicLong(1L)
    internal var activeEntry by mutableStateOf<NemoPopupEntry?>(null)
        private set

    internal fun nextId(): Long = idGenerator.getAndIncrement()

    internal fun attach(entry: NemoPopupEntry) {
        val previous = activeEntry
        if (previous != null && previous.id != entry.id) {
            previous.isExpanded = false
            previous.onRenderingChanged?.invoke(false)
        }
        activeEntry = entry
    }

    internal fun detach(entryId: Long) {
        if (activeEntry?.id == entryId) {
            activeEntry = null
        }
    }
}

val LocalNemoPopupHost = staticCompositionLocalOf<NemoPopupHostController?> { null }

@Composable
fun rememberNemoPopupHostController(): NemoPopupHostController = remember { NemoPopupHostController() }

/**
 * 根级同窗口弹窗宿主，挂载于主 Activity 根容器最顶层，
 * 与触发按钮共享同一窗口、坐标系与 VSync 帧，消除跨窗口同步闪烁。
 */
@Composable
fun NemoPopupOverlay(
    controller: NemoPopupHostController,
    modifier: Modifier = Modifier,
) {
    val entry = controller.activeEntry ?: return
    key(entry.id) {
        BackHandler(enabled = entry.isExpanded) {
            entry.onDismissRequest()
        }
        NemoPopupMorphLayer(
            expanded = entry.isExpanded,
            onDismissRequest = entry.onDismissRequest,
            menuWidth = entry.menuWidth,
            minWidth = entry.minWidth,
            maxWidth = entry.maxWidth,
            placement = entry.placement,
            anchorInRoot = entry.anchorInRoot,
            sourceSnapshot = entry.sourceSnapshot,
            sourceColor = entry.sourceColor,
            bareSource = entry.bareSource,
            platterSuppressed = entry.platterSuppressed,
            applyCardPadding = entry.applyCardPadding,
            onRenderingChanged = { rendering ->
                entry.onRenderingChanged?.invoke(rendering)
                if (!rendering) {
                    controller.detach(entry.id)
                }
            },
            extraOffsetX = entry.extraOffsetX,
            extraOffsetY = entry.extraOffsetY,
            modifier = modifier,
            content = entry.content,
        )
    }
}

/**
 * 锚点弹窗桥接器：优先提交到同窗口根级 [NemoPopupOverlay]；
 * 若当前树未挂载根宿主（如独立 Preview），自动回退到标准 [Popup]。
 */
@Composable
internal fun NemoAnchoredPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    menuWidth: Dp? = null,
    minWidth: Dp = NemoPopupTokens.MinWidthDp.dp,
    maxWidth: Dp = NemoPopupTokens.MaxWidthDp.dp,
    placement: NemoPopupPlacement = NemoPopupPlacement.OverAnchorEnd,
    anchorInRoot: Rect? = null,
    sourceSnapshot: ImageBitmap? = null,
    sourceColor: Color? = null,
    bareSource: Boolean = false,
    platterSuppressed: Boolean = false,
    applyCardPadding: Boolean = true,
    onRenderingChanged: ((Boolean) -> Unit)? = null,
    extraOffsetX: Dp = 0.dp,
    extraOffsetY: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = LocalNemoPopupHost.current
    if (host != null) {
        val entryId = remember { host.nextId() }
        val entry = remember(entryId) {
            NemoPopupEntry(
                id = entryId,
                expanded = expanded,
                anchorInRoot = anchorInRoot,
                sourceSnapshot = sourceSnapshot,
                sourceColor = sourceColor,
                bareSource = bareSource,
                placement = placement,
                menuWidth = menuWidth,
                minWidth = minWidth,
                maxWidth = maxWidth,
                extraOffsetX = extraOffsetX,
                extraOffsetY = extraOffsetY,
                applyCardPadding = applyCardPadding,
                platterSuppressed = platterSuppressed,
                onDismissRequest = onDismissRequest,
                onRenderingChanged = onRenderingChanged,
                content = content,
            )
        }
        entry.isExpanded = expanded
        entry.anchorInRoot = anchorInRoot
        entry.sourceSnapshot = sourceSnapshot
        entry.platterSuppressed = platterSuppressed
        entry.onDismissRequest = onDismissRequest
        entry.onRenderingChanged = onRenderingChanged
        entry.content = content

        LaunchedEffect(expanded) {
            if (expanded) {
                host.attach(entry)
            }
        }
        DisposableEffect(host, entryId) {
            onDispose {
                if (host.activeEntry?.id == entryId) {
                    onRenderingChanged?.invoke(false)
                    host.detach(entryId)
                }
            }
        }
        return
    }

    // 独立环境回退（无根宿主时）
    var fallbackVisible by remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded) {
        if (expanded) fallbackVisible = true
    }
    if (!fallbackVisible) return

    val fullScreenProvider = remember {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBoundsInWindow: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset = IntOffset.Zero
        }
    }
    Popup(
        popupPositionProvider = fullScreenProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            clippingEnabled = false,
        ),
    ) {
        NemoPopupMorphLayer(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            menuWidth = menuWidth,
            minWidth = minWidth,
            maxWidth = maxWidth,
            placement = placement,
            anchorInRoot = anchorInRoot,
            sourceSnapshot = sourceSnapshot,
            sourceColor = sourceColor,
            bareSource = bareSource,
            platterSuppressed = platterSuppressed,
            applyCardPadding = applyCardPadding,
            onRenderingChanged = { rendering ->
                onRenderingChanged?.invoke(rendering)
                if (!rendering) fallbackVisible = false
            },
            extraOffsetX = extraOffsetX,
            extraOffsetY = extraOffsetY,
            content = content,
        )
    }
}

@Composable
private fun NemoPopupMorphLayer(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    menuWidth: Dp?,
    minWidth: Dp,
    maxWidth: Dp,
    placement: NemoPopupPlacement,
    anchorInRoot: Rect?,
    sourceSnapshot: ImageBitmap?,
    sourceColor: Color?,
    bareSource: Boolean,
    platterSuppressed: Boolean,
    applyCardPadding: Boolean,
    onRenderingChanged: ((Boolean) -> Unit)?,
    extraOffsetX: Dp,
    extraOffsetY: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    var isClosing by remember { mutableStateOf(false) }
    var hasNotifiedVisible by remember { mutableStateOf(false) }
    var openElapsedSec by remember { mutableFloatStateOf(0f) }
    var returnElapsedSec by remember { mutableFloatStateOf(0f) }
    var closingFromFrame by remember { mutableStateOf<PopupPlatterFrame?>(null) }
    val fallbackCloseProgress = remember { Animatable(0f) }

    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val containerColor = NemoSurfaceLevel.floatingOf(colorScheme).colorOf(colorScheme)
    val resolvedSourceColor = if (bareSource) Color.Transparent else (sourceColor ?: containerColor)
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val safeDrawing = WindowInsets.safeDrawing
    val safeLeftPx = safeDrawing.getLeft(density, layoutDirection)
    val safeTopPx = safeDrawing.getTop(density)
    val safeRightPx = safeDrawing.getRight(density, layoutDirection)
    val safeBottomPx = safeDrawing.getBottom(density)
    val screenMarginPx = with(density) { NemoPopupTokens.ScreenMarginDp.dp.roundToPx() }
    val anchorOverlapPx = with(density) { NemoPopupTokens.AnchorOverlapDp.dp.roundToPx() }
    val extraXPx = with(density) { extraOffsetX.roundToPx() }
    val extraYPx = with(density) { extraOffsetY.roundToPx() }
    val bareMarginHPx = with(density) { NemoPopupTokens.BareMarginHorizontalDp.dp.toPx() }
    val bareMarginVPx = with(density) { NemoPopupTokens.BareMarginVerticalDp.dp.toPx() }
    val shadowBlurPx = with(density) { NemoPopupTokens.ShadowBlurDp.dp.toPx() }
    val shadowOffsetYPx = with(density) { NemoPopupTokens.ShadowOffsetYDp.dp.toPx() }

    var overlayOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var overlaySize by remember { mutableStateOf(IntSize.Zero) }
    var localAnchor by remember { mutableStateOf<Rect?>(null) }
    var cardSizePx by remember { mutableStateOf(IntSize.Zero) }
    var pinnedTopRight by remember { mutableStateOf<IntOffset?>(null) }
    var pinnedAnchor by remember { mutableStateOf<Rect?>(null) }
    var pinnedOverlaySize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(expanded) {
        if (expanded) {
            isClosing = false
            closingFromFrame = null
            pinnedTopRight = null
            fallbackCloseProgress.snapTo(0f)
            returnElapsedSec = 0f
            openElapsedSec = 0f
            while (cardSizePx.width <= 0 || cardSizePx.height <= 0 || overlaySize.width <= 0 || overlaySize.height <= 0) {
                withFrameNanos {}
            }
            if (!hasNotifiedVisible) {
                hasNotifiedVisible = true
                onRenderingChanged?.invoke(true)
            }
            var startNanos = 0L
            while (openElapsedSec < NemoPopupTokens.OpenDurationSec) {
                withFrameNanos { frameNanos ->
                    if (startNanos == 0L) startNanos = frameNanos
                    openElapsedSec = ((frameNanos - startNanos) / 1e9f)
                        .coerceIn(0f, NemoPopupTokens.OpenDurationSec)
                }
            }
            openElapsedSec = NemoPopupTokens.OpenDurationSec
        } else {
            val anchor = localAnchor
            val cardW = cardSizePx.width.toFloat()
            val cardH = cardSizePx.height.toFloat()
            isClosing = true
            if (anchor != null && cardW > 0f && cardH > 0f) {
                val dropAnchor = dropAnchorOf(anchor, bareSource, bareMarginHPx, bareMarginVPx)
                closingFromFrame = computeOpeningFrame(openElapsedSec, cardW, cardH, dropAnchor, density)
                returnElapsedSec = 0f
                var startNanos = 0L
                while (returnElapsedSec < NemoPopupTokens.ReturnDurationSec) {
                    withFrameNanos { frameNanos ->
                        if (startNanos == 0L) startNanos = frameNanos
                        returnElapsedSec = ((frameNanos - startNanos) / 1e9f)
                            .coerceIn(0f, NemoPopupTokens.ReturnDurationSec)
                    }
                }
                returnElapsedSec = NemoPopupTokens.ReturnDurationSec
            } else {
                fallbackCloseProgress.snapTo(0f)
                fallbackCloseProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = NemoPopupTokens.ShrinkDurationMs,
                        easing = NemoPopupTokens.EaseOut,
                    ),
                )
            }
            isClosing = false
            closingFromFrame = null
            pinnedTopRight = null
            hasNotifiedVisible = false
            onRenderingChanged?.invoke(false)
        }
    }

    val shadowPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
        }
    }

    val winW = overlaySize.width.coerceAtLeast(1)
    val winH = overlaySize.height.coerceAtLeast(1)
    val contentW = cardSizePx.width.coerceAtLeast(1)
    val contentH = cardSizePx.height.coerceAtLeast(1)
    val anchorInOverlay = anchorInRoot?.translate(-overlayOriginInRoot.x, -overlayOriginInRoot.y)

    val insetLeft = safeLeftPx + screenMarginPx
    val insetTop = safeTopPx + screenMarginPx
    val insetRight = safeRightPx + screenMarginPx
    val insetBottom = safeBottomPx + screenMarginPx
    val maxX = winW - insetRight - contentW
    val maxY = winH - insetBottom - contentH

    val pinValid = pinnedTopRight != null &&
        pinnedAnchor == anchorInOverlay &&
        pinnedOverlaySize == overlaySize

    val preferStart = placement == NemoPopupPlacement.OverAnchorStart
    val (rawX, rawY) = if (pinValid) {
        val pin = pinnedTopRight!!
        (pin.x - contentW) to pin.y
    } else if (anchorInOverlay != null) {
        val x = if (preferStart) {
            anchorInOverlay.left.roundToInt() + extraXPx
        } else {
            anchorInOverlay.right.roundToInt() - contentW + extraXPx
        }
        val y = anchorInOverlay.top.roundToInt() - anchorOverlapPx + extraYPx
        x to y
    } else {
        val fallbackX = if (preferStart) insetLeft else (winW - insetRight - contentW)
        fallbackX to insetTop
    }

    val minY = max(safeTopPx, min(insetTop, rawY))
    val cardX = rawX.coerceIn(insetLeft, max(insetLeft, maxX))
    val cardY = rawY.coerceIn(minY, max(minY, maxY))

    if (!pinValid && cardSizePx.width > 0 && overlaySize.width > 0) {
        pinnedTopRight = IntOffset(cardX + contentW, cardY)
        pinnedAnchor = anchorInOverlay
        pinnedOverlaySize = overlaySize
    }

    val computedLocalAnchor = anchorInOverlay?.translate(-cardX.toFloat(), -cardY.toFloat())
    if (computedLocalAnchor != null && computedLocalAnchor != localAnchor) {
        localAnchor = computedLocalAnchor
    }

    val cardW = contentW.toFloat()
    val cardH = contentH.toFloat()
    val fallbackBtnPx = with(density) { 44.dp.toPx() }
    val controlAnchor = computedLocalAnchor ?: Rect(
        left = if (preferStart) 0f else (cardW - fallbackBtnPx).coerceAtLeast(0f),
        top = 0f,
        right = if (preferStart) fallbackBtnPx else cardW,
        bottom = fallbackBtnPx,
    )
    val dropAnchor = dropAnchorOf(controlAnchor, bareSource, bareMarginHPx, bareMarginVPx)
    val isMeasured = cardSizePx.width > 0 && cardSizePx.height > 0 && overlaySize.width > 0 && overlaySize.height > 0
    val hasAnchorReturn = computedLocalAnchor != null && cardSizePx.width > 0 && cardSizePx.height > 0

    val frame = when {
        !isClosing -> computeOpeningFrame(openElapsedSec, cardW, cardH, dropAnchor, density)
        hasAnchorReturn -> computeReturnFrame(returnElapsedSec, cardW, cardH, dropAnchor, closingFromFrame, density)
        else -> computeFallbackCloseFrame(fallbackCloseProgress.value, cardW, cardH, controlAnchor, density)
    }

    val usePlatter = !platterSuppressed || isClosing
    val widthModifier = if (!applyCardPadding) {
        Modifier
    } else if (menuWidth != null) {
        Modifier.width(menuWidth)
    } else {
        Modifier
            .width(IntrinsicSize.Max)
            .widthIn(min = minWidth, max = maxWidth)
    }
    val maxAvailableHeightDp = if (overlaySize.height > 0) {
        with(density) { (winH - insetTop - insetBottom).coerceAtLeast(1).toDp() }
    } else {
        Dp.Unspecified
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                overlayOriginInRoot = coords.boundsInRoot().topLeft
                overlaySize = coords.size
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(onDismissRequest) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            onDismissRequest()
                        }
                    }
                },
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(cardX, cardY) }
                .onSizeChanged { cardSizePx = it }
                .then(widthModifier)
                .graphicsLayer { alpha = if (isMeasured) 1f else 0f }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .drawWithContent {
                    if (!isMeasured || size.width <= 0f || size.height <= 0f) return@drawWithContent
                    if (!usePlatter) {
                        this@drawWithContent.drawContent()
                        return@drawWithContent
                    }
                    val platter = frame.platter
                    val radiusDp = with(density) { frame.radiusPx.toDp() }.coerceAtLeast(0.dp)
                    val localPlatterPath = RoundedRectangle(radiusDp)
                        .createOutline(Size(platter.width, platter.height), layoutDirection, this)
                        .asPopupPath()
                    val platterPath = Path().apply {
                        addPath(localPlatterPath, Offset(platter.left, platter.top))
                    }

                    val droplet = frame.droplet
                    val outlinePath = if (droplet != null && frame.blendPx > 0.5f) {
                        buildPopupGooPairOutline(
                            a = platter,
                            radiusPx = frame.radiusPx,
                            b = droplet,
                            blendPx = frame.blendPx,
                            density = this,
                            layoutDirection = layoutDirection,
                        )
                    } else if (droplet != null) {
                        val pillRadiusDp = with(density) { (droplet.minDimension / 2f).toDp() }.coerceAtLeast(0.dp)
                        val localPill = RoundedRectangle(pillRadiusDp)
                            .createOutline(Size(droplet.width, droplet.height), layoutDirection, this)
                            .asPopupPath()
                        val pillPath = Path().apply { addPath(localPill, Offset(droplet.left, droplet.top)) }
                        Path.combine(PathOperation.Union, platterPath, pillPath)
                    } else {
                        platterPath
                    }

                    if (frame.shadowStrength > 0.005f) {
                        val baseAlpha = if (isDark) NemoPopupTokens.ShadowAlphaDark else NemoPopupTokens.ShadowAlphaLight
                        clipPath(outlinePath, clipOp = ClipOp.Difference) {
                            drawIntoCanvas { canvas ->
                                shadowPaint.color = Color.Black
                                    .copy(alpha = (baseAlpha * frame.shadowStrength).coerceIn(0f, 1f))
                                    .toArgb()
                                shadowPaint.maskFilter = BlurMaskFilter(shadowBlurPx, BlurMaskFilter.Blur.NORMAL)
                                canvas.nativeCanvas.save()
                                canvas.nativeCanvas.translate(0f, shadowOffsetYPx)
                                canvas.nativeCanvas.drawPath(platterPath.asAndroidPath(), shadowPaint)
                                canvas.nativeCanvas.restore()
                                shadowPaint.maskFilter = null
                            }
                        }
                    }

                    val fillColor = lerpColor(resolvedSourceColor, containerColor, frame.fillMix.coerceIn(0f, 1f))
                    drawPath(path = outlinePath, color = fillColor)

                    this@drawWithContent.drawContent()
                },
        ) {
            val droplet = frame.droplet
            if (isMeasured && usePlatter && sourceSnapshot != null && droplet != null && frame.sourceOpacity > 0.01f) {
                val glyphRect = glyphRectInDroplet(droplet, controlAnchor, dropAnchor, bareSource)
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            alpha = frame.sourceOpacity
                            renderEffect = if (
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                frame.sourceBlurDp >= NemoPopupTokens.UnseenBlurDp
                            ) {
                                val sigmaPx = frame.sourceBlurDp * density.density
                                android.graphics.RenderEffect
                                    .createBlurEffect(sigmaPx, sigmaPx, Shader.TileMode.CLAMP)
                                    .asComposeRenderEffect()
                            } else {
                                null
                            }
                        },
                ) {
                    drawImage(
                        image = sourceSnapshot,
                        dstOffset = IntOffset(glyphRect.left.roundToInt(), glyphRect.top.roundToInt()),
                        dstSize = IntSize(
                            width = glyphRect.width.roundToInt().coerceAtLeast(1),
                            height = glyphRect.height.roundToInt().coerceAtLeast(1),
                        ),
                    )
                }
            }

            Box(
                modifier = Modifier.drawWithContent {
                    if (!usePlatter) {
                        this@drawWithContent.drawContent()
                    } else if (frame.contentReveal > 0.002f) {
                        val platter = frame.platter
                        val radiusDp = with(density) { frame.radiusPx.toDp() }.coerceAtLeast(0.dp)
                        val localPlatterPath = RoundedRectangle(radiusDp)
                            .createOutline(Size(platter.width, platter.height), layoutDirection, this)
                            .asPopupPath()
                        val platterPath = Path().apply {
                            addPath(localPlatterPath, Offset(platter.left, platter.top))
                        }
                        clipPath(platterPath, clipOp = ClipOp.Intersect) {
                            this@drawWithContent.drawContent()
                        }
                    }
                },
            ) {
                if (applyCardPadding) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxAvailableHeightDp)
                            .graphicsLayer {
                                scaleX = frame.contentScale
                                scaleY = frame.contentScale
                                translationX = frame.platter.center.x - cardW / 2f
                                translationY = frame.platter.center.y - cardH / 2f
                                alpha = frame.contentReveal
                                transformOrigin = TransformOrigin.Center
                                renderEffect = if (
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                    frame.contentBlurDp >= NemoPopupTokens.UnseenBlurDp
                                ) {
                                    val sigmaPx = frame.contentBlurDp * density.density
                                    android.graphics.RenderEffect
                                        .createBlurEffect(sigmaPx, sigmaPx, Shader.TileMode.CLAMP)
                                        .asComposeRenderEffect()
                                } else {
                                    null
                                }
                            }
                            .padding(NemoPopupTokens.CardInsetDp.dp)
                            .verticalScroll(rememberScrollState()),
                        content = content,
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = maxAvailableHeightDp)
                            .graphicsLayer {
                                if (usePlatter) {
                                    scaleX = frame.contentScale
                                    scaleY = frame.contentScale
                                    translationX = frame.platter.center.x - cardW / 2f
                                    translationY = frame.platter.center.y - cardH / 2f
                                    alpha = frame.contentReveal
                                    transformOrigin = TransformOrigin.Center
                                    renderEffect = if (
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                        frame.contentBlurDp >= NemoPopupTokens.UnseenBlurDp
                                    ) {
                                        val sigmaPx = frame.contentBlurDp * density.density
                                        android.graphics.RenderEffect
                                            .createBlurEffect(sigmaPx, sigmaPx, Shader.TileMode.CLAMP)
                                            .asComposeRenderEffect()
                                    } else {
                                        null
                                    }
                                }
                            },
                        content = content,
                    )
                }
            }
        }
    }
}

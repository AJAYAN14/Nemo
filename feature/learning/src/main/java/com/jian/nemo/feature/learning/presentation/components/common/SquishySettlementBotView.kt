package com.jian.nemo.feature.learning.presentation.components.common

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import com.jian.nemo.core.designsystem.theme.LearningPalette

private const val SQUISHY_BOT_SHADER_URL =
    "file:///android_asset/shaders/squishy_settlement_bot.html?transparent=1"

private class SquishyBotJsBridge(
    private val mainHandler: Handler,
    private val onConfirmed: () -> Unit,
    private val onInteraction: (type: String, data: String) -> Unit
) {
    @JavascriptInterface
    fun onSettlementConfirmed(@Suppress("UNUSED_PARAMETER") payload: String) {
        mainHandler.post { onConfirmed() }
    }

    @JavascriptInterface
    fun onBotInteraction(type: String, data: String) {
        mainHandler.post { onInteraction(type, data) }
    }
}

/**
 * 3D 液态胶囊交互组件
 *
 * 基于 WebGL2 Raymarching 渲染，支持点击水波纹、拖拽拉扯与长按蓄力变色庆祝。
 */
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun SquishySettlementBotView(
    themePrimary: Color,
    modifier: Modifier = Modifier,
    viewportCenterX: Float = 0.5f,
    viewportCenterY: Float = 0.5f,
    referenceScale: Float = 1.0f,
    onSettlementConfirmed: () -> Unit = {},
    onBotInteraction: (type: String, data: String) -> Unit = { _, _ -> }
) {
    if (LocalInspectionMode.current) {
        SquishyBotPreviewPlaceholder(
            bodyColor = themePrimary,
            inkColor = LearningPalette.WaitingBgDark,
            viewportCenterX = viewportCenterX,
            viewportCenterY = viewportCenterY,
            referenceScale = referenceScale,
            modifier = modifier
        )
        return
    }

    val currentOnConfirmed by rememberUpdatedState(onSettlementConfirmed)
    val currentOnInteraction by rememberUpdatedState(onBotInteraction)
    val currentCenterX by rememberUpdatedState(viewportCenterX)
    val currentCenterY by rememberUpdatedState(viewportCenterY)
    val currentRefScale by rememberUpdatedState(referenceScale)
    var lastAppliedLayout by remember { mutableStateOf<Triple<Float, Float, Float>?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val jsBridge = remember(mainHandler) {
        SquishyBotJsBridge(
            mainHandler = mainHandler,
            onConfirmed = { currentOnConfirmed() },
            onInteraction = { type, data -> currentOnInteraction(type, data) }
        )
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    isLongClickable = false
                    setOnLongClickListener { true }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = false
                        allowFileAccess = true
                        cacheMode = WebSettings.LOAD_NO_CACHE
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        mediaPlaybackRequiresUserGesture = false
                    }
                    addJavascriptInterface(jsBridge, "AndroidNative")
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            val layout = Triple(currentCenterX, currentCenterY, currentRefScale)
                            lastAppliedLayout = layout
                            view?.evaluateJavascript(
                                "if (window.squishyBot) { window.squishyBot.setTransparentBg(true); window.squishyBot.setViewportLayout(${layout.first}, ${layout.second}, ${layout.third}); }",
                                null
                            )
                        }
                    }
                    loadUrl("$SQUISHY_BOT_SHADER_URL&cx=$currentCenterX&cy=$currentCenterY&ref=$currentRefScale")
                }
            },
            update = { view ->
                val target = Triple(currentCenterX, currentCenterY, currentRefScale)
                if (lastAppliedLayout != target) {
                    lastAppliedLayout = target
                    view.evaluateJavascript(
                        "if (window.squishyBot) window.squishyBot.setViewportLayout(${target.first}, ${target.second}, ${target.third});",
                        null
                    )
                }
            },
            onRelease = { webView ->
                lastAppliedLayout = null
                webView.removeJavascriptInterface("AndroidNative")
                webView.destroy()
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun SquishyBotPreviewPlaceholder(
    bodyColor: Color,
    inkColor: Color,
    viewportCenterX: Float = 0.5f,
    viewportCenterY: Float = 0.5f,
    referenceScale: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val minSide = minOf(size.width, size.height) * referenceScale.coerceIn(0.2f, 2.0f)
        val capsuleW = minSide * 0.56f
        val capsuleH = capsuleW * 1.45f
        val centerX = size.width * viewportCenterX
        val centerY = size.height * (1f - viewportCenterY)
        val left = centerX - capsuleW * 0.5f
        val top = centerY - capsuleH * 0.5f
        val corner = capsuleW * 0.5f

        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(left, top),
            size = Size(capsuleW, capsuleH),
            cornerRadius = CornerRadius(corner, corner)
        )

        val eyeY = top + capsuleH * 0.40f
        val eyeOffsetX = capsuleW * 0.16f
        val eyeRadius = capsuleW * 0.14f
        val pupilRadius = eyeRadius * 0.44f

        drawCircle(
            color = Color.White,
            radius = eyeRadius,
            center = Offset(centerX - eyeOffsetX, eyeY)
        )
        drawCircle(
            color = Color.White,
            radius = eyeRadius,
            center = Offset(centerX + eyeOffsetX, eyeY)
        )

        drawCircle(
            color = inkColor,
            radius = pupilRadius,
            center = Offset(centerX - eyeOffsetX, eyeY)
        )
        drawCircle(
            color = inkColor,
            radius = pupilRadius,
            center = Offset(centerX + eyeOffsetX, eyeY)
        )

        val mouthRadius = capsuleW * 0.055f
        val mouthTopLeft = Offset(centerX - mouthRadius, eyeY + capsuleH * 0.11f)
        drawArc(
            color = inkColor,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = mouthTopLeft,
            size = Size(mouthRadius * 2f, mouthRadius * 2f),
            style = Stroke(width = capsuleW * 0.028f, cap = StrokeCap.Round)
        )
    }
}

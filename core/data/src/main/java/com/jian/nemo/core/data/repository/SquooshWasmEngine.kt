package com.jian.nemo.core.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayInputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 基于离屏 WebView 的 Squoosh 官方原版 WASM 压缩引擎调度器
 *
 * 直接运行 Squoosh 预编译的 Lanczos3 Resize、AVIF、libwebp、MozJPEG 与 OxiPNG WASM 编码器，
 * 在所有适用格式间自动竞速并选取体积最小的输出。
 */
@Singleton
class SquooshWasmEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val VIRTUAL_HOST = "appassets.androidplatform.net"
        private const val ENGINE_URL = "https://$VIRTUAL_HOST/assets/squoosh/squoosh_engine.html"
        private const val ENGINE_READY_TIMEOUT_MS = 10_000L
        private const val JOB_TIMEOUT_MS = 30_000L
    }

    private val executionMutex = Mutex()
    private val pendingInputs = ConcurrentHashMap<String, ByteArray>()
    private val pendingJobs = ConcurrentHashMap<String, CompletableDeferred<CompressedAvatar?>>()

    @Volatile
    private var webView: WebView? = null

    @Volatile
    private var engineReady = CompletableDeferred<Boolean>()

    suspend fun compress(
        pngInputBytes: ByteArray,
        maxDimension: Int,
        enableAvif: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ): CompressedAvatar? = executionMutex.withLock {
        val ready = ensureEngineInitialized()
        if (!ready) return@withLock null

        val jobId = UUID.randomUUID().toString().replace("-", "")
        val deferred = CompletableDeferred<CompressedAvatar?>()
        pendingInputs[jobId] = pngInputBytes
        pendingJobs[jobId] = deferred

        return@withLock try {
            withContext(Dispatchers.Main.immediate) {
                webView?.evaluateJavascript(
                    "window.runSquooshJob('$jobId', $maxDimension, $enableAvif);",
                    null
                )
            }
            withTimeoutOrNull(JOB_TIMEOUT_MS) {
                deferred.await()
            }
        } finally {
            pendingInputs.remove(jobId)
            pendingJobs.remove(jobId)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun ensureEngineInitialized(): Boolean {
        if (webView != null && engineReady.isCompleted) {
            return runCatching { engineReady.await() }.getOrDefault(false)
        }
        val readyDeferred = withContext(Dispatchers.Main.immediate) {
            if (webView == null) {
                engineReady = CompletableDeferred()
                val created = WebView(context).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = false
                        allowFileAccess = false
                        cacheMode = WebSettings.LOAD_NO_CACHE
                    }
                    addJavascriptInterface(Bridge(), "SquooshBridge")
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val uri = request?.url ?: return null
                            if (uri.host != VIRTUAL_HOST) return null
                            val path = uri.path ?: return null
                            return when {
                                path.startsWith("/assets/") -> serveAsset(path.removePrefix("/assets/"))
                                path.startsWith("/input/") -> serveInput(path.removePrefix("/input/"))
                                else -> null
                            }
                        }
                    }
                    loadUrl(ENGINE_URL)
                }
                webView = created
            }
            engineReady
        }
        return withTimeoutOrNull(ENGINE_READY_TIMEOUT_MS) {
            readyDeferred.await()
        } ?: false
    }

    private fun serveAsset(assetPath: String): WebResourceResponse? {
        val mime = when {
            assetPath.endsWith(".html") -> "text/html"
            assetPath.endsWith(".js") -> "application/javascript"
            assetPath.endsWith(".wasm") -> "application/wasm"
            else -> "application/octet-stream"
        }
        return runCatching {
            val stream = context.assets.open(assetPath)
            val headers = mapOf("Access-Control-Allow-Origin" to "*")
            WebResourceResponse(mime, "UTF-8", 200, "OK", headers, stream)
        }.getOrNull()
    }

    private fun serveInput(jobId: String): WebResourceResponse? {
        val bytes = pendingInputs[jobId] ?: return null
        val headers = mapOf("Access-Control-Allow-Origin" to "*")
        return WebResourceResponse("image/png", null, 200, "OK", headers, ByteArrayInputStream(bytes))
    }

    private inner class Bridge {
        @JavascriptInterface
        fun onEngineReady() {
            engineReady.complete(true)
        }

        @JavascriptInterface
        fun onResult(jobId: String, ext: String, mime: String, base64Data: String) {
            val decoded = runCatching { Base64.decode(base64Data, Base64.DEFAULT) }.getOrNull()
            val result = if (decoded != null && decoded.isNotEmpty()) {
                CompressedAvatar(bytes = decoded, extension = ext, mimeType = mime)
            } else {
                null
            }
            pendingJobs.remove(jobId)?.complete(result)
        }

        @JavascriptInterface
        fun onError(jobId: String, @Suppress("UNUSED_PARAMETER") message: String) {
            pendingJobs.remove(jobId)?.complete(null)
        }
    }
}

package com.jian.nemo.core.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

sealed interface AvatarLoadState {
    data object Loading : AvatarLoadState
    data class Ready(val localFile: File) : AvatarLoadState
    data object Failed : AvatarLoadState
}

/**
 * 头像缓存与本地持久化镜像管理器
 */
object AvatarCache {

    private const val TAG = "AvatarCache"
    private const val CACHE_SIZE = 4 * 1024 * 1024
    private const val MIRROR_DIR_NAME = "avatar_mirrors"
    private const val MAX_MIRROR_FILES = 5
    private const val MAX_AVATAR_DOWNLOAD_BYTES = 10L * 1024L * 1024L
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val RETRY_COOLDOWN_MS = 1_500L

    private val GOOGLE_AVATAR_EQUALS_SIZE_REGEX = Regex("=s(\\d+)(-[^&/?#]+)?")
    private val GOOGLE_AVATAR_QUERY_SIZE_REGEX = Regex("([?&]sz=)(\\d+)")
    private val GOOGLE_AVATAR_PATH_SIZE_REGEX = Regex("/s(\\d+)(-c)?/")
    private const val GOOGLE_AVATAR_MIN_SIZE_PX = 512

    private val mirrorScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val loadStates = ConcurrentHashMap<String, MutableStateFlow<AvatarLoadState>>()
    private val inFlightUrls = ConcurrentHashMap.newKeySet<String>()
    private val lastFailureTimeMs = ConcurrentHashMap<String, Long>()
    private val networkCallbackRegistered = AtomicBoolean(false)
    @Volatile
    private var appContextRef: Context? = null

    private val cache = object : LruCache<String, ImageBitmap>(CACHE_SIZE) {
        override fun sizeOf(key: String, bitmap: ImageBitmap): Int {
            return bitmap.width * bitmap.height * 4
        }

        override fun entryRemoved(
            evicted: Boolean,
            key: String,
            oldValue: ImageBitmap,
            newValue: ImageBitmap?
        ) {
            if (evicted) {
                Log.d(TAG, "缓存条目被移除: $key (自动清理)")
            }
        }
    }

    fun normalizeAvatarUrl(url: String?): String? {
        if (url.isNullOrBlank()) return url
        if (!url.contains("googleusercontent.com", ignoreCase = true)) return url

        var upgraded = GOOGLE_AVATAR_EQUALS_SIZE_REGEX.replace(url) { match ->
            val currentSize = match.groupValues[1].toIntOrNull() ?: 0
            if (currentSize >= GOOGLE_AVATAR_MIN_SIZE_PX) {
                match.value
            } else {
                "=s$GOOGLE_AVATAR_MIN_SIZE_PX${match.groupValues[2]}"
            }
        }
        if (upgraded != url) return upgraded

        upgraded = GOOGLE_AVATAR_QUERY_SIZE_REGEX.replace(url) { match ->
            val currentSize = match.groupValues[2].toIntOrNull() ?: 0
            if (currentSize >= GOOGLE_AVATAR_MIN_SIZE_PX) {
                match.value
            } else {
                "${match.groupValues[1]}$GOOGLE_AVATAR_MIN_SIZE_PX"
            }
        }
        if (upgraded != url) return upgraded

        return GOOGLE_AVATAR_PATH_SIZE_REGEX.replace(url) { match ->
            val currentSize = match.groupValues[1].toIntOrNull() ?: 0
            if (currentSize >= GOOGLE_AVATAR_MIN_SIZE_PX) {
                match.value
            } else {
                "/s$GOOGLE_AVATAR_MIN_SIZE_PX${match.groupValues[2]}/"
            }
        }
    }

    fun isRemoteUrl(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return path.startsWith("http://", ignoreCase = true) ||
            path.startsWith("https://", ignoreCase = true)
    }

    fun getMirrorFile(context: Context, remoteUrl: String): File {
        val normalized = normalizeAvatarUrl(remoteUrl) ?: remoteUrl
        val dir = File(context.applicationContext.filesDir, MIRROR_DIR_NAME)
        return File(dir, "mirror_${sha256Prefix(normalized)}.img")
    }

    fun peekLocalMirror(context: Context, remoteUrl: String): File? {
        val file = getMirrorFile(context, remoteUrl)
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    fun observeRemoteAvatar(context: Context, remoteUrl: String): StateFlow<AvatarLoadState> {
        val appContext = context.applicationContext
        appContextRef = appContext
        val normalized = normalizeAvatarUrl(remoteUrl) ?: remoteUrl

        val flow = loadStates.computeIfAbsent(normalized) {
            val existing = peekLocalMirror(appContext, normalized)
            if (existing != null) {
                MutableStateFlow(AvatarLoadState.Ready(existing))
            } else {
                MutableStateFlow(AvatarLoadState.Loading)
            }
        }

        val current = flow.value
        if (current is AvatarLoadState.Ready && (!current.localFile.exists() || current.localFile.length() <= 0L)) {
            flow.value = AvatarLoadState.Loading
            triggerDownload(appContext, normalized, flow)
        } else if (current is AvatarLoadState.Loading) {
            val existing = peekLocalMirror(appContext, normalized)
            if (existing != null) {
                flow.value = AvatarLoadState.Ready(existing)
            } else {
                triggerDownload(appContext, normalized, flow)
            }
        }

        return flow.asStateFlow()
    }

    fun preloadRemoteAvatar(context: Context, remoteUrl: String) {
        if (!isRemoteUrl(remoteUrl)) return
        observeRemoteAvatar(context, remoteUrl)
    }

    fun retryIfFailed(context: Context, remoteUrl: String, force: Boolean = false) {
        if (!isRemoteUrl(remoteUrl)) return
        val appContext = context.applicationContext
        appContextRef = appContext
        val normalized = normalizeAvatarUrl(remoteUrl) ?: remoteUrl
        val flow = loadStates[normalized] ?: return
        if (flow.value !is AvatarLoadState.Failed) return

        val existing = peekLocalMirror(appContext, normalized)
        if (existing != null) {
            flow.value = AvatarLoadState.Ready(existing)
            return
        }

        val now = System.currentTimeMillis()
        val lastFail = lastFailureTimeMs[normalized] ?: 0L
        if (!force && now - lastFail < RETRY_COOLDOWN_MS) return

        flow.value = AvatarLoadState.Loading
        triggerDownload(appContext, normalized, flow)
    }

    fun markMirrorCorrupted(context: Context, remoteUrl: String) {
        if (!isRemoteUrl(remoteUrl)) return
        val appContext = context.applicationContext
        appContextRef = appContext
        val normalized = normalizeAvatarUrl(remoteUrl) ?: remoteUrl
        val targetFile = getMirrorFile(appContext, normalized)
        if (targetFile.exists()) {
            runCatching { targetFile.delete() }
        }
        lastFailureTimeMs[normalized] = System.currentTimeMillis()
        loadStates[normalized]?.value = AvatarLoadState.Failed
        ensureNetworkCallbackRegistered(appContext)
    }

    private fun triggerDownload(
        appContext: Context,
        normalizedUrl: String,
        flow: MutableStateFlow<AvatarLoadState>
    ) {
        if (!inFlightUrls.add(normalizedUrl)) return

        mirrorScope.launch {
            try {
                val existing = peekLocalMirror(appContext, normalizedUrl)
                if (existing != null) {
                    flow.value = AvatarLoadState.Ready(existing)
                    return@launch
                }

                val downloaded = downloadToMirror(appContext, normalizedUrl)
                if (downloaded != null) {
                    lastFailureTimeMs.remove(normalizedUrl)
                    flow.value = AvatarLoadState.Ready(downloaded)
                } else {
                    lastFailureTimeMs[normalizedUrl] = System.currentTimeMillis()
                    flow.value = AvatarLoadState.Failed
                    ensureNetworkCallbackRegistered(appContext)
                }
            } catch (e: Exception) {
                Log.w(TAG, "远程头像镜像拉取失败: $normalizedUrl", e)
                lastFailureTimeMs[normalizedUrl] = System.currentTimeMillis()
                flow.value = AvatarLoadState.Failed
                ensureNetworkCallbackRegistered(appContext)
            } finally {
                inFlightUrls.remove(normalizedUrl)
            }
        }
    }

    private fun downloadToMirror(appContext: Context, remoteUrl: String): File? {
        val dir = File(appContext.filesDir, MIRROR_DIR_NAME)
        if (!dir.exists() && !dir.mkdirs()) return null

        val targetFile = getMirrorFile(appContext, remoteUrl)
        val tempFile = File(dir, "${targetFile.name}.${System.nanoTime()}.tmp")

        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(remoteUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
            }

            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                return null
            }

            val contentType = connection.contentType?.lowercase().orEmpty()
            if (contentType.startsWith("text/") || contentType.contains("json") || contentType.contains("html")) {
                return null
            }

            var totalBytes = 0L
            var firstNonWhitespaceByte: Int? = null
            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        if (firstNonWhitespaceByte == null) {
                            for (i in 0 until read) {
                                val b = buffer[i].toInt() and 0xFF
                                if (b != ' '.code && b != '\n'.code && b != '\r'.code && b != '\t'.code) {
                                    firstNonWhitespaceByte = b
                                    break
                                }
                            }
                        }
                        totalBytes += read
                        if (totalBytes > MAX_AVATAR_DOWNLOAD_BYTES) {
                            return null
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }

            if (totalBytes <= 0L || firstNonWhitespaceByte == '<'.code || firstNonWhitespaceByte == '{'.code) {
                return null
            }

            if (targetFile.exists()) {
                runCatching { targetFile.delete() }
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                runCatching { tempFile.delete() }
            }
            targetFile.setLastModified(System.currentTimeMillis())
            pruneOldMirrors(dir, keepFile = targetFile)
            targetFile.takeIf { it.exists() && it.length() > 0L }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
            if (tempFile.exists()) {
                runCatching { tempFile.delete() }
            }
        }
    }

    private fun pruneOldMirrors(dir: File, keepFile: File) {
        val mirrors = dir.listFiles { file ->
            file.isFile && file.name.startsWith("mirror_") && file.name.endsWith(".img")
        } ?: return
        if (mirrors.size <= MAX_MIRROR_FILES) return

        mirrors
            .filter { it.absolutePath != keepFile.absolutePath }
            .sortedByDescending { it.lastModified() }
            .drop(MAX_MIRROR_FILES - 1)
            .forEach { obsolete -> runCatching { obsolete.delete() } }
    }

    private fun ensureNetworkCallbackRegistered(appContext: Context) {
        if (!networkCallbackRegistered.compareAndSet(false, true)) return
        runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    retryAllFailed()
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    if (networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                        retryAllFailed()
                    }
                }
            })
        }.onFailure {
            networkCallbackRegistered.set(false)
        }
    }

    private fun retryAllFailed() {
        val context = appContextRef ?: return
        loadStates.forEach { (url, flow) ->
            if (flow.value is AvatarLoadState.Failed) {
                retryIfFailed(context, url, force = true)
            }
        }
    }

    private fun sha256Prefix(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return buildString(24) {
            for (i in 0 until 12) {
                val hex = (digest[i].toInt() and 0xFF).toString(16)
                if (hex.length == 1) append('0')
                append(hex)
            }
        }
    }

    fun get(path: String): ImageBitmap? {
        val bitmap = cache.get(path)
        if (bitmap != null) {
            Log.d(TAG, "缓存命中: $path")
        }
        return bitmap
    }

    fun put(path: String, bitmap: ImageBitmap) {
        cache.put(path, bitmap)
        Log.d(TAG, "已缓存: $path, 大小: ${bitmap.width}x${bitmap.height}, 缓存使用: ${cache.size() / 1024}KB / ${CACHE_SIZE / 1024}KB")
    }

    fun put(path: String, bitmap: Bitmap) {
        try {
            val imageBitmap = bitmap.asImageBitmap()
            put(path, imageBitmap)
        } catch (e: Exception) {
            Log.e(TAG, "Bitmap转ImageBitmap失败: $path", e)
        }
    }

    fun remove(path: String) {
        val removed = cache.remove(path)
        if (removed != null) {
            Log.d(TAG, "已移除缓存: $path")
        }
    }

    fun clear() {
        cache.evictAll()
        Log.d(TAG, "已清空所有缓存")
    }

    fun getStats(): Pair<Int, Int> {
        return Pair(cache.hitCount(), cache.missCount())
    }

    fun getCacheSize(): Int {
        return cache.size()
    }

    fun getCacheUsage(): Float {
        return cache.size().toFloat() / CACHE_SIZE
    }

    fun printStats() {
        val (hits, misses) = getStats()
        val total = hits + misses
        val hitRate = if (total > 0) (hits.toFloat() / total * 100) else 0f

        Log.d(TAG, """
            ===== AvatarCache 统计 =====
            缓存大小: ${cache.size() / 1024}KB / ${CACHE_SIZE / 1024}KB (${String.format("%.1f", getCacheUsage() * 100)}%)
            缓存条目: ${cache.snapshot().size}
            命中次数: $hits
            未命中次数: $misses
            命中率: ${String.format("%.1f", hitRate)}%
            ============================
        """.trimIndent())
    }
}


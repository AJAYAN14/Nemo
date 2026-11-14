package com.jian.nemo.feature.settings

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.concurrent.Volatile

/**
 * 关于界面品牌 Logo 后台预解码与可控尺寸内存缓存管理核心。
 */
open class AboutLogoCacheManager<T : Any>(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private data class CachedEntry<T : Any>(
        val targetPx: Int,
        val image: T
    )

    private val mutex = Mutex()

    @Volatile
    private var cachedEntry: CachedEntry<T>? = null

    fun getCached(targetPx: Int): T? {
        val safeTarget = sanitizeTargetPx(targetPx)
        val entry = cachedEntry ?: return null
        return if (entry.targetPx >= safeTarget) entry.image else null
    }

    suspend fun preload(targetPx: Int, decode: (Int) -> T?) {
        if (getCached(targetPx) != null) return
        getOrLoad(targetPx, decode)
    }

    suspend fun getOrLoad(targetPx: Int, decode: (Int) -> T?): T? {
        val safeTarget = sanitizeTargetPx(targetPx)
        getCached(safeTarget)?.let { return it }

        return mutex.withLock {
            getCached(safeTarget)?.let { return@withLock it }
            currentCoroutineContext().ensureActive()
            val decoded = withContext(ioDispatcher + NonCancellable) {
                try {
                    decode(safeTarget)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    null
                }
            }
            if (decoded != null) {
                val existing = cachedEntry
                if (existing == null || existing.targetPx < safeTarget) {
                    cachedEntry = CachedEntry(targetPx = safeTarget, image = decoded)
                }
            }
            // 解码成果已安全写入缓存后再响应外部取消，避免等待中的界面重复解码
            currentCoroutineContext().ensureActive()
            decoded
        }
    }

    fun clear() {
        cachedEntry = null
    }

    fun onTrimMemory(level: Int) {
        if (
            level >= TRIM_MEMORY_UI_HIDDEN ||
            level == TRIM_MEMORY_RUNNING_LOW ||
            level == TRIM_MEMORY_RUNNING_CRITICAL
        ) {
            clear()
        }
    }

    fun sanitizeTargetPx(targetPx: Int): Int {
        return if (targetPx <= 0) {
            DEFAULT_TARGET_SIZE_PX
        } else {
            targetPx.coerceIn(MIN_TARGET_SIZE_PX, MAX_TARGET_SIZE_PX)
        }
    }

    companion object {
        const val MIN_TARGET_SIZE_PX = 256
        const val DEFAULT_TARGET_SIZE_PX = 512
        const val MAX_TARGET_SIZE_PX = 1024
        const val CARD_HORIZONTAL_MARGIN_DP = 32
        const val LOGO_HORIZONTAL_PADDING_DP = 56

        const val TRIM_MEMORY_RUNNING_MODERATE = 5
        const val TRIM_MEMORY_RUNNING_LOW = 10
        const val TRIM_MEMORY_RUNNING_CRITICAL = 15
        const val TRIM_MEMORY_UI_HIDDEN = 20
    }
}

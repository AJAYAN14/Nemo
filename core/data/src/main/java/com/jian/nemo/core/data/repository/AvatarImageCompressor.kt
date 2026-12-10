package com.jian.nemo.core.data.repository

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class CompressedAvatar(
    val bytes: ByteArray,
    val extension: String,
    val mimeType: String
)

/**
 * 头像图片压缩器
 *
 * 主链路完整调用 Squoosh 官方原版 WASM 引擎（Lanczos3 缩放 + AVIF / WebP / MozJPEG / OxiPNG
 * 四格式竞速并自动选取最小体积）；仅在 WebView/WASM 不可用或超时时回退原生编码兜底。
 */
@Singleton
class AvatarImageCompressor @Inject constructor(
    private val squooshWasmEngine: SquooshWasmEngine
) {

    companion object {
        const val TARGET_MAX_DIMENSION_PX = 512
        private const val SQUOOSH_INPUT_MAX_EDGE_PX = 1024
        private val FALLBACK_QUALITY_LADDER = intArrayOf(82, 72, 62)
        private const val FALLBACK_SOFT_MAX_BYTES = 120 * 1024
        val SUPPORTED_EXTENSIONS = listOf("avif", "webp", "jpg", "png")
    }

    suspend fun compress(sourceFile: File): CompressedAvatar? {
        if (!sourceFile.exists() || sourceFile.length() <= 0L) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, SQUOOSH_INPUT_MAX_EDGE_PX)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts) ?: return null

        var oriented: Bitmap? = null
        var squared: Bitmap? = null
        var fallbackScaled: Bitmap? = null
        return try {
            oriented = applyExifOrientation(decoded, sourceFile)
            squared = cropCenterSquare(oriented)

            val pngStream = ByteArrayOutputStream()
            val prepared = squared.compress(Bitmap.CompressFormat.PNG, 100, pngStream)
            if (prepared) {
                val wasmResult = squooshWasmEngine.compress(
                    pngInputBytes = pngStream.toByteArray(),
                    maxDimension = TARGET_MAX_DIMENSION_PX
                )
                if (wasmResult != null) {
                    return wasmResult
                }
            }

            fallbackScaled = scaleDownIfNeeded(squared, TARGET_MAX_DIMENSION_PX)
            encodeNativeFallback(fallbackScaled)
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        } finally {
            if (fallbackScaled != null && fallbackScaled !== squared && !fallbackScaled.isRecycled) fallbackScaled.recycle()
            if (squared != null && squared !== oriented && !squared.isRecycled) squared.recycle()
            if (oriented != null && oriented !== decoded && !oriented.isRecycled) oriented.recycle()
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    private fun encodeNativeFallback(bitmap: Bitmap): CompressedAvatar? {
        val hasAlpha = hasMeaningfulAlpha(bitmap)
        var best: CompressedAvatar? = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            encodeWith(bitmap, Bitmap.CompressFormat.WEBP_LOSSLESS, 100, "webp", "image/webp")
                ?.let { best = pickSmaller(best, it) }
        }

        for (quality in FALLBACK_QUALITY_LADDER) {
            val webpFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            encodeWith(bitmap, webpFormat, quality, "webp", "image/webp")
                ?.let { best = pickSmaller(best, it) }

            if (!hasAlpha) {
                encodeWith(bitmap, Bitmap.CompressFormat.JPEG, quality, "jpg", "image/jpeg")
                    ?.let { best = pickSmaller(best, it) }
            }

            val current = best
            if (current != null && current.bytes.size <= FALLBACK_SOFT_MAX_BYTES) break
        }
        return best
    }

    private fun encodeWith(
        bitmap: Bitmap,
        format: Bitmap.CompressFormat,
        quality: Int,
        extension: String,
        mimeType: String
    ): CompressedAvatar? {
        val stream = ByteArrayOutputStream()
        if (!bitmap.compress(format, quality, stream)) return null
        val bytes = stream.toByteArray()
        if (bytes.isEmpty()) return null
        return CompressedAvatar(bytes = bytes, extension = extension, mimeType = mimeType)
    }

    private fun pickSmaller(a: CompressedAvatar?, b: CompressedAvatar): CompressedAvatar {
        if (a == null) return b
        return if (b.bytes.size < a.bytes.size) b else a
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqMinEdge: Int): Int {
        var inSampleSize = 1
        val minEdge = minOf(width, height)
        while ((minEdge / (inSampleSize * 2)) >= reqMinEdge) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun applyExifOrientation(bitmap: Bitmap, file: File): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun cropCenterSquare(bitmap: Bitmap): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w == h) return bitmap
        val side = minOf(w, h)
        val x = (w - side) / 2
        val y = (h - side) / 2
        return Bitmap.createBitmap(bitmap, x, y, side, side)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        if (bitmap.width <= maxEdge && bitmap.height <= maxEdge) return bitmap
        return Bitmap.createScaledBitmap(bitmap, maxEdge, maxEdge, true)
    }

    private fun hasMeaningfulAlpha(bitmap: Bitmap): Boolean {
        if (!bitmap.hasAlpha()) return false
        val w = bitmap.width
        val h = bitmap.height
        val stepX = maxOf(1, w / 32)
        val stepY = maxOf(1, h / 32)
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val alpha = (bitmap.getPixel(x, y) ushr 24) and 0xFF
                if (alpha < 255) return true
                x += stepX
            }
            y += stepY
        }
        return false
    }
}

package com.jian.nemo.feature.settings

import kotlin.math.ceil

private const val DEFAULT_NOISE_STEP_PX = 12f
private const val MAX_NOISE_CELLS = 2_000_000L

/**
 * 艺术噪点点阵数据结构
 */
class ArtisticNoisePoints(
    val smallPoints: FloatArray,
    val largePoints: FloatArray
)

/**
 * 生成艺术噪点点阵坐标
 *
 * @param width 目标区域宽度
 * @param height 目标区域高度
 * @param step 步进像素
 * @return 噪点点阵数据集合
 */
fun buildArtisticNoisePoints(
    width: Float,
    height: Float,
    step: Float = DEFAULT_NOISE_STEP_PX
): ArtisticNoisePoints {
    if (
        !width.isFinite() ||
        !height.isFinite() ||
        !step.isFinite() ||
        width <= 0f ||
        height <= 0f ||
        step <= 0f
    ) {
        return ArtisticNoisePoints(FloatArray(0), FloatArray(0))
    }
    val cols = ceil((width / step).toDouble()).toLong().coerceAtLeast(1L)
    val rows = ceil((height / step).toDouble()).toLong().coerceAtLeast(1L)
    val totalCells = cols * rows
    if (totalCells <= 0L || totalCells > MAX_NOISE_CELLS) {
        return ArtisticNoisePoints(FloatArray(0), FloatArray(0))
    }
    val estimatedMax = ((cols + 2L) * (rows + 2L)).coerceIn(16L, MAX_NOISE_CELLS).toInt()
    val smallBuffer = FloatArray(estimatedMax * 2)
    val largeBuffer = FloatArray(estimatedMax * 2)
    var smallCount = 0
    var largeCount = 0
    val jitterScale = step / DEFAULT_NOISE_STEP_PX

    var y = 0f
    var r = 0
    while (y < height) {
        var x = 0f
        var c = 0
        while (x < width) {
            val pseudo = (r * 43 + c * 89) % 97
            if (pseudo > 50) {
                val px = x + ((pseudo % 7) - 3f) * jitterScale
                val py = y + (((pseudo / 7) % 7) - 3f) * jitterScale
                if (pseudo > 88) {
                    if (largeCount + 2 <= largeBuffer.size) {
                        largeBuffer[largeCount++] = px
                        largeBuffer[largeCount++] = py
                    }
                } else {
                    if (smallCount + 2 <= smallBuffer.size) {
                        smallBuffer[smallCount++] = px
                        smallBuffer[smallCount++] = py
                    }
                }
            }
            x += step
            c++
        }
        y += step
        r++
    }

    return ArtisticNoisePoints(
        smallPoints = smallBuffer.copyOf(smallCount),
        largePoints = largeBuffer.copyOf(largeCount)
    )
}

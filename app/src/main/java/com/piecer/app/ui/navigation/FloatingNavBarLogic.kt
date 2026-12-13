package com.piecer.app.ui.navigation

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Logika murni navbar pil melayang: lebar tab, posisi indikator, batas karet,
 * tab terdekat, dan kapan haptic dipicu. Tidak menyentuh Compose sehingga mudah diuji.
 */
internal val DEFAULT_NAV_TAB_WEIGHTS = floatArrayOf(1f, 1.25f, 1.1f, 1f)

internal fun navTabWidths(
    totalWidthPx: Float,
    weights: FloatArray = DEFAULT_NAV_TAB_WEIGHTS
): FloatArray {
    if (weights.isEmpty()) return FloatArray(0)
    if (totalWidthPx <= 0f) return FloatArray(weights.size)
    var sum = 0f
    for (weight in weights) {
        if (weight > 0f) sum += weight
    }
    if (sum <= 0f) return FloatArray(weights.size)
    return FloatArray(weights.size) { index ->
        totalWidthPx * (weights[index].coerceAtLeast(0f) / sum)
    }
}

internal fun navTabCenters(widths: FloatArray, originX: Float = 0f): FloatArray {
    if (widths.isEmpty()) return FloatArray(0)
    val centers = FloatArray(widths.size)
    var left = originX
    for (index in widths.indices) {
        centers[index] = left + widths[index] / 2f
        left += widths[index]
    }
    return centers
}

internal fun navTabIndicatorWidths(
    widths: FloatArray,
    horizontalInsetPx: Float,
    minWidthPx: Float = 0f
): FloatArray {
    return FloatArray(widths.size) { index ->
        (widths[index] - horizontalInsetPx).coerceAtLeast(minWidthPx)
    }
}

internal fun navTabCenterAt(centers: FloatArray, progress: Float): Float {
    if (centers.isEmpty()) return 0f
    if (centers.size == 1) return centers[0]
    val clamped = progress.coerceIn(0f, (centers.size - 1).toFloat())
    val lower = floor(clamped).toInt().coerceIn(0, centers.size - 2)
    val fraction = clamped - lower
    return centers[lower] + (centers[lower + 1] - centers[lower]) * fraction
}

internal fun navTabIndicatorWidthAt(
    indicatorWidths: FloatArray,
    progress: Float
): Float {
    if (indicatorWidths.isEmpty()) return 0f
    if (indicatorWidths.size == 1) return indicatorWidths[0]
    val clamped = progress.coerceIn(0f, (indicatorWidths.size - 1).toFloat())
    val lower = floor(clamped).toInt().coerceIn(0, indicatorWidths.size - 2)
    val fraction = clamped - lower
    return indicatorWidths[lower] +
        (indicatorWidths[lower + 1] - indicatorWidths[lower]) * fraction
}

internal fun navProgressFromCenterX(centerX: Float, centers: FloatArray): Float {
    if (centers.size < 2) return 0f
    if (centerX <= centers.first()) return 0f
    if (centerX >= centers.last()) return (centers.size - 1).toFloat()
    for (index in 0 until centers.lastIndex) {
        val start = centers[index]
        val end = centers[index + 1]
        if (centerX <= end) {
            val span = end - start
            if (span <= 0f) return index.toFloat()
            return index + ((centerX - start) / span).coerceIn(0f, 1f)
        }
    }
    return (centers.size - 1).toFloat()
}

internal fun nearestNavTab(progress: Float, tabCount: Int = 4): Int {
    if (tabCount <= 1) return 0
    return progress.roundToInt().coerceIn(0, tabCount - 1)
}

/**
 * Menahan nilai di dalam [minValue]..[maxValue]. Di luar batas, perpindahan
 * diredam dengan [resistance] sehingga terasa seperti karet.
 */
internal fun rubberBandOffset(
    value: Float,
    minValue: Float,
    maxValue: Float,
    resistance: Float = 0.35f
): Float {
    val damped = resistance.coerceIn(0f, 1f)
    return when {
        value < minValue -> minValue + (value - minValue) * damped
        value > maxValue -> maxValue + (value - maxValue) * damped
        else -> value
    }
}

internal fun shouldTriggerNavHaptic(previousIndex: Int, currentIndex: Int): Boolean {
    return previousIndex != currentIndex && currentIndex >= 0
}

/**
 * Jarak visual indikator dari tab yang sedang dipilih, dipakai untuk efek cair.
 */
internal fun navMotionStretch(motionPx: Float, maxStretch: Float = 0.12f): Float {
    val normalized = (abs(motionPx) / 10f).coerceIn(0f, 1f)
    return 1f + maxStretch * normalized
}

package com.piecer.app.ui.navigation

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Tata letak kelompok navbar melayang (pil + celah + tombol tambah) yang berpusat
 * horizontal dengan margin kiri dan kanan yang sama persis.
 */
internal data class NavGroupLayout(
    val slotCount: Int,
    val slotWidthPx: Float,
    val pillHorizontalPaddingPx: Float,
    val pillWidthPx: Float,
    val gapPx: Float,
    val fabSizePx: Float,
    val groupWidthPx: Float,
    val leftMarginPx: Float,
    val rightMarginPx: Float
)

/**
 * Posisi dan ukuran indikator tab aktif di dalam koordinat pil.
 */
internal data class NavIndicatorBounds(
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
    val cornerRadiusPx: Float
)

internal fun computeNavGroupLayout(
    containerWidthPx: Float,
    leftInsetPx: Float = 0f,
    rightInsetPx: Float = 0f,
    slotCount: Int = 4,
    preferredSlotWidthPx: Float,
    pillHorizontalPaddingPx: Float,
    gapPx: Float,
    fabSizePx: Float,
    minOuterMarginPx: Float = 0f
): NavGroupLayout {
    val safeSlots = slotCount.coerceAtLeast(1)
    val safePadding = pillHorizontalPaddingPx.coerceAtLeast(0f)
    val safeGap = gapPx.coerceAtLeast(0f)
    val safeFab = fabSizePx.coerceAtLeast(0f)
    val safePreferredSlot = preferredSlotWidthPx.coerceAtLeast(0f)
    val symmetricInset = max(leftInsetPx.coerceAtLeast(0f), rightInsetPx.coerceAtLeast(0f))
    val effectiveMinMargin = max(symmetricInset, minOuterMarginPx.coerceAtLeast(0f))

    val preferredPillWidth = safeSlots * safePreferredSlot + safePadding * 2f
    val preferredGroupWidth = preferredPillWidth + safeGap + safeFab

    val slotWidth = if (containerWidthPx <= 0f) {
        safePreferredSlot
    } else {
        val availableWidth = (containerWidthPx - effectiveMinMargin * 2f).coerceAtLeast(0f)
        if (availableWidth >= preferredGroupWidth) {
            safePreferredSlot
        } else {
            val maxPillWidth = (availableWidth - safeGap - safeFab).coerceAtLeast(0f)
            ((maxPillWidth - safePadding * 2f) / safeSlots).coerceAtLeast(0f)
        }
    }

    val pillWidth = safeSlots * slotWidth + safePadding * 2f
    val groupWidth = pillWidth + safeGap + safeFab
    val equalMargin = if (containerWidthPx <= 0f) {
        0f
    } else {
        ((containerWidthPx - groupWidth) / 2f).coerceAtLeast(0f)
    }

    return NavGroupLayout(
        slotCount = safeSlots,
        slotWidthPx = slotWidth,
        pillHorizontalPaddingPx = safePadding,
        pillWidthPx = pillWidth,
        gapPx = safeGap,
        fabSizePx = safeFab,
        groupWidthPx = groupWidth,
        leftMarginPx = equalMargin,
        rightMarginPx = equalMargin
    )
}

internal fun navEqualSlotWidths(
    slotCount: Int,
    slotWidthPx: Float
): FloatArray {
    if (slotCount <= 0) return FloatArray(0)
    val safeWidth = slotWidthPx.coerceAtLeast(0f)
    return FloatArray(slotCount) { safeWidth }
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

internal fun navTabCenterAt(centers: FloatArray, progress: Float): Float {
    if (centers.isEmpty()) return 0f
    if (centers.size == 1) return centers[0]
    val clamped = progress.coerceIn(0f, (centers.size - 1).toFloat())
    val lower = floor(clamped).toInt().coerceIn(0, centers.size - 2)
    val fraction = clamped - lower
    return centers[lower] + (centers[lower + 1] - centers[lower]) * fraction
}

internal fun navIndicatorBounds(
    centerX: Float,
    pillHeightPx: Float,
    indicatorSizePx: Float,
    stretch: Float = 1f
): NavIndicatorBounds {
    val safePillHeight = pillHeightPx.coerceAtLeast(1f)
    val height = indicatorSizePx.coerceIn(1f, safePillHeight)
    val safeStretch = stretch.coerceAtLeast(1f)
    val width = (height * safeStretch).coerceAtLeast(height)
    return NavIndicatorBounds(
        leftPx = centerX - width / 2f,
        topPx = (safePillHeight - height) / 2f,
        widthPx = width,
        heightPx = height,
        cornerRadiusPx = height / 2f
    )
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

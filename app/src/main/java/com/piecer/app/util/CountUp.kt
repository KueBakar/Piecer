package com.piecer.app.util

import kotlin.math.roundToInt

object CountUp {
    const val DEFAULT_DURATION_MS = 900
    const val DEFAULT_MASKED_TEXT = "Rp••••"

    fun easeOutCubic(fraction: Float): Float {
        val f = fraction.coerceIn(0f, 1f)
        val inv = 1f - f
        return 1f - inv * inv * inv
    }

    /**
     * Menginterpolasi nominal rupiah (Long) tanpa Double/Float pada nilai uang.
     */
    fun interpolateAmount(
        target: Long,
        fraction: Float,
        applyEasing: Boolean = true
    ): Long {
        if (target == 0L) return 0L
        val eased = if (applyEasing) easeOutCubic(fraction) else fraction.coerceIn(0f, 1f)
        val permille = (eased * 1000f).roundToInt().coerceIn(0, 1000)
        return when (permille) {
            0 -> 0L
            1000 -> target
            else -> (target / 1000L) * permille + ((target % 1000L) * permille) / 1000L
        }
    }

    fun formatAnimatedRupiah(
        target: Long,
        fraction: Float,
        hideAmounts: Boolean,
        maskedText: String = DEFAULT_MASKED_TEXT,
        applyEasing: Boolean = true
    ): String {
        if (hideAmounts) return maskedText
        return formatRupiah(interpolateAmount(target, fraction, applyEasing))
    }
}

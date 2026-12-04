package com.piecer.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CountUpTest {

    @Test
    fun interpolateAmount_boundsAndMidpoint() {
        assertEquals(0L, CountUp.interpolateAmount(1_000_000L, 0f))
        assertEquals(1_000_000L, CountUp.interpolateAmount(1_000_000L, 1f))
        val mid = CountUp.interpolateAmount(1_000_000L, 0.5f, applyEasing = false)
        assertEquals(500_000L, mid)
    }

    @Test
    fun formatAnimatedRupiah_masksWhenHideAmountsEnabled() {
        val masked = CountUp.formatAnimatedRupiah(
            target = 2_500_000L,
            fraction = 0.7f,
            hideAmounts = true
        )
        assertEquals("Rp••••", masked)
        assertFalse(masked.any { it.isDigit() })
    }

    @Test
    fun formatAnimatedRupiah_formatsIndonesianRupiah() {
        val formatted = CountUp.formatAnimatedRupiah(
            target = 1_250_000L,
            fraction = 1f,
            hideAmounts = false
        )
        assertEquals("Rp1.250.000", formatted)
    }
}

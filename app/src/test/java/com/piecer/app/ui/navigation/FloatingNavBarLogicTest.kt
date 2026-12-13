package com.piecer.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingNavBarLogicTest {

    @Test
    fun `tab widths follow weights and fill the pill`() {
        val widths = navTabWidths(
            totalWidthPx = 400f,
            weights = floatArrayOf(1f, 1f, 1f, 1f)
        )

        assertEquals(4, widths.size)
        assertEquals(100f, widths[0], 0.001f)
        assertEquals(100f, widths[3], 0.001f)
        assertEquals(400f, widths.sum(), 0.001f)
    }

    @Test
    fun `active tab receives more width`() {
        val widths = navTabWidths(
            totalWidthPx = 400f,
            weights = floatArrayOf(1f, 1.5f, 1f, 1f)
        )

        assertTrue(widths[1] > widths[0])
        assertEquals(400f, widths.sum(), 0.001f)
    }

    @Test
    fun `zero width produces no measured tabs`() {
        val widths = navTabWidths(totalWidthPx = 0f, weights = floatArrayOf(1f, 1f, 1f, 1f))

        assertEquals(4, widths.size)
        assertTrue(widths.all { it == 0f })
    }

    @Test
    fun `tab centers are cumulative midpoints`() {
        val centers = navTabCenters(floatArrayOf(100f, 40f, 60f))

        assertEquals(50f, centers[0], 0.001f)
        assertEquals(120f, centers[1], 0.001f)
        assertEquals(170f, centers[2], 0.001f)
    }

    @Test
    fun `nearest tab rounds and clamps`() {
        assertEquals(0, nearestNavTab(-0.8f))
        assertEquals(1, nearestNavTab(0.6f))
        assertEquals(2, nearestNavTab(2.4f))
        assertEquals(3, nearestNavTab(9f))
        assertEquals(0, nearestNavTab(1f, tabCount = 1))
    }

    @Test
    fun `rubber band leaves in-range positions untouched`() {
        assertEquals(5f, rubberBandOffset(5f, 0f, 10f), 0.001f)
        assertEquals(0f, rubberBandOffset(0f, 0f, 10f), 0.001f)
        assertEquals(10f, rubberBandOffset(10f, 0f, 10f), 0.001f)
    }

    @Test
    fun `rubber band damps overscroll at both ends`() {
        assertEquals(-3.5f, rubberBandOffset(-10f, 0f, 10f, 0.35f), 0.001f)
        assertEquals(13.5f, rubberBandOffset(20f, 0f, 10f, 0.35f), 0.001f)
    }

    @Test
    fun `progress from center x interpolates between tab centers`() {
        val centers = floatArrayOf(50f, 150f, 250f, 350f)

        assertEquals(0f, navProgressFromCenterX(10f, centers), 0.001f)
        assertEquals(0.5f, navProgressFromCenterX(100f, centers), 0.001f)
        assertEquals(1.25f, navProgressFromCenterX(175f, centers), 0.001f)
        assertEquals(3f, navProgressFromCenterX(999f, centers), 0.001f)
    }

    @Test
    fun `indicator center and width interpolate across tabs`() {
        val centers = floatArrayOf(50f, 150f, 250f, 350f)
        val widths = floatArrayOf(80f, 120f, 90f, 80f)

        assertEquals(100f, navTabCenterAt(centers, 0.5f), 0.001f)
        assertEquals(240f, navTabCenterAt(centers, 1.9f), 0.001f)
        assertEquals(100f, navTabIndicatorWidthAt(widths, 0.5f), 0.001f)
        assertEquals(90f, navTabIndicatorWidthAt(widths, 2f), 0.001f)
    }

    @Test
    fun `haptic only fires when the hovered tab changes`() {
        assertFalse(shouldTriggerNavHaptic(1, 1))
        assertTrue(shouldTriggerNavHaptic(1, 2))
        assertTrue(shouldTriggerNavHaptic(3, 2))
        assertFalse(shouldTriggerNavHaptic(-1, -1))
    }

    @Test
    fun `liquid stretch grows with motion up to twelve percent`() {
        assertEquals(1f, navMotionStretch(0f), 0.001f)
        assertEquals(1.06f, navMotionStretch(-5f), 0.001f)
        assertEquals(1.12f, navMotionStretch(100f), 0.001f)
    }
}

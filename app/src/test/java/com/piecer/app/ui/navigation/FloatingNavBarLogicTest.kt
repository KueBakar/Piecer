package com.piecer.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingNavBarLogicTest {

    @Test
    fun `equal slot widths give all four tabs identical width`() {
        val widths = navEqualSlotWidths(slotCount = 4, slotWidthPx = 56f)

        assertEquals(4, widths.size)
        assertTrue(widths.all { it == 56f })
        assertEquals(224f, widths.sum(), 0.001f)
    }

    @Test
    fun `tab centers account for equal left and right pill padding`() {
        val widths = navEqualSlotWidths(slotCount = 4, slotWidthPx = 56f)
        val centers = navTabCenters(widths, originX = 8f)

        assertEquals(4, centers.size)
        assertEquals(36f, centers[0], 0.001f)
        assertEquals(92f, centers[1], 0.001f)
        assertEquals(148f, centers[2], 0.001f)
        assertEquals(204f, centers[3], 0.001f)
    }

    @Test
    fun `group layout centers pill and add button with exact equal margins`() {
        val layout = computeNavGroupLayout(
            containerWidthPx = 412f,
            leftInsetPx = 0f,
            rightInsetPx = 0f,
            slotCount = 4,
            preferredSlotWidthPx = 56f,
            pillHorizontalPaddingPx = 8f,
            gapPx = 10f,
            fabSizePx = 64f,
            minOuterMarginPx = 4f
        )

        assertEquals(56f, layout.slotWidthPx, 0.001f)
        assertEquals(240f, layout.pillWidthPx, 0.001f)
        assertEquals(314f, layout.groupWidthPx, 0.001f)
        assertEquals(49f, layout.leftMarginPx, 0.001f)
        assertEquals(49f, layout.rightMarginPx, 0.001f)
        assertEquals(layout.leftMarginPx, layout.rightMarginPx, 0.001f)
    }

    @Test
    fun `group layout keeps left and right margins equal even with asymmetric insets`() {
        val layout = computeNavGroupLayout(
            containerWidthPx = 800f,
            leftInsetPx = 48f,
            rightInsetPx = 0f,
            slotCount = 4,
            preferredSlotWidthPx = 56f,
            pillHorizontalPaddingPx = 8f,
            gapPx = 10f,
            fabSizePx = 64f,
            minOuterMarginPx = 4f
        )

        assertEquals(243f, layout.leftMarginPx, 0.001f)
        assertEquals(243f, layout.rightMarginPx, 0.001f)
        assertTrue(layout.leftMarginPx >= 48f)
    }

    @Test
    fun `group layout shrinks slots proportionally on narrow containers while keeping margins equal`() {
        val layout = computeNavGroupLayout(
            containerWidthPx = 300f,
            leftInsetPx = 0f,
            rightInsetPx = 0f,
            slotCount = 4,
            preferredSlotWidthPx = 56f,
            pillHorizontalPaddingPx = 8f,
            gapPx = 10f,
            fabSizePx = 64f,
            minOuterMarginPx = 4f
        )

        assertTrue(layout.slotWidthPx < 56f)
        assertEquals(4f, layout.leftMarginPx, 0.001f)
        assertEquals(4f, layout.rightMarginPx, 0.001f)
        assertEquals(292f, layout.groupWidthPx, 0.001f)
    }

    @Test
    fun `indicator bounds are centered on slot and vertically centered in pill`() {
        val bounds = navIndicatorBounds(
            centerX = 92f,
            pillHeightPx = 64f,
            indicatorSizePx = 48f,
            stretch = 1f
        )

        assertEquals(48f, bounds.widthPx, 0.001f)
        assertEquals(48f, bounds.heightPx, 0.001f)
        assertEquals(24f, bounds.cornerRadiusPx, 0.001f)
        assertEquals(68f, bounds.leftPx, 0.001f)
        assertEquals(8f, bounds.topPx, 0.001f)
        assertEquals(92f, bounds.leftPx + bounds.widthPx / 2f, 0.001f)
        assertEquals(32f, bounds.topPx + bounds.heightPx / 2f, 0.001f)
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
        val centers = floatArrayOf(36f, 92f, 148f, 204f)

        assertEquals(0f, navProgressFromCenterX(10f, centers), 0.001f)
        assertEquals(0.5f, navProgressFromCenterX(64f, centers), 0.001f)
        assertEquals(1.25f, navProgressFromCenterX(106f, centers), 0.001f)
        assertEquals(3f, navProgressFromCenterX(999f, centers), 0.001f)
    }

    @Test
    fun `indicator center interpolates across equal slots`() {
        val centers = floatArrayOf(36f, 92f, 148f, 204f)

        assertEquals(64f, navTabCenterAt(centers, 0.5f), 0.001f)
        assertEquals(142.4f, navTabCenterAt(centers, 1.9f), 0.001f)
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

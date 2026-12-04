package com.piecer.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ScrollEdgeFadeTest {

    @Test
    fun `scroll top progress scales linearly from 0 to 48dp threshold`() {
        val thresholdPx = 96f
        assertEquals(0f, computeScrollTopProgress(0, thresholdPx), 0.001f)
        assertEquals(0.5f, computeScrollTopProgress(48, thresholdPx), 0.001f)
        assertEquals(1f, computeScrollTopProgress(96, thresholdPx), 0.001f)
        assertEquals(1f, computeScrollTopProgress(300, thresholdPx), 0.001f)
    }

    @Test
    fun `scroll bottom progress disappears at end of scroll`() {
        val thresholdPx = 96f
        assertEquals(0f, computeScrollBottomProgress(0, 0, thresholdPx), 0.001f)
        assertEquals(0f, computeScrollBottomProgress(0, Int.MAX_VALUE, thresholdPx), 0.001f)
        assertEquals(1f, computeScrollBottomProgress(0, 500, thresholdPx), 0.001f)
        assertEquals(0.5f, computeScrollBottomProgress(452, 500, thresholdPx), 0.001f)
        assertEquals(0f, computeScrollBottomProgress(500, 500, thresholdPx), 0.001f)
    }

    @Test
    fun `lazy top progress is zero at top and full after first item`() {
        val thresholdPx = 96f
        assertEquals(
            0f,
            computeLazyTopProgress(
                canScrollBackward = false,
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0,
                fadeThresholdPx = thresholdPx
            ),
            0.001f
        )
        assertEquals(
            0.5f,
            computeLazyTopProgress(
                canScrollBackward = true,
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 48,
                fadeThresholdPx = thresholdPx
            ),
            0.001f
        )
        assertEquals(
            1f,
            computeLazyTopProgress(
                canScrollBackward = true,
                firstVisibleItemIndex = 1,
                firstVisibleItemScrollOffset = 0,
                fadeThresholdPx = thresholdPx
            ),
            0.001f
        )
    }

    @Test
    fun `lazy bottom progress fades out near end and disappears when cannot scroll forward`() {
        val thresholdPx = 96f
        assertEquals(
            0f,
            computeLazyBottomProgress(
                canScrollForward = false,
                lastVisibleItemIndex = 9,
                totalItemsCount = 10,
                lastVisibleItemEndPx = 1000,
                viewportContentEndPx = 1000,
                fadeThresholdPx = thresholdPx
            ),
            0.001f
        )
        assertEquals(
            1f,
            computeLazyBottomProgress(
                canScrollForward = true,
                lastVisibleItemIndex = 7,
                totalItemsCount = 10,
                lastVisibleItemEndPx = 1000,
                viewportContentEndPx = 1000,
                fadeThresholdPx = thresholdPx
            ),
            0.001f
        )
        assertEquals(
            0.5f,
            computeLazyBottomProgress(
                canScrollForward = true,
                lastVisibleItemIndex = 9,
                totalItemsCount = 10,
                lastVisibleItemEndPx = 1048,
                viewportContentEndPx = 1000,
                fadeThresholdPx = thresholdPx
            ),
            0.001f
        )
    }
}

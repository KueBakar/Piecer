package com.piecer.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationFrameTrackerTest {

    @Test
    fun `records slow frames over 32ms during 600ms window grouped by route`() {
        val summaries = mutableListOf<String>()
        val recorder = SlowFrameWindowRecorder(onSummary = { summaries.add(it) })

        val startNanos = 1_000_000_000L
        recorder.startWindow(route = "add_transaction", startNanos = startNanos)

        assertTrue(recorder.onFrame(startNanos + 16_000_000L))
        assertTrue(recorder.onFrame(startNanos + 32_000_000L)) // 16ms -> not slow
        assertTrue(recorder.onFrame(startNanos + 82_000_000L)) // 50ms -> slow #1
        assertTrue(recorder.onFrame(startNanos + 200_000_000L)) // 118ms -> slow #2 (worst)
        assertTrue(recorder.onFrame(startNanos + 216_000_000L)) // 16ms -> not slow
        assertFalse(recorder.onFrame(startNanos + 600_000_000L)) // 384ms -> slow #3, window ends

        assertEquals(1, summaries.size)
        assertEquals("SLOW_FRAME route=add_transaction worst=384ms count=3", summaries.first())
    }

    @Test
    fun `does not emit summary when all frames are within 32ms`() {
        val summaries = mutableListOf<String>()
        val recorder = SlowFrameWindowRecorder(onSummary = { summaries.add(it) })

        val startNanos = 0L
        recorder.startWindow(route = "home", startNanos = startNanos)
        var t = 16_000_000L
        while (t <= 608_000_000L) {
            recorder.onFrame(t)
            t += 16_000_000L
        }

        assertTrue(summaries.isEmpty())
    }

    @Test
    fun `flushes previous route summary when navigating to a new route`() {
        val summaries = mutableListOf<String>()
        val recorder = SlowFrameWindowRecorder(onSummary = { summaries.add(it) })

        recorder.startWindow(route = "home", startNanos = 0L)
        recorder.onFrame(10_000_000L)
        recorder.onFrame(60_000_000L) // 50ms slow

        recorder.startWindow(route = "add_transaction", startNanos = 100_000_000L)
        assertEquals(listOf("SLOW_FRAME route=home worst=50ms count=1"), summaries)

        recorder.onFrame(110_000_000L)
        recorder.onFrame(228_000_000L) // 118ms slow
        recorder.flush()

        assertEquals(
            listOf(
                "SLOW_FRAME route=home worst=50ms count=1",
                "SLOW_FRAME route=add_transaction worst=118ms count=1"
            ),
            summaries
        )
    }

    @Test
    fun `reset discards active window without emitting`() {
        val summaries = mutableListOf<String>()
        val recorder = SlowFrameWindowRecorder(onSummary = { summaries.add(it) })

        recorder.startWindow(route = "transactions", startNanos = 0L)
        recorder.onFrame(10_000_000L)
        recorder.onFrame(100_000_000L)
        recorder.reset()
        recorder.flush()

        assertFalse(recorder.isActive)
        assertTrue(summaries.isEmpty())
    }
}

package com.piecer.app.util

import android.view.Choreographer
import com.piecer.app.BuildConfig

/**
 * Mengakumulasi frame lambat (> [thresholdMs]) selama jendela [windowMs] ms per rute tujuan.
 */
class SlowFrameWindowRecorder(
    private val thresholdMs: Long = SLOW_FRAME_THRESHOLD_MS,
    private val windowMs: Long = OBSERVATION_WINDOW_MS,
    private val onSummary: (String) -> Unit
) {
    private var activeRoute: String? = null
    private var windowStartNanos: Long = 0L
    private var lastFrameNanos: Long = 0L
    private var worstMs: Long = 0L
    private var slowCount: Int = 0

    val isActive: Boolean
        get() = activeRoute != null

    fun startWindow(route: String, startNanos: Long) {
        flush()
        activeRoute = route
        windowStartNanos = startNanos
        lastFrameNanos = 0L
        worstMs = 0L
        slowCount = 0
    }

    /**
     * Mencatat satu frame pada [frameTimeNanos].
     * @return `true` jika jendela 600 ms masih berjalan dan butuh callback frame berikutnya.
     */
    fun onFrame(frameTimeNanos: Long): Boolean {
        val route = activeRoute ?: return false
        if (lastFrameNanos != 0L) {
            val frameMs = (frameTimeNanos - lastFrameNanos) / NANOS_PER_MS
            if (frameMs > thresholdMs) {
                slowCount++
                if (frameMs > worstMs) {
                    worstMs = frameMs
                }
            }
        }
        lastFrameNanos = frameTimeNanos

        val elapsedMs = (frameTimeNanos - windowStartNanos) / NANOS_PER_MS
        if (elapsedMs >= windowMs) {
            flushInternal(route)
            return false
        }
        return true
    }

    fun flush() {
        val route = activeRoute ?: return
        flushInternal(route)
    }

    fun reset() {
        activeRoute = null
        windowStartNanos = 0L
        lastFrameNanos = 0L
        worstMs = 0L
        slowCount = 0
    }

    private fun flushInternal(route: String) {
        val count = slowCount
        val worst = worstMs
        reset()
        if (count > 0) {
            onSummary(formatSummary(route = route, worstMs = worst, count = count))
        }
    }

    companion object {
        const val SLOW_FRAME_THRESHOLD_MS = 32L
        const val OBSERVATION_WINDOW_MS = 600L
        private const val NANOS_PER_MS = 1_000_000L

        fun formatSummary(route: String, worstMs: Long, count: Int): String {
            return "SLOW_FRAME route=$route worst=${worstMs}ms count=$count"
        }
    }
}

/**
 * Pengukur frame lambat setelah peristiwa navigasi menggunakan [Choreographer.FrameCallback].
 * Aktif pada build debug dan staging ([BuildConfig.CRASH_DIAGNOSTICS_ENABLED]).
 */
class NavigationFrameTracker(
    private val enabled: Boolean = BuildConfig.CRASH_DIAGNOSTICS_ENABLED,
    private val nanoTimeProvider: () -> Long = { System.nanoTime() },
    private val onSummary: (String) -> Unit = { summary ->
        BreadcrumbLog.record(category = "PERF", message = summary, syncWrite = true)
    }
) {
    private val recorder = SlowFrameWindowRecorder(onSummary = onSummary)
    private var choreographer: Choreographer? = null
    private var callbackScheduled = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            callbackScheduled = false
            if (!enabled) {
                recorder.reset()
                return
            }
            val shouldContinue = recorder.onFrame(frameTimeNanos)
            if (shouldContinue) {
                scheduleNextFrame()
            }
        }
    }

    fun onNavigate(route: String) {
        if (!enabled || route.isBlank()) return
        if (choreographer == null) {
            choreographer = runCatching { Choreographer.getInstance() }.getOrNull()
        }
        recorder.startWindow(route = route, startNanos = nanoTimeProvider())
        scheduleNextFrame()
    }

    fun stop() {
        removeScheduledCallback()
        recorder.flush()
    }

    fun resetRecords() {
        removeScheduledCallback()
        recorder.reset()
        BreadcrumbLog.clearSlowFrames()
    }

    private fun scheduleNextFrame() {
        if (callbackScheduled) return
        val instance = choreographer ?: return
        callbackScheduled = true
        instance.postFrameCallback(frameCallback)
    }

    private fun removeScheduledCallback() {
        if (callbackScheduled) {
            choreographer?.removeFrameCallback(frameCallback)
            callbackScheduled = false
        }
    }
}

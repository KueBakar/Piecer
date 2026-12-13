package com.piecer.app.util.quickentry

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class QuickEntryDebouncer(
    private val scope: CoroutineScope,
    private val delayMs: Long = QuickEntryTokenHighlighter.DEFAULT_DEBOUNCE_MS
) {
    private var activeJob: Job? = null

    fun submit(block: suspend () -> Unit) {
        activeJob?.cancel()
        activeJob = scope.launch {
            delay(delayMs)
            block()
        }
    }

    fun cancel() {
        activeJob?.cancel()
        activeJob = null
    }
}

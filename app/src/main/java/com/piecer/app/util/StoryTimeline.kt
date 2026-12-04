package com.piecer.app.util

enum class WrappedCardKind {
    INTRO,
    ANNUAL_OVERVIEW,
    TOTAL_EXPENSE,
    TOP_CATEGORIES,
    MONEY_DONUT,
    PEAK_DAY_OF_WEEK,
    LARGEST_EXPENSE,
    INCOME_SAVINGS,
    RECORDING_HABITS,
    MONEY_PERSONALITY,
    CLOSING
}

data class StoryCardSpec(
    val kind: WrappedCardKind,
    val durationMs: Long
)

data class StoryPlaybackState(
    val cards: List<StoryCardSpec>,
    val currentIndex: Int = 0,
    val elapsedInCardMs: Long = 0L,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false
)

object StoryTimeline {
    const val DEFAULT_DURATION_MS = 6_000L
    const val LIST_DURATION_MS = 8_000L

    fun buildCards(summary: WrappedSummary): List<StoryCardSpec> {
        if (!summary.hasData) return emptyList()

        return buildList {
            add(StoryCardSpec(WrappedCardKind.INTRO, DEFAULT_DURATION_MS))

            if (summary.mode == WrappedPeriodMode.YEAR && summary.annualOverview != null) {
                add(StoryCardSpec(WrappedCardKind.ANNUAL_OVERVIEW, LIST_DURATION_MS))
            }

            if (summary.totalExpense > 0L) {
                add(StoryCardSpec(WrappedCardKind.TOTAL_EXPENSE, DEFAULT_DURATION_MS))
                if (summary.topCategories.isNotEmpty()) {
                    add(StoryCardSpec(WrappedCardKind.TOP_CATEGORIES, LIST_DURATION_MS))
                }
                if (summary.donutData.slices.isNotEmpty()) {
                    add(StoryCardSpec(WrappedCardKind.MONEY_DONUT, DEFAULT_DURATION_MS))
                }
                if (summary.dayOfWeekAverages.any { it.averageExpense > 0L }) {
                    add(StoryCardSpec(WrappedCardKind.PEAK_DAY_OF_WEEK, DEFAULT_DURATION_MS))
                }
                if (summary.largestExpense != null) {
                    add(StoryCardSpec(WrappedCardKind.LARGEST_EXPENSE, DEFAULT_DURATION_MS))
                }
            }

            if (summary.totalIncome > 0L) {
                add(StoryCardSpec(WrappedCardKind.INCOME_SAVINGS, DEFAULT_DURATION_MS))
            }

            add(StoryCardSpec(WrappedCardKind.RECORDING_HABITS, DEFAULT_DURATION_MS))

            if (summary.moneyPersonality != null) {
                add(StoryCardSpec(WrappedCardKind.MONEY_PERSONALITY, DEFAULT_DURATION_MS))
            }

            add(StoryCardSpec(WrappedCardKind.CLOSING, DEFAULT_DURATION_MS))
        }
    }

    fun buildSharePages(summary: WrappedSummary): List<StoryCardSpec> = buildCards(summary)

    fun initialState(summary: WrappedSummary): StoryPlaybackState {
        return StoryPlaybackState(cards = buildCards(summary))
    }

    fun advanceFrame(
        state: StoryPlaybackState,
        deltaMs: Long,
        reduceMotion: Boolean
    ): StoryPlaybackState {
        if (state.cards.isEmpty() || state.isPaused || state.isCompleted || reduceMotion) {
            return state
        }
        val safeDelta = deltaMs.coerceAtLeast(0L)
        if (safeDelta == 0L) return state

        val idx = state.currentIndex.coerceIn(0, state.cards.lastIndex)
        val currentCard = state.cards[idx]
        val nextElapsed = state.elapsedInCardMs + safeDelta

        return if (nextElapsed >= currentCard.durationMs) {
            if (idx < state.cards.lastIndex) {
                state.copy(
                    currentIndex = idx + 1,
                    elapsedInCardMs = 0L,
                    isCompleted = false
                )
            } else {
                state.copy(
                    currentIndex = idx,
                    elapsedInCardMs = currentCard.durationMs,
                    isCompleted = true
                )
            }
        } else {
            state.copy(
                currentIndex = idx,
                elapsedInCardMs = nextElapsed
            )
        }
    }

    fun next(state: StoryPlaybackState): StoryPlaybackState {
        if (state.cards.isEmpty()) return state
        val idx = state.currentIndex.coerceIn(0, state.cards.lastIndex)
        return if (idx < state.cards.lastIndex) {
            state.copy(
                currentIndex = idx + 1,
                elapsedInCardMs = 0L,
                isCompleted = false
            )
        } else {
            state.copy(
                currentIndex = idx,
                elapsedInCardMs = state.cards[idx].durationMs,
                isCompleted = true
            )
        }
    }

    fun previous(state: StoryPlaybackState): StoryPlaybackState {
        if (state.cards.isEmpty()) return state
        val idx = state.currentIndex.coerceIn(0, state.cards.lastIndex)
        return if (idx > 0) {
            state.copy(
                currentIndex = idx - 1,
                elapsedInCardMs = 0L,
                isCompleted = false
            )
        } else {
            state.copy(
                currentIndex = 0,
                elapsedInCardMs = 0L,
                isCompleted = false
            )
        }
    }

    fun setPaused(state: StoryPlaybackState, paused: Boolean): StoryPlaybackState {
        return if (state.isPaused == paused) state else state.copy(isPaused = paused)
    }

    fun segmentProgress(state: StoryPlaybackState, index: Int): Float {
        if (state.cards.isEmpty() || index !in state.cards.indices) return 0f
        return when {
            index < state.currentIndex -> 1f
            index > state.currentIndex -> 0f
            state.isCompleted -> 1f
            else -> {
                val duration = state.cards[index].durationMs.coerceAtLeast(1L)
                (state.elapsedInCardMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            }
        }
    }
}

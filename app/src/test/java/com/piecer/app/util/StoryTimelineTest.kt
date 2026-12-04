package com.piecer.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryTimelineTest {

    @Test
    fun buildCards_emptyData_returnsEmptyList() {
        val summary = baseSummary(hasData = false)
        assertTrue(StoryTimeline.buildCards(summary).isEmpty())
    }

    @Test
    fun buildCards_noIncome_skipsIncomeSavingsCard() {
        val summary = baseSummary(
            hasData = true,
            totalExpense = 100_000L,
            totalIncome = 0L,
            topCategories = listOf(
                TopCategoryRank(1, 1L, "Makan", "restaurant", "coral", 100_000L, 100, 1f)
            )
        )
        val kinds = StoryTimeline.buildCards(summary).map { it.kind }
        assertTrue(WrappedCardKind.INTRO in kinds)
        assertTrue(WrappedCardKind.TOTAL_EXPENSE in kinds)
        assertTrue(WrappedCardKind.TOP_CATEGORIES in kinds)
        assertFalse(WrappedCardKind.INCOME_SAVINGS in kinds)
        assertTrue(WrappedCardKind.RECORDING_HABITS in kinds)
    }

    @Test
    fun buildCards_listCardHasEightSecondDuration() {
        val summary = baseSummary(
            hasData = true,
            totalExpense = 100_000L,
            topCategories = listOf(
                TopCategoryRank(1, 1L, "Makan", "restaurant", "coral", 100_000L, 100, 1f)
            )
        )
        val cards = StoryTimeline.buildCards(summary)
        val topCatSpec = cards.first { it.kind == WrappedCardKind.TOP_CATEGORIES }
        val introSpec = cards.first { it.kind == WrappedCardKind.INTRO }
        assertEquals(StoryTimeline.LIST_DURATION_MS, topCatSpec.durationMs)
        assertEquals(StoryTimeline.DEFAULT_DURATION_MS, introSpec.durationMs)
    }

    @Test
    fun advanceFrame_autoAdvancesAndRespectsPauseAndReduceMotion() {
        val cards = listOf(
            StoryCardSpec(WrappedCardKind.INTRO, 6_000L),
            StoryCardSpec(WrappedCardKind.RECORDING_HABITS, 6_000L)
        )
        var state = StoryPlaybackState(cards = cards)

        // Pause prevents advance
        state = StoryTimeline.setPaused(state, true)
        state = StoryTimeline.advanceFrame(state, 7_000L, reduceMotion = false)
        assertEquals(0, state.currentIndex)
        assertEquals(0L, state.elapsedInCardMs)

        // Reduce motion prevents auto-advance
        state = StoryTimeline.setPaused(state, false)
        state = StoryTimeline.advanceFrame(state, 7_000L, reduceMotion = true)
        assertEquals(0, state.currentIndex)

        // Normal advance
        state = StoryTimeline.advanceFrame(state, 3_000L, reduceMotion = false)
        assertEquals(0, state.currentIndex)
        assertEquals(0.5f, StoryTimeline.segmentProgress(state, 0), 0.01f)

        state = StoryTimeline.advanceFrame(state, 3_000L, reduceMotion = false)
        assertEquals(1, state.currentIndex)
        assertEquals(1f, StoryTimeline.segmentProgress(state, 0), 0.01f)
        assertEquals(0f, StoryTimeline.segmentProgress(state, 1), 0.01f)

        // Complete at end
        state = StoryTimeline.advanceFrame(state, 6_000L, reduceMotion = false)
        assertTrue(state.isCompleted)
        assertEquals(1f, StoryTimeline.segmentProgress(state, 1), 0.01f)
    }

    @Test
    fun nextAndPrevious_navigateCleanly() {
        val cards = listOf(
            StoryCardSpec(WrappedCardKind.INTRO, 6_000L),
            StoryCardSpec(WrappedCardKind.TOTAL_EXPENSE, 6_000L)
        )
        var state = StoryPlaybackState(cards = cards, elapsedInCardMs = 2_000L)
        state = StoryTimeline.next(state)
        assertEquals(1, state.currentIndex)
        assertEquals(0L, state.elapsedInCardMs)

        state = StoryTimeline.previous(state)
        assertEquals(0, state.currentIndex)
        assertEquals(0L, state.elapsedInCardMs)
    }

    private fun baseSummary(
        hasData: Boolean,
        totalExpense: Long = 0L,
        totalIncome: Long = 0L,
        topCategories: List<TopCategoryRank> = emptyList()
    ) = WrappedSummary(
        periodLabel = "Mei 2026",
        mode = WrappedPeriodMode.MONTH,
        hasData = hasData,
        totalExpense = totalExpense,
        totalIncome = totalIncome,
        topCategoryName = topCategories.firstOrNull()?.categoryName,
        topCategoryAmount = topCategories.firstOrNull()?.amount ?: 0L,
        topCategoryPercent = topCategories.firstOrNull()?.percent ?: 0,
        mostExpensiveDayMillis = null,
        mostExpensiveDayAmount = 0L,
        previousPeriodExpense = 0L,
        expenseChangePercent = null,
        savingsRatioPercent = 0,
        recordingStreakDays = if (hasData) 1 else 0,
        topCategories = topCategories
    )
}

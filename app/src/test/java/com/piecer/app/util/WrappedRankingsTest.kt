package com.piecer.app.util

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.CategoryType
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class WrappedRankingsTest {

    private val zone = ZoneId.of("Asia/Jakarta")

    @Test
    fun topCategories_returnsTopNOrderedByAmount() {
        val cats = (1L..6L).associateWith {
            CategoryEntity(id = it, name = "Kat $it", type = CategoryType.EXPENSE, iconKey = "restaurant", colorKey = "mint", isDefault = true)
        }
        val txs = (1L..6L).map {
            TransactionEntity(
                id = it,
                type = TransactionType.EXPENSE,
                amount = it * 100_000L,
                categoryId = it,
                walletId = 1L,
                date = millis(2026, 5, 1),
                createdAt = 0L
            )
        }
        val top5 = WrappedRankings.topCategories(txs, cats, totalExpense = 2_100_000L, limit = 5)
        assertEquals(5, top5.size)
        assertEquals(1, top5[0].rank)
        assertEquals("Kat 6", top5[0].categoryName)
        assertEquals(600_000L, top5[0].amount)
    }

    @Test
    fun dayOfWeekAverages_identifiesPeakDay() {
        val start = LocalDate.of(2026, 5, 4) // Monday
        val end = LocalDate.of(2026, 5, 10) // Sunday
        val txs = listOf(
            TransactionEntity(id = 1L, type = TransactionType.EXPENSE, amount = 100_000L, categoryId = 1L, walletId = 1L, date = millis(2026, 5, 4), createdAt = 0L),
            TransactionEntity(id = 2L, type = TransactionType.EXPENSE, amount = 450_000L, categoryId = 1L, walletId = 1L, date = millis(2026, 5, 9), createdAt = 0L) // Saturday
        )
        val result = WrappedRankings.dayOfWeekAverages(txs, start, end, zone)
        assertEquals(7, result.size)
        val peak = result.first { it.isPeak }
        assertEquals(DayOfWeek.SATURDAY, peak.dayOfWeek)
        assertEquals(450_000L, peak.averageExpense)
    }

    @Test
    fun heatmapDays_countsTransactionsPerDay() {
        val start = LocalDate.of(2026, 5, 1)
        val end = LocalDate.of(2026, 5, 3)
        val txs = listOf(
            TransactionEntity(id = 1L, type = TransactionType.EXPENSE, amount = 10_000L, categoryId = 1L, walletId = 1L, date = millis(2026, 5, 1), createdAt = 0L),
            TransactionEntity(id = 2L, type = TransactionType.EXPENSE, amount = 20_000L, categoryId = 1L, walletId = 1L, date = millis(2026, 5, 1), createdAt = 0L),
            TransactionEntity(id = 3L, type = TransactionType.EXPENSE, amount = 30_000L, categoryId = 1L, walletId = 1L, date = millis(2026, 5, 3), createdAt = 0L)
        )
        val map = WrappedRankings.heatmapDays(txs, start, end, zone)
        assertEquals(3, map.size)
        assertEquals(2, map[0].txCount)
        assertEquals(1f, map[0].intensity, 0.01f)
        assertEquals(0, map[1].txCount)
        assertEquals(0f, map[1].intensity, 0.01f)
        assertEquals(1, map[2].txCount)
        assertEquals(0.5f, map[2].intensity, 0.01f)
    }

    @Test
    fun longestStreak_handlesYearBoundary() {
        val txs = listOf(
            TransactionEntity(id = 1L, type = TransactionType.EXPENSE, amount = 10_000L, categoryId = 1L, walletId = 1L, date = millis(2025, 12, 30), createdAt = 0L),
            TransactionEntity(id = 2L, type = TransactionType.EXPENSE, amount = 10_000L, categoryId = 1L, walletId = 1L, date = millis(2025, 12, 31), createdAt = 0L),
            TransactionEntity(id = 3L, type = TransactionType.EXPENSE, amount = 10_000L, categoryId = 1L, walletId = 1L, date = millis(2026, 1, 1), createdAt = 0L),
            TransactionEntity(id = 4L, type = TransactionType.EXPENSE, amount = 10_000L, categoryId = 1L, walletId = 1L, date = millis(2026, 1, 2), createdAt = 0L)
        )
        assertEquals(4, WrappedRankings.longestStreak(txs, zone))
    }

    @Test
    fun savingsRatioPercent_handlesNoIncomeAndNegative() {
        assertEquals(0, WrappedRankings.savingsRatioPercent(0L, 500_000L))
        assertEquals(25, WrappedRankings.savingsRatioPercent(1_000_000L, 750_000L))
        assertTrue(WrappedRankings.savingsRatioPercent(500_000L, 750_000L) < 0)
    }

    private fun millis(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
}

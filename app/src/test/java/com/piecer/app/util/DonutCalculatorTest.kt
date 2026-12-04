package com.piecer.app.util

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.CategoryType
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DonutCalculatorTest {

    private val zoneId: ZoneId = ZoneId.of("Asia/Jakarta")

    private fun millisOn(year: Int, month: Int, day: Int): Long {
        return LocalDate.of(year, month, day)
            .atTime(12, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    private fun expense(id: Long, categoryId: Long?, amount: Long, day: Int): TransactionEntity {
        return TransactionEntity(
            id = id,
            amount = amount,
            type = TransactionType.EXPENSE,
            categoryId = categoryId,
            walletId = 1L,
            date = millisOn(2026, 11, day),
            createdAt = millisOn(2026, 11, 1)
        )
    }

    @Test
    fun `empty data returns empty slices and zero total`() {
        val now = millisOn(2026, 11, 15)
        val range = StatisticsCalculator.computePeriodRange(StatsPeriodType.MONTH, 0, now, zoneId)

        val result = DonutCalculator.calculate(
            transactions = emptyList(),
            categories = emptyMap(),
            startMillis = range.startMillis,
            endMillis = range.endMillis,
            nowMillis = now,
            zoneId = zoneId
        )

        assertTrue(result.slices.isEmpty())
        assertEquals(0L, result.totalExpense)
        assertEquals(0f, result.gapDegrees, 0.0001f)
    }

    @Test
    fun `transfers and future scheduled transactions are excluded`() {
        val now = millisOn(2026, 11, 15)
        val range = StatisticsCalculator.computePeriodRange(StatsPeriodType.MONTH, 0, now, zoneId)
        val categories = mapOf(
            1L to CategoryEntity(1L, "Makan", CategoryType.EXPENSE, "restaurant", "coral", true)
        )

        val txs = listOf(
            TransactionEntity(
                id = 1L, amount = 500_000L, type = TransactionType.TRANSFER,
                categoryId = null, walletId = 1L, toWalletId = 2L,
                date = millisOn(2026, 11, 10), createdAt = now
            ),
            TransactionEntity(
                id = 2L, amount = 300_000L, type = TransactionType.INCOME,
                categoryId = 1L, walletId = 1L,
                date = millisOn(2026, 11, 10), createdAt = now
            ),
            // Scheduled in the future (day 20 > now day 15)
            expense(id = 3L, categoryId = 1L, amount = 200_000L, day = 20)
        )

        val result = DonutCalculator.calculate(
            transactions = txs,
            categories = categories,
            startMillis = range.startMillis,
            endMillis = range.endMillis,
            nowMillis = now,
            zoneId = zoneId
        )

        assertTrue(result.slices.isEmpty())
        assertEquals(0L, result.totalExpense)
    }

    @Test
    fun `single category produces full 360 degree ring with zero gap`() {
        val now = millisOn(2026, 11, 15)
        val range = StatisticsCalculator.computePeriodRange(StatsPeriodType.MONTH, 0, now, zoneId)
        val categories = mapOf(
            1L to CategoryEntity(1L, "Makan", CategoryType.EXPENSE, "restaurant", "coral", true)
        )

        val result = DonutCalculator.calculate(
            transactions = listOf(expense(1L, 1L, 450_000L, 10)),
            categories = categories,
            startMillis = range.startMillis,
            endMillis = range.endMillis,
            nowMillis = now,
            zoneId = zoneId
        )

        assertEquals(1, result.slices.size)
        assertEquals(0f, result.gapDegrees, 0.0001f)
        assertEquals(-90f, result.slices[0].startAngle, 0.0001f)
        assertEquals(360f, result.slices[0].sweepAngle, 0.0001f)
        assertEquals(100, result.slices[0].percentageInt)
        assertFalse(result.slices[0].isLessThanOnePercent)
    }

    @Test
    fun `many small slices under 2 percent merge into Lainnya and max 6 slices`() {
        val now = millisOn(2026, 11, 20)
        val range = StatisticsCalculator.computePeriodRange(StatsPeriodType.MONTH, 0, now, zoneId)
        val categories = (1L..8L).associateWith { id ->
            CategoryEntity(id, "Kat $id", CategoryType.EXPENSE, "icon", "coral", true)
        }

        // Total = 1_000_000
        // Top 5 >= 2%: 300k (30%), 250k (25%), 200k (20%), 120k (12%), 80k (8%) = 950k
        // 6th >= 2%: 25k (2.5%) -> exceeds max 5 regular categories, merges into Lainnya
        // 7th < 2%: 15k (1.5%) -> merges into Lainnya
        // 8th < 2%: 10k (1.0%) -> merges into Lainnya
        // Lainnya = 25k + 15k + 10k = 50k (5%)
        val txs = listOf(
            expense(1L, 1L, 300_000L, 1),
            expense(2L, 2L, 250_000L, 2),
            expense(3L, 3L, 200_000L, 3),
            expense(4L, 4L, 120_000L, 4),
            expense(5L, 5L, 80_000L, 5),
            expense(6L, 6L, 25_000L, 6),
            expense(7L, 7L, 15_000L, 7),
            expense(8L, 8L, 10_000L, 8)
        )

        val result = DonutCalculator.calculate(
            transactions = txs,
            categories = categories,
            startMillis = range.startMillis,
            endMillis = range.endMillis,
            nowMillis = now,
            zoneId = zoneId
        )

        assertEquals(6, result.slices.size)
        assertTrue(result.slices.last().isOther)
        assertEquals("Lainnya", result.slices.last().categoryName)
        assertEquals(50_000L, result.slices.last().totalAmount)
        assertEquals(5, result.slices.last().percentageInt)
        assertEquals(100, result.slices.sumOf { it.percentageInt })

        val totalSweepPlusGap = result.slices.sumOf { it.sweepAngle.toDouble() } +
            result.gapDegrees * result.slices.size
        assertEquals(360.0, totalSweepPlusGap, 0.01)
    }

    @Test
    fun `largest remainder rounding always sums to 100 percent`() {
        // 91.7% and 8.3% -> 92% and 8% (not 91% and 8% = 99%)
        val pct1 = DonutCalculator.largestRemainderPercentages(listOf(917L, 83L), 1000L)
        assertEquals(listOf(92, 8), pct1)
        assertEquals(100, pct1.sum())

        // Three equal slices: 33.33% each -> 34, 33, 33 = 100
        val pct2 = DonutCalculator.largestRemainderPercentages(listOf(100L, 100L, 100L), 300L)
        assertEquals(100, pct2.sum())
        assertEquals(listOf(34, 33, 33), pct2)

        // Very small slice: 996 and 4 -> 100 and 0 (isLessThanOnePercent)
        val pct3 = DonutCalculator.largestRemainderPercentages(listOf(996L, 4L), 1000L)
        assertEquals(listOf(100, 0), pct3)
        assertEquals(100, pct3.sum())
    }
}

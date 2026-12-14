package com.piecer.app.util

import com.piecer.app.data.local.entity.BudgetEntity
import com.piecer.app.data.local.entity.BudgetPeriodType
import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.CategoryType
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class InsightEngineTest {

    private val zone = ZoneId.of("Asia/Jakarta")
    private val categories = listOf(
        CategoryEntity(1L, "Makan", CategoryType.EXPENSE, "restaurant", "coral", true),
        CategoryEntity(2L, "Transport", CategoryType.EXPENSE, "directions_car", "coral", true)
    )

    private fun millis(y: Int, m: Int, d: Int): Long =
        LocalDate.of(y, m, d).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `empty transactions returns empty insights`() {
        val result = InsightEngine.generateInsights(
            transactions = emptyList(),
            categories = categories,
            budgets = emptyList(),
            currentBalance = 1_000_000L,
            cycleStartDay = 1,
            nowMillis = millis(2026, 11, 20),
            zoneId = zone
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun `less than 7 days of data hides complex insights and only keeps safe ones`() {
        val now = millis(2026, 11, 20)
        val txs = listOf(
            TransactionEntity(1L, 100_000L, TransactionType.EXPENSE, 1L, 1L, null, millis(2026, 11, 18), "Makan", now),
            TransactionEntity(2L, 100_000L, TransactionType.EXPENSE, 1L, 1L, null, millis(2026, 11, 19), "Makan", now),
            TransactionEntity(3L, 100_000L, TransactionType.EXPENSE, 1L, 1L, null, millis(2026, 11, 20), "Makan", now)
        )
        val result = InsightEngine.generateInsights(
            transactions = txs,
            categories = categories,
            budgets = emptyList(),
            currentBalance = 1_000_000L,
            cycleStartDay = 1,
            nowMillis = now,
            zoneId = zone
        )
        assertTrue(result.all { it.type == InsightType.STREAK || it.type == InsightType.BUDGET_ALERT })
        assertEquals(1, result.size)
        assertEquals(InsightType.STREAK, result[0].type)
    }

    @Test
    fun `generates max 3 insights including budget alert, category change, top day, prediction`() {
        val now = millis(2026, 11, 20)
        val txs = listOf(
            // Siklus lalu (Oktober)
            TransactionEntity(1L, 200_000L, TransactionType.EXPENSE, 1L, 1L, null, millis(2026, 10, 10), "Makan", now),
            // Siklus ini (November) span >= 7 hari
            TransactionEntity(2L, 300_000L, TransactionType.EXPENSE, 1L, 1L, null, millis(2026, 11, 5), "Makan", now),
            TransactionEntity(3L, 500_000L, TransactionType.EXPENSE, 1L, 1L, null, millis(2026, 11, 14), "Makan", now), // Sabtu
            TransactionEntity(4L, 50_000L, TransactionType.EXPENSE, 2L, 1L, null, millis(2026, 11, 19), "Transport", now),
            TransactionEntity(5L, 50_000L, TransactionType.EXPENSE, 2L, 1L, null, millis(2026, 11, 20), "Transport", now)
        )
        val budgets = listOf(
            BudgetEntity(1L, 1L, 900_000L, BudgetPeriodType.MONTHLY, now) // 800k / 900k = 88%
        )

        val result = InsightEngine.generateInsights(
            transactions = txs,
            categories = categories,
            budgets = budgets,
            currentBalance = 2_000_000L,
            cycleStartDay = 1,
            nowMillis = now,
            zoneId = zone
        )

        assertEquals(3, result.size)
        assertTrue(result.any { it.type == InsightType.BUDGET_ALERT })
        assertTrue(result.any { it.type == InsightType.CATEGORY_CHANGE })
    }

    @Test
    fun `generates new insight types when enough rich data is available`() {
        val now = LocalDate.of(2026, 11, 20).atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
        fun at(d: Int, h: Int, m: Int = 11): Long =
            LocalDate.of(2026, m, d).atTime(h, 0).atZone(zone).toInstant().toEpochMilli()

        val txs = listOf(
            // Siklus lalu
            TransactionEntity(1L, 400_000L, TransactionType.EXPENSE, 1L, 1L, null, at(5, 12, 10), "Makan", now),
            // Siklus ini: income + expenses across weekday & weekend + small transactions
            TransactionEntity(2L, 3_000_000L, TransactionType.INCOME, 1L, 1L, null, at(1, 9), "Gaji", now),
            TransactionEntity(3L, 500_000L, TransactionType.EXPENSE, 1L, 1L, null, at(7, 20), "Belanja besar", now), // Sabtu malam
            TransactionEntity(4L, 20_000L, TransactionType.EXPENSE, 1L, 1L, null, at(10, 19), "Kopi", now),
            TransactionEntity(5L, 15_000L, TransactionType.EXPENSE, 1L, 1L, null, at(11, 20), "Parkir", now),
            TransactionEntity(6L, 22_000L, TransactionType.EXPENSE, 1L, 1L, null, at(12, 21), "Es teh", now),
            TransactionEntity(7L, 18_000L, TransactionType.EXPENSE, 2L, 1L, null, at(13, 20), "Ojek", now),
            TransactionEntity(8L, 25_000L, TransactionType.EXPENSE, 1L, 1L, null, at(14, 21), "Gorengan", now), // Sabtu
            TransactionEntity(9L, 12_000L, TransactionType.EXPENSE, 2L, 1L, null, at(20, 20), "Bensin", now)
        )

        val result = InsightEngine.generateInsights(
            transactions = txs,
            categories = categories,
            budgets = emptyList(),
            currentBalance = 2_388_000L,
            cycleStartDay = 1,
            nowMillis = now,
            zoneId = zone,
            maxInsights = 15
        )

        val types = result.map { it.type }.toSet()
        assertTrue(InsightType.TOP_CATEGORY in types)
        assertTrue(InsightType.SAVINGS_RATE in types)
        assertTrue(InsightType.WEEKEND_VS_WEEKDAY in types)
        assertTrue(InsightType.NO_SPEND_DAYS in types)
        assertTrue(InsightType.BIGGEST_TRANSACTION in types)
        assertTrue(InsightType.SPENDING_PACE in types)
        assertTrue(InsightType.SMALL_TRANSACTIONS_IMPACT in types)
        assertTrue(InsightType.ACTIVE_TIME_OF_DAY in types)
    }
}

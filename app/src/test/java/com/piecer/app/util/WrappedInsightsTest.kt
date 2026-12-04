package com.piecer.app.util

import com.piecer.app.data.local.entity.BudgetEntity
import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.CategoryType
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WrappedInsightsTest {

    private val zone = ZoneId.of("Asia/Jakarta")

    private val categories = mapOf(
        1L to CategoryEntity(id = 1L, name = "Makan", type = CategoryType.EXPENSE, iconKey = "restaurant", colorKey = "coral", isDefault = true),
        2L to CategoryEntity(id = 2L, name = "Hiburan", type = CategoryType.EXPENSE, iconKey = "movie", colorKey = "amber", isDefault = true),
        3L to CategoryEntity(id = 3L, name = "Tagihan", type = CategoryType.EXPENSE, iconKey = "receipt_long", colorKey = "stone", isDefault = true),
        4L to CategoryEntity(id = 4L, name = "Lainnya", type = CategoryType.EXPENSE, iconKey = "more_horiz", colorKey = "stone", isDefault = true)
    )

    @Test
    fun moneyPersonality_allTypesAndPriorityOrder() {
        val sampleExpenses = listOf(
            tx(1L, 1L, 500_000L)
        )
        val safeBudgets = listOf(BudgetEntity(id = 1L, categoryId = 1L, limitAmount = 1_000_000L, createdAt = 0L))
        val exceededBudgets = listOf(BudgetEntity(id = 1L, categoryId = 1L, limitAmount = 200_000L, createdAt = 0L))

        // 1. Si Hemat Rapi menang atas Penjaga Anggaran & Pencatat Konsisten
        val hemat = MoneyPersonalityCalculator.evaluate(
            expenses = sampleExpenses,
            categories = categories,
            budgets = safeBudgets,
            mode = WrappedPeriodMode.MONTH,
            totalExpense = 500_000L,
            totalIncome = 1_000_000L,
            savingsRatioPercent = 30,
            recordingDaysCount = 25,
            recordingStreakDays = 20,
            favoriteCategoryName = "Makan"
        )
        assertEquals(MoneyPersonalityType.SI_HEMAT_RAPI, hemat.type)

        // 2. Penjaga Anggaran menang atas Pencatat Konsisten
        val penjaga = MoneyPersonalityCalculator.evaluate(
            expenses = sampleExpenses,
            categories = categories,
            budgets = safeBudgets,
            mode = WrappedPeriodMode.MONTH,
            totalExpense = 500_000L,
            totalIncome = 1_000_000L,
            savingsRatioPercent = 10,
            recordingDaysCount = 25,
            recordingStreakDays = 20,
            favoriteCategoryName = "Makan"
        )
        assertEquals(MoneyPersonalityType.PENJAGA_ANGGARAN, penjaga.type)

        // 3. Jika anggaran terlampaui, jatuh ke Pencatat Konsisten
        val konsisten = MoneyPersonalityCalculator.evaluate(
            expenses = sampleExpenses,
            categories = categories,
            budgets = exceededBudgets,
            mode = WrappedPeriodMode.MONTH,
            totalExpense = 500_000L,
            totalIncome = 0L,
            savingsRatioPercent = 0,
            recordingDaysCount = 10,
            recordingStreakDays = 14,
            favoriteCategoryName = "Makan"
        )
        assertEquals(MoneyPersonalityType.PENCATAT_KONSISTEN, konsisten.type)

        // 4. Pemburu Jajan (Makan + Hiburan >= 45%)
        val jajanExpenses = listOf(
            tx(1L, 1L, 300_000L),
            tx(2L, 2L, 200_000L),
            tx(3L, 4L, 500_000L)
        )
        val jajan = MoneyPersonalityCalculator.evaluate(
            expenses = jajanExpenses,
            categories = categories,
            budgets = emptyList(),
            mode = WrappedPeriodMode.MONTH,
            totalExpense = 1_000_000L,
            totalIncome = 0L,
            savingsRatioPercent = 0,
            recordingDaysCount = 5,
            recordingStreakDays = 3,
            favoriteCategoryName = "Makan"
        )
        assertEquals(MoneyPersonalityType.PEMBURU_JAJAN, jajan.type)

        // 5. Si Tagihan Teratur (Tagihan >= 45%)
        val tagihanExpenses = listOf(
            tx(1L, 3L, 500_000L),
            tx(2L, 4L, 500_000L)
        )
        val tagihan = MoneyPersonalityCalculator.evaluate(
            expenses = tagihanExpenses,
            categories = categories,
            budgets = emptyList(),
            mode = WrappedPeriodMode.MONTH,
            totalExpense = 1_000_000L,
            totalIncome = 0L,
            savingsRatioPercent = 0,
            recordingDaysCount = 5,
            recordingStreakDays = 3,
            favoriteCategoryName = "Tagihan"
        )
        assertEquals(MoneyPersonalityType.SI_TAGIHAN_TERATUR, tagihan.type)

        // 6. Penjelajah Rupiah (bawaan & data kosong)
        val empty = MoneyPersonalityCalculator.evaluate(
            expenses = emptyList(),
            categories = categories,
            budgets = emptyList(),
            mode = WrappedPeriodMode.MONTH,
            totalExpense = 0L,
            totalIncome = 0L,
            savingsRatioPercent = 0,
            recordingDaysCount = 0,
            recordingStreakDays = 0,
            favoriteCategoryName = null
        )
        assertEquals(MoneyPersonalityType.PENJELAJAH_RUPIAH, empty.type)
    }

    @Test
    fun bannerPolicy_cycleAndAnnualWindowsAndDismissal() {
        // 3 hari pertama siklus baru (cycleStartDay = 25 -> 25, 26, 27 Mei)
        val day1 = millis(2026, 5, 25)
        val day3 = millis(2026, 5, 27)
        val day4 = millis(2026, 5, 28)

        val bannerDay1 = WrappedBannerPolicy.selectBanner(day1, cycleStartDay = 25, emptySet(), hasAnyTransaction = true, zoneId = zone)
        assertNotNull(bannerDay1)
        assertFalse(bannerDay1!!.isAnnual)
        assertEquals("CYCLE_2026-04-25", bannerDay1.periodKey)

        val bannerDay3 = WrappedBannerPolicy.selectBanner(day3, cycleStartDay = 25, emptySet(), hasAnyTransaction = true, zoneId = zone)
        assertNotNull(bannerDay3)

        val bannerDay4 = WrappedBannerPolicy.selectBanner(day4, cycleStartDay = 25, emptySet(), hasAnyTransaction = true, zoneId = zone)
        assertNull(bannerDay4)

        // Ditutup -> tidak muncul lagi
        val dismissed = WrappedBannerPolicy.selectBanner(day1, cycleStartDay = 25, setOf("CYCLE_2026-04-25"), hasAnyTransaction = true, zoneId = zone)
        assertNull(dismissed)

        // Jendela tahunan: 15 Des - 31 Jan
        val dec15 = millis(2026, 12, 15)
        val annualDec = WrappedBannerPolicy.selectBanner(dec15, cycleStartDay = 1, emptySet(), hasAnyTransaction = true, zoneId = zone)
        assertNotNull(annualDec)
        assertTrue(annualDec!!.isAnnual)
        assertEquals(2026, annualDec.year)
        assertEquals("YEAR_2026", annualDec.periodKey)

        val jan20 = millis(2027, 1, 20)
        val annualJan = WrappedBannerPolicy.selectBanner(jan20, cycleStartDay = 1, emptySet(), hasAnyTransaction = true, zoneId = zone)
        assertNotNull(annualJan)
        assertTrue(annualJan!!.isAnnual)
        assertEquals(2026, annualJan.year)

        // Tanpa transaksi -> null
        assertNull(WrappedBannerPolicy.selectBanner(dec15, cycleStartDay = 1, emptySet(), hasAnyTransaction = false, zoneId = zone))
    }

    @Test
    fun sharePages_includesPersonalityBeforeClosingAndAnnualInYearMode() {
        val monthSummary = WrappedSampleDataProvider.buildSamplePayload(
            nowMillis = millis(2026, 5, 20),
            cycleStartDay = 1,
            zoneId = zone
        ).summary

        val monthPages = StoryTimeline.buildSharePages(monthSummary).map { it.kind }
        assertFalse(WrappedCardKind.ANNUAL_OVERVIEW in monthPages)
        assertEquals(WrappedCardKind.MONEY_PERSONALITY, monthPages[monthPages.lastIndex - 1])
        assertEquals(WrappedCardKind.CLOSING, monthPages.last())

        val yearSummary = WrappedCalculator.calculate(
            transactions = listOf(tx(1L, 1L, 300_000L, millis(2026, 3, 10))),
            categories = categories.values.toList(),
            mode = WrappedPeriodMode.YEAR,
            year = 2026,
            monthZeroBased = 0,
            cycleStartDay = 1,
            nowMillis = millis(2026, 5, 20),
            periodLabel = "2026",
            zoneId = zone
        )
        val yearPages = StoryTimeline.buildSharePages(yearSummary).map { it.kind }
        assertEquals(WrappedCardKind.INTRO, yearPages.first())
        assertEquals(WrappedCardKind.ANNUAL_OVERVIEW, yearPages[1])
        assertEquals(WrappedCardKind.MONEY_PERSONALITY, yearPages[yearPages.lastIndex - 1])
        assertEquals(WrappedCardKind.CLOSING, yearPages.last())
    }

    private fun tx(id: Long, categoryId: Long, amount: Long, date: Long = millis(2026, 5, 10)) =
        TransactionEntity(
            id = id,
            amount = amount,
            type = TransactionType.EXPENSE,
            categoryId = categoryId,
            walletId = 1L,
            date = date,
            createdAt = 0L
        )

    private fun millis(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
}

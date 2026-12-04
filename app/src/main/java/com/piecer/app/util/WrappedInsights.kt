package com.piecer.app.util

import com.piecer.app.data.local.entity.BudgetEntity
import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.TransactionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class MoneyPersonalityType {
    SI_HEMAT_RAPI,
    PENJAGA_ANGGARAN,
    PENCATAT_KONSISTEN,
    PEMBURU_JAJAN,
    SI_TAGIHAN_TERATUR,
    PENJELAJAH_RUPIAH
}

data class MoneyPersonalityResult(
    val type: MoneyPersonalityType,
    val favoriteCategoryName: String?,
    val savingsRatioPercent: Int,
    val recordingDaysCount: Int,
    val recordingStreakDays: Int
)

object MoneyPersonalityCalculator {

    fun evaluate(
        expenses: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        budgets: List<BudgetEntity>,
        mode: WrappedPeriodMode,
        totalExpense: Long,
        totalIncome: Long,
        savingsRatioPercent: Int,
        recordingDaysCount: Int,
        recordingStreakDays: Int,
        favoriteCategoryName: String?
    ): MoneyPersonalityResult {
        val spentByCategory = HashMap<Long, Long>()
        for (tx in expenses) {
            if (tx.amount <= 0L) continue
            val catId = tx.categoryId ?: continue
            spentByCategory[catId] = (spentByCategory[catId] ?: 0L) + tx.amount
        }

        val hasBudgets = budgets.isNotEmpty()
        val anyBudgetExceeded = if (!hasBudgets) {
            false
        } else {
            val periodMultiplier = if (mode == WrappedPeriodMode.YEAR) 12L else 1L
            budgets.any { budget ->
                val spent = spentByCategory[budget.categoryId] ?: 0L
                val limit = budget.limitAmount * periodMultiplier
                spent > limit
            }
        }

        var foodAndFunExpense = 0L
        var billsExpense = 0L
        if (totalExpense > 0L) {
            for ((catId, amount) in spentByCategory) {
                val cat = categories[catId]
                val icon = cat?.iconKey?.lowercase().orEmpty()
                val name = cat?.name?.lowercase().orEmpty()
                if (
                    icon == "restaurant" ||
                    icon == "movie" ||
                    name.contains("makan") ||
                    name.contains("jajan") ||
                    name.contains("minum") ||
                    name.contains("hiburan") ||
                    name.contains("nonton")
                ) {
                    foodAndFunExpense += amount
                }
                if (
                    icon == "receipt_long" ||
                    name.contains("tagihan") ||
                    name.contains("listrik") ||
                    name.contains("internet")
                ) {
                    billsExpense += amount
                }
            }
        }

        val foodAndFunSharePct = if (totalExpense > 0L) ((foodAndFunExpense * 100L) / totalExpense).toInt() else 0
        val billsSharePct = if (totalExpense > 0L) ((billsExpense * 100L) / totalExpense).toInt() else 0

        val type = when {
            totalIncome > 0L && savingsRatioPercent >= 30 -> MoneyPersonalityType.SI_HEMAT_RAPI
            hasBudgets && !anyBudgetExceeded -> MoneyPersonalityType.PENJAGA_ANGGARAN
            recordingStreakDays >= 14 || recordingDaysCount >= 20 -> MoneyPersonalityType.PENCATAT_KONSISTEN
            foodAndFunSharePct >= 45 -> MoneyPersonalityType.PEMBURU_JAJAN
            billsSharePct >= 45 -> MoneyPersonalityType.SI_TAGIHAN_TERATUR
            else -> MoneyPersonalityType.PENJELAJAH_RUPIAH
        }

        return MoneyPersonalityResult(
            type = type,
            favoriteCategoryName = favoriteCategoryName,
            savingsRatioPercent = savingsRatioPercent,
            recordingDaysCount = recordingDaysCount,
            recordingStreakDays = recordingStreakDays
        )
    }
}

data class MonthlyExpenseBar(
    val monthOneBased: Int,
    val shortLabel: String,
    val fullLabel: String,
    val totalExpense: Long,
    val isMostExpensive: Boolean,
    val isMostFrugal: Boolean
)

data class CategoryIncreaseInfo(
    val categoryName: String,
    val previousAmount: Long,
    val currentAmount: Long,
    val increaseAmount: Long,
    val increasePercent: Int?
)

data class AnnualOverviewData(
    val year: Int,
    val totalExpense: Long,
    val totalIncome: Long,
    val monthlyBars: List<MonthlyExpenseBar>,
    val mostExpensiveMonth: MonthlyExpenseBar?,
    val mostFrugalMonth: MonthlyExpenseBar?,
    val topRisingCategory: CategoryIncreaseInfo?
)

object AnnualOverviewCalculator {

    private val shortMonths = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    private val fullMonths = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    fun calculate(
        year: Int,
        expenses: List<TransactionEntity>,
        incomes: List<TransactionEntity>,
        prevYearExpenses: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): AnnualOverviewData? {
        if (expenses.isEmpty() && incomes.isEmpty()) return null

        val monthTotals = LongArray(12)
        for (tx in expenses) {
            if (tx.amount <= 0L) continue
            val m = Instant.ofEpochMilli(tx.date).atZone(zoneId).toLocalDate().monthValue - 1
            if (m in 0..11) {
                monthTotals[m] += tx.amount
            }
        }

        val maxExpense = monthTotals.maxOrNull() ?: 0L
        val nonZeroMin = monthTotals.filter { it > 0L }.minOrNull()

        var maxAssigned = false
        var minAssigned = false
        val bars = (0 until 12).map { idx ->
            val total = monthTotals[idx]
            val isPeak = maxExpense > 0L && total == maxExpense && !maxAssigned
            if (isPeak) maxAssigned = true
            val isFrugal = nonZeroMin != null && total == nonZeroMin && !minAssigned && !isPeak
            if (isFrugal) minAssigned = true
            MonthlyExpenseBar(
                monthOneBased = idx + 1,
                shortLabel = shortMonths[idx],
                fullLabel = fullMonths[idx],
                totalExpense = total,
                isMostExpensive = isPeak,
                isMostFrugal = isFrugal
            )
        }

        val mostExpensive = bars.firstOrNull { it.isMostExpensive }
        val mostFrugal = bars.firstOrNull { it.isMostFrugal } ?: mostExpensive

        val currentByCat = HashMap<Long, Long>()
        for (tx in expenses) {
            val catId = tx.categoryId ?: continue
            currentByCat[catId] = (currentByCat[catId] ?: 0L) + tx.amount
        }
        val prevByCat = HashMap<Long, Long>()
        for (tx in prevYearExpenses) {
            val catId = tx.categoryId ?: continue
            prevByCat[catId] = (prevByCat[catId] ?: 0L) + tx.amount
        }

        var topRising: CategoryIncreaseInfo? = null
        if (prevYearExpenses.isNotEmpty()) {
            for ((catId, currentAmt) in currentByCat) {
                val prevAmt = prevByCat[catId] ?: 0L
                val diff = currentAmt - prevAmt
                if (diff > 0L && (topRising == null || diff > topRising.increaseAmount)) {
                    val pct = if (prevAmt > 0L) ((diff * 100L) / prevAmt).toInt() else null
                    val catName = categories[catId]?.name ?: "Tanpa kategori"
                    topRising = CategoryIncreaseInfo(
                        categoryName = catName,
                        previousAmount = prevAmt,
                        currentAmount = currentAmt,
                        increaseAmount = diff,
                        increasePercent = pct
                    )
                }
            }
        }

        return AnnualOverviewData(
            year = year,
            totalExpense = expenses.sumOf { it.amount },
            totalIncome = incomes.sumOf { it.amount },
            monthlyBars = bars,
            mostExpensiveMonth = mostExpensive,
            mostFrugalMonth = mostFrugal,
            topRisingCategory = topRising
        )
    }
}

data class WrappedBannerSpec(
    val periodKey: String,
    val mode: WrappedPeriodMode,
    val year: Int,
    val monthZeroBased: Int,
    val isAnnual: Boolean
)

object WrappedBannerPolicy {

    /**
     * Memilih banner Rekap PIECER di Home:
     * - Rekap Tahunan: tampil 15 Desember s.d. akhir Januari (prioritas pertama bila belum ditutup).
     * - Rekap Siklus: tampil pada 3 hari pertama siklus keuangan baru untuk rekap siklus sebelumnya.
     */
    fun selectBanner(
        nowMillis: Long,
        cycleStartDay: Int,
        dismissedKeys: Set<String>,
        hasAnyTransaction: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): WrappedBannerSpec? {
        if (!hasAnyTransaction) return null

        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()

        // 1. Cek jendela Rekap Tahunan (15 Des - 31 Jan)
        val inAnnualWindow = (today.monthValue == 12 && today.dayOfMonth >= 15) || today.monthValue == 1
        if (inAnnualWindow) {
            val targetYear = if (today.monthValue == 1) today.year - 1 else today.year
            val key = "YEAR_$targetYear"
            if (key !in dismissedKeys) {
                return WrappedBannerSpec(
                    periodKey = key,
                    mode = WrappedPeriodMode.YEAR,
                    year = targetYear,
                    monthZeroBased = 0,
                    isAnnual = true
                )
            }
        }

        // 2. Cek 3 hari pertama siklus keuangan baru
        val currentCycle = FinancialCycleHelper.currentPeriod(nowMillis, cycleStartDay, zoneId)
        val daysIntoCycle = ChronoUnit.DAYS.between(currentCycle.startDate, today)
        if (daysIntoCycle in 0L..2L) {
            val prevCycle = FinancialCycleHelper.periodForOffset(nowMillis, cycleStartDay, offset = -1, zoneId = zoneId)
            val key = "CYCLE_${prevCycle.startDate}"
            if (key !in dismissedKeys) {
                return WrappedBannerSpec(
                    periodKey = key,
                    mode = WrappedPeriodMode.MONTH,
                    year = prevCycle.startDate.year,
                    monthZeroBased = prevCycle.startDate.monthValue - 1,
                    isAnnual = false
                )
            }
        }

        return null
    }
}

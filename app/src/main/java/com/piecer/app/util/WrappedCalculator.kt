package com.piecer.app.util

import com.piecer.app.data.local.entity.BudgetEntity
import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Calendar

enum class WrappedPeriodMode {
    MONTH,
    YEAR
}

data class WrappedSummary(
    val periodLabel: String,
    val mode: WrappedPeriodMode,
    val hasData: Boolean,
    val totalExpense: Long,
    val totalIncome: Long,
    val topCategoryName: String?,
    val topCategoryAmount: Long,
    val topCategoryPercent: Int,
    val mostExpensiveDayMillis: Long?,
    val mostExpensiveDayAmount: Long,
    val previousPeriodExpense: Long,
    val expenseChangePercent: Int?,
    val savingsRatioPercent: Int,
    val recordingStreakDays: Int,
    val periodDays: Int = 1,
    val averageDailyExpense: Long = 0L,
    val transactionCount: Int = 0,
    val recordingDaysCount: Int = 0,
    val topCategories: List<TopCategoryRank> = emptyList(),
    val donutData: DonutChartData = DonutChartData(emptyList(), 0L, 0f),
    val dayOfWeekAverages: List<DayOfWeekExpense> = emptyList(),
    val largestExpense: LargestExpenseInfo? = null,
    val heatmapDays: List<HeatmapDay> = emptyList(),
    val moneyPersonality: MoneyPersonalityResult? = null,
    val annualOverview: AnnualOverviewData? = null
)

object WrappedCalculator {

    fun calculate(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        mode: WrappedPeriodMode,
        year: Int,
        monthZeroBased: Int,
        cycleStartDay: Int,
        nowMillis: Long,
        periodLabel: String,
        zoneId: ZoneId = ZoneId.systemDefault(),
        budgets: List<BudgetEntity> = emptyList()
    ): WrappedSummary {
        // Transaksi terjadwal (masa depan) dan transfer tidak ikut terhitung.
        val effectiveTxs = DateUtils.effectiveTransactions(transactions, nowMillis, zoneId)
            .filter { it.type != TransactionType.TRANSFER }

        val bounds = resolveBounds(
            mode = mode,
            year = year,
            monthZeroBased = monthZeroBased,
            cycleStartDay = cycleStartDay,
            zoneId = zoneId
        )

        val periodTxs = effectiveTxs.filter { it.date in bounds.start..bounds.end }
        val prevPeriodTxs = effectiveTxs.filter { it.date in bounds.prevStart..bounds.prevEnd }

        if (periodTxs.isEmpty()) {
            return WrappedSummary(
                periodLabel = periodLabel,
                mode = mode,
                hasData = false,
                totalExpense = 0L,
                totalIncome = 0L,
                topCategoryName = null,
                topCategoryAmount = 0L,
                topCategoryPercent = 0,
                mostExpensiveDayMillis = null,
                mostExpensiveDayAmount = 0L,
                previousPeriodExpense = 0L,
                expenseChangePercent = null,
                savingsRatioPercent = 0,
                recordingStreakDays = 0
            )
        }

        val expenses = periodTxs.filter { it.type == TransactionType.EXPENSE }
        val incomes = periodTxs.filter { it.type == TransactionType.INCOME }
        val totalExpense = expenses.sumOf { it.amount }
        val totalIncome = incomes.sumOf { it.amount }

        val categoryMap = categories.associateBy { it.id }
        val topCategories = WrappedRankings.topCategories(
            expenses = expenses,
            categories = categoryMap,
            totalExpense = totalExpense,
            limit = 5
        )
        val topCat = topCategories.firstOrNull()

        val donutData = DonutCalculator.calculate(
            transactions = periodTxs,
            categories = categoryMap,
            startMillis = bounds.start,
            endMillis = bounds.end,
            nowMillis = nowMillis,
            zoneId = zoneId
        )

        val startDate = Instant.ofEpochMilli(bounds.start).atZone(zoneId).toLocalDate()
        val endDate = Instant.ofEpochMilli(bounds.end).atZone(zoneId).toLocalDate()
        val todayDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val effectiveEndDate = if (todayDate.isBefore(endDate) && !todayDate.isBefore(startDate)) {
            todayDate
        } else {
            endDate
        }

        val periodDays = (ChronoUnit.DAYS.between(startDate, effectiveEndDate).toInt() + 1).coerceAtLeast(1)
        val averageDailyExpense = if (totalExpense > 0L) totalExpense / periodDays else 0L

        val dayTotals = expenses.groupBy { DateUtils.startOfDayMillis(it.date, zoneId) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        val mostExpensiveDay = dayTotals.maxByOrNull { it.value }

        val prevExpense = prevPeriodTxs
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }

        val expenseChangePercent = if (prevExpense > 0L) {
            (((totalExpense - prevExpense) * 100L) / prevExpense).toInt()
        } else {
            null
        }

        val savingsRatioPercent = WrappedRankings.savingsRatioPercent(totalIncome, totalExpense)
        val streak = WrappedRankings.longestStreak(periodTxs, zoneId)
        val recordingDaysCount = WrappedRankings.recordingDaysCount(periodTxs, zoneId)
        val dayOfWeekAverages = WrappedRankings.dayOfWeekAverages(
            expenses = expenses,
            startDate = startDate,
            endDate = effectiveEndDate,
            zoneId = zoneId
        )
        val largestExpense = WrappedRankings.largestExpense(expenses, categoryMap)
        val heatmapDays = WrappedRankings.heatmapDays(
            transactions = periodTxs,
            startDate = startDate,
            endDate = endDate,
            zoneId = zoneId
        )
        val moneyPersonality = MoneyPersonalityCalculator.evaluate(
            expenses = expenses,
            categories = categoryMap,
            budgets = budgets,
            mode = mode,
            totalExpense = totalExpense,
            totalIncome = totalIncome,
            savingsRatioPercent = savingsRatioPercent,
            recordingDaysCount = recordingDaysCount,
            recordingStreakDays = streak,
            favoriteCategoryName = topCat?.categoryName
        )
        val annualOverview = if (mode == WrappedPeriodMode.YEAR) {
            val prevYearExpenses = prevPeriodTxs.filter { it.type == TransactionType.EXPENSE }
            AnnualOverviewCalculator.calculate(
                year = year,
                expenses = expenses,
                incomes = incomes,
                prevYearExpenses = prevYearExpenses,
                categories = categoryMap,
                zoneId = zoneId
            )
        } else {
            null
        }

        return WrappedSummary(
            periodLabel = periodLabel,
            mode = mode,
            hasData = true,
            totalExpense = totalExpense,
            totalIncome = totalIncome,
            topCategoryName = topCat?.categoryName,
            topCategoryAmount = topCat?.amount ?: 0L,
            topCategoryPercent = topCat?.percent ?: 0,
            mostExpensiveDayMillis = mostExpensiveDay?.key,
            mostExpensiveDayAmount = mostExpensiveDay?.value ?: 0L,
            previousPeriodExpense = prevExpense,
            expenseChangePercent = expenseChangePercent,
            savingsRatioPercent = savingsRatioPercent,
            recordingStreakDays = streak,
            periodDays = periodDays,
            averageDailyExpense = averageDailyExpense,
            transactionCount = periodTxs.size,
            recordingDaysCount = recordingDaysCount,
            topCategories = topCategories,
            donutData = donutData,
            dayOfWeekAverages = dayOfWeekAverages,
            largestExpense = largestExpense,
            heatmapDays = heatmapDays,
            moneyPersonality = moneyPersonality,
            annualOverview = annualOverview
        )
    }

    fun buildShareText(summary: WrappedSummary, hideAmounts: Boolean): String {
        if (!summary.hasData) {
            return "Rekap PIECER (${summary.periodLabel}) - Belum ada transaksi tercatat."
        }
        val sb = StringBuilder()
        sb.append("Rekap PIECER • ${summary.periodLabel}\n")
        if (hideAmounts) {
            sb.append("Rasio tabungan: ${summary.savingsRatioPercent}%\n")
            if (summary.topCategoryName != null) {
                sb.append("Kategori teratas: ${summary.topCategoryName} (${summary.topCategoryPercent}%)\n")
            }
        } else {
            sb.append("Total pengeluaran: ${formatRupiah(summary.totalExpense)}\n")
            if (summary.topCategoryName != null) {
                sb.append("Kategori teratas: ${summary.topCategoryName} (${formatRupiah(summary.topCategoryAmount)})\n")
            }
            sb.append("Rasio tabungan: ${summary.savingsRatioPercent}%\n")
        }
        sb.append("Streak mencatat: ${summary.recordingStreakDays} hari")
        return sb.toString()
    }

    private data class PeriodBounds(
        val start: Long,
        val end: Long,
        val prevStart: Long,
        val prevEnd: Long
    )

    private fun resolveBounds(
        mode: WrappedPeriodMode,
        year: Int,
        monthZeroBased: Int,
        cycleStartDay: Int,
        zoneId: ZoneId
    ): PeriodBounds {
        return when (mode) {
            WrappedPeriodMode.MONTH -> {
                val anchor = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, monthZeroBased)
                    set(Calendar.DAY_OF_MONTH, cycleStartDay.coerceIn(1, 28))
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                val current = FinancialCycleHelper.currentPeriod(anchor, cycleStartDay, zoneId)
                val prevAnchor = Calendar.getInstance().apply {
                    timeInMillis = current.startMillis
                    add(Calendar.MONTH, -1)
                    set(Calendar.HOUR_OF_DAY, 12)
                }.timeInMillis
                val previous = FinancialCycleHelper.currentPeriod(prevAnchor, cycleStartDay, zoneId)
                PeriodBounds(current.startMillis, current.endMillis, previous.startMillis, previous.endMillis)
            }

            WrappedPeriodMode.YEAR -> {
                val start = LocalDate.of(year, 1, 1).atStartOfDay(zoneId).toInstant().toEpochMilli()
                val end = LocalDate.of(year + 1, 1, 1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
                val prevStart = LocalDate.of(year - 1, 1, 1).atStartOfDay(zoneId).toInstant().toEpochMilli()
                val prevEnd = start - 1L
                PeriodBounds(start, end, prevStart, prevEnd)
            }
        }
    }
}

package com.piecer.app.util

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

enum class StatsPeriodType {
    WEEK,
    MONTH,
    YEAR
}

data class PeriodRange(
    val startMillis: Long,
    val endMillis: Long,
    val label: String
)

data class PeriodSummaryComparison(
    val totalIncome: Long,
    val totalExpense: Long,
    val netBalance: Long,
    val previousExpense: Long,
    val expenseChangePercent: Int?
)

data class CategoryExpenseSlice(
    val categoryId: Long,
    val categoryName: String,
    val totalAmount: Long,
    val percentageInt: Int,
    val ratio: Float
)

data class TrendPoint(
    val label: String,
    val totalExpense: Long,
    val tooltipLabel: String = "",
    val isToday: Boolean = false,
    val isFuture: Boolean = false,
    val dayOfMonth: Int = 0
)

object StatisticsCalculator {

    fun computePeriodRange(
        periodType: StatsPeriodType,
        offset: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        cycleStartDay: Int = 1
    ): PeriodRange {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        return when (periodType) {
            StatsPeriodType.WEEK -> {
                val startOfWeek = today
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .plusWeeks(offset.toLong())
                val endOfWeek = startOfWeek.plusDays(6)
                val startMillis = startOfWeek.atStartOfDay(zoneId).toInstant().toEpochMilli()
                val endMillis = endOfWeek.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
                val label = "${DateBuckets.formatDayMonth(startOfWeek)} - ${DateBuckets.formatDayMonth(endOfWeek)}"
                PeriodRange(startMillis, endMillis, label)
            }
            StatsPeriodType.MONTH -> {
                val cycle = FinancialCycleHelper.periodForOffset(
                    nowMillis = nowMillis,
                    cycleStartDay = cycleStartDay,
                    offset = offset,
                    zoneId = zoneId
                )
                val label = FinancialCycleHelper.formatCycleLabel(cycle, cycleStartDay)
                PeriodRange(cycle.startMillis, cycle.endMillis, label)
            }
            StatsPeriodType.YEAR -> {
                val targetYear = today.withDayOfYear(1).plusYears(offset.toLong())
                val startMillis = targetYear.atStartOfDay(zoneId).toInstant().toEpochMilli()
                val endMillis = targetYear.plusYears(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
                val label = targetYear.year.toString()
                PeriodRange(startMillis, endMillis, label)
            }
        }
    }

    fun computeSummaryComparison(
        transactions: List<TransactionEntity>,
        currentRange: PeriodRange,
        previousRange: PeriodRange,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PeriodSummaryComparison {
        val cutoff = DateUtils.endOfTodayMillis(nowMillis, zoneId)
        var currentIncome = 0L
        var currentExpense = 0L
        var previousExpense = 0L

        for (tx in transactions) {
            if (tx.date > cutoff) continue
            if (tx.date in currentRange.startMillis..currentRange.endMillis) {
                when (tx.type) {
                    TransactionType.INCOME -> currentIncome += tx.amount
                    TransactionType.EXPENSE -> currentExpense += tx.amount
                    TransactionType.TRANSFER -> Unit
                }
            } else if (tx.date in previousRange.startMillis..previousRange.endMillis) {
                if (tx.type == TransactionType.EXPENSE) {
                    previousExpense += tx.amount
                }
            }
        }

        val expenseChangePercent = if (previousExpense <= 0L) {
            null
        } else {
            (((currentExpense - previousExpense) * 100L) / previousExpense).toInt()
        }

        return PeriodSummaryComparison(
            totalIncome = currentIncome,
            totalExpense = currentExpense,
            netBalance = currentIncome - currentExpense,
            previousExpense = previousExpense,
            expenseChangePercent = expenseChangePercent
        )
    }

    fun computeCategoryBreakdown(
        transactions: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        startMillis: Long,
        endMillis: Long,
        uncategorizedLabel: String = "Tanpa kategori",
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<CategoryExpenseSlice> {
        val cutoff = DateUtils.endOfTodayMillis(nowMillis, zoneId)
        val totalsByCategory = HashMap<Long, Long>()
        var grandTotal = 0L

        for (tx in transactions) {
            if (tx.type == TransactionType.EXPENSE && tx.date <= cutoff && tx.date in startMillis..endMillis) {
                val catId = tx.categoryId ?: -1L
                totalsByCategory[catId] = (totalsByCategory[catId] ?: 0L) + tx.amount
                grandTotal += tx.amount
            }
        }

        if (grandTotal <= 0L) return emptyList()

        return totalsByCategory.entries
            .sortedByDescending { it.value }
            .map { (catId, amount) ->
                val name = if (catId == -1L) {
                    uncategorizedLabel
                } else {
                    categories[catId]?.name ?: uncategorizedLabel
                }
                CategoryExpenseSlice(
                    categoryId = catId,
                    categoryName = name,
                    totalAmount = amount,
                    percentageInt = ((amount * 100L) / grandTotal).toInt(),
                    ratio = amount.toFloat() / grandTotal.toFloat()
                )
            }
    }

    fun computeTrendPoints(
        transactions: List<TransactionEntity>,
        periodType: StatsPeriodType,
        startMillis: Long,
        endMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): List<TrendPoint> {
        val startDate = Instant.ofEpochMilli(startMillis).atZone(zoneId).toLocalDate()
        val endDate = Instant.ofEpochMilli(endMillis).atZone(zoneId).toLocalDate()

        val buckets = when (periodType) {
            StatsPeriodType.WEEK -> DateBuckets.weekBuckets(
                transactions = transactions,
                weekStartDate = startDate,
                nowMillis = nowMillis,
                zoneId = zoneId
            )
            StatsPeriodType.MONTH -> DateBuckets.monthCycleBuckets(
                transactions = transactions,
                startDate = startDate,
                endDate = endDate,
                nowMillis = nowMillis,
                zoneId = zoneId
            )
            StatsPeriodType.YEAR -> DateBuckets.yearBuckets(
                transactions = transactions,
                year = startDate.year,
                nowMillis = nowMillis,
                zoneId = zoneId
            )
        }

        return buckets.map { bucket ->
            TrendPoint(
                label = bucket.axisLabel,
                totalExpense = bucket.totalExpense,
                tooltipLabel = bucket.tooltipLabel,
                isToday = bucket.isToday,
                isFuture = bucket.isFuture,
                dayOfMonth = bucket.dayOfMonth
            )
        }
    }
}

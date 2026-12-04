package com.piecer.app.util

import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ExpenseBucket(
    val startMillis: Long,
    val axisLabel: String,
    val tooltipLabel: String,
    val totalExpense: Long,
    val isToday: Boolean,
    val isFuture: Boolean,
    val dayOfMonth: Int = 0
)

/**
 * Single source of truth for date bucketing and Indonesian day/month labels
 * shared between Home and Statistics charts.
 */
object DateBuckets {

    private val DAY_NAMES_ID = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    private val MONTH_NAMES_ID = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    fun dayNameId(dayOfWeek: DayOfWeek): String = DAY_NAMES_ID[dayOfWeek.value - 1]

    fun monthNameId(monthValue: Int): String = MONTH_NAMES_ID[(monthValue - 1).coerceIn(0, 11)]

    fun formatDayDate(date: LocalDate): String =
        "${dayNameId(date.dayOfWeek)} ${date.dayOfMonth}"

    fun formatDayMonth(date: LocalDate): String =
        "${date.dayOfMonth} ${monthNameId(date.monthValue)}"

    fun formatMonthYear(date: LocalDate): String =
        "${monthNameId(date.monthValue)} ${date.year}"

    fun formatFullDate(date: LocalDate): String =
        "${dayNameId(date.dayOfWeek)}, ${date.dayOfMonth} ${monthNameId(date.monthValue)} ${date.year}"

    fun last7DaysBuckets(
        transactions: List<TransactionEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<ExpenseBucket> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val startDate = today.minusDays(6)
        val cutoff = DateUtils.endOfTodayMillis(nowMillis, zoneId)
        val totalsByDate = aggregateExpensesByDate(transactions, startDate, today, cutoff, zoneId)

        return (0..6).map { offset ->
            val date = startDate.plusDays(offset.toLong())
            ExpenseBucket(
                startMillis = date.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                axisLabel = formatDayDate(date),
                tooltipLabel = formatFullDate(date),
                totalExpense = totalsByDate[date] ?: 0L,
                isToday = date == today,
                isFuture = false,
                dayOfMonth = date.dayOfMonth
            )
        }
    }

    fun weekBuckets(
        transactions: List<TransactionEntity>,
        weekStartDate: LocalDate,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<ExpenseBucket> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val weekEndDate = weekStartDate.plusDays(6)
        val cutoff = DateUtils.endOfTodayMillis(nowMillis, zoneId)
        val totalsByDate = aggregateExpensesByDate(transactions, weekStartDate, weekEndDate, cutoff, zoneId)

        return (0..6).map { offset ->
            val date = weekStartDate.plusDays(offset.toLong())
            val isFuture = date.isAfter(today)
            ExpenseBucket(
                startMillis = date.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                axisLabel = formatDayDate(date),
                tooltipLabel = formatFullDate(date),
                totalExpense = if (isFuture) 0L else (totalsByDate[date] ?: 0L),
                isToday = date == today,
                isFuture = isFuture,
                dayOfMonth = date.dayOfMonth
            )
        }
    }

    fun monthCycleBuckets(
        transactions: List<TransactionEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<ExpenseBucket> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val cutoff = DateUtils.endOfTodayMillis(nowMillis, zoneId)
        val totalsByDate = aggregateExpensesByDate(transactions, startDate, endDate, cutoff, zoneId)

        val buckets = ArrayList<ExpenseBucket>(31)
        var cursor = startDate
        while (!cursor.isAfter(endDate)) {
            val isFuture = cursor.isAfter(today)
            buckets.add(
                ExpenseBucket(
                    startMillis = cursor.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                    axisLabel = cursor.dayOfMonth.toString(),
                    tooltipLabel = formatFullDate(cursor),
                    totalExpense = if (isFuture) 0L else (totalsByDate[cursor] ?: 0L),
                    isToday = cursor == today,
                    isFuture = isFuture,
                    dayOfMonth = cursor.dayOfMonth
                )
            )
            cursor = cursor.plusDays(1)
        }
        return buckets
    }

    fun yearBuckets(
        transactions: List<TransactionEntity>,
        year: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<ExpenseBucket> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val cutoff = DateUtils.endOfTodayMillis(nowMillis, zoneId)
        val startMillis = LocalDate.of(year, 1, 1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = LocalDate.of(year + 1, 1, 1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val totalsByMonth = HashMap<Int, Long>(12)
        for (tx in transactions) {
            if (
                tx.type == TransactionType.EXPENSE &&
                tx.date <= cutoff &&
                tx.date in startMillis..endMillis
            ) {
                val d = Instant.ofEpochMilli(tx.date).atZone(zoneId).toLocalDate()
                if (d.year == year) {
                    totalsByMonth[d.monthValue] = (totalsByMonth[d.monthValue] ?: 0L) + tx.amount
                }
            }
        }

        return (1..12).map { month ->
            val monthStart = LocalDate.of(year, month, 1)
            val isFuture = year > today.year || (year == today.year && month > today.monthValue)
            val isToday = year == today.year && month == today.monthValue
            ExpenseBucket(
                startMillis = monthStart.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                axisLabel = monthNameId(month),
                tooltipLabel = formatMonthYear(monthStart),
                totalExpense = if (isFuture) 0L else (totalsByMonth[month] ?: 0L),
                isToday = isToday,
                isFuture = isFuture,
                dayOfMonth = 1
            )
        }
    }

    /**
     * Selects non-overlapping X-axis label indices for a monthly/cycle bar chart.
     * Candidates are first day, days divisible by 5 (5, 10, 15, 20, 25, 30), and last day.
     * Always preserves first and last day; skips intermediate labels that collide (< minSpacingPx).
     */
    fun selectMonthAxisLabelIndices(
        buckets: List<ExpenseBucket>,
        slotWidthPx: Float,
        minSpacingPx: Float
    ): Set<Int> {
        if (buckets.isEmpty() || slotWidthPx <= 0f) return emptySet()
        val lastIndex = buckets.lastIndex
        val candidates = buckets.indices.filter { idx ->
            idx == 0 || buckets[idx].dayOfMonth % 5 == 0 || idx == lastIndex
        }
        return selectAxisLabelIndices(
            totalCount = buckets.size,
            candidateIndices = candidates,
            slotWidthPx = slotWidthPx,
            minSpacingPx = minSpacingPx,
            alwaysKeepFirst = true,
            alwaysKeepLast = true
        )
    }

    fun selectAxisLabelIndices(
        totalCount: Int,
        candidateIndices: List<Int>,
        slotWidthPx: Float,
        minSpacingPx: Float,
        alwaysKeepFirst: Boolean = true,
        alwaysKeepLast: Boolean = true
    ): Set<Int> {
        if (totalCount <= 0 || candidateIndices.isEmpty() || slotWidthPx <= 0f) return emptySet()
        val lastIndex = totalCount - 1
        val selected = LinkedHashSet<Int>()

        fun centerX(index: Int): Float = index * slotWidthPx + slotWidthPx / 2f

        val sortedCandidates = candidateIndices.distinct().sorted()
        val firstIdx = if (alwaysKeepFirst) sortedCandidates.firstOrNull() else null
        val lastIdx = if (alwaysKeepLast) sortedCandidates.lastOrNull() else null

        if (firstIdx != null) {
            selected.add(firstIdx)
        }
        if (lastIdx != null && (firstIdx == null || lastIdx == firstIdx || centerX(lastIdx) - centerX(firstIdx) >= minSpacingPx)) {
            selected.add(lastIdx)
        }

        var lastKeptX = if (firstIdx != null) centerX(firstIdx) else Float.NEGATIVE_INFINITY
        val lastAnchorX = if (lastIdx != null && selected.contains(lastIdx)) centerX(lastIdx) else Float.POSITIVE_INFINITY

        for (idx in sortedCandidates) {
            if (idx == firstIdx || idx == lastIdx) continue
            val x = centerX(idx)
            val farFromPrev = x - lastKeptX >= minSpacingPx
            val farFromLast = lastAnchorX - x >= minSpacingPx
            if (farFromPrev && farFromLast) {
                selected.add(idx)
                lastKeptX = x
            }
        }

        return selected
    }

    private fun aggregateExpensesByDate(
        transactions: List<TransactionEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        cutoffMillis: Long,
        zoneId: ZoneId
    ): Map<LocalDate, Long> {
        val startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        val totals = HashMap<LocalDate, Long>()

        for (tx in transactions) {
            if (
                tx.type == TransactionType.EXPENSE &&
                tx.date <= cutoffMillis &&
                tx.date in startMillis..endMillis
            ) {
                val txDate = Instant.ofEpochMilli(tx.date).atZone(zoneId).toLocalDate()
                if (!txDate.isBefore(startDate) && !txDate.isAfter(endDate)) {
                    totals[txDate] = (totals[txDate] ?: 0L) + tx.amount
                }
            }
        }
        return totals
    }
}

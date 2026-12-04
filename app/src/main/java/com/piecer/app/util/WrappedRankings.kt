package com.piecer.app.util

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.TransactionEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class TopCategoryRank(
    val rank: Int,
    val categoryId: Long,
    val categoryName: String,
    val iconKey: String,
    val colorKey: String,
    val amount: Long,
    val percent: Int,
    val ratio: Float
)

data class DayOfWeekExpense(
    val dayOfWeek: DayOfWeek,
    val shortLabel: String,
    val fullName: String,
    val totalExpense: Long,
    val dayCountInPeriod: Int,
    val averageExpense: Long,
    val isPeak: Boolean
)

data class HeatmapDay(
    val date: LocalDate,
    val txCount: Int,
    val intensity: Float
)

data class LargestExpenseInfo(
    val amount: Long,
    val categoryName: String,
    val iconKey: String,
    val colorKey: String,
    val note: String,
    val dateMillis: Long
)

object WrappedRankings {

    private val orderedDaysOfWeek = listOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY
    )

    fun topCategories(
        expenses: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        totalExpense: Long,
        limit: Int = 5,
        uncategorizedLabel: String = "Tanpa kategori"
    ): List<TopCategoryRank> {
        if (expenses.isEmpty() || totalExpense <= 0L || limit <= 0) return emptyList()

        val totalsByCat = HashMap<Long, Long>()
        for (tx in expenses) {
            if (tx.amount <= 0L) continue
            val catId = tx.categoryId ?: -1L
            totalsByCat[catId] = (totalsByCat[catId] ?: 0L) + tx.amount
        }
        if (totalsByCat.isEmpty()) return emptyList()

        val sorted = totalsByCat.entries
            .sortedWith(compareByDescending<Map.Entry<Long, Long>> { it.value }.thenBy { it.key })
            .take(limit)

        return sorted.mapIndexed { index, (catId, amount) ->
            val category = if (catId == -1L) null else categories[catId]
            val pct = ((amount * 100L) / totalExpense).toInt().coerceIn(0, 100)
            val ratio = (amount.toDouble() / totalExpense.toDouble()).toFloat().coerceIn(0f, 1f)
            TopCategoryRank(
                rank = index + 1,
                categoryId = catId,
                categoryName = category?.name ?: uncategorizedLabel,
                iconKey = category?.iconKey ?: "category",
                colorKey = category?.colorKey ?: "stone",
                amount = amount,
                percent = pct,
                ratio = ratio
            )
        }
    }

    fun dayOfWeekAverages(
        expenses: List<TransactionEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DayOfWeekExpense> {
        val totals = LongArray(7)
        for (tx in expenses) {
            if (tx.amount <= 0L) continue
            val dow = Instant.ofEpochMilli(tx.date).atZone(zoneId).toLocalDate().dayOfWeek
            totals[dow.value - 1] += tx.amount
        }

        val counts = IntArray(7)
        if (!endDate.isBefore(startDate)) {
            var cursor = startDate
            while (!cursor.isAfter(endDate)) {
                counts[cursor.dayOfWeek.value - 1] += 1
                cursor = cursor.plusDays(1)
            }
        }

        val averages = LongArray(7)
        var maxAvg = 0L
        for (i in 0 until 7) {
            val avg = if (counts[i] > 0) totals[i] / counts[i] else 0L
            averages[i] = avg
            if (avg > maxAvg) maxAvg = avg
        }

        var peakAssigned = false
        return orderedDaysOfWeek.mapIndexed { idx, dow ->
            val avg = averages[idx]
            val isPeak = maxAvg > 0L && avg == maxAvg && !peakAssigned
            if (isPeak) peakAssigned = true
            DayOfWeekExpense(
                dayOfWeek = dow,
                shortLabel = shortDayName(dow),
                fullName = fullDayName(dow),
                totalExpense = totals[idx],
                dayCountInPeriod = counts[idx],
                averageExpense = avg,
                isPeak = isPeak
            )
        }
    }

    fun heatmapDays(
        transactions: List<TransactionEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<HeatmapDay> {
        if (endDate.isBefore(startDate)) return emptyList()

        val countsByDate = HashMap<LocalDate, Int>()
        for (tx in transactions) {
            val date = Instant.ofEpochMilli(tx.date).atZone(zoneId).toLocalDate()
            if (!date.isBefore(startDate) && !date.isAfter(endDate)) {
                countsByDate[date] = (countsByDate[date] ?: 0) + 1
            }
        }

        val maxCount = countsByDate.values.maxOrNull() ?: 0
        val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1
        val result = ArrayList<HeatmapDay>(totalDays.coerceAtLeast(0))
        var cursor = startDate
        while (!cursor.isAfter(endDate)) {
            val count = countsByDate[cursor] ?: 0
            val intensity = if (maxCount > 0 && count > 0) {
                (count.toFloat() / maxCount.toFloat()).coerceIn(0.25f, 1f)
            } else {
                0f
            }
            result.add(HeatmapDay(date = cursor, txCount = count, intensity = intensity))
            cursor = cursor.plusDays(1)
        }
        return result
    }

    fun savingsRatioPercent(totalIncome: Long, totalExpense: Long): Int {
        if (totalIncome <= 0L) return 0
        return (((totalIncome - totalExpense) * 100L) / totalIncome).toInt().coerceIn(-999, 100)
    }

    fun longestStreak(
        transactions: List<TransactionEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        if (transactions.isEmpty()) return 0
        val epochDays = transactions
            .map { Instant.ofEpochMilli(it.date).atZone(zoneId).toLocalDate().toEpochDay() }
            .distinct()
            .sorted()

        var longest = 1
        var current = 1
        for (i in 1 until epochDays.size) {
            if (epochDays[i] == epochDays[i - 1] + 1L) {
                current++
                if (current > longest) longest = current
            } else {
                current = 1
            }
        }
        return longest
    }

    fun recordingDaysCount(
        transactions: List<TransactionEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        if (transactions.isEmpty()) return 0
        return transactions
            .map { Instant.ofEpochMilli(it.date).atZone(zoneId).toLocalDate().toEpochDay() }
            .distinct()
            .size
    }

    fun largestExpense(
        expenses: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        uncategorizedLabel: String = "Tanpa kategori"
    ): LargestExpenseInfo? {
        val top = expenses
            .filter { it.amount > 0L }
            .maxWithOrNull(compareBy<TransactionEntity> { it.amount }.thenBy { it.date })
            ?: return null
        val cat = top.categoryId?.let { categories[it] }
        return LargestExpenseInfo(
            amount = top.amount,
            categoryName = cat?.name ?: uncategorizedLabel,
            iconKey = cat?.iconKey ?: "category",
            colorKey = cat?.colorKey ?: "stone",
            note = top.note.trim(),
            dateMillis = top.date
        )
    }

    private fun shortDayName(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.MONDAY -> "Sen"
        DayOfWeek.TUESDAY -> "Sel"
        DayOfWeek.WEDNESDAY -> "Rab"
        DayOfWeek.THURSDAY -> "Kam"
        DayOfWeek.FRIDAY -> "Jum"
        DayOfWeek.SATURDAY -> "Sab"
        DayOfWeek.SUNDAY -> "Min"
    }

    private fun fullDayName(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.MONDAY -> "Senin"
        DayOfWeek.TUESDAY -> "Selasa"
        DayOfWeek.WEDNESDAY -> "Rabu"
        DayOfWeek.THURSDAY -> "Kamis"
        DayOfWeek.FRIDAY -> "Jumat"
        DayOfWeek.SATURDAY -> "Sabtu"
        DayOfWeek.SUNDAY -> "Minggu"
    }
}

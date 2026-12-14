package com.piecer.app.util

import com.piecer.app.data.local.entity.BudgetEntity
import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.ui.components.formatRupiah
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs

enum class InsightType {
    CATEGORY_CHANGE,
    TOP_SPEND_DAY,
    END_CYCLE_PREDICTION,
    BUDGET_ALERT,
    STREAK,
    TOP_CATEGORY,
    SAVINGS_RATE,
    WEEKEND_VS_WEEKDAY,
    NO_SPEND_DAYS,
    BIGGEST_TRANSACTION,
    SPENDING_PACE,
    SMALL_TRANSACTIONS_IMPACT,
    ACTIVE_TIME_OF_DAY
}

data class HomeInsight(
    val type: InsightType,
    val title: String,
    val message: String
)

object InsightEngine {

    fun generateInsights(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        budgets: List<BudgetEntity>,
        currentBalance: Long,
        cycleStartDay: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        maxInsights: Int = 3
    ): List<HomeInsight> {
        val effectiveTxs = DateUtils.effectiveTransactions(transactions, nowMillis, zoneId)
        if (effectiveTxs.isEmpty()) return emptyList()

        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val currentPeriod = FinancialCycleHelper.currentPeriod(nowMillis, cycleStartDay, zoneId)
        val previousPeriod = FinancialCycleHelper.periodForOffset(nowMillis, cycleStartDay, offset = -1, zoneId)
        val categoryMap = categories.associateBy { it.id }

        val txDates = effectiveTxs.map {
            Instant.ofEpochMilli(it.date).atZone(zoneId).toLocalDate()
        }
        val earliestDate = txDates.minOrNull() ?: today
        val dataSpanDays = ChronoUnit.DAYS.between(earliestDate, today).toInt() + 1
        val hasEnoughData = dataSpanDays >= 7

        val insights = ArrayList<HomeInsight>()

        // (d) Anggaran hampir habis (>= 80%) - aman ditampilkan kapan saja
        budgetAlertInsight(effectiveTxs, budgets, categoryMap, currentPeriod)?.let {
            insights.add(it)
        }

        // (e) Streak hari berturut-turut mencatat - aman ditampilkan kapan saja (>= 2 hari)
        streakInsight(txDates.toSet(), today)?.let {
            insights.add(it)
        }

        if (hasEnoughData) {
            // (a) Kategori yang naik/turun paling besar dibanding siklus sebelumnya
            categoryChangeInsight(effectiveTxs, categoryMap, currentPeriod, previousPeriod)?.let {
                insights.add(it)
            }

            // (b) Hari dalam seminggu paling boros
            topSpendDayInsight(effectiveTxs, currentPeriod, zoneId)?.let {
                insights.add(it)
            }

            // (c) Prediksi saldo akhir siklus
            endCyclePredictionInsight(
                effectiveTxs = effectiveTxs,
                currentBalance = currentBalance,
                currentPeriod = currentPeriod,
                today = today
            )?.let {
                insights.add(it)
            }

            // (f) Kategori pengeluaran terbesar siklus ini
            topCategoryInsight(effectiveTxs, categoryMap, currentPeriod)?.let {
                insights.add(it)
            }

            // (g) Rasio tabungan siklus ini
            savingsRateInsight(effectiveTxs, currentPeriod)?.let {
                insights.add(it)
            }

            // (h) Perbandingan belanja akhir pekan vs hari kerja
            weekendVsWeekdayInsight(effectiveTxs, currentPeriod, zoneId)?.let {
                insights.add(it)
            }

            // (i) Hari tanpa pengeluaran
            noSpendDaysInsight(effectiveTxs, currentPeriod, today, zoneId)?.let {
                insights.add(it)
            }

            // (j) Transaksi pengeluaran terbesar siklus ini
            biggestTransactionInsight(effectiveTxs, categoryMap, currentPeriod)?.let {
                insights.add(it)
            }

            // (k) Laju pengeluaran dibanding siklus lalu
            spendingPaceInsight(effectiveTxs, currentPeriod, previousPeriod, today, zoneId)?.let {
                insights.add(it)
            }

            // (l) Dampak transaksi kecil (jajan <= 25rb)
            smallTransactionsImpactInsight(effectiveTxs, currentPeriod)?.let {
                insights.add(it)
            }

            // (m) Waktu paling aktif berbelanja
            activeTimeOfDayInsight(effectiveTxs, currentPeriod, zoneId)?.let {
                insights.add(it)
            }
        }

        return insights.take(maxInsights)
    }

    internal fun categoryChangeInsight(
        effectiveTxs: List<TransactionEntity>,
        categoryMap: Map<Long, CategoryEntity>,
        currentPeriod: CyclePeriod,
        previousPeriod: CyclePeriod
    ): HomeInsight? {
        val currentByCat = HashMap<Long, Long>()
        val prevByCat = HashMap<Long, Long>()

        for (tx in effectiveTxs) {
            if (tx.type != TransactionType.EXPENSE || tx.categoryId == null) continue
            when (tx.date) {
                in currentPeriod.startMillis..currentPeriod.endMillis -> {
                    currentByCat[tx.categoryId] = (currentByCat[tx.categoryId] ?: 0L) + tx.amount
                }
                in previousPeriod.startMillis..previousPeriod.endMillis -> {
                    prevByCat[tx.categoryId] = (prevByCat[tx.categoryId] ?: 0L) + tx.amount
                }
            }
        }

        if (prevByCat.isEmpty() || currentByCat.isEmpty()) return null

        var bestCatId: Long? = null
        var bestDiffAbs = 0L
        var bestChangePercent = 0

        for ((catId, prevAmount) in prevByCat) {
            if (prevAmount <= 0L) continue
            val currAmount = currentByCat[catId] ?: 0L
            val diff = currAmount - prevAmount
            val pct = ((diff * 100L) / prevAmount).toInt()
            if (abs(pct) >= 10 && abs(diff) > bestDiffAbs) {
                bestDiffAbs = abs(diff)
                bestCatId = catId
                bestChangePercent = pct
            }
        }

        val catName = bestCatId?.let { categoryMap[it]?.name } ?: return null
        val message = if (bestChangePercent > 0) {
            "Pengeluaran $catName naik ${bestChangePercent}% dibanding siklus sebelumnya."
        } else {
            "Pengeluaran $catName turun ${abs(bestChangePercent)}% dibanding siklus sebelumnya."
        }
        return HomeInsight(
            type = InsightType.CATEGORY_CHANGE,
            title = "Perubahan Kategori",
            message = message
        )
    }

    internal fun topSpendDayInsight(
        effectiveTxs: List<TransactionEntity>,
        currentPeriod: CyclePeriod,
        zoneId: ZoneId
    ): HomeInsight? {
        val totalsByDow = HashMap<DayOfWeek, Long>()
        for (tx in effectiveTxs) {
            if (tx.type == TransactionType.EXPENSE && tx.date in currentPeriod.startMillis..currentPeriod.endMillis) {
                val dow = Instant.ofEpochMilli(tx.date).atZone(zoneId).dayOfWeek
                totalsByDow[dow] = (totalsByDow[dow] ?: 0L) + tx.amount
            }
        }
        val top = totalsByDow.maxByOrNull { it.value } ?: return null
        if (top.value <= 0L) return null

        val dayName = when (top.key) {
            DayOfWeek.MONDAY -> "Senin"
            DayOfWeek.TUESDAY -> "Selasa"
            DayOfWeek.WEDNESDAY -> "Rabu"
            DayOfWeek.THURSDAY -> "Kamis"
            DayOfWeek.FRIDAY -> "Jumat"
            DayOfWeek.SATURDAY -> "Sabtu"
            DayOfWeek.SUNDAY -> "Minggu"
        }
        return HomeInsight(
            type = InsightType.TOP_SPEND_DAY,
            title = "Pola Mingguan",
            message = "Hari dengan pengeluaran paling tinggi di siklus ini: $dayName (${formatRupiah(top.value)})."
        )
    }

    internal fun endCyclePredictionInsight(
        effectiveTxs: List<TransactionEntity>,
        currentBalance: Long,
        currentPeriod: CyclePeriod,
        today: LocalDate
    ): HomeInsight? {
        val cycleExpense = effectiveTxs
            .filter { it.type == TransactionType.EXPENSE && it.date in currentPeriod.startMillis..currentPeriod.endMillis }
            .sumOf { it.amount }

        val elapsedDays = (ChronoUnit.DAYS.between(currentPeriod.startDate, today).toInt() + 1)
            .coerceAtLeast(1)
        if (elapsedDays < 3 || cycleExpense <= 0L) return null

        val avgDailyExpense = cycleExpense / elapsedDays.toLong()
        val predictedEndBalance = currentBalance - (avgDailyExpense * currentPeriod.remainingDays.toLong())

        return HomeInsight(
            type = InsightType.END_CYCLE_PREDICTION,
            title = "Perkiraan Akhir Siklus",
            message = "Rata-rata keluar ${formatRupiah(avgDailyExpense)}/hari. Perkiraan saldo akhir siklus sekitar ${formatRupiah(predictedEndBalance)}."
        )
    }

    internal fun budgetAlertInsight(
        effectiveTxs: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        categoryMap: Map<Long, CategoryEntity>,
        currentPeriod: CyclePeriod
    ): HomeInsight? {
        if (budgets.isEmpty()) return null
        val spentByCat = effectiveTxs
            .filter {
                it.type == TransactionType.EXPENSE &&
                    it.categoryId != null &&
                    it.date in currentPeriod.startMillis..currentPeriod.endMillis
            }
            .groupBy { it.categoryId!! }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val critical = budgets
            .mapNotNull { b ->
                val catName = categoryMap[b.categoryId]?.name ?: return@mapNotNull null
                val progress = BudgetCalculator.calculate(spentByCat[b.categoryId] ?: 0L, b.limitAmount)
                catName to progress
            }
            .filter { it.second.percentageInt >= 80 }
            .maxByOrNull { it.second.percentageInt }
            ?: return null

        val (catName, progress) = critical
        val message = if (progress.percentageInt >= 100) {
            "Anggaran $catName sudah mencapai ${progress.percentageInt}% di siklus ini."
        } else {
            "Anggaran $catName sudah terpakai ${progress.percentageInt}% di siklus ini."
        }
        return HomeInsight(
            type = InsightType.BUDGET_ALERT,
            title = "Info Anggaran",
            message = message
        )
    }

    internal fun streakInsight(
        txDates: Set<LocalDate>,
        today: LocalDate
    ): HomeInsight? {
        if (txDates.isEmpty()) return null
        var cursor = if (today in txDates) today else today.minusDays(1)
        if (cursor !in txDates) return null

        var streak = 0
        while (cursor in txDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        if (streak < 2) return null

        return HomeInsight(
            type = InsightType.STREAK,
            title = "Catatan Rutin",
            message = "Kamu sudah mencatat transaksi $streak hari berturut-turut."
        )
    }

    internal fun topCategoryInsight(
        effectiveTxs: List<TransactionEntity>,
        categoryMap: Map<Long, CategoryEntity>,
        currentPeriod: CyclePeriod
    ): HomeInsight? {
        val expenses = effectiveTxs.filter {
            it.type == TransactionType.EXPENSE &&
                it.categoryId != null &&
                it.date in currentPeriod.startMillis..currentPeriod.endMillis
        }
        val totalExpense = expenses.sumOf { it.amount }
        if (totalExpense <= 0L) return null

        val topEntry = expenses
            .groupBy { it.categoryId!! }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .maxByOrNull { it.value }
            ?: return null

        val catName = categoryMap[topEntry.key]?.name ?: return null
        val pct = ((topEntry.value * 100L) / totalExpense).toInt().coerceIn(1, 100)
        return HomeInsight(
            type = InsightType.TOP_CATEGORY,
            title = "Kategori Terbesar",
            message = "Pengeluaran terbesarmu siklus ini ada di $catName (${formatRupiah(topEntry.value)}, $pct% dari total keluar)."
        )
    }

    internal fun savingsRateInsight(
        effectiveTxs: List<TransactionEntity>,
        currentPeriod: CyclePeriod
    ): HomeInsight? {
        var income = 0L
        var expense = 0L
        for (tx in effectiveTxs) {
            if (tx.date !in currentPeriod.startMillis..currentPeriod.endMillis) continue
            when (tx.type) {
                TransactionType.INCOME -> income += tx.amount
                TransactionType.EXPENSE -> expense += tx.amount
                TransactionType.TRANSFER -> Unit
            }
        }
        if (income <= 0L || expense <= 0L) return null

        val diff = income - expense
        return if (diff >= 0L) {
            val rate = ((diff * 100L) / income).toInt()
            HomeInsight(
                type = InsightType.SAVINGS_RATE,
                title = "Rasio Tabungan",
                message = "Kamu menyisihkan $rate% pemasukan siklus ini (${formatRupiah(diff)})."
            )
        } else {
            HomeInsight(
                type = InsightType.SAVINGS_RATE,
                title = "Rasio Tabungan",
                message = "Pengeluaran siklus ini melebihi pemasukan sebesar ${formatRupiah(abs(diff))}."
            )
        }
    }

    internal fun weekendVsWeekdayInsight(
        effectiveTxs: List<TransactionEntity>,
        currentPeriod: CyclePeriod,
        zoneId: ZoneId
    ): HomeInsight? {
        val weekendDaily = HashMap<LocalDate, Long>()
        val weekdayDaily = HashMap<LocalDate, Long>()

        for (tx in effectiveTxs) {
            if (tx.type != TransactionType.EXPENSE || tx.date !in currentPeriod.startMillis..currentPeriod.endMillis) continue
            val localDate = Instant.ofEpochMilli(tx.date).atZone(zoneId).toLocalDate()
            val isWeekend = localDate.dayOfWeek == DayOfWeek.SATURDAY || localDate.dayOfWeek == DayOfWeek.SUNDAY
            if (isWeekend) {
                weekendDaily[localDate] = (weekendDaily[localDate] ?: 0L) + tx.amount
            } else {
                weekdayDaily[localDate] = (weekdayDaily[localDate] ?: 0L) + tx.amount
            }
        }
        if (weekendDaily.isEmpty() || weekdayDaily.isEmpty()) return null

        val avgWeekend = weekendDaily.values.sum() / weekendDaily.size
        val avgWeekday = weekdayDaily.values.sum() / weekdayDaily.size
        if (avgWeekday <= 0L || avgWeekend <= 0L) return null

        val diffPct = (((avgWeekend - avgWeekday) * 100L) / avgWeekday).toInt()
        if (abs(diffPct) < 10) return null

        val message = if (diffPct > 0) {
            "Rata-rata belanja akhir pekan ${diffPct}% lebih tinggi daripada hari kerja."
        } else {
            "Rata-rata belanja akhir pekan ${abs(diffPct)}% lebih hemat daripada hari kerja."
        }
        return HomeInsight(
            type = InsightType.WEEKEND_VS_WEEKDAY,
            title = "Akhir Pekan vs Hari Kerja",
            message = message
        )
    }

    internal fun noSpendDaysInsight(
        effectiveTxs: List<TransactionEntity>,
        currentPeriod: CyclePeriod,
        today: LocalDate,
        zoneId: ZoneId
    ): HomeInsight? {
        val endDate = if (today.isBefore(currentPeriod.endDate)) today else currentPeriod.endDate
        val totalDays = (ChronoUnit.DAYS.between(currentPeriod.startDate, endDate).toInt() + 1)
        if (totalDays < 4) return null

        val spendDates = effectiveTxs
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE && it.date in currentPeriod.startMillis..currentPeriod.endMillis }
            .map { Instant.ofEpochMilli(it.date).atZone(zoneId).toLocalDate() }
            .filter { !it.isAfter(endDate) }
            .toSet()

        val noSpendDays = (totalDays - spendDates.size).coerceAtLeast(0)
        if (noSpendDays < 2) return null

        return HomeInsight(
            type = InsightType.NO_SPEND_DAYS,
            title = "Hari Tanpa Jajan",
            message = "Ada $noSpendDays hari tanpa pengeluaran sama sekali di siklus ini. Pertahankan!"
        )
    }

    internal fun biggestTransactionInsight(
        effectiveTxs: List<TransactionEntity>,
        categoryMap: Map<Long, CategoryEntity>,
        currentPeriod: CyclePeriod
    ): HomeInsight? {
        val expenses = effectiveTxs.filter {
            it.type == TransactionType.EXPENSE && it.date in currentPeriod.startMillis..currentPeriod.endMillis
        }
        if (expenses.size < 3) return null

        val biggest = expenses.maxByOrNull { it.amount } ?: return null
        if (biggest.amount <= 0L) return null

        val label = biggest.note.trim().ifBlank {
            biggest.categoryId?.let { categoryMap[it]?.name } ?: "Transaksi"
        }
        return HomeInsight(
            type = InsightType.BIGGEST_TRANSACTION,
            title = "Transaksi Terbesar",
            message = "Pengeluaran terbesar siklus ini: $label sebesar ${formatRupiah(biggest.amount)}."
        )
    }

    internal fun spendingPaceInsight(
        effectiveTxs: List<TransactionEntity>,
        currentPeriod: CyclePeriod,
        previousPeriod: CyclePeriod,
        today: LocalDate,
        zoneId: ZoneId
    ): HomeInsight? {
        val elapsedDays = (ChronoUnit.DAYS.between(currentPeriod.startDate, today).toInt() + 1)
            .coerceAtLeast(1)
        if (elapsedDays < 3) return null

        val currentSpent = effectiveTxs
            .filter { it.type == TransactionType.EXPENSE && it.date in currentPeriod.startMillis..currentPeriod.endMillis }
            .sumOf { it.amount }
        if (currentSpent <= 0L) return null

        val prevCutoffDate = previousPeriod.startDate.plusDays((elapsedDays - 1).toLong())
        val prevSpentSameWindow = effectiveTxs
            .filter {
                if (it.type != TransactionType.EXPENSE || it.date !in previousPeriod.startMillis..previousPeriod.endMillis) {
                    false
                } else {
                    val txDate = Instant.ofEpochMilli(it.date).atZone(zoneId).toLocalDate()
                    !txDate.isAfter(prevCutoffDate)
                }
            }
            .sumOf { it.amount }

        if (prevSpentSameWindow <= 0L) return null

        val diffPct = (((currentSpent - prevSpentSameWindow) * 100L) / prevSpentSameWindow).toInt()
        if (abs(diffPct) < 10) return null

        val message = if (diffPct > 0) {
            "Hingga hari ke-$elapsedDays, pengeluaranmu ${diffPct}% lebih tinggi dibanding siklus lalu."
        } else {
            "Hingga hari ke-$elapsedDays, pengeluaranmu ${abs(diffPct)}% lebih hemat dibanding siklus lalu."
        }
        return HomeInsight(
            type = InsightType.SPENDING_PACE,
            title = "Laju Pengeluaran",
            message = message
        )
    }

    internal fun smallTransactionsImpactInsight(
        effectiveTxs: List<TransactionEntity>,
        currentPeriod: CyclePeriod
    ): HomeInsight? {
        val smallTxs = effectiveTxs.filter {
            it.type == TransactionType.EXPENSE &&
                it.amount in 1L..25_000L &&
                it.date in currentPeriod.startMillis..currentPeriod.endMillis
        }
        if (smallTxs.size < 5) return null

        val total = smallTxs.sumOf { it.amount }
        return HomeInsight(
            type = InsightType.SMALL_TRANSACTIONS_IMPACT,
            title = "Jajan Kecil",
            message = "${smallTxs.size} transaksi kecil (≤ Rp25 rb) terkumpul jadi ${formatRupiah(total)} di siklus ini."
        )
    }

    internal fun activeTimeOfDayInsight(
        effectiveTxs: List<TransactionEntity>,
        currentPeriod: CyclePeriod,
        zoneId: ZoneId
    ): HomeInsight? {
        val expenses = effectiveTxs.filter {
            it.type == TransactionType.EXPENSE && it.date in currentPeriod.startMillis..currentPeriod.endMillis
        }
        if (expenses.size < 4) return null

        val buckets = HashMap<String, Long>()
        for (tx in expenses) {
            val hour = Instant.ofEpochMilli(tx.date).atZone(zoneId).hour
            val bucket = when (hour) {
                in 5..10 -> "pagi"
                in 11..14 -> "siang"
                in 15..18 -> "sore"
                else -> "malam"
            }
            buckets[bucket] = (buckets[bucket] ?: 0L) + tx.amount
        }
        val topBucket = buckets.maxByOrNull { it.value } ?: return null
        if (topBucket.value <= 0L) return null

        return HomeInsight(
            type = InsightType.ACTIVE_TIME_OF_DAY,
            title = "Waktu Paling Aktif",
            message = "Pengeluaranmu paling banyak terjadi di waktu ${topBucket.key} (${formatRupiah(topBucket.value)})."
        )
    }
}

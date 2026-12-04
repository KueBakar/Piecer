package com.piecer.app.util

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import java.time.ZoneId

data class DonutSlice(
    val categoryId: Long,
    val categoryName: String,
    val totalAmount: Long,
    val percentageInt: Int,
    val isLessThanOnePercent: Boolean,
    val ratio: Float,
    val startAngle: Float,
    val sweepAngle: Float,
    val isOther: Boolean = false
)

data class DonutChartData(
    val slices: List<DonutSlice>,
    val totalExpense: Long,
    val gapDegrees: Float
)

/**
 * Pure calculation for the category expense donut chart:
 * - Excludes transfers and scheduled (future) transactions.
 * - Merges slices < 2% into "Lainnya" and caps at 6 slices (top 5 + "Lainnya").
 * - Uses Largest Remainder Method so integer percentages always sum to 100.
 * - Computes clockwise angles starting from 12 o'clock (-90f) totaling exactly 360 degrees.
 */
object DonutCalculator {

    const val OTHER_CATEGORY_ID = -2L
    const val MAX_TOP_SLICES = 5
    const val MIN_SLICE_PERCENT_THRESHOLD = 2L
    const val DEFAULT_GAP_DEGREES = 2f

    private data class RawCategoryBucket(
        val categoryId: Long,
        val categoryName: String,
        val totalAmount: Long,
        val isOther: Boolean
    )

    fun calculate(
        transactions: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        startMillis: Long,
        endMillis: Long,
        uncategorizedLabel: String = "Tanpa kategori",
        otherLabel: String = "Lainnya",
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        gapDegrees: Float = DEFAULT_GAP_DEGREES
    ): DonutChartData {
        val cutoff = DateUtils.endOfTodayMillis(nowMillis, zoneId)
        val totalsByCategory = HashMap<Long, Long>()
        var grandTotal = 0L

        for (tx in transactions) {
            if (
                tx.type == TransactionType.EXPENSE &&
                tx.amount > 0L &&
                tx.date <= cutoff &&
                tx.date in startMillis..endMillis
            ) {
                val catId = tx.categoryId ?: -1L
                totalsByCategory[catId] = (totalsByCategory[catId] ?: 0L) + tx.amount
                grandTotal += tx.amount
            }
        }

        if (grandTotal <= 0L || totalsByCategory.isEmpty()) {
            return DonutChartData(
                slices = emptyList(),
                totalExpense = 0L,
                gapDegrees = 0f
            )
        }

        val sortedEntries = totalsByCategory.entries.sortedWith(
            compareByDescending<Map.Entry<Long, Long>> { it.value }
                .thenBy { it.key }
        )

        val buckets = groupIntoBuckets(
            sortedEntries = sortedEntries,
            categories = categories,
            grandTotal = grandTotal,
            uncategorizedLabel = uncategorizedLabel,
            otherLabel = otherLabel
        )

        val percentages = largestRemainderPercentages(
            amounts = buckets.map { it.totalAmount },
            grandTotal = grandTotal
        )

        val effectiveGap = if (buckets.size > 1) gapDegrees.coerceAtLeast(0f) else 0f
        val totalGap = effectiveGap * buckets.size
        val availableSweep = (360f - totalGap).coerceAtLeast(0f)

        var currentAngle = -90f
        var accumulatedSweep = 0f

        val slices = buckets.mapIndexed { index, bucket ->
            val ratio = (bucket.totalAmount.toDouble() / grandTotal.toDouble()).toFloat()
            val sweep = if (index == buckets.lastIndex) {
                (availableSweep - accumulatedSweep).coerceAtLeast(0f)
            } else {
                ((bucket.totalAmount.toDouble() / grandTotal.toDouble()) * availableSweep).toFloat()
            }
            val startAngle = currentAngle
            currentAngle += sweep + effectiveGap
            accumulatedSweep += sweep

            val pct = percentages[index]
            DonutSlice(
                categoryId = bucket.categoryId,
                categoryName = bucket.categoryName,
                totalAmount = bucket.totalAmount,
                percentageInt = pct,
                isLessThanOnePercent = bucket.totalAmount > 0L && pct == 0,
                ratio = ratio,
                startAngle = startAngle,
                sweepAngle = sweep,
                isOther = bucket.isOther
            )
        }

        return DonutChartData(
            slices = slices,
            totalExpense = grandTotal,
            gapDegrees = effectiveGap
        )
    }

    private fun groupIntoBuckets(
        sortedEntries: List<Map.Entry<Long, Long>>,
        categories: Map<Long, CategoryEntity>,
        grandTotal: Long,
        uncategorizedLabel: String,
        otherLabel: String
    ): List<RawCategoryBucket> {
        val topBuckets = ArrayList<RawCategoryBucket>(MAX_TOP_SLICES)
        var otherAmount = 0L

        for ((catId, amount) in sortedEntries) {
            val isBelowThreshold = amount * 100L < grandTotal * MIN_SLICE_PERCENT_THRESHOLD
            if (!isBelowThreshold && topBuckets.size < MAX_TOP_SLICES) {
                val name = if (catId == -1L) {
                    uncategorizedLabel
                } else {
                    categories[catId]?.name ?: uncategorizedLabel
                }
                topBuckets.add(
                    RawCategoryBucket(
                        categoryId = catId,
                        categoryName = name,
                        totalAmount = amount,
                        isOther = false
                    )
                )
            } else {
                otherAmount += amount
            }
        }

        if (otherAmount > 0L) {
            topBuckets.add(
                RawCategoryBucket(
                    categoryId = OTHER_CATEGORY_ID,
                    categoryName = otherLabel,
                    totalAmount = otherAmount,
                    isOther = true
                )
            )
        }

        return topBuckets
    }

    /**
     * Largest Remainder (Hamilton) method so integer percentages always sum to 100.
     */
    fun largestRemainderPercentages(
        amounts: List<Long>,
        grandTotal: Long
    ): List<Int> {
        if (amounts.isEmpty() || grandTotal <= 0L) return emptyList()

        val floors = IntArray(amounts.size)
        val remainders = DoubleArray(amounts.size)
        var floorSum = 0

        for (i in amounts.indices) {
            val exact = (amounts[i].toDouble() * 100.0) / grandTotal.toDouble()
            val fl = exact.toInt()
            floors[i] = fl
            remainders[i] = exact - fl
            floorSum += fl
        }

        val deficit = 100 - floorSum
        if (deficit > 0) {
            val order = amounts.indices.sortedWith(
                compareByDescending<Int> { remainders[it] }
                    .thenByDescending { amounts[it] }
                    .thenBy { it }
            )
            for (k in 0 until minOf(deficit, order.size)) {
                floors[order[k]] += 1
            }
        }

        return floors.toList()
    }
}

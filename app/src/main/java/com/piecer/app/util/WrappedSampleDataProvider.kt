package com.piecer.app.util

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.CategoryType
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WrappedSamplePayload(
    val year: Int,
    val monthZeroBased: Int,
    val periodLabel: String,
    val summary: WrappedSummary
)

/**
 * Penyedia data contoh dalam memori untuk pratinjau Rekap PIECER.
 * Tidak menulis ke database Room dan tidak berada di dalam blok flag diagnostik.
 */
object WrappedSampleDataProvider {

    fun buildSamplePayload(
        nowMillis: Long = System.currentTimeMillis(),
        cycleStartDay: Int = 1,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): WrappedSamplePayload {
        val currentCycle = FinancialCycleHelper.currentPeriod(nowMillis, cycleStartDay, zoneId)
        val startDate = currentCycle.startDate
        val anchorDate = startDate.plusDays(14)
        val year = anchorDate.year
        val monthZeroBased = anchorDate.monthValue - 1
        val periodLabel = anchorDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("id", "ID")))

        val categories = listOf(
            CategoryEntity(id = 1L, name = "Makanan & Minuman", type = CategoryType.EXPENSE, iconKey = "restaurant", colorKey = "coral", isDefault = true),
            CategoryEntity(id = 2L, name = "Transportasi", type = CategoryType.EXPENSE, iconKey = "directions_car", colorKey = "amber", isDefault = true),
            CategoryEntity(id = 3L, name = "Belanja", type = CategoryType.EXPENSE, iconKey = "shopping_bag", colorKey = "mint", isDefault = true),
            CategoryEntity(id = 4L, name = "Tagihan", type = CategoryType.EXPENSE, iconKey = "receipt_long", colorKey = "stone", isDefault = true),
            CategoryEntity(id = 5L, name = "Hiburan", type = CategoryType.EXPENSE, iconKey = "movie", colorKey = "graphite", isDefault = true),
            CategoryEntity(id = 6L, name = "Gaji", type = CategoryType.INCOME, iconKey = "payments", colorKey = "mint", isDefault = true)
        )

        fun dayMillis(date: LocalDate, hour: Int = 12): Long =
            date.atTime(hour, 0).atZone(zoneId).toInstant().toEpochMilli()

        val prevStart = startDate.minusMonths(1)
        val transactions = buildList {
            var id = 1L
            // Periode sebelumnya untuk perbandingan naik/turun
            add(TransactionEntity(id = id++, type = TransactionType.EXPENSE, amount = 4_200_000L, categoryId = 1L, walletId = 1L, date = dayMillis(prevStart.plusDays(4)), note = "Belanja bulanan lalu", createdAt = 0L))

            // Pemasukan periode ini
            add(TransactionEntity(id = id++, type = TransactionType.INCOME, amount = 7_500_000L, categoryId = 6L, walletId = 1L, date = dayMillis(startDate.plusDays(1), 9), note = "Gaji bulanan", createdAt = 0L))

            // Pengeluaran tersebar untuk heatmap, streak, top 5, dan hari paling boros
            val sampleExpenses = listOf(
                Triple(0L, 1L, 85_000L to "Kopi dan sarapan"),
                Triple(1L, 1L, 145_000L to "Makan siang tim"),
                Triple(2L, 2L, 120_000L to "Isi bensin"),
                Triple(3L, 3L, 420_000L to "Kebutuhan rumah"),
                Triple(4L, 4L, 650_000L to "Listrik & internet"),
                Triple(5L, 1L, 290_000L to "Makan malam akhir pekan"),
                Triple(5L, 5L, 180_000L to "Nonton bioskop"),
                Triple(6L, 3L, 1_150_000L to "Sepatu lari baru"),
                Triple(8L, 1L, 95_000L to "Makan siang"),
                Triple(10L, 2L, 210_000L to "Ojek & parkir"),
                Triple(12L, 1L, 175_000L to "Belanja sayur"),
                Triple(13L, 5L, 320_000L to "Konser akustik")
            )
            for ((offsetDays, catId, amountNote) in sampleExpenses) {
                val txDate = startDate.plusDays(offsetDays)
                if (!txDate.isAfter(currentCycle.endDate)) {
                    add(
                        TransactionEntity(
                            id = id++,
                            type = TransactionType.EXPENSE,
                            amount = amountNote.first,
                            categoryId = catId,
                            walletId = 1L,
                            date = dayMillis(txDate, 14),
                            note = amountNote.second,
                            createdAt = 0L
                        )
                    )
                }
            }
        }

        val effectiveNow = maxOf(nowMillis, dayMillis(startDate.plusDays(15), 20))
        val summary = WrappedCalculator.calculate(
            transactions = transactions,
            categories = categories,
            mode = WrappedPeriodMode.MONTH,
            year = year,
            monthZeroBased = monthZeroBased,
            cycleStartDay = cycleStartDay,
            nowMillis = effectiveNow,
            periodLabel = periodLabel,
            zoneId = zoneId
        )

        return WrappedSamplePayload(
            year = year,
            monthZeroBased = monthZeroBased,
            periodLabel = periodLabel,
            summary = summary
        )
    }
}

package com.piecer.app.util

import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class DateBucketsTest {

    private val jakarta = ZoneId.of("Asia/Jakarta")
    private val makassar = ZoneId.of("Asia/Makassar")

    private fun txAt(dateTime: LocalDateTime, zone: ZoneId, amount: Long, id: Long = 1L): TransactionEntity {
        val millis = dateTime.atZone(zone).toInstant().toEpochMilli()
        return TransactionEntity(
            id = id,
            amount = amount,
            type = TransactionType.EXPENSE,
            categoryId = 1L,
            walletId = 1L,
            date = millis,
            createdAt = millis
        )
    }

    @Test
    fun `day boundaries respect Asia Jakarta and Asia Makassar midnight without off-by-one`() {
        // 2026-11-15 23:30 UTC == 2026-11-16 06:30 WIB (Jakarta) == 2026-11-16 07:30 WITA (Makassar)
        // 2026-11-15 16:30 UTC == 2026-11-15 23:30 WIB (Jakarta) == 2026-11-16 00:30 WITA (Makassar)
        val utcInstant = LocalDateTime.of(2026, 11, 15, 16, 30)
            .atZone(ZoneId.of("UTC"))
            .toInstant()
            .toEpochMilli()

        val tx = TransactionEntity(
            id = 1L, amount = 50_000L, type = TransactionType.EXPENSE,
            categoryId = 1L, walletId = 1L, date = utcInstant, createdAt = utcInstant
        )

        val nowJakarta = LocalDateTime.of(2026, 11, 16, 12, 0).atZone(jakarta).toInstant().toEpochMilli()
        val jakartaBuckets = DateBuckets.last7DaysBuckets(listOf(tx), nowJakarta, jakarta)
        // In Jakarta, utcInstant is Nov 15 (yesterday -> index 5)
        assertEquals(50_000L, jakartaBuckets[5].totalExpense)
        assertEquals(0L, jakartaBuckets[6].totalExpense)

        val nowMakassar = LocalDateTime.of(2026, 11, 16, 12, 0).atZone(makassar).toInstant().toEpochMilli()
        val makassarBuckets = DateBuckets.last7DaysBuckets(listOf(tx), nowMakassar, makassar)
        // In Makassar, utcInstant is Nov 16 (today -> index 6)
        assertEquals(0L, makassarBuckets[5].totalExpense)
        assertEquals(50_000L, makassarBuckets[6].totalExpense)
    }

    @Test
    fun `month start and end boundaries include 00_00 and 23_59_59_999`() {
        val now = LocalDateTime.of(2026, 11, 30, 23, 59).atZone(jakarta).toInstant().toEpochMilli()
        val txs = listOf(
            txAt(LocalDateTime.of(2026, 11, 1, 0, 0, 0), jakarta, 10_000L, 1L),
            txAt(LocalDateTime.of(2026, 11, 30, 23, 59, 59), jakarta, 20_000L, 2L)
        )

        val buckets = DateBuckets.monthCycleBuckets(
            transactions = txs,
            startDate = LocalDate.of(2026, 11, 1),
            endDate = LocalDate.of(2026, 11, 30),
            nowMillis = now,
            zoneId = jakarta
        )

        assertEquals(30, buckets.size)
        assertEquals(10_000L, buckets.first().totalExpense)
        assertEquals(20_000L, buckets.last().totalExpense)
    }

    @Test
    fun `cycle day 25 spans across months and year boundary`() {
        val now = LocalDateTime.of(2027, 1, 10, 12, 0).atZone(jakarta).toInstant().toEpochMilli()
        val period = FinancialCycleHelper.currentPeriod(now, cycleStartDay = 25, zoneId = jakarta)

        assertEquals(LocalDate.of(2026, 12, 25), period.startDate)
        assertEquals(LocalDate.of(2027, 1, 24), period.endDate)

        val txs = listOf(
            txAt(LocalDateTime.of(2026, 12, 25, 9, 0), jakarta, 100_000L, 1L),
            txAt(LocalDateTime.of(2027, 1, 1, 9, 0), jakarta, 200_000L, 2L),
            // Future within cycle (Jan 15 > Jan 10) must be excluded and marked isFuture
            txAt(LocalDateTime.of(2027, 1, 15, 9, 0), jakarta, 999_000L, 3L)
        )

        val buckets = DateBuckets.monthCycleBuckets(
            transactions = txs,
            startDate = period.startDate,
            endDate = period.endDate,
            nowMillis = now,
            zoneId = jakarta
        )

        assertEquals(31, buckets.size)
        assertEquals("25", buckets.first().axisLabel)
        assertEquals(100_000L, buckets.first().totalExpense)
        assertEquals("24", buckets.last().axisLabel)
        assertTrue(buckets.last().isFuture)
        assertEquals(0L, buckets.last().totalExpense)

        val jan1Bucket = buckets.first { it.tooltipLabel.contains("1 Jan 2027") }
        assertEquals(200_000L, jan1Bucket.totalExpense)
        assertFalse(jan1Bucket.isFuture)

        val jan10Bucket = buckets.first { it.isToday }
        assertEquals("Min, 10 Jan 2027", jan10Bucket.tooltipLabel)
    }

    @Test
    fun `leap year February has 29 days and non-leap February has 28 days`() {
        val nowLeap = LocalDateTime.of(2024, 2, 29, 12, 0).atZone(jakarta).toInstant().toEpochMilli()
        val leapBuckets = DateBuckets.monthCycleBuckets(
            transactions = emptyList(),
            startDate = LocalDate.of(2024, 2, 1),
            endDate = LocalDate.of(2024, 2, 29),
            nowMillis = nowLeap,
            zoneId = jakarta
        )
        assertEquals(29, leapBuckets.size)
        assertEquals("29", leapBuckets.last().axisLabel)

        val nowNonLeap = LocalDateTime.of(2026, 2, 28, 12, 0).atZone(jakarta).toInstant().toEpochMilli()
        val nonLeapBuckets = DateBuckets.monthCycleBuckets(
            transactions = emptyList(),
            startDate = LocalDate.of(2026, 2, 1),
            endDate = LocalDate.of(2026, 2, 28),
            nowMillis = nowNonLeap,
            zoneId = jakarta
        )
        assertEquals(28, nonLeapBuckets.size)
        assertEquals("28", nonLeapBuckets.last().axisLabel)
    }

    @Test
    fun `axis label selection skips colliding labels for 28 30 and 31 days on narrow and wide widths`() {
        val now = LocalDateTime.of(2026, 12, 31, 12, 0).atZone(jakarta).toInstant().toEpochMilli()

        // 31 days, 320dp wide, 32dp minSpacing -> 30 (index 29) collides with 31 (index 30) and is skipped
        val buckets31 = DateBuckets.monthCycleBuckets(
            emptyList(), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), now, jakarta
        )
        val selected31 = DateBuckets.selectMonthAxisLabelIndices(
            buckets = buckets31,
            slotWidthPx = 320f / 31f,
            minSpacingPx = 32f
        )
        val labels31 = selected31.sorted().map { buckets31[it].axisLabel }
        assertEquals(listOf("1", "5", "10", "15", "20", "25", "31"), labels31)

        // 30 days, 320dp wide, 32dp minSpacing -> 1, 5, 10, 15, 20, 25, 30
        val buckets30 = DateBuckets.monthCycleBuckets(
            emptyList(), LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), now, jakarta
        )
        val selected30 = DateBuckets.selectMonthAxisLabelIndices(
            buckets = buckets30,
            slotWidthPx = 320f / 30f,
            minSpacingPx = 32f
        )
        val labels30 = selected30.sorted().map { buckets30[it].axisLabel }
        assertEquals(listOf("1", "5", "10", "15", "20", "25", "30"), labels30)

        // 28 days, narrow (224dp -> slot 8dp): 25 is 3*8=24dp from 28 (< 32dp), so 25 is skipped
        val buckets28 = DateBuckets.monthCycleBuckets(
            emptyList(), LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28), now, jakarta
        )
        val selected28Narrow = DateBuckets.selectMonthAxisLabelIndices(
            buckets = buckets28,
            slotWidthPx = 224f / 28f,
            minSpacingPx = 32f
        )
        val labels28Narrow = selected28Narrow.sorted().map { buckets28[it].axisLabel }
        assertEquals(listOf("1", "5", "10", "15", "20", "28"), labels28Narrow)

        // 28 days, wide (364dp -> slot 13dp): 25 is 3*13=39dp from 28 (>= 32dp), so 25 is kept
        val selected28Wide = DateBuckets.selectMonthAxisLabelIndices(
            buckets = buckets28,
            slotWidthPx = 364f / 28f,
            minSpacingPx = 32f
        )
        val labels28Wide = selected28Wide.sorted().map { buckets28[it].axisLabel }
        assertEquals(listOf("1", "5", "10", "15", "20", "25", "28"), labels28Wide)
    }

    @Test
    fun `Indonesian day and month names are independent of device locale`() {
        val thursday = LocalDate.of(2026, 11, 26)
        assertEquals("Kam 26", DateBuckets.formatDayDate(thursday))
        assertEquals("Kam, 26 Nov 2026", DateBuckets.formatFullDate(thursday))
        assertEquals("Mei", DateBuckets.monthNameId(5))
        assertEquals("Agu", DateBuckets.monthNameId(8))
        assertEquals("Okt", DateBuckets.monthNameId(10))
        assertEquals("Des", DateBuckets.monthNameId(12))
    }
}

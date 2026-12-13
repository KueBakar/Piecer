package com.piecer.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderScheduleCalculatorTest {

    @Test
    fun nextDailyTriggerMillis_handlesSameDayAndNextDayRollover() {
        val zone = ZoneId.of("Asia/Jakarta")
        val morning = ZonedDateTime.of(2026, 5, 10, 9, 30, 0, 0, zone)
        val sameDayExpected = ZonedDateTime.of(2026, 5, 10, 20, 0, 0, 0, zone)
        assertEquals(
            sameDayExpected.toInstant().toEpochMilli(),
            ReminderScheduleCalculator.nextDailyTriggerMillis(
                hour = 20,
                minute = 0,
                nowMillis = morning.toInstant().toEpochMilli(),
                zoneId = zone
            )
        )

        // Rantai penjadwalan: tepat pada jam pemicu harus menjadwalkan hari berikutnya
        val atTrigger = ZonedDateTime.of(2026, 5, 10, 20, 0, 0, 0, zone)
        val nextDayExpected = ZonedDateTime.of(2026, 5, 11, 20, 0, 0, 0, zone)
        assertEquals(
            nextDayExpected.toInstant().toEpochMilli(),
            ReminderScheduleCalculator.nextDailyTriggerMillis(
                hour = 20,
                minute = 0,
                nowMillis = atTrigger.toInstant().toEpochMilli(),
                zoneId = zone
            )
        )
    }

    @Test
    fun nextDailyTriggerMillis_handlesMonthEndAndLeapYear() {
        val zone = ZoneId.of("Asia/Jakarta")
        val jan31Late = ZonedDateTime.of(2026, 1, 31, 21, 0, 0, 0, zone)
        val feb1Expected = ZonedDateTime.of(2026, 2, 1, 20, 0, 0, 0, zone)
        assertEquals(
            feb1Expected.toInstant().toEpochMilli(),
            ReminderScheduleCalculator.nextDailyTriggerMillis(
                hour = 20,
                minute = 0,
                nowMillis = jan31Late.toInstant().toEpochMilli(),
                zoneId = zone
            )
        )

        val feb28LeapLate = ZonedDateTime.of(2024, 2, 28, 22, 0, 0, 0, zone)
        val feb29Expected = ZonedDateTime.of(2024, 2, 29, 8, 0, 0, 0, zone)
        assertEquals(
            feb29Expected.toInstant().toEpochMilli(),
            ReminderScheduleCalculator.nextRecurringCheckTriggerMillis(
                nowMillis = feb28LeapLate.toInstant().toEpochMilli(),
                zoneId = zone
            )
        )
    }

    @Test
    fun nextDailyTriggerMillis_respectsTimezone() {
        val wita = ZoneId.of("Asia/Makassar")
        val wib = ZoneId.of("Asia/Jakarta")
        val instant = ZonedDateTime.of(2026, 6, 15, 19, 30, 0, 0, wib).toInstant()

        // 19:30 WIB = 20:30 WITA -> untuk jam 20:00, WIB masih hari ini, WITA sudah besok
        val nextWib = ReminderScheduleCalculator.nextDailyTriggerMillis(20, 0, instant.toEpochMilli(), wib)
        val nextWita = ReminderScheduleCalculator.nextDailyTriggerMillis(20, 0, instant.toEpochMilli(), wita)

        assertEquals(15, java.time.Instant.ofEpochMilli(nextWib).atZone(wib).dayOfMonth)
        assertEquals(16, java.time.Instant.ofEpochMilli(nextWita).atZone(wita).dayOfMonth)
    }

    @Test
    fun nextMidnightWidgetTriggerMillis_schedulesNextDay000005() {
        val zone = ZoneId.of("Asia/Jakarta")
        val dec31 = ZonedDateTime.of(2026, 12, 31, 23, 59, 50, 0, zone)
        val jan1Expected = ZonedDateTime.of(2027, 1, 1, 0, 0, 5, 0, zone)
        assertEquals(
            jan1Expected.toInstant().toEpochMilli(),
            ReminderScheduleCalculator.nextMidnightWidgetTriggerMillis(
                nowMillis = dec31.toInstant().toEpochMilli(),
                zoneId = zone
            )
        )
    }

    @Test
    fun nextDebtReminderTriggerMillis_returnsFutureOnly() {
        val zone = ZoneId.of("Asia/Jakarta")
        val dueMillis = ZonedDateTime.of(2026, 7, 10, 0, 0, 0, 0, zone).toInstant().toEpochMilli()
        val nowBeforeH1 = ZonedDateTime.of(2026, 7, 8, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val nowAfterH1 = ZonedDateTime.of(2026, 7, 9, 10, 0, 0, 0, zone).toInstant().toEpochMilli()

        val h1Trigger = ReminderScheduleCalculator.nextDebtReminderTriggerMillis(dueMillis, 1L, nowBeforeH1, zone)
        assertEquals(
            ZonedDateTime.of(2026, 7, 9, 9, 0, 0, 0, zone).toInstant().toEpochMilli(),
            h1Trigger
        )
        assertNull(ReminderScheduleCalculator.nextDebtReminderTriggerMillis(dueMillis, 1L, nowAfterH1, zone))
    }

    @Test
    fun shouldRestoreAlarms_matchesSupportedBroadcastActionsOnly() {
        assertTrue(ReminderScheduleCalculator.shouldRestoreAlarms("android.intent.action.BOOT_COMPLETED"))
        assertTrue(ReminderScheduleCalculator.shouldRestoreAlarms("android.intent.action.MY_PACKAGE_REPLACED"))
        assertTrue(ReminderScheduleCalculator.shouldRestoreAlarms("android.intent.action.TIME_SET"))
        assertTrue(ReminderScheduleCalculator.shouldRestoreAlarms("android.intent.action.TIMEZONE_CHANGED"))
        assertFalse(ReminderScheduleCalculator.shouldRestoreAlarms("android.intent.action.AIRPLANE_MODE"))
        assertFalse(ReminderScheduleCalculator.shouldRestoreAlarms(null))
    }

    @Test
    fun nextReminderTriggerMillis_respectsSelectedDaysAndMultipleSlots() {
        val zone = ZoneId.of("Asia/Jakarta")
        // 2026-05-08 is Friday (dayOfWeek = 5). Enable Mon(1) and Wed(3) only.
        val fridayMorning = ZonedDateTime.of(2026, 5, 8, 9, 0, 0, 0, zone)
        val config = ReminderConfig(
            enabled = true,
            slots = listOf(
                ReminderTimeSlot(id = 0, hour = 12, minute = 30, enabled = true),
                ReminderTimeSlot(id = 1, hour = 19, minute = 0, enabled = false),
                ReminderTimeSlot(id = 2, hour = 20, minute = 0, enabled = true)
            ),
            daysOfWeek = setOf(1, 3),
            quietHoursEnabled = false
        )

        val trigger = ReminderScheduleCalculator.nextReminderTriggerMillis(
            config = config,
            nowMillis = fridayMorning.toInstant().toEpochMilli(),
            zoneId = zone
        )
        // Next Monday is 2026-05-11 at 12:30
        val expectedMonday = ZonedDateTime.of(2026, 5, 11, 12, 30, 0, 0, zone)
        assertEquals(expectedMonday.toInstant().toEpochMilli(), trigger)
    }

    @Test
    fun isInQuietHours_handlesMidnightCrossingAndSameDay() {
        // Crossing midnight: 22:00 - 06:00
        assertTrue(ReminderScheduleCalculator.isInQuietHours(java.time.LocalTime.of(22, 0), 22, 0, 6, 0))
        assertTrue(ReminderScheduleCalculator.isInQuietHours(java.time.LocalTime.of(23, 30), 22, 0, 6, 0))
        assertTrue(ReminderScheduleCalculator.isInQuietHours(java.time.LocalTime.of(2, 15), 22, 0, 6, 0))
        assertFalse(ReminderScheduleCalculator.isInQuietHours(java.time.LocalTime.of(6, 0), 22, 0, 6, 0))
        assertFalse(ReminderScheduleCalculator.isInQuietHours(java.time.LocalTime.of(12, 0), 22, 0, 6, 0))

        // Same-day: 13:00 - 15:00
        assertTrue(ReminderScheduleCalculator.isInQuietHours(java.time.LocalTime.of(14, 0), 13, 0, 15, 0))
        assertFalse(ReminderScheduleCalculator.isInQuietHours(java.time.LocalTime.of(15, 0), 13, 0, 15, 0))
    }

    @Test
    fun nextReminderTriggerMillis_skipsQuietHourSlotsAndRespectsTimezone() {
        val wib = ZoneId.of("Asia/Jakarta")
        val wita = ZoneId.of("Asia/Makassar")
        val nowWib = ZonedDateTime.of(2026, 6, 15, 19, 30, 0, 0, wib)

        val config = ReminderConfig(
            enabled = true,
            slots = listOf(
                ReminderTimeSlot(id = 0, hour = 23, minute = 0, enabled = true), // inside quiet 22..06 -> skipped
                ReminderTimeSlot(id = 1, hour = 20, minute = 0, enabled = true)
            ),
            daysOfWeek = ReminderConfig.ALL_DAYS_OF_WEEK,
            quietHoursEnabled = true,
            quietStartHour = 22,
            quietStartMinute = 0,
            quietEndHour = 6,
            quietEndMinute = 0
        )

        val nextWib = ReminderScheduleCalculator.nextReminderTriggerMillis(config, nowWib.toInstant().toEpochMilli(), wib)!!
        val nextWita = ReminderScheduleCalculator.nextReminderTriggerMillis(config, nowWib.toInstant().toEpochMilli(), wita)!!

        assertEquals(15, Instant.ofEpochMilli(nextWib).atZone(wib).dayOfMonth)
        assertEquals(20, Instant.ofEpochMilli(nextWib).atZone(wib).hour)
        // 19:30 WIB = 20:30 WITA -> 20:00 WITA is tomorrow (16th)
        assertEquals(16, Instant.ofEpochMilli(nextWita).atZone(wita).dayOfMonth)
    }

    @Test
    fun repeatChain_stopsAtMaxCountQuietHoursMidnightAndLoggedToday() {
        val zone = ZoneId.of("Asia/Jakarta")
        val afternoon = ZonedDateTime.of(2026, 5, 10, 18, 0, 0, 0, zone).toInstant().toEpochMilli()

        // Stops when already logged today or marked no-tx today
        assertFalse(
            ReminderScheduleCalculator.shouldFireReminder(
                hasTransactionToday = true,
                isNoTransactionToday = false,
                nowMillis = afternoon,
                quietHoursEnabled = true,
                quietStartHour = 22,
                quietStartMinute = 0,
                quietEndHour = 6,
                quietEndMinute = 0,
                zoneId = zone
            )
        )
        assertFalse(
            ReminderScheduleCalculator.shouldFireReminder(
                hasTransactionToday = false,
                isNoTransactionToday = true,
                nowMillis = afternoon,
                quietHoursEnabled = true,
                quietStartHour = 22,
                quietStartMinute = 0,
                quietEndHour = 6,
                quietEndMinute = 0,
                zoneId = zone
            )
        )

        // Schedules within limit & outside quiet hours
        val repeat1 = ReminderScheduleCalculator.nextRepeatTriggerMillis(
            nowMillis = afternoon,
            intervalMinutes = 60,
            currentRepeatCount = 0,
            maxRepeats = 2,
            quietHoursEnabled = true,
            quietStartHour = 22,
            quietStartMinute = 0,
            quietEndHour = 6,
            quietEndMinute = 0,
            zoneId = zone
        )
        assertEquals(afternoon + 60 * 60_000L, repeat1)

        // Stops at max count
        assertNull(
            ReminderScheduleCalculator.nextRepeatTriggerMillis(
                nowMillis = afternoon,
                intervalMinutes = 60,
                currentRepeatCount = 2,
                maxRepeats = 2,
                quietHoursEnabled = true,
                quietStartHour = 22,
                quietStartMinute = 0,
                quietEndHour = 6,
                quietEndMinute = 0,
                zoneId = zone
            )
        )

        // Stops when next repeat falls into quiet hours (21:30 + 60m = 22:30)
        val lateEvening = ZonedDateTime.of(2026, 5, 10, 21, 30, 0, 0, zone).toInstant().toEpochMilli()
        assertNull(
            ReminderScheduleCalculator.nextRepeatTriggerMillis(
                nowMillis = lateEvening,
                intervalMinutes = 60,
                currentRepeatCount = 0,
                maxRepeats = 3,
                quietHoursEnabled = true,
                quietStartHour = 22,
                quietStartMinute = 0,
                quietEndHour = 6,
                quietEndMinute = 0,
                zoneId = zone
            )
        )

        // Snooze 1 hour
        assertEquals(afternoon + 3_600_000L, ReminderScheduleCalculator.snoozeTriggerMillis(afternoon))
    }

    @Test
    fun migrateLegacy_preservesEnabledHourMinuteAndAllDays() {
        val migrated = ReminderScheduleCalculator.migrateLegacy(enabled = true, hour = 19, minute = 45)
        assertTrue(migrated.enabled)
        assertEquals(1, migrated.slots.size)
        assertEquals(19, migrated.slots.first().hour)
        assertEquals(45, migrated.slots.first().minute)
        assertTrue(migrated.slots.first().enabled)
        assertEquals(ReminderConfig.ALL_DAYS_OF_WEEK, migrated.daysOfWeek)
    }

    @Test
    fun templates_andStreakCalculation_workCorrectly() {
        assertEquals(1, ReminderScheduleCalculator.applyTemplate(ReminderTemplate.ONCE_20_00).size)
        assertEquals(3, ReminderScheduleCalculator.applyTemplate(ReminderTemplate.THREE_TIMES).size)
        val afterMeals = ReminderScheduleCalculator.applyTemplate(ReminderTemplate.AFTER_MEALS)
        assertEquals(listOf(12 to 30, 19 to 0), afterMeals.map { it.hour to it.minute })

        val today = java.time.LocalDate.of(2026, 5, 10)
        val txDates = setOf(today.minusDays(1), today.minusDays(2), today.minusDays(4))
        val noTxDates = setOf(today.minusDays(3))
        // 4 consecutive days (9, 8, 7, 6) preserved via noTxDates on May 7
        assertEquals(4, ReminderScheduleCalculator.calculateStreakDays(txDates, noTxDates, today))
    }

    @Test
    fun messagePicker_rotatesWithoutConsecutiveRepeatAndIncludesStreak() {
        val messages = (1..12).map { "Pesan $it" }
        var lastIndex = 3
        repeat(25) { step ->
            val picked = ReminderMessagePicker.pickMessage(
                messages = messages,
                lastIndex = lastIndex,
                streakDays = 6,
                streakPrefixTemplate = "Streak %d hari. Catat satu transaksi untuk menjaganya.",
                randomIndex = { bound -> step % bound }
            )
            assertTrue("Tidak boleh mengulang indeks berurutan", picked.index != lastIndex)
            assertTrue(picked.text.startsWith("Streak 6 hari. Catat satu transaksi untuk menjaganya."))
            lastIndex = picked.index
        }
    }
}

package com.piecer.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class ReminderTimeSlot(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true
)

enum class ReminderTemplate {
    ONCE_20_00,
    THREE_TIMES,
    AFTER_MEALS
}

data class ReminderConfig(
    val enabled: Boolean = false,
    val slots: List<ReminderTimeSlot> = listOf(ReminderTimeSlot(id = 0, hour = 20, minute = 0, enabled = true)),
    val daysOfWeek: Set<Int> = ALL_DAYS_OF_WEEK,
    val repeatEnabled: Boolean = false,
    val repeatIntervalMinutes: Int = 60,
    val repeatMaxCount: Int = 3,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Int = 22,
    val quietStartMinute: Int = 0,
    val quietEndHour: Int = 6,
    val quietEndMinute: Int = 0
) {
    companion object {
        val ALL_DAYS_OF_WEEK: Set<Int> = (1..7).toSet()
    }
}

object ReminderScheduleCalculator {

    const val MAX_SLOTS = 5
    const val TEST_REMINDER_DELAY_MILLIS = 60_000L
    const val SNOOZE_MINUTES = 60
    val ALLOWED_REPEAT_INTERVALS = setOf(30, 60, 120)

    private val RESTORE_ACTIONS = setOf(
        "android.intent.action.BOOT_COMPLETED",
        "android.intent.action.MY_PACKAGE_REPLACED",
        "android.intent.action.TIME_SET",
        "android.intent.action.TIMEZONE_CHANGED"
    )

    fun migrateLegacy(enabled: Boolean, hour: Int, minute: Int): ReminderConfig {
        return ReminderConfig(
            enabled = enabled,
            slots = listOf(
                ReminderTimeSlot(
                    id = 0,
                    hour = hour.coerceIn(0, 23),
                    minute = minute.coerceIn(0, 59),
                    enabled = true
                )
            ),
            daysOfWeek = ReminderConfig.ALL_DAYS_OF_WEEK
        )
    }

    fun applyTemplate(template: ReminderTemplate): List<ReminderTimeSlot> {
        return when (template) {
            ReminderTemplate.ONCE_20_00 -> listOf(
                ReminderTimeSlot(id = 0, hour = 20, minute = 0, enabled = true)
            )
            ReminderTemplate.THREE_TIMES -> listOf(
                ReminderTimeSlot(id = 0, hour = 8, minute = 0, enabled = true),
                ReminderTimeSlot(id = 1, hour = 13, minute = 0, enabled = true),
                ReminderTimeSlot(id = 2, hour = 20, minute = 0, enabled = true)
            )
            ReminderTemplate.AFTER_MEALS -> listOf(
                ReminderTimeSlot(id = 0, hour = 12, minute = 30, enabled = true),
                ReminderTimeSlot(id = 1, hour = 19, minute = 0, enabled = true)
            )
        }
    }

    fun isInQuietHours(
        time: LocalTime,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int
    ): Boolean {
        val startTotal = startHour.coerceIn(0, 23) * 60 + startMinute.coerceIn(0, 59)
        val endTotal = endHour.coerceIn(0, 23) * 60 + endMinute.coerceIn(0, 59)
        if (startTotal == endTotal) return false
        val currentTotal = time.hour * 60 + time.minute
        return if (startTotal < endTotal) {
            currentTotal in startTotal until endTotal
        } else {
            currentTotal >= startTotal || currentTotal < endTotal
        }
    }

    fun nextSlotTriggerMillis(
        slot: ReminderTimeSlot,
        daysOfWeek: Set<Int>,
        quietHoursEnabled: Boolean,
        quietStartHour: Int,
        quietStartMinute: Int,
        quietEndHour: Int,
        quietEndMinute: Int,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (!slot.enabled || daysOfWeek.isEmpty()) return null
        val slotTime = LocalTime.of(slot.hour.coerceIn(0, 23), slot.minute.coerceIn(0, 59))
        if (quietHoursEnabled && isInQuietHours(slotTime, quietStartHour, quietStartMinute, quietEndHour, quietEndMinute)) {
            return null
        }

        val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        val baseDate = now.toLocalDate()

        for (dayOffset in 0L..7L) {
            val candidateDate = baseDate.plusDays(dayOffset)
            if (candidateDate.dayOfWeek.value !in daysOfWeek) continue
            val candidate = candidateDate.atTime(slotTime).atZone(zoneId)
            if (candidate.isAfter(now)) {
                return candidate.toInstant().toEpochMilli()
            }
        }
        return null
    }

    fun allNextSlotTriggers(
        config: ReminderConfig,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<Pair<ReminderTimeSlot, Long>> {
        if (!config.enabled || config.daysOfWeek.isEmpty()) return emptyList()
        return config.slots
            .take(MAX_SLOTS)
            .mapNotNull { slot ->
                nextSlotTriggerMillis(
                    slot = slot,
                    daysOfWeek = config.daysOfWeek,
                    quietHoursEnabled = config.quietHoursEnabled,
                    quietStartHour = config.quietStartHour,
                    quietStartMinute = config.quietStartMinute,
                    quietEndHour = config.quietEndHour,
                    quietEndMinute = config.quietEndMinute,
                    nowMillis = nowMillis,
                    zoneId = zoneId
                )?.let { trigger -> slot to trigger }
            }
            .sortedBy { it.second }
    }

    fun nextReminderTriggerMillis(
        config: ReminderConfig,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        return allNextSlotTriggers(config, nowMillis, zoneId).firstOrNull()?.second
    }

    fun nextRepeatTriggerMillis(
        nowMillis: Long,
        intervalMinutes: Int,
        currentRepeatCount: Int,
        maxRepeats: Int,
        quietHoursEnabled: Boolean,
        quietStartHour: Int,
        quietStartMinute: Int,
        quietEndHour: Int,
        quietEndMinute: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        val safeMax = maxRepeats.coerceIn(1, 5)
        if (currentRepeatCount >= safeMax) return null
        val safeInterval = if (intervalMinutes in ALLOWED_REPEAT_INTERVALS) intervalMinutes else 60

        val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        val next = now.plusMinutes(safeInterval.toLong())
        if (next.toLocalDate() != now.toLocalDate()) return null
        if (quietHoursEnabled && isInQuietHours(next.toLocalTime(), quietStartHour, quietStartMinute, quietEndHour, quietEndMinute)) {
            return null
        }
        return next.toInstant().toEpochMilli()
    }

    fun snoozeTriggerMillis(
        nowMillis: Long,
        snoozeMinutes: Int = SNOOZE_MINUTES
    ): Long = nowMillis + snoozeMinutes.coerceAtLeast(1) * 60_000L

    fun shouldFireReminder(
        hasTransactionToday: Boolean,
        isNoTransactionToday: Boolean,
        nowMillis: Long,
        quietHoursEnabled: Boolean,
        quietStartHour: Int,
        quietStartMinute: Int,
        quietEndHour: Int,
        quietEndMinute: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (hasTransactionToday || isNoTransactionToday) return false
        if (quietHoursEnabled) {
            val nowTime = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalTime()
            if (isInQuietHours(nowTime, quietStartHour, quietStartMinute, quietEndHour, quietEndMinute)) {
                return false
            }
        }
        return true
    }

    fun calculateStreakDays(
        txDates: Set<LocalDate>,
        noTxDates: Set<LocalDate>,
        today: LocalDate
    ): Int {
        val recordedDates = txDates + noTxDates
        if (recordedDates.isEmpty()) return 0
        var cursor = if (today in recordedDates) today else today.minusDays(1)
        if (cursor !in recordedDates) return 0
        var streak = 0
        while (cursor in recordedDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun nextDailyTriggerMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        var nextTrigger = now
            .withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!nextTrigger.isAfter(now)) {
            nextTrigger = nextTrigger.plusDays(1)
        }
        return nextTrigger.toInstant().toEpochMilli()
    }

    fun nextRecurringCheckTriggerMillis(
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        checkHour: Int = 8,
        checkMinute: Int = 0
    ): Long = nextDailyTriggerMillis(
        hour = checkHour,
        minute = checkMinute,
        nowMillis = nowMillis,
        zoneId = zoneId
    )

    fun nextDebtReminderTriggerMillis(
        dueDateMillis: Long,
        daysBefore: Long,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        val dueLocal = Instant.ofEpochMilli(dueDateMillis).atZone(zoneId).toLocalDate()
        val triggerMillis = dueLocal
            .minusDays(daysBefore)
            .atTime(9, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        return triggerMillis.takeIf { it > nowMillis }
    }

    fun nextMidnightWidgetTriggerMillis(
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        return now.toLocalDate()
            .plusDays(1)
            .atTime(0, 0, 5)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun nextTestReminderTriggerMillis(
        nowMillis: Long,
        delayMillis: Long = TEST_REMINDER_DELAY_MILLIS
    ): Long = nowMillis + delayMillis

    fun shouldRestoreAlarms(action: String?): Boolean {
        return action != null && action in RESTORE_ACTIONS
    }
}

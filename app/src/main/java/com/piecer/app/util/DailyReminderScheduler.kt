package com.piecer.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun schedule(hour: Int, minute: Int) {
        schedule(ReminderScheduleCalculator.migrateLegacy(enabled = true, hour = hour, minute = minute))
    }

    fun schedule(config: ReminderConfig) {
        val triggerAtMillis = ReminderScheduleCalculator.nextReminderTriggerMillis(
            config = config,
            nowMillis = System.currentTimeMillis()
        )
        if (triggerAtMillis == null) {
            cancelMain()
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    fun scheduleRepeat(triggerAtMillis: Long, isSnooze: Boolean) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_REPEAT_REMINDER
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REPEAT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    fun scheduleTestReminder(): Long {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return ReminderScheduleCalculator.nextTestReminderTriggerMillis(System.currentTimeMillis())
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_TEST_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            TEST_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMillis = ReminderScheduleCalculator.nextTestReminderTriggerMillis(
            nowMillis = System.currentTimeMillis()
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
        return triggerAtMillis
    }

    fun cancelRepeat() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_REPEAT_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REPEAT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun cancelMain() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun cancel() {
        cancelMain()
        cancelRepeat()
    }

    companion object {
        const val ACTION_DAILY_REMINDER = "com.piecer.app.ACTION_DAILY_REMINDER"
        const val ACTION_REPEAT_REMINDER = "com.piecer.app.ACTION_REPEAT_REMINDER"
        const val ACTION_TEST_REMINDER = "com.piecer.app.ACTION_TEST_REMINDER"
        const val ACTION_SNOOZE_1H = "com.piecer.app.ACTION_SNOOZE_1H"
        const val ACTION_NO_TRANSACTION_TODAY = "com.piecer.app.ACTION_NO_TRANSACTION_TODAY"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_DISMISS_REMINDER_NOTIF_ID = "extra_dismiss_reminder_notif_id"
        private const val REQUEST_CODE = 4201
        private const val TEST_REQUEST_CODE = 4203
        private const val REPEAT_REQUEST_CODE = 4205
    }
}

package com.piecer.app.util

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.piecer.app.MainActivity
import com.piecer.app.R
import com.piecer.app.data.local.PiecerDatabase
import com.piecer.app.data.preferences.AppSettings
import com.piecer.app.data.preferences.SettingsRepository
import com.piecer.app.ui.navigation.PiecerRoutes
import com.piecer.app.widget.PiecerWidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@AndroidEntryPoint
class DailyReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var dailyReminderScheduler: DailyReminderScheduler

    @Inject
    lateinit var database: PiecerDatabase

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    DailyReminderScheduler.ACTION_DAILY_REMINDER -> {
                        val settings = settingsRepository.getSettings()
                        val config = settings.toReminderConfig()
                        if (config.enabled) {
                            // Jadwalkan slot berikutnya DULU sebelum memeriksa & menampilkan notifikasi
                            dailyReminderScheduler.schedule(config)
                            handleScheduledOrRepeat(
                                context = appContext,
                                settings = settings,
                                isSnooze = false,
                                isScheduledSlot = true
                            )
                        }
                    }

                    DailyReminderScheduler.ACTION_REPEAT_REMINDER -> {
                        val settings = settingsRepository.getSettings()
                        val isSnooze = intent.getBooleanExtra(DailyReminderScheduler.EXTRA_IS_SNOOZE, false)
                        if (settings.dailyReminderEnabled || isSnooze) {
                            handleScheduledOrRepeat(
                                context = appContext,
                                settings = settings,
                                isSnooze = isSnooze,
                                isScheduledSlot = false
                            )
                        }
                    }

                    DailyReminderScheduler.ACTION_TEST_REMINDER -> {
                        val settings = settingsRepository.getSettings()
                        val nowMillis = System.currentTimeMillis()
                        val body = pickFriendlyBody(appContext, settings, nowMillis)
                        showReminderNotification(
                            context = appContext,
                            body = body,
                            notificationId = TEST_NOTIFICATION_ID
                        )
                        settingsRepository.setLastReminderFiredAt(nowMillis)
                    }

                    DailyReminderScheduler.ACTION_SNOOZE_1H -> {
                        val notifId = intent.getIntExtra(
                            DailyReminderScheduler.EXTRA_NOTIFICATION_ID,
                            NOTIFICATION_ID
                        )
                        NotificationManagerCompat.from(appContext).cancel(notifId)
                        val snoozeAt = ReminderScheduleCalculator.snoozeTriggerMillis(System.currentTimeMillis())
                        dailyReminderScheduler.scheduleRepeat(snoozeAt, isSnooze = true)
                    }

                    DailyReminderScheduler.ACTION_NO_TRANSACTION_TODAY -> {
                        val notifId = intent.getIntExtra(
                            DailyReminderScheduler.EXTRA_NOTIFICATION_ID,
                            NOTIFICATION_ID
                        )
                        NotificationManagerCompat.from(appContext).cancel(notifId)
                        val todayIso = LocalDate.now().toString()
                        settingsRepository.markNoTransactionDate(todayIso)
                        dailyReminderScheduler.cancelRepeat()
                    }
                }
            } catch (_: Throwable) {
                // Jangan biarkan penerima melempar exception di latar belakang
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleScheduledOrRepeat(
        context: Context,
        settings: AppSettings,
        isSnooze: Boolean,
        isScheduledSlot: Boolean
    ) {
        val config = settings.toReminderConfig()
        val nowMillis = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val todayIso = today.toString()
        val todayStartMillis = today.atStartOfDay(zoneId).toInstant().toEpochMilli()

        val hasTxToday = database.transactionDao().hasTransactionInRange(todayStartMillis, nowMillis)
        val isNoTxToday = todayIso in settings.reminderNoTxDates

        val canFire = if (isSnooze) {
            !hasTxToday && !isNoTxToday
        } else {
            ReminderScheduleCalculator.shouldFireReminder(
                hasTransactionToday = hasTxToday,
                isNoTransactionToday = isNoTxToday,
                nowMillis = nowMillis,
                quietHoursEnabled = config.quietHoursEnabled,
                quietStartHour = config.quietStartHour,
                quietStartMinute = config.quietStartMinute,
                quietEndHour = config.quietEndHour,
                quietEndMinute = config.quietEndMinute,
                zoneId = zoneId
            )
        }

        if (!canFire) {
            if (hasTxToday || isNoTxToday) {
                dailyReminderScheduler.cancelRepeat()
                settingsRepository.setReminderRepeatState(todayIso, 0)
            }
            return
        }

        val body = pickFriendlyBody(context, settings, nowMillis)
        showReminderNotification(
            context = context,
            body = body,
            notificationId = NOTIFICATION_ID
        )
        settingsRepository.setLastReminderFiredAt(nowMillis)

        if (!isSnooze && config.repeatEnabled) {
            val currentCount = if (settings.reminderRepeatDate == todayIso) {
                if (isScheduledSlot) 0 else settings.reminderRepeatCountToday
            } else {
                0
            }
            val nextRepeatMillis = ReminderScheduleCalculator.nextRepeatTriggerMillis(
                nowMillis = nowMillis,
                intervalMinutes = config.repeatIntervalMinutes,
                currentRepeatCount = currentCount,
                maxRepeats = config.repeatMaxCount,
                quietHoursEnabled = config.quietHoursEnabled,
                quietStartHour = config.quietStartHour,
                quietStartMinute = config.quietStartMinute,
                quietEndHour = config.quietEndHour,
                quietEndMinute = config.quietEndMinute,
                zoneId = zoneId
            )
            if (nextRepeatMillis != null) {
                dailyReminderScheduler.scheduleRepeat(nextRepeatMillis, isSnooze = false)
                settingsRepository.setReminderRepeatState(todayIso, currentCount + 1)
            } else {
                settingsRepository.setReminderRepeatState(todayIso, currentCount)
            }
        }
    }

    private suspend fun pickFriendlyBody(
        context: Context,
        settings: AppSettings,
        nowMillis: Long
    ): String {
        val zoneId = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val txDates = database.transactionDao().getTransactionDatesUpTo(nowMillis)
            .map { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
            .toSet()
        val noTxDates = settings.reminderNoTxDates
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .toSet()
        val streakDays = ReminderScheduleCalculator.calculateStreakDays(
            txDates = txDates,
            noTxDates = noTxDates,
            today = today
        )
        val messages = context.resources.getStringArray(R.array.reminder_friendly_messages).toList()
        val streakTemplate = context.getString(R.string.reminder_streak_prefix)
        val selected = ReminderMessagePicker.pickMessage(
            messages = messages,
            lastIndex = settings.reminderLastMessageIndex,
            streakDays = streakDays,
            streakPrefixTemplate = streakTemplate
        )
        if (selected.index >= 0) {
            settingsRepository.setReminderLastMessageIndex(selected.index)
        }
        return selected.text.ifBlank { context.getString(R.string.reminder_notif_body) }
    }

    private fun showReminderNotification(
        context: Context,
        body: String,
        notificationId: Int
    ) {
        NotificationChannelHelper.ensureAllChannels(context)
        if (!NotificationChannelHelper.canPostNotification(context, NotificationChannelHelper.CHANNEL_DAILY_REMINDER)) {
            return
        }

        val addTxIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(PiecerWidgetUpdater.EXTRA_START_ROUTE, PiecerRoutes.ADD_TRANSACTION)
            putExtra(DailyReminderScheduler.EXTRA_DISMISS_REMINDER_NOTIF_ID, notificationId)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            CONTENT_REQUEST_CODE + notificationId,
            addTxIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = DailyReminderScheduler.ACTION_SNOOZE_1H
            putExtra(DailyReminderScheduler.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            SNOOZE_REQUEST_CODE + notificationId,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val noTxIntent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = DailyReminderScheduler.ACTION_NO_TRANSACTION_TODAY
            putExtra(DailyReminderScheduler.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val noTxPendingIntent = PendingIntent.getBroadcast(
            context,
            NO_TX_REQUEST_CODE + notificationId,
            noTxIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NotificationChannelHelper.CHANNEL_DAILY_REMINDER)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .addAction(0, context.getString(R.string.reminder_action_log_now), contentIntent)
            .addAction(0, context.getString(R.string.reminder_action_snooze_1h), snoozePendingIntent)
            .addAction(0, context.getString(R.string.reminder_action_no_tx_today), noTxPendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Izin notifikasi dicabut saat runtime
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 4202
        private const val TEST_NOTIFICATION_ID = 4204
        private const val CONTENT_REQUEST_CODE = 14202
        private const val SNOOZE_REQUEST_CODE = 15202
        private const val NO_TX_REQUEST_CODE = 16202
    }
}

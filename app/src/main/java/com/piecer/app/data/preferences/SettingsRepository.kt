package com.piecer.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.piecer.app.util.ReminderConfig
import com.piecer.app.util.ReminderScheduleCalculator
import com.piecer.app.util.ReminderTimeSlot
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ConfirmationScreenMode {
    COMPLETE,
    COMPACT,
    OFF
}

enum class ConfirmationAutoCloseDuration(val durationMs: Long?) {
    SECONDS_10(10_000L),
    SECONDS_30(30_000L),
    SECONDS_60(60_000L),
    NEVER(null)
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val cycleStartDay: Int = 1,
    val isBalanceHidden: Boolean = false,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 0,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val biometricEnabled: Boolean = false,
    val blockScreenshots: Boolean = false,
    val reduceMotion: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val failedPinAttempts: Int = 0,
    val pinLockoutUntilMillis: Long = 0L,
    val piecesEnabled: Boolean = false,
    val autoUpdateEnabled: Boolean = false,
    val updateConsentShown: Boolean = false,
    val updateWifiOnly: Boolean = false,
    val lastUpdateCheckMillis: Long = 0L,
    val lastUpdateCheckStatus: String = "",
    val lastReminderFiredAtMillis: Long = 0L,
    val quickEntryLearningEnabled: Boolean = true,
    val quickEntryCorrections: Map<String, String> = emptyMap(),
    val quickEntryWalletPrefs: Map<String, String> = emptyMap(),
    val quickEntryAmountPrefs: Map<String, Long> = emptyMap(),
    val lastUsedWalletId: Long? = null,
    val voiceEntryEnabled: Boolean = true,
    val voiceInfoShown: Boolean = false,
    val wrappedHideAmounts: Boolean = false,
    val dismissedWrappedBannerKeys: Set<String> = emptySet(),
    val homeSelectedWalletId: Long? = null,
    val confirmationScreenMode: ConfirmationScreenMode = ConfirmationScreenMode.COMPLETE,
    val confirmationAutoCloseDuration: ConfirmationAutoCloseDuration = ConfirmationAutoCloseDuration.SECONDS_30,
    val reminderSlots: List<ReminderTimeSlot> = listOf(ReminderTimeSlot(id = 0, hour = 20, minute = 0, enabled = true)),
    val reminderDaysOfWeek: Set<Int> = ReminderConfig.ALL_DAYS_OF_WEEK,
    val reminderRepeatEnabled: Boolean = false,
    val reminderRepeatIntervalMinutes: Int = 60,
    val reminderRepeatMaxCount: Int = 3,
    val reminderQuietHoursEnabled: Boolean = true,
    val reminderQuietStartHour: Int = 22,
    val reminderQuietStartMinute: Int = 0,
    val reminderQuietEndHour: Int = 6,
    val reminderQuietEndMinute: Int = 0,
    val reminderLastMessageIndex: Int = -1,
    val reminderRepeatDate: String = "",
    val reminderRepeatCountToday: Int = 0,
    val reminderNoTxDates: Set<String> = emptySet()
) {
    val isPinEnabled: Boolean get() = !pinHash.isNullOrBlank() && !pinSalt.isNullOrBlank()

    fun toReminderConfig(): ReminderConfig = ReminderConfig(
        enabled = dailyReminderEnabled,
        slots = reminderSlots,
        daysOfWeek = reminderDaysOfWeek,
        repeatEnabled = reminderRepeatEnabled,
        repeatIntervalMinutes = reminderRepeatIntervalMinutes,
        repeatMaxCount = reminderRepeatMaxCount,
        quietHoursEnabled = reminderQuietHoursEnabled,
        quietStartHour = reminderQuietStartHour,
        quietStartMinute = reminderQuietStartMinute,
        quietEndHour = reminderQuietEndHour,
        quietEndMinute = reminderQuietEndMinute
    )
}

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "piecer_settings"
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CYCLE_START_DAY = intPreferencesKey("cycle_start_day")
        val BALANCE_HIDDEN = booleanPreferencesKey("balance_hidden")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val FAILED_PIN_ATTEMPTS = intPreferencesKey("failed_pin_attempts")
        val PIN_LOCKOUT_UNTIL = longPreferencesKey("pin_lockout_until")
        val PIECES_ENABLED = booleanPreferencesKey("pieces_enabled")
        val AUTO_UPDATE_ENABLED = booleanPreferencesKey("auto_update_enabled")
        val UPDATE_CONSENT_SHOWN = booleanPreferencesKey("update_consent_shown")
        val UPDATE_WIFI_ONLY = booleanPreferencesKey("update_wifi_only")
        val LAST_UPDATE_CHECK_MILLIS = longPreferencesKey("last_update_check_millis")
        val LAST_UPDATE_CHECK_STATUS = stringPreferencesKey("last_update_check_status")
        val LAST_REMINDER_FIRED_AT_MILLIS = longPreferencesKey("last_reminder_fired_at_millis")
        val QUICK_ENTRY_LEARNING_ENABLED = booleanPreferencesKey("quick_entry_learning_enabled")
        val QUICK_ENTRY_CORRECTIONS = stringPreferencesKey("quick_entry_corrections")
        val QUICK_ENTRY_WALLET_PREFS = stringPreferencesKey("quick_entry_wallet_prefs")
        val QUICK_ENTRY_AMOUNT_PREFS = stringPreferencesKey("quick_entry_amount_prefs")
        val LAST_USED_WALLET_ID = longPreferencesKey("last_used_wallet_id")
        val VOICE_ENTRY_ENABLED = booleanPreferencesKey("voice_entry_enabled")
        val VOICE_INFO_SHOWN = booleanPreferencesKey("voice_info_shown")
        val WRAPPED_HIDE_AMOUNTS = booleanPreferencesKey("wrapped_hide_amounts")
        val DISMISSED_WRAPPED_BANNERS = stringSetPreferencesKey("dismissed_wrapped_banners")
        val HOME_SELECTED_WALLET_ID = longPreferencesKey("home_selected_wallet_id")
        val CONFIRMATION_SCREEN_MODE = stringPreferencesKey("confirmation_screen_mode")
        val CONFIRMATION_AUTO_CLOSE_DURATION = stringPreferencesKey("confirmation_auto_close_duration")
        val REMINDER_SLOTS_JSON = stringPreferencesKey("reminder_slots_json")
        val REMINDER_DAYS_OF_WEEK = stringSetPreferencesKey("reminder_days_of_week")
        val REMINDER_REPEAT_ENABLED = booleanPreferencesKey("reminder_repeat_enabled")
        val REMINDER_REPEAT_INTERVAL_MIN = intPreferencesKey("reminder_repeat_interval_min")
        val REMINDER_REPEAT_MAX_COUNT = intPreferencesKey("reminder_repeat_max_count")
        val REMINDER_QUIET_ENABLED = booleanPreferencesKey("reminder_quiet_enabled")
        val REMINDER_QUIET_START_HOUR = intPreferencesKey("reminder_quiet_start_hour")
        val REMINDER_QUIET_START_MIN = intPreferencesKey("reminder_quiet_start_min")
        val REMINDER_QUIET_END_HOUR = intPreferencesKey("reminder_quiet_end_hour")
        val REMINDER_QUIET_END_MIN = intPreferencesKey("reminder_quiet_end_min")
        val REMINDER_LAST_MSG_INDEX = intPreferencesKey("reminder_last_msg_index")
        val REMINDER_REPEAT_DATE = stringPreferencesKey("reminder_repeat_date")
        val REMINDER_REPEAT_COUNT_TODAY = intPreferencesKey("reminder_repeat_count_today")
        val REMINDER_NO_TX_DATES = stringSetPreferencesKey("reminder_no_tx_dates")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        val confirmStr = prefs[Keys.CONFIRMATION_SCREEN_MODE] ?: ConfirmationScreenMode.COMPLETE.name
        val confirmationScreenMode = runCatching {
            ConfirmationScreenMode.valueOf(confirmStr)
        }.getOrDefault(ConfirmationScreenMode.COMPLETE)
        val confirmDurationStr = prefs[Keys.CONFIRMATION_AUTO_CLOSE_DURATION] ?: ConfirmationAutoCloseDuration.SECONDS_30.name
        val confirmationAutoCloseDuration = runCatching {
            ConfirmationAutoCloseDuration.valueOf(confirmDurationStr)
        }.getOrDefault(ConfirmationAutoCloseDuration.SECONDS_30)
        val legacyHour = (prefs[Keys.DAILY_REMINDER_HOUR] ?: 20).coerceIn(0, 23)
        val legacyMinute = (prefs[Keys.DAILY_REMINDER_MINUTE] ?: 0).coerceIn(0, 59)
        val legacyEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: false
        val rawSlots = prefs[Keys.REMINDER_SLOTS_JSON]
        val migratedConfig = ReminderScheduleCalculator.migrateLegacy(
            enabled = legacyEnabled,
            hour = legacyHour,
            minute = legacyMinute
        )
        val decodedSlots = if (rawSlots != null) {
            decodeReminderSlots(rawSlots).ifEmpty { migratedConfig.slots }
        } else {
            migratedConfig.slots
        }
        val daysOfWeek = prefs[Keys.REMINDER_DAYS_OF_WEEK]
            ?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 1..7 }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: ReminderConfig.ALL_DAYS_OF_WEEK
        val repeatInterval = (prefs[Keys.REMINDER_REPEAT_INTERVAL_MIN] ?: 60).let {
            if (it in ReminderScheduleCalculator.ALLOWED_REPEAT_INTERVALS) it else 60
        }
        AppSettings(
            themeMode = themeMode,
            cycleStartDay = (prefs[Keys.CYCLE_START_DAY] ?: 1).coerceIn(1, 28),
            isBalanceHidden = prefs[Keys.BALANCE_HIDDEN] ?: false,
            dailyReminderEnabled = legacyEnabled,
            dailyReminderHour = legacyHour,
            dailyReminderMinute = legacyMinute,
            pinHash = prefs[Keys.PIN_HASH],
            pinSalt = prefs[Keys.PIN_SALT],
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            blockScreenshots = prefs[Keys.BLOCK_SCREENSHOTS] ?: false,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            failedPinAttempts = prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0,
            pinLockoutUntilMillis = prefs[Keys.PIN_LOCKOUT_UNTIL] ?: 0L,
            piecesEnabled = prefs[Keys.PIECES_ENABLED] ?: false,
            autoUpdateEnabled = prefs[Keys.AUTO_UPDATE_ENABLED] ?: false,
            updateConsentShown = prefs[Keys.UPDATE_CONSENT_SHOWN] ?: false,
            updateWifiOnly = prefs[Keys.UPDATE_WIFI_ONLY] ?: false,
            lastUpdateCheckMillis = prefs[Keys.LAST_UPDATE_CHECK_MILLIS] ?: 0L,
            lastUpdateCheckStatus = prefs[Keys.LAST_UPDATE_CHECK_STATUS] ?: "",
            lastReminderFiredAtMillis = prefs[Keys.LAST_REMINDER_FIRED_AT_MILLIS] ?: 0L,
            quickEntryLearningEnabled = prefs[Keys.QUICK_ENTRY_LEARNING_ENABLED] ?: true,
            quickEntryCorrections = decodeCorrections(prefs[Keys.QUICK_ENTRY_CORRECTIONS]),
            quickEntryWalletPrefs = decodeCorrections(prefs[Keys.QUICK_ENTRY_WALLET_PREFS]),
            quickEntryAmountPrefs = decodeAmountPrefs(prefs[Keys.QUICK_ENTRY_AMOUNT_PREFS]),
            lastUsedWalletId = prefs[Keys.LAST_USED_WALLET_ID],
            voiceEntryEnabled = prefs[Keys.VOICE_ENTRY_ENABLED] ?: true,
            voiceInfoShown = prefs[Keys.VOICE_INFO_SHOWN] ?: false,
            wrappedHideAmounts = prefs[Keys.WRAPPED_HIDE_AMOUNTS] ?: false,
            dismissedWrappedBannerKeys = prefs[Keys.DISMISSED_WRAPPED_BANNERS] ?: emptySet(),
            homeSelectedWalletId = prefs[Keys.HOME_SELECTED_WALLET_ID],
            confirmationScreenMode = confirmationScreenMode,
            confirmationAutoCloseDuration = confirmationAutoCloseDuration,
            reminderSlots = decodedSlots,
            reminderDaysOfWeek = daysOfWeek,
            reminderRepeatEnabled = prefs[Keys.REMINDER_REPEAT_ENABLED] ?: false,
            reminderRepeatIntervalMinutes = repeatInterval,
            reminderRepeatMaxCount = (prefs[Keys.REMINDER_REPEAT_MAX_COUNT] ?: 3).coerceIn(1, 5),
            reminderQuietHoursEnabled = prefs[Keys.REMINDER_QUIET_ENABLED] ?: true,
            reminderQuietStartHour = (prefs[Keys.REMINDER_QUIET_START_HOUR] ?: 22).coerceIn(0, 23),
            reminderQuietStartMinute = (prefs[Keys.REMINDER_QUIET_START_MIN] ?: 0).coerceIn(0, 59),
            reminderQuietEndHour = (prefs[Keys.REMINDER_QUIET_END_HOUR] ?: 6).coerceIn(0, 23),
            reminderQuietEndMinute = (prefs[Keys.REMINDER_QUIET_END_MIN] ?: 0).coerceIn(0, 59),
            reminderLastMessageIndex = prefs[Keys.REMINDER_LAST_MSG_INDEX] ?: -1,
            reminderRepeatDate = prefs[Keys.REMINDER_REPEAT_DATE] ?: "",
            reminderRepeatCountToday = (prefs[Keys.REMINDER_REPEAT_COUNT_TODAY] ?: 0).coerceAtLeast(0),
            reminderNoTxDates = prefs[Keys.REMINDER_NO_TX_DATES] ?: emptySet()
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setConfirmationScreenMode(mode: ConfirmationScreenMode) {
        context.settingsDataStore.edit { it[Keys.CONFIRMATION_SCREEN_MODE] = mode.name }
    }

    suspend fun setConfirmationAutoCloseDuration(duration: ConfirmationAutoCloseDuration) {
        context.settingsDataStore.edit { it[Keys.CONFIRMATION_AUTO_CLOSE_DURATION] = duration.name }
    }

    suspend fun setCycleStartDay(day: Int) {
        context.settingsDataStore.edit { it[Keys.CYCLE_START_DAY] = day.coerceIn(1, 28) }
    }

    suspend fun setBalanceHidden(hidden: Boolean) {
        context.settingsDataStore.edit { it[Keys.BALANCE_HIDDEN] = hidden }
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.settingsDataStore.edit {
            val safeHour = hour.coerceIn(0, 23)
            val safeMinute = minute.coerceIn(0, 59)
            it[Keys.DAILY_REMINDER_ENABLED] = enabled
            it[Keys.DAILY_REMINDER_HOUR] = safeHour
            it[Keys.DAILY_REMINDER_MINUTE] = safeMinute
            if (it[Keys.REMINDER_SLOTS_JSON] == null) {
                val migrated = ReminderScheduleCalculator.migrateLegacy(enabled, safeHour, safeMinute)
                it[Keys.REMINDER_SLOTS_JSON] = encodeReminderSlots(migrated.slots)
                it[Keys.REMINDER_DAYS_OF_WEEK] = migrated.daysOfWeek.map(Int::toString).toSet()
            }
        }
    }

    suspend fun migrateReminderIfNeeded() {
        context.settingsDataStore.edit { prefs ->
            if (prefs[Keys.REMINDER_SLOTS_JSON] == null) {
                val migrated = ReminderScheduleCalculator.migrateLegacy(
                    enabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: false,
                    hour = prefs[Keys.DAILY_REMINDER_HOUR] ?: 20,
                    minute = prefs[Keys.DAILY_REMINDER_MINUTE] ?: 0
                )
                prefs[Keys.REMINDER_SLOTS_JSON] = encodeReminderSlots(migrated.slots)
                if (prefs[Keys.REMINDER_DAYS_OF_WEEK] == null) {
                    prefs[Keys.REMINDER_DAYS_OF_WEEK] = migrated.daysOfWeek.map(Int::toString).toSet()
                }
            }
        }
    }

    suspend fun updateReminderConfig(config: ReminderConfig) {
        val safeSlots = config.slots
            .take(ReminderScheduleCalculator.MAX_SLOTS)
            .mapIndexed { idx, slot ->
                slot.copy(
                    id = idx,
                    hour = slot.hour.coerceIn(0, 23),
                    minute = slot.minute.coerceIn(0, 59)
                )
            }
        val firstSlot = safeSlots.firstOrNull()
        val safeDays = config.daysOfWeek.filter { it in 1..7 }.toSet()
        val safeInterval = if (config.repeatIntervalMinutes in ReminderScheduleCalculator.ALLOWED_REPEAT_INTERVALS) {
            config.repeatIntervalMinutes
        } else {
            60
        }
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DAILY_REMINDER_ENABLED] = config.enabled
            if (firstSlot != null) {
                prefs[Keys.DAILY_REMINDER_HOUR] = firstSlot.hour
                prefs[Keys.DAILY_REMINDER_MINUTE] = firstSlot.minute
            }
            prefs[Keys.REMINDER_SLOTS_JSON] = encodeReminderSlots(safeSlots)
            prefs[Keys.REMINDER_DAYS_OF_WEEK] = safeDays.map(Int::toString).toSet()
            prefs[Keys.REMINDER_REPEAT_ENABLED] = config.repeatEnabled
            prefs[Keys.REMINDER_REPEAT_INTERVAL_MIN] = safeInterval
            prefs[Keys.REMINDER_REPEAT_MAX_COUNT] = config.repeatMaxCount.coerceIn(1, 5)
            prefs[Keys.REMINDER_QUIET_ENABLED] = config.quietHoursEnabled
            prefs[Keys.REMINDER_QUIET_START_HOUR] = config.quietStartHour.coerceIn(0, 23)
            prefs[Keys.REMINDER_QUIET_START_MIN] = config.quietStartMinute.coerceIn(0, 59)
            prefs[Keys.REMINDER_QUIET_END_HOUR] = config.quietEndHour.coerceIn(0, 23)
            prefs[Keys.REMINDER_QUIET_END_MIN] = config.quietEndMinute.coerceIn(0, 59)
        }
    }

    suspend fun setReminderLastMessageIndex(index: Int) {
        context.settingsDataStore.edit { it[Keys.REMINDER_LAST_MSG_INDEX] = index }
    }

    suspend fun setReminderRepeatState(dateIso: String, count: Int) {
        context.settingsDataStore.edit {
            it[Keys.REMINDER_REPEAT_DATE] = dateIso
            it[Keys.REMINDER_REPEAT_COUNT_TODAY] = count.coerceAtLeast(0)
        }
    }

    suspend fun markNoTransactionDate(dateIso: String) {
        context.settingsDataStore.edit { prefs ->
            val current = (prefs[Keys.REMINDER_NO_TX_DATES] ?: emptySet()) + dateIso
            val trimmed = current.sortedDescending().take(90).toSet()
            prefs[Keys.REMINDER_NO_TX_DATES] = trimmed
            prefs[Keys.REMINDER_REPEAT_DATE] = dateIso
            prefs[Keys.REMINDER_REPEAT_COUNT_TODAY] = 0
        }
    }

    suspend fun setPin(hash: String, salt: String) {
        context.settingsDataStore.edit {
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_SALT] = salt
            it[Keys.FAILED_PIN_ATTEMPTS] = 0
            it[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun clearPin() {
        context.settingsDataStore.edit {
            it.remove(Keys.PIN_HASH)
            it.remove(Keys.PIN_SALT)
            it[Keys.BIOMETRIC_ENABLED] = false
            it[Keys.FAILED_PIN_ATTEMPTS] = 0
            it[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setBlockScreenshots(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BLOCK_SCREENSHOTS] = enabled }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.settingsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setPiecesEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PIECES_ENABLED] = enabled }
    }

    suspend fun setAutoUpdateEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_UPDATE_ENABLED] = enabled }
    }

    suspend fun setUpdateConsentAnswered(autoUpdateEnabled: Boolean) {
        context.settingsDataStore.edit {
            it[Keys.UPDATE_CONSENT_SHOWN] = true
            it[Keys.AUTO_UPDATE_ENABLED] = autoUpdateEnabled
        }
    }

    suspend fun setUpdateWifiOnly(wifiOnly: Boolean) {
        context.settingsDataStore.edit { it[Keys.UPDATE_WIFI_ONLY] = wifiOnly }
    }

    suspend fun recordUpdateCheck(timestampMillis: Long, status: String) {
        context.settingsDataStore.edit {
            it[Keys.LAST_UPDATE_CHECK_MILLIS] = timestampMillis
            it[Keys.LAST_UPDATE_CHECK_STATUS] = status
        }
    }

    suspend fun setLastReminderFiredAt(timestampMillis: Long) {
        context.settingsDataStore.edit {
            it[Keys.LAST_REMINDER_FIRED_AT_MILLIS] = timestampMillis
        }
    }

    suspend fun updatePinAttempts(attempts: Int, lockoutUntilMillis: Long) {
        context.settingsDataStore.edit {
            it[Keys.FAILED_PIN_ATTEMPTS] = attempts
            it[Keys.PIN_LOCKOUT_UNTIL] = lockoutUntilMillis
        }
    }

    suspend fun setLastUsedWalletId(walletId: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_USED_WALLET_ID] = walletId }
    }

    suspend fun setQuickEntryLearningEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.QUICK_ENTRY_LEARNING_ENABLED] = enabled }
    }

    suspend fun setVoiceEntryEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.VOICE_ENTRY_ENABLED] = enabled }
    }

    suspend fun setVoiceInfoShown(shown: Boolean) {
        context.settingsDataStore.edit { it[Keys.VOICE_INFO_SHOWN] = shown }
    }

    suspend fun setWrappedHideAmounts(hidden: Boolean) {
        context.settingsDataStore.edit { it[Keys.WRAPPED_HIDE_AMOUNTS] = hidden }
    }

    suspend fun dismissWrappedBanner(periodKey: String) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.DISMISSED_WRAPPED_BANNERS] ?: emptySet()
            prefs[Keys.DISMISSED_WRAPPED_BANNERS] = current + periodKey
        }
    }

    suspend fun saveQuickEntryCorrection(keyword: String, categoryName: String) {
        val cleanKey = keyword.trim().lowercase()
        val cleanCat = categoryName.trim()
        if (cleanKey.isEmpty() || cleanCat.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = decodeCorrections(prefs[Keys.QUICK_ENTRY_CORRECTIONS]).toMutableMap()
            current.remove(cleanKey)
            current[cleanKey] = cleanCat
            // Batasi maksimal 1000 entri (buang yang paling lama)
            while (current.size > 1000) {
                val oldestKey = current.keys.firstOrNull() ?: break
                current.remove(oldestKey)
            }
            prefs[Keys.QUICK_ENTRY_CORRECTIONS] = encodeCorrections(current)
        }
    }

    suspend fun saveQuickEntryWalletPreference(keyword: String, walletName: String) {
        val cleanKey = keyword.trim().lowercase()
        val cleanWallet = walletName.trim()
        if (cleanKey.isEmpty() || cleanWallet.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = decodeCorrections(prefs[Keys.QUICK_ENTRY_WALLET_PREFS]).toMutableMap()
            current.remove(cleanKey)
            current[cleanKey] = cleanWallet
            while (current.size > 1000) {
                val oldestKey = current.keys.firstOrNull() ?: break
                current.remove(oldestKey)
            }
            prefs[Keys.QUICK_ENTRY_WALLET_PREFS] = encodeCorrections(current)
        }
    }

    suspend fun saveQuickEntryAmountPreference(keyword: String, amount: Long) {
        val cleanKey = keyword.trim().lowercase()
        if (cleanKey.isEmpty() || amount <= 0L) return
        context.settingsDataStore.edit { prefs ->
            val current = decodeAmountPrefs(prefs[Keys.QUICK_ENTRY_AMOUNT_PREFS]).toMutableMap()
            current.remove(cleanKey)
            current[cleanKey] = amount
            while (current.size > 1000) {
                val oldestKey = current.keys.firstOrNull() ?: break
                current.remove(oldestKey)
            }
            prefs[Keys.QUICK_ENTRY_AMOUNT_PREFS] = encodeAmountPrefs(current)
        }
    }

    suspend fun clearQuickEntryCorrections() {
        context.settingsDataStore.edit {
            it.remove(Keys.QUICK_ENTRY_CORRECTIONS)
            it.remove(Keys.QUICK_ENTRY_WALLET_PREFS)
            it.remove(Keys.QUICK_ENTRY_AMOUNT_PREFS)
        }
    }

    suspend fun setHomeSelectedWalletId(walletId: Long?) {
        context.settingsDataStore.edit {
            if (walletId == null) {
                it.remove(Keys.HOME_SELECTED_WALLET_ID)
            } else {
                it[Keys.HOME_SELECTED_WALLET_ID] = walletId
            }
        }
    }

    private fun decodeReminderSlots(raw: String?): List<ReminderTimeSlot> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            val result = ArrayList<ReminderTimeSlot>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                result.add(
                    ReminderTimeSlot(
                        id = obj.optInt("id", i),
                        hour = obj.optInt("hour", 20).coerceIn(0, 23),
                        minute = obj.optInt("minute", 0).coerceIn(0, 59),
                        enabled = obj.optBoolean("enabled", true)
                    )
                )
            }
            result.take(ReminderScheduleCalculator.MAX_SLOTS)
        }.getOrDefault(emptyList())
    }

    private fun encodeReminderSlots(slots: List<ReminderTimeSlot>): String {
        val arr = org.json.JSONArray()
        slots.take(ReminderScheduleCalculator.MAX_SLOTS).forEachIndexed { idx, slot ->
            arr.put(
                org.json.JSONObject().apply {
                    put("id", idx)
                    put("hour", slot.hour.coerceIn(0, 23))
                    put("minute", slot.minute.coerceIn(0, 59))
                    put("enabled", slot.enabled)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeCorrections(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            val result = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) {
                    result[k] = v
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeCorrections(map: Map<String, String>): String {
        val obj = org.json.JSONObject()
        for ((k, v) in map) {
            obj.put(k, v)
        }
        return obj.toString()
    }

    private fun decodeAmountPrefs(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            val result = LinkedHashMap<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optLong(k, 0L)
                if (k.isNotBlank() && v > 0L) {
                    result[k] = v
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeAmountPrefs(map: Map<String, Long>): String {
        val obj = org.json.JSONObject()
        for ((k, v) in map) {
            obj.put(k, v)
        }
        return obj.toString()
    }

    suspend fun applyBackupPreferences(
        themeMode: ThemeMode,
        cycleStartDay: Int,
        isBalanceHidden: Boolean,
        dailyReminderEnabled: Boolean,
        dailyReminderHour: Int,
        dailyReminderMinute: Int,
        blockScreenshots: Boolean,
        reduceMotion: Boolean,
        piecesEnabled: Boolean = false
    ) {
        context.settingsDataStore.edit {
            it[Keys.THEME_MODE] = themeMode.name
            it[Keys.CYCLE_START_DAY] = cycleStartDay.coerceIn(1, 28)
            it[Keys.BALANCE_HIDDEN] = isBalanceHidden
            it[Keys.DAILY_REMINDER_ENABLED] = dailyReminderEnabled
            it[Keys.DAILY_REMINDER_HOUR] = dailyReminderHour.coerceIn(0, 23)
            it[Keys.DAILY_REMINDER_MINUTE] = dailyReminderMinute.coerceIn(0, 59)
            val migrated = ReminderScheduleCalculator.migrateLegacy(
                enabled = dailyReminderEnabled,
                hour = dailyReminderHour,
                minute = dailyReminderMinute
            )
            it[Keys.REMINDER_SLOTS_JSON] = encodeReminderSlots(migrated.slots)
            it[Keys.REMINDER_DAYS_OF_WEEK] = migrated.daysOfWeek.map(Int::toString).toSet()
            it[Keys.BLOCK_SCREENSHOTS] = blockScreenshots
            it[Keys.REDUCE_MOTION] = reduceMotion
            it[Keys.PIECES_ENABLED] = piecesEnabled
        }
    }
}

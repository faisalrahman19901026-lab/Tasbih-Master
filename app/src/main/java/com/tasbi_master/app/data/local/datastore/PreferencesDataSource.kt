package com.tasbi_master.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tasbi_master.app.core.model.SyncChoice
import com.tasbi_master.app.core.model.ThemeMode
import com.tasbi_master.app.core.model.TimeFormat
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private const val PREFERENCES_NAME = "tasbi_preferences"

private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
private val VOLUME_BUTTON_COUNTING_KEY = booleanPreferencesKey("volume_button_counting")
private val COLOR_THEME_KEY = stringPreferencesKey("color_theme")
private val FONT_CHOICE_KEY = stringPreferencesKey("font_choice")
private val LANGUAGE_KEY = stringPreferencesKey("language")

/** Records that the first-launch language popup has been answered (or dismissed). */
private val LANGUAGE_SELECTED_KEY = booleanPreferencesKey("language_selected")

// M08 settings
private val SOUND_COUNT_KEY = booleanPreferencesKey("sound_count")
private val SOUND_ROUND_KEY = booleanPreferencesKey("sound_round")
private val VIBRATION_COUNT_KEY = booleanPreferencesKey("vibration_count")
private val VIBRATION_ROUND_KEY = booleanPreferencesKey("vibration_round")
private val VIBRATION_INTENSITY_KEY = intPreferencesKey("vibration_intensity")
private val ROUND_ALERT_KEY = booleanPreferencesKey("round_alert")
private val DISPLAY_SHOW_NAME_KEY = booleanPreferencesKey("display_show_name")
private val DISPLAY_SHOW_ROUNDS_KEY = booleanPreferencesKey("display_show_rounds")
private val DISPLAY_SHOW_LAP_LIMIT_KEY = booleanPreferencesKey("display_show_lap_limit")
private val DISPLAY_SHOW_PERCENT_KEY = booleanPreferencesKey("display_show_percent")
private val REMINDER_ENABLED_KEY = booleanPreferencesKey("reminder_enabled")
private val REMINDER_HOUR_KEY = intPreferencesKey("reminder_hour")
private val REMINDER_MINUTE_KEY = intPreferencesKey("reminder_minute")

// Onboarding / first-launch choice
private val SYNC_CHOICE_KEY = stringPreferencesKey("sync_choice")

// Reminder clock display format ("12h" or "24h"); scheduling stays 0..23.
private val TIME_FORMAT_KEY = stringPreferencesKey("time_format")

// Cloud-backup bookkeeping. These keys are intentionally excluded from the
// auto-backup change fingerprint so writing them never schedules another backup.
private val BACKUP_DIRTY_KEY = booleanPreferencesKey("backup_dirty")
private val BACKUP_DIRTY_UID_KEY = stringPreferencesKey("backup_dirty_uid")
private val BACKUP_LAST_SUCCESS_KEY = longPreferencesKey("backup_last_success_at")

// Last Firebase UID that completed sign-in on this install. Persisted so the
// app can tell a real account switch (wipe a fresh account with no backup)
// apart from a first-ever sign-in after offline use (keep offline work).
// The "backup_" prefix keeps it out of the auto-backup change fingerprint.
private val LAST_SIGNED_IN_UID_KEY = stringPreferencesKey("backup_last_signed_in_uid")

/** Single process-wide DataStore instance for TASBI preferences. */
val Context.tasbiPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFERENCES_NAME
)

/**
 * Typed access to the DataStore preferences.
 *
 * Theme is the first real setting; the remaining settings from the brief are
 * added alongside their screens.
 */
class PreferencesDataSource(
    private val dataStore: DataStore<Preferences>
) {
    val preferences: Flow<Preferences> = dataStore.data.catch { throwable ->
        if (throwable is IOException) {
            emit(emptyPreferences())
        } else {
            throw throwable
        }
    }

    val themeMode: Flow<ThemeMode> = preferences.map { prefs ->
        prefs[THEME_MODE_KEY].toThemeMode()
    }

    val volumeButtonCounting: Flow<Boolean> = preferences.map { prefs ->
        prefs[VOLUME_BUTTON_COUNTING_KEY] ?: false
    }

    // M09 appearance
    val colorTheme: Flow<String> = preferences.map { prefs -> prefs[COLOR_THEME_KEY] ?: "ocean" }
    val fontChoice: Flow<String> = preferences.map { prefs -> prefs[FONT_CHOICE_KEY] ?: "roboto" }
    val language: Flow<String> = preferences.map { prefs -> prefs[LANGUAGE_KEY].normalizeLanguage() }

    /** False until the first-launch language popup has been answered or dismissed. */
    val languageSelected: Flow<Boolean> = preferences.map { prefs ->
        prefs[LANGUAGE_SELECTED_KEY] ?: false
    }

    // M08 settings
    val soundCount: Flow<Boolean> = preferences.map { prefs -> prefs[SOUND_COUNT_KEY] ?: true }
    val soundRound: Flow<Boolean> = preferences.map { prefs -> prefs[SOUND_ROUND_KEY] ?: true }
    val vibrationCount: Flow<Boolean> = preferences.map { prefs -> prefs[VIBRATION_COUNT_KEY] ?: true }
    val vibrationRound: Flow<Boolean> = preferences.map { prefs -> prefs[VIBRATION_ROUND_KEY] ?: true }
    val vibrationIntensity: Flow<Int> = preferences.map { prefs -> prefs[VIBRATION_INTENSITY_KEY] ?: 1 }
    val roundAlert: Flow<Boolean> = preferences.map { prefs -> prefs[ROUND_ALERT_KEY] ?: true }
    val displayShowName: Flow<Boolean> = preferences.map { prefs -> prefs[DISPLAY_SHOW_NAME_KEY] ?: true }
    val displayShowRounds: Flow<Boolean> = preferences.map { prefs -> prefs[DISPLAY_SHOW_ROUNDS_KEY] ?: true }
    val displayShowLapLimit: Flow<Boolean> = preferences.map { prefs -> prefs[DISPLAY_SHOW_LAP_LIMIT_KEY] ?: true }
    val displayShowPercent: Flow<Boolean> = preferences.map { prefs -> prefs[DISPLAY_SHOW_PERCENT_KEY] ?: true }
    val reminderEnabled: Flow<Boolean> = preferences.map { prefs -> prefs[REMINDER_ENABLED_KEY] ?: false }
    val reminderHour: Flow<Int> = preferences.map { prefs -> prefs[REMINDER_HOUR_KEY] ?: 8 }
    val reminderMinute: Flow<Int> = preferences.map { prefs -> prefs[REMINDER_MINUTE_KEY] ?: 0 }

    /** Onboarding sync choice: OFFLINE (default) or GMAIL. Null until the user chooses. */
    val syncChoice: Flow<SyncChoice?> = preferences.map { prefs ->
        val value = prefs[SYNC_CHOICE_KEY]
        if (value == null) null else SyncChoice.fromStorage(value)
    }

    suspend fun setSyncChoice(choice: SyncChoice) {
        dataStore.edit { prefs ->
            prefs[SYNC_CHOICE_KEY] = choice.storageValue
        }
    }

    /** Reminder clock display format; defaults to 12-hour. Scheduling stays 0..23. */
    val timeFormat: Flow<TimeFormat> = preferences.map { prefs ->
        TimeFormat.fromStorage(prefs[TIME_FORMAT_KEY])
    }

    suspend fun setTimeFormat(format: TimeFormat) {
        dataStore.edit { prefs ->
            prefs[TIME_FORMAT_KEY] = format.storageValue
        }
    }

    // ---- Cloud backup bookkeeping (auto-backup dirty state) ----

    /** True when local counters/settings have changed since the last successful upload. */
    val backupDirty: Flow<Boolean> = preferences.map { prefs ->
        prefs[BACKUP_DIRTY_KEY] ?: false
    }

    /** Marks local data as needing a cloud upload for [uid]. Safe to call repeatedly. */
    suspend fun markBackupDirty(uid: String) {
        dataStore.edit { prefs ->
            prefs[BACKUP_DIRTY_KEY] = true
            prefs[BACKUP_DIRTY_UID_KEY] = uid
        }
    }

    /** Marks the cloud backup up to date after Firestore acknowledged the write. */
    suspend fun markBackupClean(at: Long = System.currentTimeMillis()) {
        dataStore.edit { prefs ->
            prefs[BACKUP_DIRTY_KEY] = false
            prefs.remove(BACKUP_DIRTY_UID_KEY)
            prefs[BACKUP_LAST_SUCCESS_KEY] = at
        }
    }

    /**
     * One-shot dirty check for the WorkManager worker.
     *
     * When [uid] is supplied, changes recorded for a different account are not
     * considered dirty, so switching accounts can never upload one account's
     * local data into another account's backup.
     */
    suspend fun backupDirtyNow(uid: String? = null): Boolean {
        val prefs = preferences.first()
        if (prefs[BACKUP_DIRTY_KEY] != true) return false
        if (uid == null) return true
        return prefs[BACKUP_DIRTY_UID_KEY] == uid
    }

    /** Epoch millis of the last successful upload (0 when never backed up). */
    suspend fun lastBackupSuccessAt(): Long =
        preferences.first()[BACKUP_LAST_SUCCESS_KEY] ?: 0L

    // ---- Sign-in account bookkeeping ----

    /** UID of the last account that completed sign-in on this install, if any. */
    suspend fun lastSignedInUidNow(): String? =
        preferences.first()[LAST_SIGNED_IN_UID_KEY]

    /** Records the account that just completed sign-in for switch detection. */
    suspend fun setLastSignedInUid(uid: String) {
        dataStore.edit { prefs -> prefs[LAST_SIGNED_IN_UID_KEY] = uid }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = mode.name
        }
    }

    suspend fun setVolumeButtonCounting(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[VOLUME_BUTTON_COUNTING_KEY] = enabled
        }
    }

    // M09 setters
    suspend fun setColorTheme(value: String) { dataStore.edit { it[COLOR_THEME_KEY] = value } }
    suspend fun setFontChoice(value: String) { dataStore.edit { it[FONT_CHOICE_KEY] = value } }
    suspend fun setLanguage(value: String) { dataStore.edit { it[LANGUAGE_KEY] = value.normalizeLanguage() } }

    suspend fun setLanguageSelected(selected: Boolean) {
        dataStore.edit { it[LANGUAGE_SELECTED_KEY] = selected }
    }

    // M08 setters
    suspend fun setSoundCount(enabled: Boolean) { dataStore.edit { it[SOUND_COUNT_KEY] = enabled } }
    suspend fun setSoundRound(enabled: Boolean) { dataStore.edit { it[SOUND_ROUND_KEY] = enabled } }
    suspend fun setVibrationCount(enabled: Boolean) { dataStore.edit { it[VIBRATION_COUNT_KEY] = enabled } }
    suspend fun setVibrationRound(enabled: Boolean) { dataStore.edit { it[VIBRATION_ROUND_KEY] = enabled } }
    suspend fun setVibrationIntensity(value: Int) { dataStore.edit { it[VIBRATION_INTENSITY_KEY] = value } }
    suspend fun setRoundAlert(enabled: Boolean) { dataStore.edit { it[ROUND_ALERT_KEY] = enabled } }
    suspend fun setDisplayShowName(enabled: Boolean) { dataStore.edit { it[DISPLAY_SHOW_NAME_KEY] = enabled } }
    suspend fun setDisplayShowRounds(enabled: Boolean) { dataStore.edit { it[DISPLAY_SHOW_ROUNDS_KEY] = enabled } }
    suspend fun setDisplayShowLapLimit(enabled: Boolean) { dataStore.edit { it[DISPLAY_SHOW_LAP_LIMIT_KEY] = enabled } }
    suspend fun setDisplayShowPercent(enabled: Boolean) { dataStore.edit { it[DISPLAY_SHOW_PERCENT_KEY] = enabled } }
    suspend fun setReminderEnabled(enabled: Boolean) { dataStore.edit { it[REMINDER_ENABLED_KEY] = enabled } }
    suspend fun setReminderTime(hour: Int, minute: Int) {
        dataStore.edit { prefs ->
            prefs[REMINDER_HOUR_KEY] = hour
            prefs[REMINDER_MINUTE_KEY] = minute
        }
    }

    /** Reads all current preference values into a flat map for backup. */
    suspend fun readAllSettings(): Map<String, Any?> {
        val prefs = dataStore.data.first()
        return mapOf<String, Any?>(
            "theme_mode" to prefs[THEME_MODE_KEY],
            "volume_button_counting" to prefs[VOLUME_BUTTON_COUNTING_KEY],
            "color_theme" to prefs[COLOR_THEME_KEY],
            "font_choice" to prefs[FONT_CHOICE_KEY],
            "language" to prefs[LANGUAGE_KEY],
            "sound_count" to prefs[SOUND_COUNT_KEY],
            "sound_round" to prefs[SOUND_ROUND_KEY],
            "vibration_count" to prefs[VIBRATION_COUNT_KEY],
            "vibration_round" to prefs[VIBRATION_ROUND_KEY],
            "vibration_intensity" to prefs[VIBRATION_INTENSITY_KEY],
            "round_alert" to prefs[ROUND_ALERT_KEY],
            "display_show_name" to prefs[DISPLAY_SHOW_NAME_KEY],
            "display_show_rounds" to prefs[DISPLAY_SHOW_ROUNDS_KEY],
            "display_show_lap_limit" to prefs[DISPLAY_SHOW_LAP_LIMIT_KEY],
            "display_show_percent" to prefs[DISPLAY_SHOW_PERCENT_KEY],
            "reminder_enabled" to prefs[REMINDER_ENABLED_KEY],
            "reminder_hour" to prefs[REMINDER_HOUR_KEY],
            "reminder_minute" to prefs[REMINDER_MINUTE_KEY],
            "time_format" to prefs[TIME_FORMAT_KEY]
        )
    }

    /**
     * Writes preference values from a backup map into the local DataStore.
     *
     * Firestore returns every integer as a [Long], so numeric settings are read
     * through [Number] instead of a direct `Int` cast. Without this, restored
     * values such as vibration intensity and the reminder hour/minute were
     * silently dropped.
     */
    suspend fun writeAllSettings(data: Map<String, Any?>) {
        dataStore.edit { prefs ->
            data.forEach { (key, value) ->
                when (key) {
                    "theme_mode" -> (value as? String)?.let { prefs[THEME_MODE_KEY] = it }
                    "volume_button_counting" -> (value as? Boolean)?.let { prefs[VOLUME_BUTTON_COUNTING_KEY] = it }
                    "color_theme" -> (value as? String)?.let { prefs[COLOR_THEME_KEY] = it }
                    "font_choice" -> (value as? String)?.let { prefs[FONT_CHOICE_KEY] = it }
                    "language" -> (value as? String)?.let { prefs[LANGUAGE_KEY] = it }
                    "sound_count" -> (value as? Boolean)?.let { prefs[SOUND_COUNT_KEY] = it }
                    "sound_round" -> (value as? Boolean)?.let { prefs[SOUND_ROUND_KEY] = it }
                    "vibration_count" -> (value as? Boolean)?.let { prefs[VIBRATION_COUNT_KEY] = it }
                    "vibration_round" -> (value as? Boolean)?.let { prefs[VIBRATION_ROUND_KEY] = it }
                    "vibration_intensity" -> (value as? Number)?.toInt()?.let { prefs[VIBRATION_INTENSITY_KEY] = it }
                    "round_alert" -> (value as? Boolean)?.let { prefs[ROUND_ALERT_KEY] = it }
                    "display_show_name" -> (value as? Boolean)?.let { prefs[DISPLAY_SHOW_NAME_KEY] = it }
                    "display_show_rounds" -> (value as? Boolean)?.let { prefs[DISPLAY_SHOW_ROUNDS_KEY] = it }
                    "display_show_lap_limit" -> (value as? Boolean)?.let { prefs[DISPLAY_SHOW_LAP_LIMIT_KEY] = it }
                    "display_show_percent" -> (value as? Boolean)?.let { prefs[DISPLAY_SHOW_PERCENT_KEY] = it }
                    "reminder_enabled" -> (value as? Boolean)?.let { prefs[REMINDER_ENABLED_KEY] = it }
                    "reminder_hour" -> (value as? Number)?.toInt()?.let { prefs[REMINDER_HOUR_KEY] = it }
                    "reminder_minute" -> (value as? Number)?.toInt()?.let { prefs[REMINDER_MINUTE_KEY] = it }
                    "time_format" -> (value as? String)?.let { prefs[TIME_FORMAT_KEY] = it }
                }
            }
        }
    }

    /**
     * Resets every user-visible, backupable setting to its first-install
     * default. Onboarding flags (language_selected, sync_choice) and the
     * last-signed-in account marker are preserved, and the backup dirty flag
     * is cleared so a new account with no cloud backup is not uploaded until
     * the user actually changes something.
     */
    suspend fun resetUserSettingsToDefaults() {
        dataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = ThemeMode.SYSTEM.name
            prefs[VOLUME_BUTTON_COUNTING_KEY] = false
            prefs[COLOR_THEME_KEY] = "ocean"
            prefs[FONT_CHOICE_KEY] = "roboto"
            prefs[LANGUAGE_KEY] = "en"
            prefs[SOUND_COUNT_KEY] = true
            prefs[SOUND_ROUND_KEY] = true
            prefs[VIBRATION_COUNT_KEY] = true
            prefs[VIBRATION_ROUND_KEY] = true
            prefs[VIBRATION_INTENSITY_KEY] = 1
            prefs[ROUND_ALERT_KEY] = true
            prefs[DISPLAY_SHOW_NAME_KEY] = true
            prefs[DISPLAY_SHOW_ROUNDS_KEY] = true
            prefs[DISPLAY_SHOW_LAP_LIMIT_KEY] = true
            prefs[DISPLAY_SHOW_PERCENT_KEY] = true
            prefs[REMINDER_ENABLED_KEY] = false
            prefs[REMINDER_HOUR_KEY] = 8
            prefs[REMINDER_MINUTE_KEY] = 0
            prefs[TIME_FORMAT_KEY] = TimeFormat.H12.storageValue
            // A brand-new account has no cloud snapshot yet: stay clean until
            // the user's first real change schedules a debounced backup.
            prefs[BACKUP_DIRTY_KEY] = false
            prefs.remove(BACKUP_DIRTY_UID_KEY)
            prefs.remove(BACKUP_LAST_SUCCESS_KEY)
        }
    }
}

private fun String?.toThemeMode(): ThemeMode =
    ThemeMode.entries.firstOrNull { it.name == this } ?: ThemeMode.SYSTEM

/** Only English and Bengali are supported; legacy codes fall back to English. */
private fun String?.normalizeLanguage(): String =
    if (this == "bn") "bn" else "en"

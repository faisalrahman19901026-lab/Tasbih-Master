package com.tasbi_master.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tasbi_master.app.core.model.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val PREFERENCES_NAME = "tasbi_preferences"

private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
private val VOLUME_BUTTON_COUNTING_KEY = booleanPreferencesKey("volume_button_counting")
private val COLOR_THEME_KEY = stringPreferencesKey("color_theme")
private val FONT_CHOICE_KEY = stringPreferencesKey("font_choice")
private val LANGUAGE_KEY = stringPreferencesKey("language")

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
}

private fun String?.toThemeMode(): ThemeMode =
    ThemeMode.entries.firstOrNull { it.name == this } ?: ThemeMode.SYSTEM

/** Only English and Bengali are supported; legacy codes fall back to English. */
private fun String?.normalizeLanguage(): String =
    if (this == "bn") "bn" else "en"

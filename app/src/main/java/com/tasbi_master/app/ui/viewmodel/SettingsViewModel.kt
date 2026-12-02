package com.tasbi_master.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.tasbi_master.app.data.local.datastore.PreferencesDataSource
import com.tasbi_master.app.data.local.datastore.tasbiPreferencesDataStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class SettingsState(
    val soundCount: Boolean = true,
    val soundRound: Boolean = true,
    val vibrationCount: Boolean = true,
    val vibrationRound: Boolean = true,
    val vibrationIntensity: Int = 1,
    val roundAlert: Boolean = true,
    val displayShowName: Boolean = true,
    val displayShowRounds: Boolean = true,
    val displayShowLapLimit: Boolean = true,
    val displayShowPercent: Boolean = true,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val volumeButtonCounting: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = PreferencesDataSource(application.tasbiPreferencesDataStore)

    val settings: StateFlow<SettingsState> = combine<Any?, SettingsState>(
        prefs.soundCount, prefs.soundRound, prefs.vibrationCount, prefs.vibrationRound,
        prefs.vibrationIntensity, prefs.roundAlert,
        prefs.displayShowName, prefs.displayShowRounds, prefs.displayShowLapLimit, prefs.displayShowPercent,
        prefs.reminderEnabled, prefs.reminderHour, prefs.reminderMinute, prefs.volumeButtonCounting
    ) { values ->
        // values order matches combine inputs
        SettingsState(
            soundCount = values[0] as Boolean,
            soundRound = values[1] as Boolean,
            vibrationCount = values[2] as Boolean,
            vibrationRound = values[3] as Boolean,
            vibrationIntensity = values[4] as Int,
            roundAlert = values[5] as Boolean,
            displayShowName = values[6] as Boolean,
            displayShowRounds = values[7] as Boolean,
            displayShowLapLimit = values[8] as Boolean,
            displayShowPercent = values[9] as Boolean,
            reminderEnabled = values[10] as Boolean,
            reminderHour = values[11] as Int,
            reminderMinute = values[12] as Int,
            volumeButtonCounting = values[13] as Boolean
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsState()
    )

    // setters
    fun setSoundCount(v: Boolean) = viewModelScope.launch { prefs.setSoundCount(v) }
    fun setSoundRound(v: Boolean) = viewModelScope.launch { prefs.setSoundRound(v) }
    fun setVibrationCount(v: Boolean) = viewModelScope.launch { prefs.setVibrationCount(v) }
    fun setVibrationRound(v: Boolean) = viewModelScope.launch { prefs.setVibrationRound(v) }
    fun setVibrationIntensity(v: Int) = viewModelScope.launch { prefs.setVibrationIntensity(v) }
    fun setRoundAlert(v: Boolean) = viewModelScope.launch { prefs.setRoundAlert(v) }
    fun setDisplayShowName(v: Boolean) = viewModelScope.launch { prefs.setDisplayShowName(v) }
    fun setDisplayShowRounds(v: Boolean) = viewModelScope.launch { prefs.setDisplayShowRounds(v) }
    fun setDisplayShowLapLimit(v: Boolean) = viewModelScope.launch { prefs.setDisplayShowLapLimit(v) }
    fun setDisplayShowPercent(v: Boolean) = viewModelScope.launch { prefs.setDisplayShowPercent(v) }
    fun setReminderEnabled(v: Boolean) = viewModelScope.launch { prefs.setReminderEnabled(v) }
    fun setReminderTime(h: Int, m: Int) = viewModelScope.launch { prefs.setReminderTime(h, m) }
    fun setVolumeButtonCounting(v: Boolean) = viewModelScope.launch { prefs.setVolumeButtonCounting(v) }
}
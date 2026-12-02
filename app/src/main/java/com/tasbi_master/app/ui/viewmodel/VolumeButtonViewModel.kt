package com.tasbi_master.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tasbi_master.app.data.local.datastore.PreferencesDataSource
import com.tasbi_master.app.data.local.datastore.tasbiPreferencesDataStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VolumeButtonViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = PreferencesDataSource(application.tasbiPreferencesDataStore)

    val enabled: StateFlow<Boolean> = preferences.volumeButtonCounting.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false
    )

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setVolumeButtonCounting(enabled)
        }
    }
}
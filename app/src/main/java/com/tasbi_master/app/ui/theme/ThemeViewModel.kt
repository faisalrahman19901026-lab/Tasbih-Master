package com.tasbi_master.app.ui.theme

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tasbi_master.app.core.model.ThemeMode
import com.tasbi_master.app.data.local.datastore.PreferencesDataSource
import com.tasbi_master.app.data.local.datastore.tasbiPreferencesDataStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemeViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = PreferencesDataSource(application.tasbiPreferencesDataStore)

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.SYSTEM
    )

    val colorTheme: StateFlow<String> = preferences.colorTheme.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = "ocean"
    )

    val fontChoice: StateFlow<String> = preferences.fontChoice.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = "roboto"
    )

    val language: StateFlow<String> = preferences.language.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LANGUAGE_ENGLISH
    )

    /**
     * First-launch language-popup state: `null` while DataStore is still
     * loading, `false` when no choice has been recorded (fresh install or
     * cleared data — show the popup), `true` once recorded (never re-prompt).
     */
    val languageSelected: StateFlow<Boolean?> = preferences.languageSelected
        .map<Boolean, Boolean?> { it }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setColorTheme(value: String) {
        viewModelScope.launch { preferences.setColorTheme(value) }
    }

    fun setFontChoice(value: String) {
        viewModelScope.launch { preferences.setFontChoice(value) }
    }

    fun setLanguage(value: String) {
        viewModelScope.launch { preferences.setLanguage(value) }
    }

    /** Records that the first-launch language popup has been answered. */
    fun setLanguageSelected(selected: Boolean) {
        viewModelScope.launch { preferences.setLanguageSelected(selected) }
    }
}
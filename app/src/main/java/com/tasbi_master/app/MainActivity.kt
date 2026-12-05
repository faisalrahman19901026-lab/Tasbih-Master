package com.tasbi_master.app

import android.content.res.Configuration
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasbi_master.app.core.model.ThemeMode
import com.tasbi_master.app.data.local.backup.BackupScheduler
import com.tasbi_master.app.ui.navigation.TasbiNavHost
import com.tasbi_master.app.ui.theme.LocalizedContext
import com.tasbi_master.app.ui.theme.TasbiTheme
import com.tasbi_master.app.ui.theme.ThemeViewModel
import com.tasbi_master.app.ui.screens.counter.CounterViewModel
import com.tasbi_master.app.ui.viewmodel.SettingsViewModel
import com.tasbi_master.app.ui.viewmodel.VolumeButtonViewModel

class MainActivity : ComponentActivity() {
    private val counterViewModel: CounterViewModel by viewModels()
    private val volumeButtonViewModel: VolumeButtonViewModel by viewModels()
    private val themeViewModel: ThemeViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                counterViewModel.stopAutoCounter()
                settingsViewModel.onAppBackgrounded()
            }
        })

        // Register the 1-hour background backup fallback once per install.
        BackupScheduler.schedulePeriodic(this)

        setContent {
            val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
            val colorTheme by themeViewModel.colorTheme.collectAsStateWithLifecycle()
            val fontChoice by themeViewModel.fontChoice.collectAsStateWithLifecycle()
            val language by themeViewModel.language.collectAsStateWithLifecycle()

            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                else -> false
            }

            val fontFamily = when (fontChoice) {
                "digital" -> androidx.compose.ui.text.font.FontFamily.Monospace
                "ebg" -> androidx.compose.ui.text.font.FontFamily.Serif
                else -> androidx.compose.ui.text.font.FontFamily.Default
            }

            val layoutDirection = LayoutDirection.Ltr

            val baseContext = LocalContext.current
            val localizedContext = remember(language, baseContext) {
                LocalizedContext(baseContext, language)
            }
            val localizedConfiguration = remember(localizedContext) {
                Configuration(localizedContext.resources.configuration)
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfiguration,
                LocalLayoutDirection provides layoutDirection
            ) {
                TasbiTheme(
                    darkTheme = darkTheme,
                    colorTheme = colorTheme,
                    fontFamily = fontFamily
                ) {
                    TasbiNavHost(
                        counterViewModel = counterViewModel,
                        volumeButtonViewModel = volumeButtonViewModel,
                        themeViewModel = themeViewModel,
                        settingsViewModel = settingsViewModel
                    )
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (volumeButtonViewModel.enabled.value &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP)
        ) {
            counterViewModel.increment()
            return true
        }
        if (volumeButtonViewModel.enabled.value &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            counterViewModel.undo()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
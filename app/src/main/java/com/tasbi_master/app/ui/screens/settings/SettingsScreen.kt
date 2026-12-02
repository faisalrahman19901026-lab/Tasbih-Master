package com.tasbi_master.app.ui.screens.settings

import android.app.TimePickerDialog
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasbi_master.app.R
import com.tasbi_master.app.ui.components.OceanBackdrop
import com.tasbi_master.app.ui.components.TasbiButton
import com.tasbi_master.app.ui.components.TasbiButtonStyle
import com.tasbi_master.app.ui.components.TasbiCard
import com.tasbi_master.app.ui.components.TasbiIconButton
import com.tasbi_master.app.ui.theme.SystemBarIconAppearanceForTheme
import com.tasbi_master.app.ui.theme.TasbiSpacing
import com.tasbi_master.app.ui.viewmodel.SettingsViewModel
import com.tasbi_master.app.ui.viewmodel.VolumeButtonViewModel

@Composable
fun SettingsScreen(
    settingsViewModel: SettingsViewModel,
    volumeButtonViewModel: VolumeButtonViewModel,
    onBack: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenFont: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    SystemBarIconAppearanceForTheme()
    val s by settingsViewModel.settings.collectAsStateWithLifecycle()
    val volumeEnabled by volumeButtonViewModel.enabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val shareText = stringResource(R.string.settings_share_text)
    val shareChooserTitle = stringResource(R.string.settings_share_chooser)

    OceanBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = TasbiSpacing.screenGutter,
                    end = TasbiSpacing.screenGutter,
                    top = TasbiSpacing.sm,
                    bottom = TasbiSpacing.lg
                )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TasbiIconButton(
                    icon = androidx.compose.ui.res.painterResource(R.drawable.ic_arrow_back_24),
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack
                )
                Spacer(modifier = Modifier.width(TasbiSpacing.sm))
                Text(
                    text = stringResource(R.string.nav_settings),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(TasbiSpacing.md))

            Section(stringResource(R.string.settings_section_sound)) {
                ToggleRow(stringResource(R.string.settings_count_sound), s.soundCount) { settingsViewModel.setSoundCount(it) }
                ToggleRow(stringResource(R.string.settings_round_sound), s.soundRound) { settingsViewModel.setSoundRound(it) }
            }

            Section(stringResource(R.string.settings_section_vibration)) {
                ToggleRow(stringResource(R.string.settings_count_vibration), s.vibrationCount) { settingsViewModel.setVibrationCount(it) }
                ToggleRow(stringResource(R.string.settings_round_vibration), s.vibrationRound) { settingsViewModel.setVibrationRound(it) }
                ToggleRow(stringResource(R.string.settings_round_alert), s.roundAlert) { settingsViewModel.setRoundAlert(it) }
                Text(stringResource(R.string.settings_intensity), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = s.vibrationIntensity.toFloat(),
                    onValueChange = { settingsViewModel.setVibrationIntensity(it.toInt().coerceIn(0, 2)) },
                    valueRange = 0f..2f,
                    steps = 1
                )
            }

            Section(stringResource(R.string.settings_section_display)) {
                ToggleRow(stringResource(R.string.settings_show_name), s.displayShowName) { settingsViewModel.setDisplayShowName(it) }
                ToggleRow(stringResource(R.string.settings_show_rounds), s.displayShowRounds) { settingsViewModel.setDisplayShowRounds(it) }
                ToggleRow(stringResource(R.string.settings_show_lap_limit), s.displayShowLapLimit) { settingsViewModel.setDisplayShowLapLimit(it) }
                ToggleRow(stringResource(R.string.settings_show_percent), s.displayShowPercent) { settingsViewModel.setDisplayShowPercent(it) }
            }

            Section(stringResource(R.string.settings_section_input)) {
                ToggleRow(stringResource(R.string.volume_button_counting), volumeEnabled) { volumeButtonViewModel.setEnabled(it) }
            }

            Section(stringResource(R.string.settings_section_reminder)) {
                ToggleRow(stringResource(R.string.settings_enable_reminder), s.reminderEnabled) { settingsViewModel.setReminderEnabled(it) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_reminder_time),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TasbiButton(
                        text = "%02d:%02d".format(s.reminderHour, s.reminderMinute),
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    settingsViewModel.setReminderTime(hour, minute)
                                },
                                s.reminderHour,
                                s.reminderMinute,
                                true
                            ).show()
                        },
                        style = TasbiButtonStyle.Glass
                    )
                }
            }

            Section(stringResource(R.string.settings_section_more)) {
                NavRow(stringResource(R.string.settings_theme), onOpenTheme)
                NavRow(stringResource(R.string.settings_font), onOpenFont)
                NavRow(stringResource(R.string.settings_language), onOpenLanguage)
                NavRow(stringResource(R.string.settings_about), onOpenAbout)
                TasbiButton(
                    text = stringResource(R.string.settings_share_app),
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(
                            Intent.createChooser(
                                intent,
                                shareChooserTitle
                            )
                        )
                    },
                    style = TasbiButtonStyle.Glass
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    TasbiCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.4.sp
        )
        Spacer(modifier = Modifier.height(TasbiSpacing.sm))
        content()
    }
    Spacer(modifier = Modifier.height(TasbiSpacing.sm))
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun NavRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = TasbiSpacing.xs)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
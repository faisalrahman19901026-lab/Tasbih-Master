package com.tasbi_master.app.ui.screens.settings

import android.app.TimePickerDialog
import android.content.Intent
import android.Manifest.permission
import android.os.Build
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.content.ContextCompat
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collect
import com.tasbi_master.app.R
import com.tasbi_master.app.core.model.TimeFormat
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
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    SystemBarIconAppearanceForTheme()
    val s by settingsViewModel.settings.collectAsStateWithLifecycle()
    val volumeEnabled by volumeButtonViewModel.enabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val shareText = stringResource(R.string.settings_share_text)
    val shareChooserTitle = stringResource(R.string.settings_share_chooser)
    var showSwitchAccountDialog by remember { mutableStateOf(false) }

    // POST_NOTIFICATIONS permission launcher (Android 13+ only).
    // The reminder stays enabled even if permission is denied: the alarm is
    // scheduled either way, and the notification only becomes visible once the
    // user grants POST_NOTIFICATIONS. Auto-disabling here would snap the
    // toggle back to OFF (launch() returns immediately with granted=false when
    // the permission was previously denied), which looked like the toggle
    // "not turning on".
    val requestNotificationPermission =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { _ -> }

    // Request notification permission when reminders are enabled on Android 13+.
    LaunchedEffect(s.reminderEnabled) {
        if (s.reminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermission.launch(permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Google Sign-In launcher: completes Google sign-in and bridges to Firebase Auth.
    val googleSignInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.let { data ->
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            if (task.isSuccessful) {
                task.result?.let { account ->
                    settingsViewModel.signInWithGoogle(account)
                }
            } else {
                Log.e("GoogleSignIn", "Google account picker failed", task.exception)
            }
        }
    }

    // The ViewModel emits once the old session is fully signed out; only then
    // is it safe to show the account picker.
    LaunchedEffect(Unit) {
        settingsViewModel.switchAccountReady.collect {
            googleSignInLauncher.launch(settingsViewModel.signInIntent)
        }
    }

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
                // Clock display format: 12h (default, AM/PM) or 24h (HH:mm).
                // Only changes the picker and the shown text; the stored hour
                // stays 0..23 so scheduling is identical in both modes.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = TasbiSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_time_format),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.xs)) {
                        TasbiButton(
                            text = stringResource(R.string.time_format_12h),
                            onClick = { settingsViewModel.setTimeFormat(TimeFormat.H12) },
                            style = if (s.timeFormat == TimeFormat.H12) TasbiButtonStyle.Primary else TasbiButtonStyle.Quiet
                        )
                        TasbiButton(
                            text = stringResource(R.string.time_format_24h),
                            onClick = { settingsViewModel.setTimeFormat(TimeFormat.H24) },
                            style = if (s.timeFormat == TimeFormat.H24) TasbiButtonStyle.Primary else TasbiButtonStyle.Quiet
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = TasbiSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_reminder_time),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TasbiButton(
                        text = formatReminderTime(
                            hour = s.reminderHour,
                            minute = s.reminderMinute,
                            is24Hour = s.timeFormat == TimeFormat.H24
                        ),
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    settingsViewModel.setReminderTime(hour, minute)
                                },
                                s.reminderHour,
                                s.reminderMinute,
                                s.timeFormat == TimeFormat.H24
                            ).show()
                        },
                        style = TasbiButtonStyle.Glass
                    )
                }
            }

            Section(stringResource(R.string.settings_section_backup)) {
                val backupStatus by settingsViewModel.backupStatus.collectAsStateWithLifecycle()
                val backupError by settingsViewModel.backupError.collectAsStateWithLifecycle()

                if (s.isSignedIn) {
                    // Connected account row: always shows the exact Gmail address,
                    // whether it comes from Firebase Auth or from the Google
                    // account that is connected to this app.
                    val connectedEmail = s.currentUserEmail
                    if (!connectedEmail.isNullOrBlank()) {
                        Text(
                            text = stringResource(
                                R.string.settings_signed_in_with,
                                connectedEmail
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = TasbiSpacing.xs)
                        )
                    }

                    // Switch to a different Google account (sign out + picker).
                    Text(
                        text = stringResource(R.string.settings_switch_account),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(vertical = TasbiSpacing.xs)
                            .clickable { showSwitchAccountDialog = true }
                    )

                    if (s.currentUserId == null) {
                        // The Google account is connected but the Firebase backup
                        // session is still being re-established (or failed). Never
                        // show the misleading "offline mode" card for this state.
                        Text(
                            text = stringResource(R.string.settings_status_connecting_backup),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = TasbiSpacing.xs)
                        )
                        Text(
                            text = stringResource(R.string.settings_sign_in_to_backup),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(vertical = TasbiSpacing.xs)
                                .clickable {
                                    googleSignInLauncher.launch(settingsViewModel.signInIntent)
                                }
                        )
                        if (backupError != null) {
                            Text(
                                text = backupError!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(vertical = TasbiSpacing.xs)
                            )
                        }
                    } else {
                        // Localized operation status line
                        val errorText = backupError
                        val statusText: String? = when (backupStatus) {
                            "backuping" -> stringResource(R.string.settings_status_backing_up)
                            "restoring" -> stringResource(R.string.settings_status_restoring)
                            "backed_up" -> stringResource(R.string.settings_status_backed_up)
                            "restored" -> stringResource(R.string.settings_status_restored)
                            "no_backup" -> stringResource(R.string.settings_status_no_backup)
                            "switching_account" -> stringResource(R.string.settings_status_switching_account)
                            "offline" -> stringResource(R.string.settings_status_offline)
                            "error" -> errorText ?: stringResource(R.string.settings_status_error)
                            else -> null
                        }
                        if (statusText != null) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (backupStatus == "error") {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(vertical = TasbiSpacing.xs)
                            )
                        }
                        // Buttons row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TasbiButton(
                                text = stringResource(R.string.settings_backup_now),
                                onClick = { settingsViewModel.backupNow() },
                                style = TasbiButtonStyle.Quiet
                            )
                            TasbiButton(
                                text = stringResource(R.string.settings_restore_from_cloud),
                                onClick = { settingsViewModel.restoreFromCloud() },
                                style = TasbiButtonStyle.Quiet
                            )
                        }
                    }
                } else {
                    // Guest/offline mode - show sign-in option instead
                    Text(
                        text = stringResource(R.string.settings_backup_guest_mode),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = TasbiSpacing.xs)
                    )
                    Text(
                        text = stringResource(R.string.settings_sign_in_to_backup),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(vertical = TasbiSpacing.xs)
                            .clickable { googleSignInLauncher.launch(settingsViewModel.signInIntent) }
                    )
                    if (backupError != null) {
                        Text(
                            text = backupError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(vertical = TasbiSpacing.xs)
                        )
                    }
                }
            }

            Section(stringResource(R.string.settings_section_more)) {
                NavRow(stringResource(R.string.settings_theme), onOpenTheme)
                NavRow(stringResource(R.string.settings_font), onOpenFont)
                NavRow(stringResource(R.string.settings_language), onOpenLanguage)
                NavRow(stringResource(R.string.settings_privacy_policy), onOpenPrivacyPolicy)
                NavRow(stringResource(R.string.settings_terms), onOpenTerms)
                NavRow(stringResource(R.string.settings_about), onOpenAbout)
                Spacer(modifier = Modifier.height(TasbiSpacing.md))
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
                    style = TasbiButtonStyle.Glass,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }

    if (showSwitchAccountDialog) {
        AlertDialog(
            onDismissRequest = { showSwitchAccountDialog = false },
            title = {
                Text(stringResource(R.string.settings_switch_account_confirm_title))
            },
            text = {
                Text(stringResource(R.string.settings_switch_account_confirm_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSwitchAccountDialog = false
                        settingsViewModel.switchAccount()
                    }
                ) {
                    Text(stringResource(R.string.settings_switch_account_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSwitchAccountDialog = false }) {
                    Text(stringResource(R.string.settings_switch_account_cancel))
                }
            }
        )
    }
}

/**
 * Formats the reminder clock for display. The stored hour is always 0..23;
 * 24h renders `HH:mm`, 12h renders `h:mm AM/PM` (hour 0 → 12 AM, 12 → 12 PM).
 */
private fun formatReminderTime(hour: Int, minute: Int, is24Hour: Boolean): String =
    if (is24Hour) {
        "%02d:%02d".format(hour, minute)
    } else {
        val hour12 = when (hour) {
            0 -> 12
            in 13..23 -> hour - 12
            else -> hour
        }
        val amPm = if (hour < 12) "AM" else "PM"
        "%d:%02d %s".format(hour12, minute, amPm)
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
    // The whole row is the toggle target (canonical Material3 pattern):
    // - full-width hit area, so a tap anywhere on the row toggles — not just
    //   the small switch thumb;
    // - `toggleable` gives immediate ripple/press feedback on tap, while the
    //   switch thumb animates once the persisted state round-trips;
    // - the inner Switch is visual-only (onCheckedChange = null) so a direct
    //   tap on the thumb cannot fire both handlers and double-toggle.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(vertical = TasbiSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = null)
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
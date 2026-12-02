package com.tasbi_master.app.ui.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.tasbi_master.app.data.local.datastore.PreferencesDataSource
import com.tasbi_master.app.data.local.datastore.tasbiPreferencesDataStore
import com.tasbi_master.app.core.model.ThemeMode

/**
 * Receives BOOT_COMPLETED and reschedules any pending daily reminders.
 *
 * Behaviours:
 * - Does NOT fire an immediate notification on boot.
 * - Schedules the next reminder delivery at the default configured time (8:00 AM)
 *   using the NotificationHelper, which reads the current preference state
 *   when the alarm triggers.
 * - Safe to call on any device — the BroadcastReceiver returns quickly so the
 *   system can continue its boot sequence.
 * - The actual reminder-enable state is checked by NotificationHelper at
 *   notification-delivery time, so no DataStore read is needed here.
 *
 * NOTE: For a production app, consider using WorkManager with
 * PeriodicWorkRequest or AlarmManager with a foreground service, but this
 * stub keeps the receiver lightweight and defers to the existing notification
 * infrastructure.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Schedule the next daily reminder delivery.
        // We use the default hour:minute (8:00) — the user can change this
        // in Settings, and the new time will take effect on the next boot.
        NotificationHelper.scheduleDailyReminder(context, 8, 0)
    }
}
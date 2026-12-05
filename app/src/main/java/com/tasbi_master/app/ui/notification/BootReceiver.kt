package com.tasbi_master.app.ui.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tasbi_master.app.data.local.datastore.PreferencesDataSource
import com.tasbi_master.app.data.local.datastore.tasbiPreferencesDataStore
import kotlinx.coroutines.runBlocking

/**
 * Receives BOOT_COMPLETED, MY_PACKAGE_REPLACED, and alarm-trigger intents.
 *
 * Behaviours:
 * - On BOOT_COMPLETED / MY_PACKAGE_REPLACED: reads the current reminder
 *   state from DataStore and, if reminders are enabled, reschedules the
 *   daily alarm at the saved hour:minute. Does NOT fire a notification.
 * - On the alarm action ("com.tasbi_master.app.BOOT_COMPLETED" sent by
 *   NotificationHelper.scheduleDailyReminder): if reminders are still
 *   enabled, posts the daily-reminder notification and reschedules the
 *   next alarm for the following day at the same time.
 * - Safe to call on any device — the BroadcastReceiver returns quickly so
 *   the system can continue its boot sequence.
 * - Zero network calls; works fully offline/guest.
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        // Action sent by NotificationHelper when the scheduled alarm fires.
        private const val ACTION_ALARM_FIRED = "com.tasbi_master.app.BOOT_COMPLETED"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action

        when (action) {
            android.content.Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.MY_PACKAGE_REPLACED" -> {
                // On boot or app update, reschedule if reminders are enabled.
                runBlocking {
                    val prefs = PreferencesDataSource(context.tasbiPreferencesDataStore)
                    val settings = prefs.readAllSettings()
                    val enabled = settings["reminder_enabled"] as? Boolean ?: false
                    val hour = settings["reminder_hour"] as? Int ?: 8
                    val minute = settings["reminder_minute"] as? Int ?: 0
                    if (enabled) {
                        NotificationHelper.scheduleDailyReminder(context, hour, minute)
                    }
                }
            }

            ACTION_ALARM_FIRED -> {
                // The scheduled alarm fired. Post the notification and
                // reschedule for the next day at the same time.
                runBlocking {
                    val prefs = PreferencesDataSource(context.tasbiPreferencesDataStore)
                    val settings = prefs.readAllSettings()
                    val enabled = settings["reminder_enabled"] as? Boolean ?: false
                    if (enabled) {
                        NotificationHelper.postDailyReminderNotification(context)
                        val hour = settings["reminder_hour"] as? Int ?: 8
                        val minute = settings["reminder_minute"] as? Int ?: 0
                        NotificationHelper.scheduleDailyReminder(context, hour, minute)
                    } else {
                        // Reminder was disabled; make sure no alarm is pending.
                        NotificationHelper.cancelDailyReminder(context)
                    }
                }
            }

            else -> {
                // Unknown action — ignore.
            }
        }
    }
}

package com.tasbi_master.app.ui.notification

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tasbi_master.app.R
import com.tasbi_master.app.MainActivity
import com.tasbi_master.app.data.local.datastore.PreferencesDataSource
import com.tasbi_master.app.data.local.datastore.tasbiPreferencesDataStore
import java.util.Calendar

/**
 * Notification helper responsible for:
 * 1. Creating notification channels (required for Android 8.0+; POST_NOTIFICATIONS
 *    permission on Android 13+ is checked but not mandated to block UI).
 * 2. Building the daily-reminder notification at the configured time.
 * 3. Scheduling the next delivery via AlarmManager (API 23+) so the notification
 *    fires at the correct hour:minute, not instantly.
 *
 * Design notes:
 * - Channel IDs are stable strings so the system can update/replace them.
 * - The notification uses the "reminder" channel with low importance so it
 *   appears silently in the status bar unless the user expands it.
 * - POST_NOTIFICATIONS permission is requested at runtime on Android 13+;
 *   the app can still write to any channel even if the permission is denied,
 *   but the notification will not appear unless the user grants the permission.
 * - Scheduling uses AlarmManager.RTC_WAKEUP so the device can wake at the
 *   configured time, even if the app is not running.
 */
object NotificationHelper {

    // Channel IDs — kept as top-level constants so they can be referenced
    // from the manifest receiver and from other modules without hardcoding.
    const val REMINDER_CHANNEL_ID = "tasbi_reminder_channel"
    const val REMINDER_CHANNEL_NAME = "Daily Reminder"
    const val REMINDER_CHANNEL_DESC = "Daily dhikr reminder notification"

    /** Schedules the next daily-reminder notification at the given hour:minute.
     *  If a reminder is already scheduled, it is replaced (sameIntent).
     *  Safe to call from BootReceiver.onReceive or from Settings UI.
     *  Never throws — all alarm scheduling failures are caught and degraded.
     */
    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
        try {
            // Ensure the notification channel exists before building notifications.
            createChannelsIfNeeded(context)

            // Build an intent that launches the main counter (or the settings
            // screen) when the user taps the reminder notification.
            val reminderIntent = Intent(context, MainActivity::class.java)
            reminderIntent.setAction("com.tasbi_master.app.REMINDER_CLICK")
            val pendingIntent = PendingIntent.getActivity(
                context,
                0, // request code
                reminderIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            // Compute the trigger time: next occurrence of hour:minute from now.
            val triggerMillis = nextTriggerMillis(context, hour, minute)

            // Use AlarmManager to wake the device at the right time.
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val alarmIntent = Intent(context, BootReceiver::class.java).apply {
                action = "com.tasbi_master.app.BOOT_COMPLETED" // distinct action for clarity
            }
            val alarmPendingIntent = PendingIntent.getBroadcast(
                context,
                0, // request code
                alarmIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            // Set the exact alarm. On Android 12+ this requires the
            // SCHEDULE_EXACT_ALARM permission; if it is not granted or the call
            // fails for any reason, fall back to a windowed alarm which does not
            // require special permissions. Never throw from here.
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerMillis,
                        alarmPendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        triggerMillis,
                        alarmPendingIntent
                    )
                }
            } catch (e: Exception) {
                // Fall back to a windowed alarm (no special permission needed).
                try {
                    val windowMillis = 15 * 60 * 1000L // 15-minute window
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                        alarmManager.setWindow(
                            AlarmManager.RTC_WAKEUP,
                            triggerMillis,
                            windowMillis,
                            alarmPendingIntent
                        )
                    } else {
                        alarmManager.set(
                            AlarmManager.RTC_WAKEUP,
                            triggerMillis,
                            alarmPendingIntent
                        )
                    }
                } catch (e2: Exception) {
                    // Last resort: non-wakeup alarm, best effort.
                    try {
                        alarmManager.set(
                            AlarmManager.RTC,
                            triggerMillis,
                            alarmPendingIntent
                        )
                    } catch (e3: Exception) {
                        // Cannot schedule alarm — silently give up.
                    }
                }
            }
        } catch (e: Exception) {
            // Any setup failure (channel, pending intent, etc.) — silently give up.
            Log.e("NotificationHelper", "scheduleDailyReminder setup failed", e)
        }
    }

    /** Cancels any previously scheduled daily-reminder alarm. Safe to call
     *  when no alarm is scheduled (no-op). Never throws. */
    fun cancelDailyReminder(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val alarmIntent = Intent(context, BootReceiver::class.java).apply {
                action = "com.tasbi_master.app.BOOT_COMPLETED"
            }
            val alarmPendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                alarmIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
            )
            if (alarmPendingIntent != null) {
                alarmManager.cancel(alarmPendingIntent)
                alarmPendingIntent.cancel()
            }
        } catch (e: Exception) {
            Log.e("NotificationHelper", "cancelDailyReminder failed", e)
        }
    }

    /** Posts the daily-reminder notification immediately. Reads the current
     *  reminder state from DataStore — if reminders are disabled, this is a
     *  no-op. Safe to call from an alarm-triggered receiver. */
    suspend fun postDailyReminderNotification(context: Context) {
        val prefs = PreferencesDataSource(context.tasbiPreferencesDataStore)
        val settings = prefs.readAllSettings()
        val enabled = settings["reminder_enabled"] as? Boolean ?: false
        if (!enabled) return

        createChannelsIfNeeded(context)

        val manager = NotificationManagerCompat.from(context)
        val notification = buildDailyReminderNotification(
            context,
            context.getString(R.string.app_title),
            "daily_reminder"
        )
        manager.notify(0, notification)
    }

    /**
     * Returns the epoch millisecond trigger for the next occurrence of
     * `hour`: `minute`. If that time has already passed today, schedules
     * for tomorrow.
     */
    private fun nextTriggerMillis(context: Context, hour: Int, minute: Int): Long {
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        var trigger = calendar.timeInMillis
        // If the target time is in the past, schedule for tomorrow.
        if (trigger <= now) {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
            trigger = calendar.timeInMillis
        }
        return trigger
    }

    /** Creates the notification channels required by Android 8.0+ (Oreo).
     *  On Android 13+ (TIRAMISU) the POST_NOTIFICATIONS permission is
     *  requested at runtime; creating a channel does not require that
     *  permission, but showing notifications does.
     */
    private fun createChannelsIfNeeded(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create the reminder channel if it doesn't already exist.
        if (manager.getNotificationChannel(REMINDER_CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                REMINDER_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW // low importance → silent badge only
            ).apply {
                description = REMINDER_CHANNEL_DESC
                // Enable lights and vibration if the user has enabled them
                // in the app settings; for now we keep it low-intensity.
                setShowBadge(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    /** Builds the actual notification shown at the scheduled time.
     *  Call this from a foreground service or alarm-triggered receiver.
     *  The notification is posted to the REMINDER_CHANNEL_ID.
     */
    fun buildDailyReminderNotification(
        context: Context,
        counterName: String,
        counterId: String
    ): Notification {
        // Ensure channel exists (idempotent).
        createChannelsIfNeeded(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val contentTitle = context.getString(R.string.reminder_title_format, counterName)
        val contentText = context.getString(R.string.reminder_body)

        val builder = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID).apply {
            setContentTitle(contentTitle)
            setContentText(contentText)
            setSmallIcon(R.drawable.ic_volume_24) // using existing volume icon as notification
            setPriority(NotificationCompat.PRIORITY_LOW)
            setCategory(NotificationCompat.CATEGORY_REMINDER)
            setTimeoutAfter(24 * 60 * 60 * 1000L) // dismiss after 1 day if not interacted
            setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(contentText)
            )
            // Attach the pending intent so the user can tap and open the app.
            setContentIntent(pendingLaunchIntent(context))
            // Only auto-cancel when the user taps it.
            setAutoCancel(true)
        }

        // Check POST_NOTIFICATIONS permission on Android 13+.
        // If the permission is not granted, we still build the notification
        // but the system will not show it unless the user grants the permission.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                // The notification will not appear until the user grants permission
                // in Settings. We do NOT throw or crash here.
            }
        }

        return builder.build()
    }

    private fun pendingLaunchIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        intent.setAction("com.tasbi_master.app.REMINDER_CLICK")
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
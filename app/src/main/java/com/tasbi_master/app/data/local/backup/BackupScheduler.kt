package com.tasbi_master.app.data.local.backup

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Registers the background backup jobs.
 *
 * - A unique 1-hour periodic job retries unsynced changes while the app is not
 *   running.
 * - A unique one-shot job is enqueued when the app moves to the background, so
 *   a pending debounced upload still completes even if the process is killed.
 */
object BackupScheduler {
    private const val PERIODIC_WORK_NAME = "tasbi_periodic_backup"
    private const val FLUSH_WORK_NAME = "tasbi_flush_backup"

    private val connectedOnly: Constraints
        get() = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

    /** Idempotent: KEEP leaves an existing periodic job untouched. */
    fun schedulePeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.HOURS)
            .setConstraints(connectedOnly)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /** Requests an immediate dirty-state check/upload (network-gated). */
    fun enqueueFlush(context: Context) {
        val request = OneTimeWorkRequestBuilder<BackupWorker>()
            .setConstraints(connectedOnly)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            FLUSH_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

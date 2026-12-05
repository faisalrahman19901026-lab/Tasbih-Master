package com.tasbi_master.app.data.local.backup

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth

/**
 * WorkManager fallback for auto-backup.
 *
 * Runs from the 1-hour periodic job or the one-shot background flush. It only
 * uploads when a Firebase user is signed in, the device is online, and the
 * persisted dirty flag says local data changed since the last successful
 * backup. Offline/failed runs return retry and keep the dirty flag set.
 */
class BackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            if (FirebaseAuth.getInstance().currentUser == null) {
                Log.d(TAG, "Skipping backup: signed out")
                return Result.success()
            }
            if (!NetworkStatus.isOnline(applicationContext)) {
                Log.d(TAG, "Skipping backup: offline")
                return Result.retry()
            }

            when (BackupRunner.runBackup(applicationContext, force = false)) {
                BackupResult.SUCCESS,
                BackupResult.CLEAN,
                BackupResult.NOT_SIGNED_IN -> Result.success()

                BackupResult.OFFLINE -> Result.retry()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Background backup failed; will retry", e)
            Result.retry()
        }
    }

    private companion object {
        private const val TAG = "BackupWorker"
    }
}

package com.tasbi_master.app.data.local.backup

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.tasbi_master.app.data.local.FirestoreBackupService
import com.tasbi_master.app.data.local.datastore.PreferencesDataSource
import com.tasbi_master.app.data.local.datastore.tasbiPreferencesDataStore
import com.tasbi_master.app.data.local.db.TasbiDatabase
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Outcome of an automatic or manual backup attempt. */
enum class BackupResult {
    /** Snapshot uploaded and Firestore acknowledged the write. */
    SUCCESS,

    /** Nothing to upload: the dirty flag was already clear. */
    CLEAN,

    /** No network connection; the dirty flag is kept for a later retry. */
    OFFLINE,

    /** No Firebase user is signed in. */
    NOT_SIGNED_IN
}

/**
 * Serialises cloud backup and restore work for the whole process.
 *
 * The debounced in-app backup, the manual buttons, and the WorkManager worker
 * all go through this object, so two uploads can never race each other and an
 * auto-backup can never run in the middle of a restore (which would create a
 * restore -> backup -> restore loop).
 */
object BackupRunner {
    private const val TAG = "BackupRunner"

    private val mutex = Mutex()

    /** True while a cloud restore is applying data locally. */
    @Volatile
    var restoreInProgress: Boolean = false
        private set

    /**
     * Uploads the current snapshot when the local state is dirty (or when
     * [force] is true, used by the manual "Back up now" action).
     */
    suspend fun runBackup(context: Context, force: Boolean): BackupResult = mutex.withLock {
        val user = FirebaseAuth.getInstance().currentUser
            ?: return@withLock BackupResult.NOT_SIGNED_IN
        val prefs = PreferencesDataSource(context.tasbiPreferencesDataStore)

        if (!force && !prefs.backupDirtyNow(user.uid)) {
            return@withLock BackupResult.CLEAN
        }
        if (!NetworkStatus.isOnline(context)) {
            Log.d(TAG, "Backup deferred: device is offline")
            return@withLock BackupResult.OFFLINE
        }

        val snapshot = LocalBackupStore(
            TasbiDatabase.getInstance(context),
            prefs
        ).capture()
        FirestoreBackupService().backupSnapshot(user.uid, snapshot)
        prefs.markBackupClean()
        Log.d(TAG, "Backup uploaded for ${user.uid}")
        BackupResult.SUCCESS
    }

    /**
     * Runs [block] with auto-backup paused. Any debounced or WorkManager backup
     * waits on [mutex] and then sees a clean state, so it becomes a no-op.
     */
    suspend fun <T> runRestore(block: suspend () -> T): T = mutex.withLock {
        restoreInProgress = true
        try {
            block()
        } finally {
            restoreInProgress = false
        }
    }
}

/** Small connectivity helper shared by the in-app flow and the worker. */
internal object NetworkStatus {
    fun isOnline(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? ConnectivityManager ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

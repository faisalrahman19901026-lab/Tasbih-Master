package com.tasbi_master.app.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.tasbi_master.app.data.local.FirestoreBackupService
import com.tasbi_master.app.data.local.GoogleSignInManager
import com.tasbi_master.app.data.local.awaitResult
import com.tasbi_master.app.data.local.backup.BackupResult
import com.tasbi_master.app.data.local.backup.BackupRunner
import com.tasbi_master.app.data.local.backup.BackupScheduler
import com.tasbi_master.app.data.local.backup.BackupSnapshot
import com.tasbi_master.app.data.local.backup.LocalBackupStore
import com.tasbi_master.app.data.local.backup.NetworkStatus
import com.tasbi_master.app.data.local.db.TasbiDatabase
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.tasbi_master.app.core.model.SyncChoice
import com.tasbi_master.app.core.model.TimeFormat
import com.tasbi_master.app.data.local.datastore.PreferencesDataSource
import com.tasbi_master.app.data.local.datastore.tasbiPreferencesDataStore
import com.tasbi_master.app.ui.notification.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Outcome of the post-sign-in cloud-sync decision. */
internal enum class SignInSyncResult {
    /** A cloud snapshot existed and was applied locally. */
    RESTORED,

    /** No cloud snapshot; local data was kept (offline-first sign-in). */
    KEPT_LOCAL,

    /** No cloud snapshot and this was an account switch: local data was reset. */
    RESET_FOR_NEW_ACCOUNT,

    /** Cloud state could not be determined (already attempted or error). */
    UNKNOWN
}

/**
 * The sync decision rules for a completed sign-in, as a pure function so the
 * account-switch contract is unit-testable.
 *
 * 1. The account has a cloud backup        -> apply the backup (RESTORED).
 * 2. No backup and no previous account     -> keep local data (offline work).
 * 3. No backup and the same account again  -> keep local data.
 * 4. No backup and a different previous    -> reset local data (fresh start).
 */
internal fun resolveSignInSyncAction(
    previousUid: String?,
    newUid: String,
    hasCloudBackup: Boolean
): SignInSyncResult {
    return when {
        hasCloudBackup -> SignInSyncResult.RESTORED
        previousUid == null || previousUid == newUid -> SignInSyncResult.KEPT_LOCAL
        else -> SignInSyncResult.RESET_FOR_NEW_ACCOUNT
    }
}

/**
 * What the Settings -> Backup & sync card should show for the account row.
 *
 * The app can hold the Google account (Google Sign-In) and the Firebase user
 * independently. A connected Google account is enough to show the address,
 * while [SettingsState.currentUserId] decides whether backup actions are live.
 */
internal data class ConnectedAccount(
    val isConnected: Boolean,
    val email: String?
)

/**
 * Resolves the connected account for Settings.
 *
 * - Firebase Auth is the authoritative source for the backup uid/address.
 * - When Firebase has no user (session lost, upgrade install, sign-in still in
 *   flight), the connected Google account still counts, so the UI never falls
 *   back to the "offline mode" card while a Gmail address is connected.
 * - Blank emails are treated as unknown so an empty address is never shown.
 */
internal fun resolveConnectedAccount(
    googleSignInConnected: Boolean,
    firebaseUid: String?,
    firebaseEmail: String?,
    googleEmail: String?
): ConnectedAccount {
    val resolvedEmail = firebaseEmail?.takeIf { it.isNotBlank() }
        ?: googleEmail?.takeIf { it.isNotBlank() }
    return ConnectedAccount(
        isConnected = firebaseUid != null || googleSignInConnected || resolvedEmail != null,
        email = resolvedEmail
    )
}

data class SettingsState(
    val soundCount: Boolean = true,
    val soundRound: Boolean = true,
    val vibrationCount: Boolean = true,
    val vibrationRound: Boolean = true,
    val vibrationIntensity: Int = 1,
    val roundAlert: Boolean = true,
    val displayShowName: Boolean = true,
    val displayShowRounds: Boolean = true,
    val displayShowLapLimit: Boolean = true,
    val displayShowPercent: Boolean = true,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val timeFormat: TimeFormat = TimeFormat.H12,
    val volumeButtonCounting: Boolean = false,
    val currentUserId: String? = null,
    val currentUserEmail: String? = null,
    val isSignedIn: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private companion object {
        private const val TAG = "SettingsViewModel"

        /** Max wait on the synchronous GMS account lookup before falling back to false. */
        private const val GOOGLE_SIGN_IN_TIMEOUT_MS = 2_000L

        /** Coalesces rapid counter taps into one Firestore write. */
        private const val AUTO_BACKUP_DEBOUNCE_MS = 2_500L

        /** Ignore DataStore/Room emissions produced by a restore for this long. */
        private const val POST_RESTORE_SUPPRESS_MS = 4_000L

        /** Backup bookkeeping keys are not user data and must not trigger backups. */
        private const val BACKUP_METADATA_PREFIX = "backup_"
    }

    private val prefs = PreferencesDataSource(application.tasbiPreferencesDataStore)
    private val googleSignInManager = GoogleSignInManager(application.applicationContext)
    private val appContext = application.applicationContext
    private val database = TasbiDatabase.getInstance(application)
    private val firestoreBackupService = FirestoreBackupService()
    private val localBackupStore = LocalBackupStore(database, prefs)

    // Firebase Auth instance for getting the uid used as the Firestore document key
    private val firebaseAuth = FirebaseAuth.getInstance()

    /**
     * Sign-in auto-restore guards.
     *
     * [autoRestoreAttempted] makes the automatic restore run at most once per
     * Firebase user per process, so an AuthStateListener/combine re-emission
     * can never start duplicate restores or an endless restore loop. The set is
     * cleared when switching accounts so the newly selected account restores.
     */
    private val autoRestoreMutex = Mutex()
    private val autoRestoreAttempted = mutableSetOf<String>()

    // ---- Debounced auto-backup state ----

    /** Pending debounce job for the latest local change. */
    private var debounceJob: Job? = null

    /** True from the first local change until a successful upload/restore. */
    @Volatile
    private var pendingChanges = false

    /** True while this ViewModel is applying a restore (guards change tracking). */
    @Volatile
    private var isRestoring = false

    /** True while signing out / switching Google accounts. */
    @Volatile
    private var isSwitchingAccount = false

    /** Suppresses trailing emissions produced by a just-finished restore. */
    @Volatile
    private var suppressAutoBackupUntil = 0L

    /** True once the persisted dirty flag has been set for the current burst. */
    @Volatile
    private var dirtyMarked = false

    /** Increments on every local change; detects changes during an upload. */
    @Volatile
    private var changeVersion = 0L

    /**
     * Emits after the old Google session is fully signed out, so the Settings
     * screen can launch the account picker at the right moment.
     */
    private val _switchAccountReady = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val switchAccountReady: SharedFlow<Unit> = _switchAccountReady.asSharedFlow()

    /** Google Sign-In intent for launching the account picker from the UI. */
    val signInIntent: Intent
        get() = googleSignInManager.signInIntent()

    /**
     * Google sign-in state as a safe source for the [settings] combine.
     *
     * `GoogleSignIn.getLastSignedInAccount` is a synchronous Play Services
     * binder call; on devices with missing, outdated or wedged GMS it can
     * block for a very long time (or forever). Because `combine` waits for
     * EVERY source flow to emit before producing its first value, that call
     * previously stalled the whole settings StateFlow — every DataStore write
     * still succeeded, but the UI never updated. This source therefore starts
     * as `false` (matching [SettingsState] defaults, so the combine's first
     * emission never depends on GMS at all) and is filled in asynchronously
     * on `Dispatchers.IO` with a short timeout and try/catch. It can never
     * hang, never throw, and never stall the combine. A MutableStateFlow is
     * used so "Switch account" can flip it back to false immediately.
     */
    private val googleSignInState = MutableStateFlow(false)

    /**
     * Email of the Google account connected to this app (Google Sign-In).
     *
     * Kept separately from the Firebase email so Settings can always show the
     * connected Gmail address — including while Firebase Auth is restoring its
     * session or when the Firebase user is missing but the Google account is
     * still connected (backup is then re-established automatically).
     */
    private val googleAccountEmail = MutableStateFlow<String?>(null)

    /** Guards the one-shot silent Firebase re-auth for an already-connected account. */
    @Volatile
    private var autoHealAttempted = false

    /** Reactive Firebase Auth user id — emits whenever sign-in state changes. */
    private val _firebaseUserId = MutableStateFlow<String?>(null)
    val firebaseUserId: StateFlow<String?> = _firebaseUserId.asStateFlow()

    /** Reactive signed-in Gmail address shown in Settings -> Backup & sync. */
    private val _firebaseUserEmail = MutableStateFlow<String?>(null)
    val firebaseUserEmail: StateFlow<String?> = _firebaseUserEmail.asStateFlow()

    /** Backup status: "idle", "backuping", "restoring", "backed_up", "restored", "error", "offline". */
    private val _backupStatus = MutableStateFlow<String>(
        if (FirebaseAuth.getInstance().currentUser != null) "idle" else "offline"
    )
    val backupStatus: StateFlow<String> = _backupStatus.asStateFlow()

    /** Backup error message, or null when no error. */
    private val _backupError = MutableStateFlow<String?>(null)
    val backupError: StateFlow<String?> = _backupError.asStateFlow()

    /**
     * Fingerprint of user-visible DataStore values (backup bookkeeping keys are
     * excluded). Emits only when an actual preference changes, so marking the
     * dirty flag can never schedule another backup.
     */
    private val preferenceContentFingerprint: Flow<Map<String, Any>> = prefs.preferences
        .map { preferences ->
            preferences.asMap().entries.associate { it.key.name to it.value }
        }
        .map { values -> values.filterKeys { !it.startsWith(BACKUP_METADATA_PREFIX) } }
        .distinctUntilChanged()

    /**
     * Fingerprint of counter rows (counts, targets, names, order, active flag).
     * Emits whenever a tap, round, target edit or counter change is committed.
     */
    private val counterFingerprint: Flow<String> = database.counterDao().observeRows()
        .map { rows ->
            rows.joinToString(separator = "|") { row ->
                val c = row.counter
                "${c.id}:${c.count}:${c.completedRounds}:${c.target}:" +
                    "${c.name}:${c.arabicText}:${c.sortOrder}:${c.isActive}:${c.isArchived}"
            }
        }
        .distinctUntilChanged()

    init {
        _firebaseUserId.value = firebaseAuth.currentUser?.uid
        _firebaseUserEmail.value = firebaseAuth.currentUser?.email
        firebaseAuth.addAuthStateListener { auth ->
            _firebaseUserId.value = auth.currentUser?.uid
            _firebaseUserEmail.value = auth.currentUser?.email
            if (auth.currentUser != null && _backupStatus.value == "offline") {
                _backupStatus.value = "idle"
            }
        }
        // Best-effort GMS check without blocking the settings combine. The same
        // pass caches the connected Gmail address and, when a Google account is
        // still connected but the Firebase session is missing, re-establishes
        // that session silently so its backup becomes usable again.
        viewModelScope.launch {
            val connected = withTimeoutOrNull(GOOGLE_SIGN_IN_TIMEOUT_MS) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        googleSignInManager.isSignedIn() to googleSignInManager.lastSignedInEmail()
                    }.getOrDefault(false to null)
                }
            } ?: (false to null)
            googleSignInState.value = connected.first
            googleAccountEmail.value = connected.second
            if (connected.first && firebaseAuth.currentUser == null) {
                healFirebaseSessionForConnectedAccount()
            }
        }
        // Upgrade path: an install that was already signed in before this
        // marker existed must record its current account, otherwise the next
        // real account switch would be mistaken for a first-time sign-in and
        // would keep the old account's data.
        viewModelScope.launch {
            val currentUid = firebaseAuth.currentUser?.uid
            if (currentUid != null && prefs.lastSignedInUidNow() == null) {
                prefs.setLastSignedInUid(currentUid)
            }
        }
        startAutoBackupObserver()
    }

    /** First-launch sync choice: OFFLINE or GMAIL (null until chosen). */
    val syncChoice: Flow<SyncChoice?> = prefs.syncChoice

    val settings: StateFlow<SettingsState> = combine<Any?, SettingsState>(
        prefs.soundCount, prefs.soundRound, prefs.vibrationCount, prefs.vibrationRound,
        prefs.vibrationIntensity, prefs.roundAlert,
        prefs.displayShowName, prefs.displayShowRounds, prefs.displayShowLapLimit, prefs.displayShowPercent,
        prefs.reminderEnabled, prefs.reminderHour, prefs.reminderMinute, prefs.volumeButtonCounting,
        googleSignInState,
        firebaseUserId,
        _firebaseUserEmail,
        prefs.timeFormat,
        googleAccountEmail
    ) { values ->
        // values order matches combine inputs
        val iv = values[0] as Boolean
        val sv = values[1] as Boolean
        val vv = values[2] as Boolean
        val rv = values[3] as Boolean
        val vit = values[4] as Int
        val ra = values[5] as Boolean
        val dsn = values[6] as Boolean
        val dsr = values[7] as Boolean
        val dsl = values[8] as Boolean
        val dsp = values[9] as Boolean
        val re = values[10] as Boolean
        val rh = values[11] as Int
        val rm = values[12] as Int
        val vb = values[13] as Boolean
        val si = values[14] as Boolean
        val uid = values[15] as String?
        val email = values[16] as String?
        val tf = values[17] as TimeFormat
        val gmsEmail = values[18] as String?
        val account = resolveConnectedAccount(
            googleSignInConnected = si,
            firebaseUid = uid,
            firebaseEmail = email,
            googleEmail = gmsEmail
        )
        SettingsState(
            soundCount = iv,
            soundRound = sv,
            vibrationCount = vv,
            vibrationRound = rv,
            vibrationIntensity = vit,
            roundAlert = ra,
            displayShowName = dsn,
            displayShowRounds = dsr,
            displayShowLapLimit = dsl,
            displayShowPercent = dsp,
            reminderEnabled = re,
            reminderHour = rh,
            reminderMinute = rm,
            timeFormat = tf,
            volumeButtonCounting = vb,
            // A connected Google account alone counts as signed in for the UI so
            // Settings never falls back to "offline mode" while an account is
            // connected; the Firebase uid still gates the backup actions.
            isSignedIn = account.isConnected,
            currentUserId = uid,
            currentUserEmail = account.email
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsState()
    )

    // setters
    fun setSoundCount(v: Boolean) = viewModelScope.launch { prefs.setSoundCount(v) }
    fun setSoundRound(v: Boolean) = viewModelScope.launch { prefs.setSoundRound(v) }
    fun setVibrationCount(v: Boolean) = viewModelScope.launch { prefs.setVibrationCount(v) }
    fun setVibrationRound(v: Boolean) = viewModelScope.launch { prefs.setVibrationRound(v) }
    fun setVibrationIntensity(v: Int) = viewModelScope.launch { prefs.setVibrationIntensity(v) }
    fun setRoundAlert(v: Boolean) = viewModelScope.launch { prefs.setRoundAlert(v) }
    fun setDisplayShowName(v: Boolean) = viewModelScope.launch { prefs.setDisplayShowName(v) }
    fun setDisplayShowRounds(v: Boolean) = viewModelScope.launch { prefs.setDisplayShowRounds(v) }
    fun setDisplayShowLapLimit(v: Boolean) = viewModelScope.launch { prefs.setDisplayShowLapLimit(v) }
    fun setDisplayShowPercent(v: Boolean) = viewModelScope.launch { prefs.setDisplayShowPercent(v) }
    fun setReminderEnabled(v: Boolean) = viewModelScope.launch {
        try {
            prefs.setReminderEnabled(v)
            if (v) {
                // Read the just-committed values from DataStore itself — the
                // `settings` StateFlow may still hold the pre-write snapshot
                // until combine re-emits, so it can be stale here.
                val hour = prefs.reminderHour.first()
                val minute = prefs.reminderMinute.first()
                NotificationHelper.scheduleDailyReminder(appContext, hour, minute)
            } else {
                NotificationHelper.cancelDailyReminder(appContext)
            }
        } catch (e: Exception) {
            Log.e("SettingsViewModel", "Reminder toggle failed", e)
        }
    }

    fun setReminderTime(h: Int, m: Int) = viewModelScope.launch {
        try {
            prefs.setReminderTime(h, m)
            // Authoritative read of the just-committed enabled flag — a stale
            // settings.value snapshot could miss an enable that happened
            // moments ago and skip the reschedule entirely.
            val enabled = prefs.reminderEnabled.first()
            if (enabled) {
                NotificationHelper.cancelDailyReminder(appContext)
                NotificationHelper.scheduleDailyReminder(appContext, h, m)
            }
        } catch (e: Exception) {
            Log.e("SettingsViewModel", "Reminder time save failed", e)
        }
    }
    fun setVolumeButtonCounting(v: Boolean) = viewModelScope.launch { prefs.setVolumeButtonCounting(v) }

    /** Persists the reminder clock display format (12h/24h). Scheduling stays 0..23. */
    fun setTimeFormat(format: TimeFormat) = viewModelScope.launch { prefs.setTimeFormat(format) }

    /** Records the user's first-launch backup/sync choice (OFFLINE or GMAIL). */
    fun setSyncChoice(choice: SyncChoice) = viewModelScope.launch {
        prefs.setSyncChoice(choice)
    }

    // ---- Backup/Restore Actions ----

    /**
     * User-initiated backup: captures counters, sessions, count events and
     * DataStore settings, then writes the whole snapshot to
     * `users/{uid}/backup/state`.
     */
    fun backupNow() {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            _backupStatus.value = "offline"
            _backupError.value = "Not signed in. Sign in with Google to back up."
            return
        }

        viewModelScope.launch {
            _backupStatus.value = "backuping"
            _backupError.value = null
            try {
                // Goes through BackupRunner so a manual backup can never race
                // the debounced auto-backup or a restore.
                when (BackupRunner.runBackup(appContext, force = true)) {
                    BackupResult.SUCCESS -> {
                        _backupStatus.value = "backed_up"
                        dirtyMarked = false
                        pendingChanges = false
                        Log.d(TAG, "Backup completed for user: $uid")
                    }
                    BackupResult.OFFLINE -> {
                        _backupStatus.value = "offline"
                        _backupError.value = "You are offline. The backup will retry automatically."
                    }
                    BackupResult.NOT_SIGNED_IN -> {
                        _backupStatus.value = "offline"
                        _backupError.value = "Not signed in. Sign in with Google to back up."
                    }
                    BackupResult.CLEAN -> _backupStatus.value = "idle"
                }
            } catch (e: Exception) {
                _backupStatus.value = "error"
                _backupError.value = e.message ?: "Backup failed"
                Log.e(TAG, "Backup failed for user: $uid", e)
            }
        }
    }

    /**
     * User-initiated restore: reads the cloud snapshot and replaces local
     * counters/sessions/count events (inside a Room transaction) and DataStore
     * settings, so the counters and Statistics screens reflect the backup
     * immediately.
     */
    fun restoreFromCloud() {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            viewModelScope.launch {
                _backupStatus.value = "offline"
                _backupError.value = "Not signed in. Sign in with Google to restore."
            }
            return
        }

        viewModelScope.launch {
            _backupStatus.value = "restoring"
            _backupError.value = null
            try {
                val restored = BackupRunner.runRestore {
                    val snapshot = firestoreBackupService.fetchSnapshot(uid)
                    if (snapshot != null) {
                        applyRestoredSnapshot(snapshot)
                        true
                    } else {
                        false
                    }
                }
                if (restored) {
                    _backupStatus.value = "restored"
                    Log.d(TAG, "Restore completed for user: $uid")
                } else {
                    _backupStatus.value = "no_backup"
                    _backupError.value = null
                    Log.d(TAG, "No backup data found for user: $uid")
                }
            } catch (e: Exception) {
                _backupStatus.value = "error"
                _backupError.value = e.message ?: "Restore failed"
                Log.e(TAG, "Restore failed for user: $uid", e)
            }
        }
    }

    /**
     * Cloud sync right after a successful Google sign-in.
     *
     * Three cases are handled:
     *
     * 1. A snapshot exists for [uid] -> it is applied (counters, sessions,
     *    events and settings), so the selected account's data is shown.
     * 2. No snapshot and this is an account switch (the install was previously
     *    signed in as a different uid) -> local counters/settings are reset to
     *    fresh defaults so the previous account's data is not carried over.
     *    Nothing is marked dirty, so no empty snapshot is uploaded.
     * 3. No snapshot and this is the first-ever sign-in after offline use
     *    (no previous uid) -> local data is kept and uploaded to the account,
     *    so offline work is never lost.
     *
     * [autoRestoreAttempted] plus [autoRestoreMutex] ensure this runs at most
     * once per uid per process, so AuthStateListener and StateFlow
     * re-emissions cannot trigger a restore loop.
     */
    private suspend fun syncAfterSignIn(uid: String): SignInSyncResult {
        val shouldAttempt = autoRestoreMutex.withLock {
            autoRestoreAttempted.add(uid)
        }
        if (!shouldAttempt) return SignInSyncResult.UNKNOWN

        val previousUid = prefs.lastSignedInUidNow()
        val isAccountSwitch = previousUid != null && previousUid != uid

        _backupStatus.value = "restoring"
        _backupError.value = null
        try {
            return BackupRunner.runRestore {
                val snapshot = firestoreBackupService.fetchSnapshot(uid)
                val action = resolveSignInSyncAction(previousUid, uid, snapshot != null)
                when (action) {
                    SignInSyncResult.RESTORED -> {
                        // Guaranteed non-null by the RESOLVE rule above; the
                        // fallback keeps the compiler's null-safety happy.
                        val cloud = snapshot ?: return@runRestore SignInSyncResult.UNKNOWN
                        val countersApplied = applyRestoredSnapshot(cloud)
                        if (isAccountSwitch && !countersApplied) {
                            // Legacy settings-only backup: this account has no
                            // counter rows in the cloud, so freshen the local
                            // counters instead of leaving the previous
                            // account's counts on screen.
                            localBackupStore.resetToFreshState()
                            Log.d(TAG, "Switch backup had no counters; counters reset for $uid")
                        }
                        prefs.setLastSignedInUid(uid)
                        _backupStatus.value = "restored"
                        Log.d(
                            TAG,
                            "Auto-restore completed for $uid: ${cloud.counters.size} counters, " +
                                "${cloud.events.size} events, ${cloud.settings.size} settings"
                        )
                        SignInSyncResult.RESTORED
                    }

                    SignInSyncResult.RESET_FOR_NEW_ACCOUNT -> {
                        resetLocalDataForNewAccount()
                        prefs.setLastSignedInUid(uid)
                        _backupStatus.value = "no_backup"
                        Log.d(
                            TAG,
                            "Switched from $previousUid to $uid with no cloud backup; " +
                                "local data reset to defaults"
                        )
                        SignInSyncResult.RESET_FOR_NEW_ACCOUNT
                    }

                    SignInSyncResult.KEPT_LOCAL -> {
                        // First-ever sign-in after offline use (or the same
                        // account signing in again): keep the local data.
                        prefs.setLastSignedInUid(uid)
                        _backupStatus.value = "idle"
                        Log.d(TAG, "Auto-restore skipped: no cloud backup for $uid; keeping local data")
                        SignInSyncResult.KEPT_LOCAL
                    }

                    // resolveSignInSyncAction never returns UNKNOWN; the
                    // branch exists for exhaustiveness and safety.
                    SignInSyncResult.UNKNOWN -> SignInSyncResult.UNKNOWN
                }
            }
        } catch (e: Exception) {
            _backupStatus.value = "error"
            _backupError.value = e.message ?: "Restore failed"
            Log.e(TAG, "Auto-restore failed for user: $uid", e)
            // Allow a later sign-in/retry to pull this account's backup instead
            // of treating the failed attempt as final for the whole process.
            autoRestoreMutex.withLock { autoRestoreAttempted.remove(uid) }
            // Unknown cloud state: do not upload local data over it.
            return SignInSyncResult.UNKNOWN
        }
    }

    /**
     * Wipes counters/sessions/events and returns DataStore settings to their
     * first-install defaults for a newly selected account with no backup.
     *
     * Runs while auto-backup is suppressed and leaves the dirty flag clear, so
     * the reset itself is never uploaded. The next upload only happens after
     * the user makes a real change.
     */
    private suspend fun resetLocalDataForNewAccount() {
        isRestoring = true
        suppressAutoBackupUntil = System.currentTimeMillis() + POST_RESTORE_SUPPRESS_MS
        try {
            localBackupStore.resetToFreshState()
            prefs.resetUserSettingsToDefaults()
            rescheduleReminderAfterRestore()
            dirtyMarked = false
            pendingChanges = false
        } finally {
            isRestoring = false
        }
    }

    /**
     * Applies a cloud snapshot to Room + DataStore while auto-backup is
     * suppressed, then marks the cloud copy clean so the restore itself is not
     * uploaded straight back to Firestore.
     *
     * Returns true when counter/event rows were replaced, false when the
     * snapshot carried no counter data (legacy settings-only backup).
     */
    private suspend fun applyRestoredSnapshot(snapshot: BackupSnapshot): Boolean {
        isRestoring = true
        suppressAutoBackupUntil = System.currentTimeMillis() + POST_RESTORE_SUPPRESS_MS
        try {
            val countersApplied = localBackupStore.apply(snapshot)
            prefs.markBackupClean()
            rescheduleReminderAfterRestore()
            dirtyMarked = false
            pendingChanges = false
            return countersApplied
        } finally {
            isRestoring = false
        }
    }

    /** Re-registers (or cancels) the daily reminder using the restored settings. */
    private suspend fun rescheduleReminderAfterRestore() {
        try {
            val enabled = prefs.reminderEnabled.first()
            if (enabled) {
                NotificationHelper.scheduleDailyReminder(
                    appContext,
                    prefs.reminderHour.first(),
                    prefs.reminderMinute.first()
                )
            } else {
                NotificationHelper.cancelDailyReminder(appContext)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Reminder reschedule after restore failed", e)
        }
    }

    /** Clear backup status and error state. */
    fun clearBackupStatus() {
        _backupStatus.value = if (firebaseAuth.currentUser?.uid != null) "idle" else "offline"
        _backupError.value = null
    }

    /**
     * Complete Google Sign-In by bridging the Google account to Firebase Auth.
     *
     * The account must carry an OAuth ID token (see [GoogleSignInManager], which
     * requests it via `requestIdToken(webClientId)`). The Firebase call is
     * awaited so a failure is logged with its exact error code and surfaced in
     * Settings instead of disappearing silently. Firebase Auth state updates
     * reactively through [firebaseUserId] on success.
     */
    fun signInWithGoogle(account: GoogleSignInAccount) = viewModelScope.launch {
        completeGoogleSignIn(account)
    }

    /**
     * Suspend body of the sign-in flow, shared by the interactive picker and the
     * silent re-authentication of an already-connected account.
     */
    private suspend fun completeGoogleSignIn(account: GoogleSignInAccount) {
        // The connected address is known before Firebase answers, so Settings can
        // show it immediately (and keep showing it if Firebase sign-in fails).
        googleAccountEmail.value = account.email ?: googleAccountEmail.value
        googleSignInState.value = true

        val idToken = account.idToken
        if (idToken.isNullOrBlank()) {
            val message = "Google sign-in returned no ID token. " +
                "Check that the OAuth web client id and SHA-1 are configured."
            Log.e(TAG, message)
            _backupStatus.value = "error"
            _backupError.value = message
            return
        }

        try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = firebaseAuth.signInWithCredential(credential).awaitResult()
            val user = authResult.user
            val uid = user?.uid
            _firebaseUserId.value = uid
            _firebaseUserEmail.value = user?.email
            Log.d(TAG, "Google sign-in succeeded: $uid (${user?.email})")
            _backupStatus.value = "idle"
            _backupError.value = null

            // Sign-in auto-sync: restore an existing backup, reset for a new
            // account with no backup, or keep offline work on first sign-in.
            // Guarded to run once per uid per process.
            if (uid != null) {
                when (syncAfterSignIn(uid)) {
                    SignInSyncResult.RESTORED -> Unit // Restored from cloud.
                    SignInSyncResult.RESET_FOR_NEW_ACCOUNT -> Unit // Fresh account state.
                    SignInSyncResult.KEPT_LOCAL -> {
                        // Offline-first sign-in: keep local work and upload it
                        // so the account has a backup from now on.
                        prefs.markBackupDirty(uid)
                        dirtyMarked = true
                        scheduleAutoBackup(uid)
                    }
                    SignInSyncResult.UNKNOWN -> Unit // Already attempted or cloud state unknown.
                }
            }
        } catch (e: FirebaseAuthException) {
            val message = "Google sign-in failed (${e.errorCode})"
            Log.e(TAG, "$message: ${e.message}", e)
            _backupStatus.value = "error"
            _backupError.value = message
        } catch (e: Exception) {
            Log.e(TAG, "Google sign-in failed", e)
            _backupStatus.value = "error"
            _backupError.value = e.message ?: "Google sign-in failed"
        }
    }

    /**
     * Rebuilds the Firebase session for a Google account that is still connected
     * to this app but has no live Firebase user.
     *
     * This is the case where Google Sign-In reports an account (so the user is
     * "signed in"), but `FirebaseAuth.currentUser` is null — e.g. an install
     * that connected Google before the Firebase bridge existed, or a session
     * that was lost. Previously that state fell through to the
     * "Backup unavailable in offline mode" card and nothing ever re-established
     * the session, so backup stayed stuck forever.
     *
     * Runs at most once per process, never while switching accounts, and takes
     * the normal [completeGoogleSignIn] path so the account's cloud backup is
     * pulled in.
     */
    private suspend fun healFirebaseSessionForConnectedAccount() {
        if (autoHealAttempted) return
        autoHealAttempted = true
        if (isSwitchingAccount || firebaseAuth.currentUser != null) return

        val account = googleSignInManager.silentSignInAccount() ?: return
        if (isSwitchingAccount || firebaseAuth.currentUser != null) return

        googleAccountEmail.value = account.email ?: googleAccountEmail.value
        Log.d(TAG, "Re-establishing Firebase session for connected Google account")
        completeGoogleSignIn(account)
    }

    // ---- Debounced auto-backup ----

    /**
     * Watches every user-visible data source (settings, counters, session rows
     * and count-event rows) and schedules one coalesced upload per burst of
     * changes. The initial emission is dropped, so opening the app never
     * triggers a backup by itself.
     */
    private fun startAutoBackupObserver() {
        viewModelScope.launch {
            combine(
                preferenceContentFingerprint,
                counterFingerprint,
                database.sessionDao().observeAll().map { sessions ->
                    sessions.joinToString(separator = "|") { "${it.id}:${it.endedAt}" }
                },
                database.countEventDao().observeCount()
            ) { _, _, _, _ -> Unit }
                .drop(1)
                .collect { onLocalDataChanged() }
        }
    }

    /**
     * Persists the dirty flag immediately (so a background flush can retry if
     * the process dies) and restarts the debounce timer for the upload.
     */
    private suspend fun onLocalDataChanged() {
        if (isRestoring || isSwitchingAccount || BackupRunner.restoreInProgress) return
        if (System.currentTimeMillis() < suppressAutoBackupUntil) return
        val uid = firebaseAuth.currentUser?.uid ?: return

        if (!dirtyMarked || !prefs.backupDirtyNow(uid)) {
            prefs.markBackupDirty(uid)
            dirtyMarked = true
        }
        changeVersion++
        pendingChanges = true
        scheduleAutoBackup(uid)
    }

    /** Coalesces rapid taps/changes into a single Firestore write. */
    private fun scheduleAutoBackup(uid: String) {
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(AUTO_BACKUP_DEBOUNCE_MS)
            // The upload must not be cancellable by the next local change.
            debounceJob = null
            performAutoBackup(uid)
        }
    }

    private suspend fun performAutoBackup(uid: String) {
        if (isRestoring || isSwitchingAccount || BackupRunner.restoreInProgress) return
        if (System.currentTimeMillis() < suppressAutoBackupUntil) return
        if (firebaseAuth.currentUser?.uid != uid) return

        if (!NetworkStatus.isOnline(appContext)) {
            // Keep the dirty flag; WorkManager retries when connectivity returns.
            _backupStatus.value = "offline"
            return
        }

        val versionAtStart = changeVersion
        _backupStatus.value = "backuping"
        try {
            when (BackupRunner.runBackup(appContext, force = false)) {
                BackupResult.SUCCESS -> {
                    _backupError.value = null
                    if (changeVersion != versionAtStart) {
                        // A newer change landed while the upload was running.
                        // Keep the state dirty and upload again after debounce.
                        prefs.markBackupDirty(uid)
                        dirtyMarked = true
                        pendingChanges = true
                        _backupStatus.value = "idle"
                        scheduleAutoBackup(uid)
                    } else {
                        _backupStatus.value = "backed_up"
                        dirtyMarked = false
                        pendingChanges = false
                    }
                }
                BackupResult.CLEAN -> {
                    dirtyMarked = false
                    pendingChanges = false
                    if (_backupStatus.value == "backuping") _backupStatus.value = "idle"
                }
                BackupResult.OFFLINE -> _backupStatus.value = "offline"
                BackupResult.NOT_SIGNED_IN -> {
                    if (_backupStatus.value == "backuping") _backupStatus.value = "offline"
                }
            }
        } catch (e: Exception) {
            _backupStatus.value = "error"
            _backupError.value = e.message ?: "Backup failed"
            Log.e(TAG, "Auto-backup failed for user: $uid", e)
        }
    }

    // ---- Account switching ----

    /**
     * Signs the current Google/Firebase session out after flushing pending local
     * changes to it, then asks the UI to launch the Google account picker via
     * [switchAccountReady]. The next successful sign-in runs the normal
     * auto-restore path for the selected account.
     */
    fun switchAccount() {
        if (isSwitchingAccount) return
        viewModelScope.launch {
            isSwitchingAccount = true
            _backupStatus.value = "switching_account"
            _backupError.value = null
            debounceJob?.cancel()
            try {
                // Best-effort: save the outgoing account's latest changes first.
                if (firebaseAuth.currentUser != null) {
                    runCatching { BackupRunner.runBackup(appContext, force = true) }
                }
                firebaseAuth.signOut()
                googleSignInManager.signOut()
                googleSignInState.value = false
                googleAccountEmail.value = null
                // The user is deliberately picking another account: never let the
                // background silent re-auth sign the old one back in.
                autoHealAttempted = true
                autoRestoreMutex.withLock { autoRestoreAttempted.clear() }
                dirtyMarked = false
                pendingChanges = false
                _firebaseUserId.value = null
                _firebaseUserEmail.value = null
                _backupStatus.value = "idle"
                _switchAccountReady.tryEmit(Unit)
                Log.d(TAG, "Signed out for account switch")
            } catch (e: Exception) {
                _backupStatus.value = "error"
                _backupError.value = e.message ?: "Switch account failed"
                Log.e(TAG, "Switch account failed", e)
            } finally {
                isSwitchingAccount = false
            }
        }
    }

    /** Called from the activity when the app goes to the background. */
    fun onAppBackgrounded() {
        if (firebaseAuth.currentUser?.uid == null) return
        BackupScheduler.enqueueFlush(appContext)
    }
}

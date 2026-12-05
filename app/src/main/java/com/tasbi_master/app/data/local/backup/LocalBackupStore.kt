package com.tasbi_master.app.data.local.backup

import android.util.Log
import androidx.room.withTransaction
import com.tasbi_master.app.core.model.defaultDhikrCounters
import com.tasbi_master.app.data.local.datastore.PreferencesDataSource
import com.tasbi_master.app.data.local.db.TasbiDatabase
import com.tasbi_master.app.data.local.db.entity.CounterEntity

/**
 * Reads the complete local state into a [BackupSnapshot] and applies a
 * restored snapshot back into Room + DataStore.
 *
 * Applying replaces the counters table inside one transaction; the foreign
 * keys cascade-delete the old sessions and count events, so a restore can
 * never merge half-old/half-new statistics. DataStore settings are written
 * after the database transaction succeeds.
 */
class LocalBackupStore(
    private val database: TasbiDatabase,
    private val prefs: PreferencesDataSource
) {

    /** Snapshot of everything that must survive a cloud round-trip. */
    suspend fun capture(now: Long = System.currentTimeMillis()): BackupSnapshot {
        val counters = database.counterDao().getAll()
        val sessions = database.sessionDao().getSessions(null)
        val events = database.countEventDao().getEvents(null, 0L)
        val settings = prefs.readAllSettings()
        Log.d(
            "LocalBackup",
            "Captured ${counters.size} counters, ${events.size} events, ${sessions.size} sessions"
        )
        return BackupSnapshot(
            settings = settings,
            counters = counters,
            sessions = sessions,
            events = events,
            capturedAt = now
        )
    }

    /**
     * Applies [snapshot] locally. Returns true when counter/event rows were
     * replaced, false when the snapshot contained no counters (settings were
     * still restored).
     */
    suspend fun apply(snapshot: BackupSnapshot): Boolean {
        val restoredCounters = snapshot.counters
        val restoredSessions = snapshot.sessions
        val restoredEvents = snapshot.events

        if (restoredCounters.isNotEmpty()) {
            val counterIds = restoredCounters.mapTo(HashSet()) { it.id }
            val sessions = restoredSessions
                .filter { it.counterId in counterIds }
                .map { session ->
                    // A session that was open at backup time is closed at the
                    // backup instant so a later restore does not fabricate
                    // days of elapsed time in the statistics.
                    if (session.endedAt == null) {
                        session.copy(
                            endedAt = snapshot.capturedAt.coerceAtLeast(session.startedAt)
                        )
                    } else {
                        session
                    }
                }
            val sessionIds = sessions.mapTo(HashSet()) { it.id }
            val events = restoredEvents
                .filter { it.counterId in counterIds }
                .map { event ->
                    // Never reference a session that did not survive the
                    // snapshot filter: that would fail the foreign-key insert.
                    if (event.sessionId != null && event.sessionId !in sessionIds) {
                        event.copy(sessionId = null)
                    } else {
                        event
                    }
                }
                .sortedBy { it.timestamp }
                .map { it.copy(localId = 0L) } // let Room assign fresh primary keys

            database.withTransaction {
                // Cascades to sessions and count_events via foreign keys.
                database.counterDao().deleteAll()
                database.counterDao().insertAll(restoredCounters)
                if (sessions.isNotEmpty()) {
                    database.sessionDao().insertAll(sessions)
                }
                if (events.isNotEmpty()) {
                    database.countEventDao().insertAll(events)
                }
            }
            Log.d(
                "LocalBackup",
                "Restored ${restoredCounters.size} counters, ${events.size} events, ${sessions.size} sessions"
            )
        } else {
            Log.d("LocalBackup", "Snapshot has no counters; keeping local counters")
        }

        // Written last so a failed database transaction leaves DataStore as-is.
        prefs.writeAllSettings(snapshot.settings)
        Log.d("LocalBackup", "Restored ${snapshot.settings.size} settings")
        return restoredCounters.isNotEmpty()
    }

    /**
     * Clears counters, sessions and count events and re-seeds the starter
     * dhikr list at zero.
     *
     * Used when switching to an account that has no cloud backup, so the
     * previous account's counts and statistics are not carried over. The
     * caller resets DataStore settings separately and must not mark the state
     * dirty: a brand-new account starts clean and is only uploaded after the
     * user's first real change.
     */
    suspend fun resetToFreshState(now: Long = System.currentTimeMillis()) {
        val counters = defaultDhikrCounters.mapIndexed { index, preset ->
            CounterEntity(
                id = preset.id,
                name = preset.name,
                arabicText = preset.arabicText,
                target = preset.target,
                count = 0,
                completedRounds = 0,
                sortOrder = index,
                isActive = index == 0,
                isArchived = false,
                createdAt = now,
                updatedAt = now
            )
        }
        database.withTransaction {
            // Foreign keys cascade to sessions and count_events.
            database.counterDao().deleteAll()
            database.counterDao().insertAll(counters)
        }
        Log.d("LocalBackup", "Reset local counters to ${counters.size} fresh defaults")
    }
}

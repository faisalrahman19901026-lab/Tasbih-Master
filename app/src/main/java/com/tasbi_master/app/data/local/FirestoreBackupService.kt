package com.tasbi_master.app.data.local

import android.util.Log
import androidx.annotation.RestrictTo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.tasbi_master.app.data.local.backup.BackupCodec
import com.tasbi_master.app.data.local.backup.BackupSnapshot
import com.tasbi_master.app.data.local.db.entity.CounterEntity

@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
/**
 * User-initiated Firestore backup/restore service.
 *
 * A backup is a single document at `users/{uid}/backup/state` containing:
 *   - settings: DataStore preference snapshot
 *   - counters: counter rows (counts, targets, names, order, ...)
 *   - sessions: gzip+Base64 string (statistics input)
 *   - events: gzip+Base64 string (statistics input)
 *   - meta: timestamp + version
 *   - statistics: a small summary for observability only
 *
 * Sessions and count events are compressed into strings so the whole backup
 * (including lifetime history used by the Statistics screens) stays in the
 * single document that the existing security rules already allow and far below
 * Firestore's 1 MiB document limit.
 *
 * Every method suspends until the network call completes, so callers only
 * report success after Firestore has acknowledged the write and can surface
 * permission/network failures instead of silently swallowing them.
 */
class FirestoreBackupService(
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firebaseFirestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun backupDocument(uid: String) = firebaseFirestore
        .collection("users")
        .document(uid)
        .collection("backup")
        .document("state")

    /** Writes the complete local snapshot to Firestore under users/{uid}/backup. */
    suspend fun backupSnapshot(uid: String, snapshot: BackupSnapshot) {
        val counters = snapshot.counters.map { it.toCloudMap() }
        val document = mapOf(
            "meta" to mapOf(
                "timestamp" to snapshot.capturedAt,
                "version" to VERSION
            ),
            "settings" to snapshot.settings,
            "counters" to counters,
            "sessions" to BackupCodec.encodeSessions(snapshot.sessions),
            "events" to BackupCodec.encodeEvents(snapshot.events),
            "statistics" to mapOf(
                "counters" to snapshot.counters.size.toLong(),
                "sessions" to snapshot.sessions.size.toLong(),
                "events" to snapshot.events.size.toLong()
            )
        )

        try {
            backupDocument(uid).set(document).awaitCompletion()
            Log.d(
                "FirestoreBackup",
                "Backup successful for $uid: ${snapshot.counters.size} counters, " +
                    "${snapshot.events.size} events, ${snapshot.sessions.size} sessions, " +
                    "${snapshot.settings.size} settings"
            )
        } catch (e: Exception) {
            Log.e("FirestoreBackup", "Backup failed for user: $uid", e)
            throw e
        }
    }

    /**
     * Reads and decodes the backup document. Returns null when the account has
     * no backup yet (a normal first-time state, not an error).
     */
    suspend fun fetchSnapshot(uid: String): BackupSnapshot? {
        return try {
            val document = backupDocument(uid).get().awaitResult()
            if (!document.exists()) {
                Log.d("FirestoreBackup", "No backup found for user: $uid")
                return null
            }
            val data = document.data
            if (data == null) {
                Log.d("FirestoreBackup", "Backup document has no data for user: $uid")
                return null
            }

            val settings = decodeSettings(data)
            val counters = decodeCounters(data)
            val sessions = BackupCodec.decodeSessions(data["sessions"] as? String)
            val events = BackupCodec.decodeEvents(data["events"] as? String)
            val capturedAt = (data["meta"] as? Map<*, *>)
                ?.get("timestamp")
                .let { (it as? Number)?.toLong() }
                ?: System.currentTimeMillis()

            val snapshot = BackupSnapshot(
                settings = settings,
                counters = counters,
                sessions = sessions,
                events = events,
                capturedAt = capturedAt
            )
            if (snapshot.isEmpty) {
                Log.d("FirestoreBackup", "Backup for $uid is empty")
                null
            } else {
                Log.d(
                    "FirestoreBackup",
                    "Restore data received for $uid: ${counters.size} counters, " +
                        "${events.size} events, ${sessions.size} sessions, ${settings.size} settings"
                )
                snapshot
            }
        } catch (e: Exception) {
            Log.e("FirestoreBackup", "Restore failed for user: $uid", e)
            throw e
        }
    }

    /** Delete the backup document for a user (GDPR-like cleanup). */
    suspend fun deleteBackup(uid: String) {
        try {
            backupDocument(uid).delete().awaitCompletion()
            Log.d("FirestoreBackup", "Backup deleted for user: $uid")
        } catch (e: Exception) {
            Log.e("FirestoreBackup", "Delete backup failed for user: $uid", e)
            throw e
        }
    }

    private fun decodeSettings(data: Map<String, Any?>): Map<String, Any?> {
        val nested = data["settings"] as? Map<*, *>
        if (nested != null) {
            return nested.entries.associate { (key, value) -> key.toString() to value }
        }
        // Backward compatibility: the first shipped version wrote the settings
        // map directly under "counters" (with an empty "statistics" map), so an
        // old backup is still restorable.
        val legacy = data["counters"] as? Map<*, *> ?: return emptyMap()
        return legacy.entries.associate { (key, value) -> key.toString() to value }
    }

    private fun decodeCounters(data: Map<String, Any?>): List<CounterEntity> {
        val raw = data["counters"] as? List<*> ?: return emptyList()
        return raw.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val id = map["id"] as? String ?: return@mapNotNull null
            CounterEntity(
                id = id,
                name = map["name"] as? String ?: id,
                arabicText = map["arabicText"] as? String,
                target = map.int("target", 33),
                count = map.int("count", 0),
                completedRounds = map.int("completedRounds", 0),
                sortOrder = map.int("sortOrder", 0),
                isActive = map["isActive"] as? Boolean ?: false,
                isArchived = map["isArchived"] as? Boolean ?: false,
                createdAt = map.long("createdAt", System.currentTimeMillis()),
                updatedAt = map.long("updatedAt", System.currentTimeMillis())
            )
        }
    }

    private fun CounterEntity.toCloudMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "arabicText" to arabicText,
        "target" to target.toLong(),
        "count" to count.toLong(),
        "completedRounds" to completedRounds.toLong(),
        "sortOrder" to sortOrder.toLong(),
        "isActive" to isActive,
        "isArchived" to isArchived,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt
    )

    private fun Map<*, *>.int(key: String, fallback: Int): Int =
        (this[key] as? Number)?.toInt() ?: fallback

    private fun Map<*, *>.long(key: String, fallback: Long): Long =
        (this[key] as? Number)?.toLong() ?: fallback

    private companion object {
        /** v2 stores settings + counters + history; v1 was settings-only. */
        private const val VERSION = "2.0"
    }
}

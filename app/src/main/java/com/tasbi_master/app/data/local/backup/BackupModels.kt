package com.tasbi_master.app.data.local.backup

import com.tasbi_master.app.data.local.db.entity.CountActionType
import com.tasbi_master.app.data.local.db.entity.CountEventEntity
import com.tasbi_master.app.data.local.db.entity.CounterEntity
import com.tasbi_master.app.data.local.db.entity.SessionEntity
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Full local snapshot used for cloud backup.
 *
 * Settings live in DataStore; counters, sessions and count events live in Room.
 * Statistics are derived from [events]/[sessions] at read time, so restoring
 * those rows restores the Statistics screens as well.
 */
data class BackupSnapshot(
    val settings: Map<String, Any?>,
    val counters: List<CounterEntity>,
    val sessions: List<SessionEntity>,
    val events: List<CountEventEntity>,
    val capturedAt: Long = System.currentTimeMillis()
) {
    val isEmpty: Boolean
        get() = settings.isEmpty() && counters.isEmpty() && sessions.isEmpty() && events.isEmpty()
}

/**
 * Compact, dependency-free codec for the potentially large history tables.
 *
 * Events/sessions are written as one gzip+Base64 string inside the Firestore
 * document. This keeps the whole backup in the single `users/{uid}/backup/state`
 * document (so existing security rules keep working) while staying far below
 * Firestore's 1 MiB document limit even after thousands of counts.
 *
 * The line format is safe because every string column is an app-generated id
 * (UUID / `counter-<uuid>`), never user text.
 */
internal object BackupCodec {

    private const val EVENT_FIELD_COUNT = 13
    private const val SESSION_FIELD_COUNT = 6

    fun encodeEvents(events: List<CountEventEntity>): String {
        val payload = events.joinToString("\n") { e ->
            listOf(
                e.id,
                e.counterId,
                e.sessionId.orEmpty(),
                e.actionType.name,
                e.delta.toString(),
                e.countBefore.toString(),
                e.roundsBefore.toString(),
                e.countAfter.toString(),
                e.roundsAfter.toString(),
                e.timestamp.toString(),
                if (e.undoable) "1" else "0",
                e.undoneAt?.toString().orEmpty(),
                e.relatedEventId.orEmpty()
            ).joinToString("|")
        }
        return gzipToBase64(payload)
    }

    fun decodeEvents(encoded: String?): List<CountEventEntity> {
        if (encoded.isNullOrBlank()) return emptyList()
        val payload = runCatching { base64ToGunzip(encoded) }.getOrNull() ?: return emptyList()
        if (payload.isBlank()) return emptyList()
        return payload.lineSequence().mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size != EVENT_FIELD_COUNT) return@mapNotNull null
            val action = runCatching { CountActionType.valueOf(parts[3]) }.getOrNull()
                ?: return@mapNotNull null
            val delta = parts[4].toIntOrNull() ?: return@mapNotNull null
            val countBefore = parts[5].toIntOrNull() ?: return@mapNotNull null
            val roundsBefore = parts[6].toIntOrNull() ?: return@mapNotNull null
            val countAfter = parts[7].toIntOrNull() ?: return@mapNotNull null
            val roundsAfter = parts[8].toIntOrNull() ?: return@mapNotNull null
            val timestamp = parts[9].toLongOrNull() ?: return@mapNotNull null
            CountEventEntity(
                id = parts[0],
                counterId = parts[1],
                sessionId = parts[2].ifBlank { null },
                actionType = action,
                delta = delta,
                countBefore = countBefore,
                roundsBefore = roundsBefore,
                countAfter = countAfter,
                roundsAfter = roundsAfter,
                timestamp = timestamp,
                undoable = parts[10] == "1",
                undoneAt = parts[11].toLongOrNull(),
                relatedEventId = parts[12].ifBlank { null }
            )
        }.toList()
    }

    fun encodeSessions(sessions: List<SessionEntity>): String {
        val payload = sessions.joinToString("\n") { s ->
            listOf(
                s.id,
                s.counterId,
                s.startedAt.toString(),
                s.endedAt?.toString().orEmpty(),
                s.startCount.toString(),
                s.startRounds.toString()
            ).joinToString("|")
        }
        return gzipToBase64(payload)
    }

    fun decodeSessions(encoded: String?): List<SessionEntity> {
        if (encoded.isNullOrBlank()) return emptyList()
        val payload = runCatching { base64ToGunzip(encoded) }.getOrNull() ?: return emptyList()
        if (payload.isBlank()) return emptyList()
        return payload.lineSequence().mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size != SESSION_FIELD_COUNT) return@mapNotNull null
            val startedAt = parts[2].toLongOrNull() ?: return@mapNotNull null
            SessionEntity(
                id = parts[0],
                counterId = parts[1],
                startedAt = startedAt,
                endedAt = parts[3].toLongOrNull(),
                startCount = parts[4].toIntOrNull() ?: 0,
                startRounds = parts[5].toIntOrNull() ?: 0
            )
        }.toList()
    }

    private fun gzipToBase64(text: String): String {
        if (text.isEmpty()) return ""
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(text.toByteArray(Charsets.UTF_8)) }
        return Base64.getEncoder().withoutPadding().encodeToString(out.toByteArray())
    }

    private fun base64ToGunzip(encoded: String): String {
        val bytes = Base64.getDecoder().decode(encoded)
        return GZIPInputStream(ByteArrayInputStream(bytes))
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
    }
}

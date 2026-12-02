package com.tasbi_master.app.data.repository

import android.content.Context
import com.tasbi_master.app.core.model.Counter
import com.tasbi_master.app.core.model.defaultDhikrCounters
import com.tasbi_master.app.data.local.db.TasbiDatabase
import com.tasbi_master.app.data.local.db.CounterRow
import com.tasbi_master.app.data.local.db.dao.CountEventDao
import com.tasbi_master.app.data.local.db.dao.CounterDao
import com.tasbi_master.app.data.local.db.dao.SessionDao
import com.tasbi_master.app.data.local.db.entity.CountActionType
import com.tasbi_master.app.data.local.db.entity.CountEventEntity
import com.tasbi_master.app.data.local.db.entity.CounterEntity
import com.tasbi_master.app.data.local.db.entity.SessionEntity
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import androidx.room.withTransaction

interface CounterRepository {
    val counters: Flow<List<Counter>>
    suspend fun selectCounter(id: String)
    suspend fun addCounter(name: String, arabicText: String?, target: Int): String?
    suspend fun updateCounter(id: String, name: String, arabicText: String?, target: Int)
    suspend fun setCounterTarget(counterId: String, target: Int)
    suspend fun deleteCounter(id: String)
    suspend fun increment(counterId: String)
    suspend fun autoIncrement(counterId: String)
    suspend fun decrement(counterId: String)
    suspend fun undo(counterId: String)
    suspend fun resetCounter(counterId: String)
    suspend fun setCounterValue(counterId: String, newCount: Long)
    suspend fun reorderCounters(fromIndex: Int, toIndex: Int)

    suspend fun stepSelection(delta: Int)

    suspend fun resetToDefault()
}

class LocalCounterRepository(
    private val database: TasbiDatabase
) : CounterRepository {

    private val counterDao: CounterDao = database.counterDao()
    private val eventDao: CountEventDao = database.countEventDao()
    private val sessionDao: SessionDao = database.sessionDao()

    override val counters: Flow<List<Counter>> =
        counterDao.observeRows().map { rows -> rows.map { it.toDomain() } }

    override suspend fun selectCounter(id: String) {
        val counter = counterDao.get(id) ?: return
        val now = System.currentTimeMillis()
        database.withTransaction {
            counterDao.clearActive()
            counterDao.setActive(id, now)
        }
    }

    override suspend fun addCounter(name: String, arabicText: String?, target: Int): String? {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return null
        val now = System.currentTimeMillis()
        val id = "counter-${UUID.randomUUID()}"
        val sortOrder = counterDao.maxSortOrder() + 1
        database.withTransaction {
            counterDao.clearActive()
            counterDao.insert(
                CounterEntity(
                    id = id,
                    name = cleanName,
                    arabicText = arabicText?.trim()?.takeIf { it.isNotEmpty() },
                    target = target.coerceIn(1, 1_000_000),
                    sortOrder = sortOrder,
                    isActive = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
            counterDao.setActive(id, now)
        }
        return id
    }

    override suspend fun updateCounter(id: String, name: String, arabicText: String?, target: Int) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val now = System.currentTimeMillis()
        counterDao.updateConfig(
            id = id,
            name = cleanName,
            arabicText = arabicText?.trim()?.takeIf { it.isNotEmpty() },
            target = target.coerceIn(1, 1_000_000),
            now = now
        )
    }

    override suspend fun setCounterTarget(counterId: String, target: Int) {
        counterDao.updateTarget(
            id = counterId,
            target = target.coerceIn(1, 1_000_000),
            now = System.currentTimeMillis()
        )
    }

    override suspend fun deleteCounter(id: String) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val all = counterDao.getAll()
            val index = all.indexOfFirst { it.id == id }
            val wasActive = index >= 0 && all[index].isActive
            counterDao.delete(id)
            if (wasActive) {
                val remaining = counterDao.getAll()
                val next = remaining.getOrNull(index) ?: remaining.lastOrNull()
                if (next != null) {
                    counterDao.clearActive()
                    counterDao.setActive(next.id, now)
                }
            }
        }
    }

    override suspend fun increment(counterId: String) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val counter = counterDao.get(counterId) ?: return@withTransaction
            val session = sessionDao.getOpen(counterId)
                ?: createSession(counter, now).also { sessionDao.insert(it) }
            val beforeCount = counter.count
            val beforeRounds = counter.completedRounds
            val (newCount, newRounds) = if (counter.count >= counter.target) {
                1 to counter.completedRounds
            } else {
                val c = counter.count + 1
                val r = if (c == counter.target) counter.completedRounds + 1 else counter.completedRounds
                c to r
            }
            counterDao.updateCounts(counterId, newCount, newRounds, now)
            val eventId = UUID.randomUUID().toString()
            eventDao.insert(
                CountEventEntity(
                    id = eventId,
                    counterId = counterId,
                    sessionId = session.id,
                    actionType = CountActionType.INCREMENT,
                    delta = 1,
                    countBefore = beforeCount,
                    roundsBefore = beforeRounds,
                    countAfter = newCount,
                    roundsAfter = newRounds,
                    timestamp = now,
                    undoable = true
                )
            )
            if (newCount == counter.target) {
                eventDao.insert(
                    CountEventEntity(
                        id = UUID.randomUUID().toString(),
                        counterId = counterId,
                        sessionId = session.id,
                        actionType = CountActionType.ROUND_COMPLETION,
                        delta = 0,
                        countBefore = beforeCount,
                        roundsBefore = beforeRounds,
                        countAfter = newCount,
                        roundsAfter = newRounds,
                        timestamp = now,
                        undoable = false,
                        relatedEventId = eventId
                    )
                )
            }
            eventDao.pruneUndoable(counterId, 50)
        }
    }

    override suspend fun autoIncrement(counterId: String) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val counter = counterDao.get(counterId) ?: return@withTransaction
            val session = sessionDao.getOpen(counterId)
                ?: createSession(counter, now).also { sessionDao.insert(it) }
            val beforeCount = counter.count
            val beforeRounds = counter.completedRounds
            val (newCount, newRounds) = if (counter.count >= counter.target) {
                1 to counter.completedRounds
            } else {
                val c = counter.count + 1
                val r = if (c == counter.target) counter.completedRounds + 1 else counter.completedRounds
                c to r
            }
            counterDao.updateCounts(counterId, newCount, newRounds, now)
            val eventId = UUID.randomUUID().toString()
            eventDao.insert(
                CountEventEntity(
                    id = eventId,
                    counterId = counterId,
                    sessionId = session.id,
                    actionType = CountActionType.AUTO_INCREMENT,
                    delta = 1,
                    countBefore = beforeCount,
                    roundsBefore = beforeRounds,
                    countAfter = newCount,
                    roundsAfter = newRounds,
                    timestamp = now,
                    undoable = true
                )
            )
            if (newCount == counter.target) {
                eventDao.insert(
                    CountEventEntity(
                        id = UUID.randomUUID().toString(),
                        counterId = counterId,
                        sessionId = session.id,
                        actionType = CountActionType.ROUND_COMPLETION,
                        delta = 0,
                        countBefore = beforeCount,
                        roundsBefore = beforeRounds,
                        countAfter = newCount,
                        roundsAfter = newRounds,
                        timestamp = now,
                        undoable = false,
                        relatedEventId = eventId
                    )
                )
            }
            eventDao.pruneUndoable(counterId, 50)
        }
    }

    override suspend fun decrement(counterId: String) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val counter = counterDao.get(counterId) ?: return@withTransaction
            if (counter.count <= 0) return@withTransaction
            val beforeCount = counter.count
            val beforeRounds = counter.completedRounds
            val newCount = counter.count - 1
            val newRounds = if (counter.count == counter.target && counter.completedRounds > 0) {
                counter.completedRounds - 1
            } else {
                counter.completedRounds
            }
            counterDao.updateCounts(counterId, newCount, newRounds, now)
            eventDao.insert(
                CountEventEntity(
                    id = UUID.randomUUID().toString(),
                    counterId = counterId,
                    sessionId = sessionDao.getOpen(counterId)?.id,
                    actionType = CountActionType.DECREMENT,
                    delta = -1,
                    countBefore = beforeCount,
                    roundsBefore = beforeRounds,
                    countAfter = newCount,
                    roundsAfter = newRounds,
                    timestamp = now,
                    undoable = true
                )
            )
            eventDao.pruneUndoable(counterId, 50)
        }
    }

    override suspend fun undo(counterId: String) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val event = eventDao.latestUndoable(counterId) ?: return@withTransaction
            val counter = counterDao.get(counterId) ?: return@withTransaction
            val restoredCount = event.countBefore
            val restoredRounds = event.roundsBefore
            counterDao.updateCounts(counterId, restoredCount, restoredRounds, now)
            eventDao.markUndone(event.id, now)
            eventDao.markRelatedUndone(event.id, now)
            val inverseDelta = -event.delta
            eventDao.insert(
                CountEventEntity(
                    id = UUID.randomUUID().toString(),
                    counterId = counterId,
                    sessionId = sessionDao.getOpen(counterId)?.id,
                    actionType = CountActionType.UNDO,
                    delta = inverseDelta,
                    countBefore = counter.count,
                    roundsBefore = counter.completedRounds,
                    countAfter = restoredCount,
                    roundsAfter = restoredRounds,
                    timestamp = now,
                    undoable = false,
                    relatedEventId = event.id
                )
            )
        }
    }

    override suspend fun resetCounter(counterId: String) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val counter = counterDao.get(counterId) ?: return@withTransaction
            val openSession = sessionDao.getOpen(counterId)
            openSession?.let { sessionDao.close(it.id, now) }
            eventDao.clearUndoable(counterId)
            counterDao.updateCounts(counterId, 0, 0, now)
            eventDao.insert(
                CountEventEntity(
                    id = UUID.randomUUID().toString(),
                    counterId = counterId,
                    sessionId = openSession?.id,
                    actionType = CountActionType.RESET,
                    delta = 0,
                    countBefore = counter.count,
                    roundsBefore = counter.completedRounds,
                    countAfter = 0,
                    roundsAfter = 0,
                    timestamp = now,
                    undoable = false
                )
            )
        }
    }

    override suspend fun stepSelection(delta: Int) {
        val all = counterDao.getAll()
        if (all.isEmpty()) return
        val index = all.indexOfFirst { it.isActive }.let { if (it < 0) 0 else it }
        val next = (index + delta + all.size) % all.size
        selectCounter(all[next].id)
    }

    override suspend fun reorderCounters(fromIndex: Int, toIndex: Int) {
        val sorted = counterDao.getAll().sortedBy { it.sortOrder }
        if (sorted.size < 2) return
        if (fromIndex !in sorted.indices || toIndex !in sorted.indices) return
        if (fromIndex == toIndex) return

        // Move semantics: remove the dragged counter and re-insert it at the
        // drop position, shifting every counter in between by one slot.
        val reordered = sorted.toMutableList()
        val moved = reordered.removeAt(fromIndex)
        reordered.add(toIndex, moved)

        val now = System.currentTimeMillis()
        database.withTransaction {
            // Rewrite the whole sequence as 0..n-1 so the order stays stable
            // even if two counters ever share the same sortOrder value.
            reordered.forEachIndexed { index, counter ->
                counterDao.updateSortOrder(counter.id, index, now)
            }
        }
    }

    override suspend fun setCounterValue(counterId: String, newCount: Long) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val counter = counterDao.get(counterId) ?: return@withTransaction
            val clampedCount = newCount.coerceIn(0L, 1_000_000_000L)
            val beforeCount = counter.count
            val beforeRounds = counter.completedRounds
            val targetMin = counter.target.coerceAtLeast(1)
            // Dropping below one round means the completed-round count can
            // never exceed the new value.
            val newRounds = if (clampedCount < targetMin) clampedCount.toInt() else beforeRounds
            val newCountInt = clampedCount.toInt()
            counterDao.updateCounts(counterId, newCountInt, newRounds, now)
            eventDao.insert(
                CountEventEntity(
                    id = UUID.randomUUID().toString(),
                    counterId = counterId,
                    sessionId = sessionDao.getOpen(counterId)?.id,
                    actionType = CountActionType.SET_VALUE,
                    delta = (clampedCount - beforeCount.toLong()).toInt(),
                    countBefore = beforeCount,
                    roundsBefore = beforeRounds,
                    countAfter = newCountInt,
                    roundsAfter = newRounds,
                    timestamp = now,
                    undoable = true
                )
            )
        }
    }

    override suspend fun resetToDefault() {
        val now = System.currentTimeMillis()
        database.withTransaction {
            counterDao.deleteAll()
            defaultDhikrCounters.forEachIndexed { index, preset ->
                counterDao.insert(
                    CounterEntity(
                        id = preset.id,
                        name = preset.name,
                        arabicText = preset.arabicText,
                        target = preset.target,
                        count = 0,
                        completedRounds = 0,
                        sortOrder = index,
                        isActive = index == 0,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
    }

    private fun createSession(counter: CounterEntity, now: Long): SessionEntity =
        SessionEntity(
            id = UUID.randomUUID().toString(),
            counterId = counter.id,
            startedAt = now,
            startCount = counter.count,
            startRounds = counter.completedRounds
        )
}

private fun CounterRow.toDomain(): Counter =
    Counter(
        id = counter.id,
        name = counter.name,
        arabicText = counter.arabicText,
        target = counter.target,
        count = counter.count,
        completedRounds = counter.completedRounds,
        sessionStartedAt = sessionStartedAt,
        isActive = counter.isActive,
        isArchived = counter.isArchived,
        canUndo = canUndo,
        createdAt = counter.createdAt,
        updatedAt = counter.updatedAt,
        sortOrder = counter.sortOrder
    )
package com.tasbi_master.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.tasbi_master.app.data.local.db.entity.CountEventEntity
import com.tasbi_master.app.data.local.db.entity.CountActionType
import kotlinx.coroutines.flow.Flow

@Dao
interface CountEventDao {

    @Insert
    suspend fun insert(event: CountEventEntity)

    @Insert
    suspend fun insertAll(events: List<CountEventEntity>)

    /** Row count used by auto-backup change detection. */
    @Query("SELECT COUNT(*) FROM count_events")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM count_events WHERE counterId = :counterId AND undoable = 1 ORDER BY localId DESC LIMIT 1")
    suspend fun latestUndoable(counterId: String): CountEventEntity?

    @Query("UPDATE count_events SET undoable = 0, undoneAt = :now WHERE id = :eventId AND undoable = 1")
    suspend fun markUndone(eventId: String, now: Long)

    @Query("UPDATE count_events SET undoable = 0, undoneAt = :now WHERE relatedEventId = :eventId AND undoneAt IS NULL")
    suspend fun markRelatedUndone(eventId: String, now: Long)

    @Query("UPDATE count_events SET undoable = 0 WHERE counterId = :counterId")
    suspend fun clearUndoable(counterId: String)

    @Query("SELECT * FROM count_events WHERE (:counterId IS NULL OR counterId = :counterId) AND timestamp >= :since ORDER BY timestamp ASC")
    suspend fun getEvents(counterId: String?, since: Long): List<CountEventEntity>

    @Query(
        """
        UPDATE count_events SET undoable = 0
        WHERE counterId = :counterId AND undoable = 1 AND localId NOT IN (
            SELECT localId FROM count_events
            WHERE counterId = :counterId AND undoable = 1
            ORDER BY localId DESC
            LIMIT :keep
        )
        """
    )
    suspend fun pruneUndoable(counterId: String, keep: Int)
}
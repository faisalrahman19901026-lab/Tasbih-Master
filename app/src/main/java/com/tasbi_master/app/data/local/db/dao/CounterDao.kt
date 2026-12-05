package com.tasbi_master.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.tasbi_master.app.data.local.db.CounterRow
import com.tasbi_master.app.data.local.db.entity.CounterEntity

@Dao
interface CounterDao {

    @Query(
        """
        SELECT c.*,
               EXISTS(SELECT 1 FROM count_events e WHERE e.counterId = c.id AND e.undoable = 1) AS canUndo,
               s.startedAt AS sessionStartedAt
        FROM counters c
        LEFT JOIN sessions s ON s.counterId = c.id AND s.endedAt IS NULL
        ORDER BY c.sortOrder ASC, c.createdAt ASC
        """
    )
    fun observeRows(): kotlinx.coroutines.flow.Flow<List<CounterRow>>

    @Query("SELECT * FROM counters WHERE id = :id")
    suspend fun get(id: String): CounterEntity?

    @Query("SELECT * FROM counters ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAll(): List<CounterEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM counters")
    suspend fun maxSortOrder(): Int

    @Insert
    suspend fun insert(counter: CounterEntity)

    @Insert
    suspend fun insertAll(counters: List<CounterEntity>)

    @Update
    suspend fun update(counter: CounterEntity)

    @Query(
        "UPDATE counters SET name = :name, arabicText = :arabicText, target = :target, updatedAt = :now WHERE id = :id"
    )
    suspend fun updateConfig(id: String, name: String, arabicText: String?, target: Int, now: Long)

    @Query(
        "UPDATE counters SET count = :count, completedRounds = :completedRounds, updatedAt = :now WHERE id = :id"
    )
    suspend fun updateCounts(id: String, count: Int, completedRounds: Int, now: Long)

    @Query("UPDATE counters SET target = :target, updatedAt = :now WHERE id = :id")
    suspend fun updateTarget(id: String, target: Int, now: Long)

    @Query("UPDATE counters SET sortOrder = :sortOrder, updatedAt = :now WHERE id = :id")
    suspend fun updateSortOrder(id: String, sortOrder: Int, now: Long)

    @Query("DELETE FROM counters")
    suspend fun deleteAll()

    @Query("UPDATE counters SET isActive = 0")
    suspend fun clearActive()

    @Query("UPDATE counters SET isActive = 1, updatedAt = :now WHERE id = :id")
    suspend fun setActive(id: String, now: Long)

    @Query("DELETE FROM counters WHERE id = :id")
    suspend fun delete(id: String)
}
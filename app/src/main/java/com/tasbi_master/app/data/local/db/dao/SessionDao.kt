package com.tasbi_master.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.tasbi_master.app.data.local.db.entity.SessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Insert
    suspend fun insert(session: SessionEntity)

    @Insert
    suspend fun insertAll(sessions: List<SessionEntity>)

    /** Row count used by auto-backup change detection. */
    @Query("SELECT COUNT(*) FROM sessions")
    fun observeCount(): Flow<Int>

    /** Full session rows for auto-backup change detection (start/end times). */
    @Query("SELECT * FROM sessions")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE counterId = :counterId AND endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun getOpen(counterId: String): SessionEntity?

    @Query("UPDATE sessions SET endedAt = :now WHERE id = :id")
    suspend fun close(id: String, now: Long)

    @Query("SELECT * FROM sessions WHERE (:counterId IS NULL OR counterId = :counterId)")
    suspend fun getSessions(counterId: String?): List<SessionEntity>
}
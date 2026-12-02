package com.tasbi_master.app.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.tasbi_master.app.data.local.db.entity.SessionEntity

@Dao
interface SessionDao {

    @Insert
    suspend fun insert(session: SessionEntity)

    @Query("SELECT * FROM sessions WHERE counterId = :counterId AND endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun getOpen(counterId: String): SessionEntity?

    @Query("UPDATE sessions SET endedAt = :now WHERE id = :id")
    suspend fun close(id: String, now: Long)

    @Query("SELECT * FROM sessions WHERE (:counterId IS NULL OR counterId = :counterId)")
    suspend fun getSessions(counterId: String?): List<SessionEntity>
}
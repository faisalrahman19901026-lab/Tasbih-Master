package com.tasbi_master.app.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A counting session. Open sessions (endedAt == null) keep their start
 * timestamp so elapsed time survives process death without fabricating dates.
 */
@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = CounterEntity::class,
            parentColumns = ["id"],
            childColumns = ["counterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("counterId"), Index(value = ["counterId", "endedAt"])]
)
data class SessionEntity(
    @PrimaryKey val id: String,
    val counterId: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val startCount: Int = 0,
    val startRounds: Int = 0
)
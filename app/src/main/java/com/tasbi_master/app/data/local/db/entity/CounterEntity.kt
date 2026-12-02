package com.tasbi_master.app.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Persisted counter row. Room is the source of truth for V1.
 */
@Entity(
    tableName = "counters",
    indices = [Index("sortOrder"), Index("isActive")]
)
data class CounterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val arabicText: String?,
    val target: Int,
    val count: Int = 0,
    val completedRounds: Int = 0,
    val sortOrder: Int = 0,
    val isActive: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)
package com.tasbi_master.app.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Count-related action types recorded in [CountEventEntity]. */
enum class CountActionType {
    INCREMENT,
    DECREMENT,
    UNDO,
    RESET,
    ROUND_COMPLETION,
    AUTO_INCREMENT,
    SET_VALUE
}

/**
 * An immutable count action record. Events are never deleted by a reset so
 * lifetime statistics and undo safety survive process death. Undo marks the
 * original event as no longer undoable instead of removing it.
 */
@Entity(
    tableName = "count_events",
    foreignKeys = [
        ForeignKey(
            entity = CounterEntity::class,
            parentColumns = ["id"],
            childColumns = ["counterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("counterId"),
        Index(value = ["counterId", "undoable"]),
        Index("sessionId"),
        Index("relatedEventId")
    ]
)
data class CountEventEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0L,
    val id: String,
    val counterId: String,
    val sessionId: String?,
    val actionType: CountActionType,
    val delta: Int,
    val countBefore: Int,
    val roundsBefore: Int,
    val countAfter: Int,
    val roundsAfter: Int,
    val timestamp: Long,
    val undoable: Boolean = false,
    val undoneAt: Long? = null,
    val relatedEventId: String? = null
)
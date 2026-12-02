package com.tasbi_master.app.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.tasbi_master.app.data.local.db.entity.CounterEntity

/**
 * Room projection joining a counter with its undo availability and its open
 * session start time.
 */
data class CounterRow(
    @Embedded val counter: CounterEntity,
    @ColumnInfo(name = "canUndo") val canUndo: Boolean,
    @ColumnInfo(name = "sessionStartedAt") val sessionStartedAt: Long?
)
package com.tasbi_master.app.core.model

/**
 * A persisted dhikr counter.
 *
 * This is the runtime domain model read from Room. Starter presets in
 * [DhikrCounter] are only used to seed an empty database once.
 */
data class Counter(
    val id: String,
    val name: String,
    val arabicText: String?,
    val target: Int,
    val count: Int,
    val completedRounds: Int,
    val sessionStartedAt: Long?,
    val isActive: Boolean,
    val isArchived: Boolean,
    val canUndo: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val sortOrder: Int = 0
)
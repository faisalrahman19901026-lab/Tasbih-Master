package com.tasbi_master.app.ui.screens.counter

import kotlin.math.roundToInt

/**
 * A row in the counter list.
 *
 * Rounds and elapsed time are computed by the view model so the list and the
 * main counter always agree on a counter's state.
 */
data class CounterSummary(
    val id: String,
    val name: String,
    val arabicText: String?,
    val count: Long,
    val target: Int,
    val completedRounds: Int,
    val elapsedMillis: Long,
    val isActive: Boolean,
    val sortOrder: Int = 0
) {
    val progress: Float
        get() = if (target <= 0) 0f else (count.toFloat() / target).coerceIn(0f, 1f)

    val percentage: Int
        get() = (progress * 100).roundToInt()

    val isRoundComplete: Boolean
        get() = target > 0 && count >= target

    val canReset: Boolean
        get() = count > 0L || completedRounds > 0 || elapsedMillis > 0L
}

/**
 * Everything the main counter and the counter list need to render.
 *
 * Kept as a plain immutable snapshot so the screens stay stateless and can be
 * previewed or tested without the view model.
 */
data class CounterUiState(
    val counterId: String = "",
    val counterName: String = "",
    val arabicText: String? = null,
    val count: Long = 0L,
    val target: Int = 33,
    val completedRounds: Int = 0,
    val index: Int = 0,
    val totalCounters: Int = 0,
    val elapsedMillis: Long = 0L,
    val canUndo: Boolean = false,
    val canReset: Boolean = false,
    val counters: List<CounterSummary> = emptyList(),
    val isLoading: Boolean = false,
    val autoState: AutoCounterState = AutoCounterState.IDLE,
    val autoIntervalMillis: Long = 2_000L,
    val totalCount: Long = 0L
) {
    /** False only before the first counter exists. */
    val hasCounters: Boolean
        get() = counters.isNotEmpty()

    /** Progress through the current lap, 0f..1f. */
    val progress: Float
        get() = if (target <= 0) 0f else (count.toFloat() / target).coerceIn(0f, 1f)

    val percentage: Int
        get() = (progress * 100).roundToInt()

    /** True once the current lap reaches its target. */
    val isRoundComplete: Boolean
        get() = target > 0 && count >= target
}

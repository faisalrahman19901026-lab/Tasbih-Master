package com.tasbi_master.app.ui.screens.counter

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tasbi_master.app.core.model.Counter
import com.tasbi_master.app.data.repository.CounterRepository
import com.tasbi_master.app.data.repository.CounterRepositoryProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.util.UUID

enum class AutoCounterState { IDLE, RUNNING, PAUSED }

data class AutoCounterConfig(
    val state: AutoCounterState = AutoCounterState.IDLE,
    val intervalMillis: Long = 2_000L
)

class CounterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CounterRepository =
        CounterRepositoryProvider.get(application)

    private val autoConfig = MutableStateFlow(AutoCounterConfig())
    private var autoJob: Job? = null

    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1_000L)
        }
    }

    val state: StateFlow<CounterUiState> = combine(
        repository.counters,
        ticker,
        autoConfig
    ) { counters, now, auto ->
        buildState(counters, now, auto)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CounterUiState(isLoading = true)
    )

    private fun buildState(
        counters: List<Counter>,
        now: Long,
        auto: AutoCounterConfig
    ): CounterUiState {
        val summaries = counters.map { it.toSummary(now) }
        val active = counters.firstOrNull { it.isActive } ?: counters.firstOrNull()
        val totalCount = counters.fold(0L) { acc, counter -> acc + counter.count.toLong() }
        return if (active == null) {
            CounterUiState(
                isLoading = false,
                counters = summaries,
                autoState = auto.state,
                autoIntervalMillis = auto.intervalMillis,
                totalCount = totalCount
            )
        } else {
            val elapsed = active.sessionStartedAt?.let { (now - it).coerceAtLeast(0L) } ?: 0L
            CounterUiState(
                counterId = active.id,
                counterName = active.name,
                arabicText = active.arabicText,
                count = active.count.toLong(),
                target = active.target,
                completedRounds = active.completedRounds,
                index = counters.indexOf(active).coerceAtLeast(0),
                totalCounters = counters.size,
                elapsedMillis = elapsed,
                canUndo = active.canUndo,
                canReset = active.count > 0L ||
                    active.completedRounds > 0 ||
                    active.sessionStartedAt != null,
                counters = summaries,
                isLoading = false,
                autoState = auto.state,
                autoIntervalMillis = auto.intervalMillis,
                totalCount = totalCount
            )
        }
    }

    private fun Counter.toSummary(now: Long): CounterSummary {
        val elapsed = sessionStartedAt?.let { (now - it).coerceAtLeast(0L) } ?: 0L
        return CounterSummary(
            id = id,
            name = name,
            arabicText = arabicText,
            count = count.toLong(),
            target = target,
            completedRounds = completedRounds,
            elapsedMillis = elapsed,
            isActive = isActive,
            sortOrder = sortOrder
        )
    }

    // --------------------------------------------------------------- counting

    fun increment() {
        val id = state.value.counterId
        if (id.isBlank()) return
        viewModelScope.launch { repository.increment(id) }
    }

    fun autoIncrement() {
        val id = state.value.counterId
        if (id.isBlank()) return
        viewModelScope.launch { repository.autoIncrement(id) }
    }

    fun decrement() {
        val id = state.value.counterId
        if (id.isBlank()) return
        viewModelScope.launch { repository.decrement(id) }
    }

    fun undo() {
        val id = state.value.counterId
        if (id.isBlank()) return
        viewModelScope.launch { repository.undo(id) }
    }

    fun setCounterValue(newCount: Long) {
        val id = state.value.counterId
        if (id.isBlank()) return
        // Clamp to valid range (0 to 1,000,000,000)
        val clampedCount = newCount.coerceIn(0L, 1_000_000_000L)
        viewModelScope.launch { repository.setCounterValue(id, clampedCount) }
    }

    fun reset() {
        stopAutoCounter()
        val id = state.value.counterId
        if (id.isBlank()) return
        viewModelScope.launch { repository.resetCounter(id) }
    }

    // ----------------------------------------------------- auto counter

    fun setAutoInterval(millis: Long) {
        if (autoConfig.value.state != AutoCounterState.IDLE) return
        autoConfig.value = autoConfig.value.copy(intervalMillis = millis)
    }

    fun startAutoCounter() {
        if (autoConfig.value.state != AutoCounterState.IDLE) return
        autoConfig.value = autoConfig.value.copy(state = AutoCounterState.RUNNING)
        launchAutoLoop()
    }

    fun pauseAutoCounter() {
        if (autoConfig.value.state != AutoCounterState.RUNNING) return
        autoConfig.value = autoConfig.value.copy(state = AutoCounterState.PAUSED)
        autoJob?.cancel()
        autoJob = null
    }

    fun resumeAutoCounter() {
        if (autoConfig.value.state != AutoCounterState.PAUSED) return
        autoConfig.value = autoConfig.value.copy(state = AutoCounterState.RUNNING)
        launchAutoLoop()
    }

    fun stopAutoCounter() {
        autoJob?.cancel()
        autoJob = null
        autoConfig.value = autoConfig.value.copy(state = AutoCounterState.IDLE)
    }

    private fun launchAutoLoop() {
        autoJob?.cancel()
        autoJob = viewModelScope.launch {
            while (autoConfig.value.state == AutoCounterState.RUNNING) {
                delay(autoConfig.value.intervalMillis)
                if (autoConfig.value.state != AutoCounterState.RUNNING) break
                val id = state.value.counterId
                if (id.isNotBlank()) repository.autoIncrement(id)
            }
        }
    }

    // ------------------------------------------------------------- management

    fun addCounter(name: String, arabicText: String?, target: Int) {
        stopAutoCounter()
        viewModelScope.launch { repository.addCounter(name, arabicText, target) }
    }

    fun updateCounter(id: String, name: String, arabicText: String?, target: Int) {
        viewModelScope.launch { repository.updateCounter(id, name, arabicText, target) }
    }

    fun setCounterTarget(target: Int) {
        val id = state.value.counterId
        if (id.isBlank()) return
        viewModelScope.launch {
            repository.setCounterTarget(id, target.coerceIn(1, 1_000_000))
        }
    }

    fun deleteCounter(id: String) {
        stopAutoCounter()
        viewModelScope.launch { repository.deleteCounter(id) }
    }

    fun resetCounter(id: String) {
        viewModelScope.launch { repository.resetCounter(id) }
    }

    fun selectCounter(id: String) {
        stopAutoCounter()
        viewModelScope.launch { repository.selectCounter(id) }
    }

    fun reorderCounters(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch { repository.reorderCounters(fromIndex, toIndex) }
    }

    fun resetToDefault() {
        stopAutoCounter()
        viewModelScope.launch { repository.resetToDefault() }
    }

    fun previousCounter() {
        stopAutoCounter()
        viewModelScope.launch { repository.stepSelection(-1) }
    }

    fun nextCounter() {
        stopAutoCounter()
        viewModelScope.launch { repository.stepSelection(1) }
    }

    override fun onCleared() {
        super.onCleared()
        autoJob?.cancel()
    }
}
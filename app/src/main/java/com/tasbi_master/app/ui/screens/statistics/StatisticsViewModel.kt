package com.tasbi_master.app.ui.screens.statistics

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tasbi_master.app.data.local.db.TasbiDatabase
import com.tasbi_master.app.data.local.db.entity.CountActionType
import com.tasbi_master.app.data.local.db.entity.CountEventEntity
import com.tasbi_master.app.data.statistics.StatisticsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class StatisticsViewModel(
    application: Application,
    private val initialCounterId: String?
) : AndroidViewModel(application) {

    private val repository = StatisticsRepository(TasbiDatabase.getInstance(application))

    private val _state = MutableStateFlow(StatisticsUiState())
    val state: StateFlow<StatisticsUiState> = _state.asStateFlow()

    init {
        _state.value = _state.value.copy(selectedCounterId = initialCounterId)
        load()
    }

    fun setCounter(counterId: String?) {
        _state.value = _state.value.copy(
            selectedCounterId = counterId,
            selectedDate = null,
            selectedDateCount = 0,
            selectedDateRounds = 0
        )
        load()
    }

    fun setPeriod(period: StatsPeriod) {
        _state.value = _state.value.copy(selectedPeriod = period)
        load()
    }

    fun setCalendarMonth(month: YearMonth) {
        _state.value = _state.value.copy(calendarMonth = month)
        loadCalendar()
    }

    fun selectDate(date: LocalDate) {
        val s = _state.value
        val count = s.calendarActivities[date] ?: 0
        // rounds not in map; compute from events? store rounds map separately? keep simple: 0
        _state.value = s.copy(
            selectedDate = date,
            selectedDateCount = count,
            selectedDateRounds = s.calendarDailyRounds[date] ?: 0
        )
    }

    private fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val data = withContext(Dispatchers.IO) { compute() }
            _state.value = data
        }
    }

    private fun loadCalendar() {
        viewModelScope.launch {
            val data = withContext(Dispatchers.IO) { computeCalendar(_state.value) }
            _state.value = data
        }
    }

    private suspend fun compute(): StatisticsUiState {
        val s = _state.value
        val counterId = s.selectedCounterId
        val counters = repository.counters()
        val events = repository.events(counterId, 0L)
        val sessions = repository.sessions(counterId)

        val zone = ZoneId.systemDefault()
        fun millisToDate(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

        val countEvents = events.filter { it.actionType in COUNT_ACTIONS }
        val roundEvents = events.filter { it.actionType == CountActionType.ROUND_COMPLETION && it.undoneAt == null }

        val today = LocalDate.now()
        val todayCount = countEvents.filter { millisToDate(it.timestamp) == today }.sumOf { it.delta }

        val activeDates = countEvents.map { millisToDate(it.timestamp) }.toSet()
        val firstTracked = countEvents.minByOrNull { it.timestamp }?.let { millisToDate(it.timestamp) }

        // streaks (with safety bound to prevent infinite loop)
        var currentStreak = 0
        var cursor = today
        val maxStreakCheck = activeDates.size + 2
        while (activeDates.contains(cursor) && currentStreak < maxStreakCheck) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }
        // best streak
        val sortedDates = activeDates.sorted()
        var bestStreak = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in sortedDates) {
            if (prev != null && d == prev.plusDays(1)) {
                run++
            } else {
                run = 1
            }
            if (run > bestStreak) bestStreak = run
            prev = d
        }
        if (activeDates.isEmpty()) bestStreak = 0

        val lifetimeTotal = countEvents.sumOf { it.delta }
        val activeDays = activeDates.size
        val daysSinceFirst = if (firstTracked != null) {
            (java.time.temporal.ChronoUnit.DAYS.between(firstTracked, today) + 1).toInt().coerceAtLeast(1)
        } else 1
        val averagePerDay = lifetimeTotal.toDouble() / daysSinceFirst.toDouble()

        val totalRounds = roundEvents.size
        val now = System.currentTimeMillis()
        val totalSeconds = sessions.sumOf { sess ->
            val end = sess.endedAt ?: now
            ((end - sess.startedAt) / 1000L).coerceAtLeast(0L)
        }

        // period activities
        val periodDays = s.selectedPeriod.days
        val periodStart = today.minusDays((periodDays - 1).toLong())
        val periodActivities = (0 until periodDays).map { i ->
            val date = periodStart.plusDays(i.toLong())
            val dayCount = countEvents.filter { millisToDate(it.timestamp) == date }.sumOf { it.delta }
            val dayRounds = roundEvents.count { millisToDate(it.timestamp) == date }
            DailyActivity(date, dayCount, dayRounds)
        }

        // calendar month
        val month = s.calendarMonth
        val monthStart = month.atDay(1)
        val monthEnd = month.atEndOfMonth()
        val monthEvents = countEvents.filter {
            val d = millisToDate(it.timestamp)
            !d.isBefore(monthStart) && !d.isAfter(monthEnd)
        }
        val calMap = mutableMapOf<LocalDate, Int>()
        val roundsMap = mutableMapOf<LocalDate, Int>()
        for (e in monthEvents) {
            val d = millisToDate(e.timestamp)
            calMap[d] = (calMap[d] ?: 0) + e.delta
        }
        for (e in roundEvents) {
            val d = millisToDate(e.timestamp)
            if (!d.isBefore(monthStart) && !d.isAfter(monthEnd)) {
                roundsMap[d] = (roundsMap[d] ?: 0) + 1
            }
        }
        val monthTotal = monthEvents.sumOf { it.delta }
        val monthActiveDays = calMap.count { it.value != 0 }

        val shareText = buildShareText(s.selectedPeriod, summary = StatisticsSummary(
            todayCount, currentStreak, bestStreak, lifetimeTotal, averagePerDay, activeDays, totalRounds, totalSeconds
        ), counterId, counters)

        return StatisticsUiState(
            isLoading = false,
            counters = counters,
            selectedCounterId = counterId,
            selectedPeriod = s.selectedPeriod,
            summary = StatisticsSummary(
                todayCount = todayCount,
                currentStreak = currentStreak,
                bestStreak = bestStreak,
                lifetimeTotal = lifetimeTotal,
                averagePerDay = averagePerDay,
                activeDays = activeDays,
                totalRounds = totalRounds,
                totalSeconds = totalSeconds
            ),
            periodActivities = periodActivities,
            calendarMonth = month,
            calendarActivities = calMap,
            calendarDailyRounds = roundsMap,
            calendarMonthlyTotal = monthTotal,
            calendarActiveDays = monthActiveDays,
            selectedDate = s.selectedDate,
            selectedDateCount = s.selectedDate?.let { calMap[it] ?: 0 } ?: 0,
            selectedDateRounds = s.selectedDate?.let { d ->
                roundEvents.count { millisToDate(it.timestamp) == d }
            } ?: 0,
            firstTrackedDate = firstTracked,
            shareText = shareText
        )
    }

    private suspend fun computeCalendar(s: StatisticsUiState): StatisticsUiState {
        // recompute calendar portion only by re-running compute (simpler)
        return compute()
    }

    private fun buildShareText(
        period: StatsPeriod,
        summary: StatisticsSummary,
        counterId: String?,
        counters: List<com.tasbi_master.app.data.local.db.entity.CounterEntity>
    ): String {
        val name = counterId?.let { id -> counters.firstOrNull { it.id == id }?.name } ?: "All counters"
        return buildString {
            appendLine("TASBI Statistics — $name")
            appendLine("Period: ${period.label}")
            appendLine("Today: ${summary.todayCount}")
            appendLine("Current streak: ${summary.currentStreak} days")
            appendLine("Best streak: ${summary.bestStreak} days")
            appendLine("Lifetime total: ${summary.lifetimeTotal}")
            appendLine("Average per day: ${"%.1f".format(summary.averagePerDay)}")
            appendLine("Active days: ${summary.activeDays}")
            appendLine("Total rounds: ${summary.totalRounds}")
            appendLine("Total time: ${summary.totalSeconds / 60} min")
        }
    }

    companion object {
        private val COUNT_ACTIONS = setOf(
            CountActionType.INCREMENT,
            CountActionType.DECREMENT,
            CountActionType.AUTO_INCREMENT,
            CountActionType.UNDO
        )
    }
}
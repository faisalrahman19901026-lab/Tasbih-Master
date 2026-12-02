package com.tasbi_master.app.ui.screens.statistics

import androidx.annotation.StringRes
import com.tasbi_master.app.R
import java.time.LocalDate
import java.time.YearMonth

enum class StatsPeriod(
    val label: String,
    @param:StringRes val labelRes: Int,
    val days: Int
) {
    TODAY("Today", R.string.stats_period_today, 1),
    WEEK("Week", R.string.stats_period_week, 7),
    MONTH("Month", R.string.stats_period_month, 30),
    THREE_MONTHS("3M", R.string.stats_period_3m, 90),
    SIX_MONTHS("6M", R.string.stats_period_6m, 180),
    ONE_YEAR("1Y", R.string.stats_period_1y, 365)
}

data class DailyActivity(
    val date: LocalDate,
    val count: Int,
    val rounds: Int
)

data class StatisticsSummary(
    val todayCount: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lifetimeTotal: Int = 0,
    val averagePerDay: Double = 0.0,
    val activeDays: Int = 0,
    val totalRounds: Int = 0,
    val totalSeconds: Long = 0L
)

data class StatisticsUiState(
    val isLoading: Boolean = true,
    val counters: List<com.tasbi_master.app.data.local.db.entity.CounterEntity> = emptyList(),
    val selectedCounterId: String? = null,
    val selectedPeriod: StatsPeriod = StatsPeriod.WEEK,
    val summary: StatisticsSummary = StatisticsSummary(),
    val periodActivities: List<DailyActivity> = emptyList(),
    val calendarMonth: YearMonth = YearMonth.now(),
    val calendarActivities: Map<LocalDate, Int> = emptyMap(),
    val calendarDailyRounds: Map<LocalDate, Int> = emptyMap(),
    val calendarMonthlyTotal: Int = 0,
    val calendarActiveDays: Int = 0,
    val selectedDate: LocalDate? = null,
    val selectedDateCount: Int = 0,
    val selectedDateRounds: Int = 0,
    val firstTrackedDate: LocalDate? = null,
    val shareText: String = ""
)
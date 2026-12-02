package com.tasbi_master.app.ui.screens.statistics

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tasbi_master.app.R
import com.tasbi_master.app.ui.components.OceanBackdrop
import com.tasbi_master.app.ui.components.TasbiButton
import com.tasbi_master.app.ui.components.TasbiButtonStyle
import com.tasbi_master.app.ui.components.TasbiCard
import com.tasbi_master.app.ui.components.TasbiIconButton
import com.tasbi_master.app.ui.theme.SystemBarIconAppearanceForTheme
import com.tasbi_master.app.ui.theme.TasbiSpacing
import com.tasbi_master.app.ui.theme.TasbiTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

@Composable
fun StatisticsScreen(
    initialCounterId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    SystemBarIconAppearanceForTheme()
    val context = LocalContext.current
    val app = context.applicationContext as android.app.Application
    val viewModel: StatisticsViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return StatisticsViewModel(app, initialCounterId) as T
            }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val shareChooserTitle = stringResource(R.string.stats_share_chooser)

    LaunchedEffect(initialCounterId) {
        if (initialCounterId != null) viewModel.setCounter(initialCounterId)
    }

    OceanBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = TasbiSpacing.screenGutter,
                    end = TasbiSpacing.screenGutter,
                    top = TasbiSpacing.sm,
                    bottom = TasbiSpacing.lg
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TasbiIconButton(
                    icon = androidx.compose.ui.res.painterResource(R.drawable.ic_arrow_back_24),
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack
                )
                Spacer(modifier = Modifier.width(TasbiSpacing.sm))
                Text(
                    text = stringResource(R.string.nav_statistics),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                TasbiButton(
                    text = stringResource(R.string.stats_share),
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, state.shareText)
                        }
                        context.startActivity(
                            Intent.createChooser(
                                intent,
                                shareChooserTitle
                            )
                        )
                    },
                    style = TasbiButtonStyle.Glass
                )
            }

            Spacer(modifier = Modifier.height(TasbiSpacing.md))

            // Counter filter
            LazyRow(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.xs)) {
                item {
                    FilterChip(
                        selected = state.selectedCounterId == null,
                        onClick = { viewModel.setCounter(null) },
                        label = { Text(stringResource(R.string.stats_all_counters)) }
                    )
                }
                items(state.counters.size) { i ->
                    val c = state.counters[i]
                    FilterChip(
                        selected = state.selectedCounterId == c.id,
                        onClick = { viewModel.setCounter(c.id) },
                        label = { Text(c.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(TasbiSpacing.sm))

            // Period filter
            LazyRow(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.xs)) {
                StatsPeriod.entries.forEach { p ->
                    item {
                        FilterChip(
                            selected = state.selectedPeriod == p,
                            onClick = { viewModel.setPeriod(p) },
                            label = { Text(stringResource(p.labelRes)) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(TasbiSpacing.md))

            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) { androidx.compose.material3.CircularProgressIndicator() }
            } else {
                // Summary metrics
                SummaryGrid(state.summary)

                Spacer(modifier = Modifier.height(TasbiSpacing.md))

                // Activity chart
                TasbiCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(
                            R.string.stats_activity,
                            stringResource(state.selectedPeriod.labelRes)
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(TasbiSpacing.sm))
                    ActivityChart(state.periodActivities)
                }

                Spacer(modifier = Modifier.height(TasbiSpacing.md))

                // Calendar
                CalendarView(
                    month = state.calendarMonth,
                    activities = state.calendarActivities,
                    firstTrackedDate = state.firstTrackedDate,
                    selectedDate = state.selectedDate,
                    onSelectDate = { viewModel.selectDate(it) },
                    onPrevMonth = { viewModel.setCalendarMonth(state.calendarMonth.minusMonths(1)) },
                    onNextMonth = { viewModel.setCalendarMonth(state.calendarMonth.plusMonths(1)) }
                )

                Spacer(modifier = Modifier.height(TasbiSpacing.sm))

                if (state.selectedDate != null) {
                    TasbiCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.stats_daily_details),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(TasbiSpacing.xs))
                        Text(
                            text = stringResource(
                                R.string.stats_daily_summary,
                                state.selectedDate.toString(),
                                state.selectedDateCount,
                                state.selectedDateRounds
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(TasbiSpacing.sm))

                TasbiCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(
                            R.string.stats_monthly_summary,
                            state.calendarMonth.toString()
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(TasbiSpacing.xs))
                    Text(
                        text = stringResource(
                            R.string.stats_monthly_total,
                            state.calendarMonthlyTotal,
                            state.calendarActiveDays
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryGrid(s: StatisticsSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(TasbiSpacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.sm)) {
            MetricCard(stringResource(R.string.stats_metric_today), s.todayCount.toString(), Modifier.weight(1f))
            MetricCard(stringResource(R.string.stats_metric_rounds), s.totalRounds.toString(), Modifier.weight(1f))
            MetricCard(
                stringResource(R.string.stats_metric_best_streak),
                stringResource(R.string.stats_days_value, s.bestStreak),
                Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.sm)) {
            MetricCard(stringResource(R.string.stats_metric_lifetime), s.lifetimeTotal.toString(), Modifier.weight(1f))
            MetricCard(stringResource(R.string.stats_metric_average), "%.1f".format(s.averagePerDay), Modifier.weight(1f))
            MetricCard(stringResource(R.string.stats_metric_active_days), s.activeDays.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.sm)) {
            MetricCard(
                stringResource(R.string.stats_metric_current_streak),
                stringResource(R.string.stats_days_value, s.currentStreak),
                Modifier.weight(1f)
            )
            MetricCard(
                stringResource(R.string.stats_metric_time),
                stringResource(R.string.stats_minutes_value, s.totalSeconds / 60),
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    TasbiCard(modifier = modifier, contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.2.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ActivityChart(activities: List<DailyActivity>) {
    if (activities.isEmpty()) return
    val max = activities.maxOf { it.count }.coerceAtLeast(1)
    val scheme = MaterialTheme.colorScheme
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        val barWidth = size.width / activities.size.coerceAtLeast(1)
        activities.forEachIndexed { i, a ->
            val h = (a.count.toFloat() / max) * (size.height - 8f)
            val x = i * barWidth + barWidth * 0.15f
            val w = barWidth * 0.7f
            drawRoundRect(
                color = if (a.count > 0) scheme.primary else scheme.onSurface.copy(alpha = 0.08f),
                topLeft = Offset(x, size.height - h),
                size = Size(w, h.coerceAtLeast(2f)),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}

@Composable
private fun CalendarView(
    month: YearMonth,
    activities: Map<LocalDate, Int>,
    firstTrackedDate: LocalDate?,
    selectedDate: LocalDate?,
    onSelectDate: (LocalDate) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    TasbiCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TasbiIconButton(
                icon = androidx.compose.ui.res.painterResource(R.drawable.ic_chevron_left_24),
                contentDescription = stringResource(R.string.stats_previous_month),
                onClick = onPrevMonth,
                size = 40.dp
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${month.month.getDisplayName(TextStyle.FULL, LocalConfiguration.current.locale)} ${month.year}",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface
            )
            Spacer(modifier = Modifier.weight(1f))
            TasbiIconButton(
                icon = androidx.compose.ui.res.painterResource(R.drawable.ic_chevron_right_24),
                contentDescription = stringResource(R.string.stats_next_month),
                onClick = onNextMonth,
                size = 40.dp
            )
        }
        Spacer(modifier = Modifier.height(TasbiSpacing.sm))

        // Day-of-week header
        Row(modifier = Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { dow ->
                Text(
                    text = dow.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locale).take(2),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(TasbiSpacing.xs))

        // First day offset
        val firstDay = month.atDay(1)
        val offset = firstDay.dayOfWeek.value % 7 // Sunday=0? DayOfWeek Monday=1..Sunday=7; %7 gives Monday 1..Saturday 6, Sunday 0
        // Build grid
        val daysInMonth = month.lengthOfMonth()
        val totalCells = offset + daysInMonth
        val rows = (totalCells + 6) / 7
        var dayCounter = 1
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val cellIndex = r * 7 + c
                    if (cellIndex < offset || dayCounter > daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val date = month.atDay(dayCounter)
                        val count = activities[date] ?: 0
                        val available = firstTrackedDate == null || !date.isBefore(firstTrackedDate)
                        val selected = selectedDate == date
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .background(
                                    if (selected) scheme.primary.copy(alpha = 0.25f)
                                    else if (count > 0) scheme.primary.copy(alpha = 0.12f)
                                    else Color.Transparent,
                                    CircleShape
                                )
                                .clickable(enabled = available) { onSelectDate(date) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayCounter.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (!available) scheme.onSurface.copy(alpha = 0.25f)
                                else if (count > 0) scheme.primary
                                else scheme.onSurface
                            )
                        }
                        dayCounter++
                    }
                }
            }
        }
    }
}
package com.tasbi_master.app.ui.screens.counter

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasbi_master.app.R
import com.tasbi_master.app.audio.CounterSoundPlayer
import com.tasbi_master.app.ui.components.OceanBackdrop
import com.tasbi_master.app.ui.components.TasbiButton
import com.tasbi_master.app.ui.components.TasbiButtonStyle
import com.tasbi_master.app.ui.components.TasbiCard
import com.tasbi_master.app.ui.components.TasbiDialog
import com.tasbi_master.app.ui.components.TasbiIconButton
import com.tasbi_master.app.ui.theme.LocalGlassColors
import com.tasbi_master.app.ui.theme.SystemBarIconAppearanceForTheme
import com.tasbi_master.app.ui.theme.TasbiSpacing
import com.tasbi_master.app.ui.theme.TasbiTheme

/**
 * Main dhikr counter for M03.
 *
 * The screen is stateless: all values come from [CounterUiState] and every
 * interaction is reported through a callback so the layout can be previewed
 * independently of the view model.
 */
@Composable
fun MainCounterScreen(
    state: CounterUiState,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenCounters: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddCounter: () -> Unit,
    onStartAuto: () -> Unit,
    onPauseAuto: () -> Unit,
    onResumeAuto: () -> Unit,
    onStopAuto: () -> Unit,
    onSetAutoInterval: (Long) -> Unit,
    soundCount: Boolean = true,
    onToggleSoundCount: () -> Unit = {},
    onSetCounterTarget: (Int) -> Unit = {},
    showCounterName: Boolean = true,
    showRounds: Boolean = true,
    showLapLimit: Boolean = true,
    showPercent: Boolean = true,
    showTotalCount: Boolean = true,
    modifier: Modifier = Modifier
) {
    SystemBarIconAppearanceForTheme()
    RoundCompleteHaptic(state)

    OceanBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = TasbiSpacing.screenGutter,
                    end = TasbiSpacing.screenGutter,
                    top = TasbiSpacing.md,
                    bottom = TasbiSpacing.lg
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CounterTopBar(
                onOpenCounters = onOpenCounters,
                onOpenStatistics = onOpenStatistics,
                onOpenSettings = onOpenSettings,
                soundCount = soundCount,
                onToggleSoundCount = onToggleSoundCount
            )

            Spacer(modifier = Modifier.height(TasbiSpacing.md))

            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (!state.hasCounters) {
                Spacer(modifier = Modifier.height(TasbiSpacing.xl))

                TasbiCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.counter_empty_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(TasbiSpacing.sm))
                    Text(
                        text = stringResource(R.string.counter_empty_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(TasbiSpacing.lg))
                    TasbiButton(
                        text = stringResource(R.string.action_add_counter),
                        onClick = onAddCounter,
                        icon = painterResource(R.drawable.ic_add_24)
                    )
                }
            } else {
                DhikrHeader(
                    name = if (showCounterName) state.counterName else "",
                    arabicText = if (showCounterName) state.arabicText else null,
                    index = state.index,
                    total = state.totalCounters,
                    onPrevious = onPrevious,
                    onNext = onNext
                )

                Spacer(modifier = Modifier.height(TasbiSpacing.xl))

                CounterDial(state = state, onIncrement = onIncrement, showLapLimit = showLapLimit)

                Spacer(modifier = Modifier.height(TasbiSpacing.md))

                CounterStatusLine(state = state)

                Spacer(modifier = Modifier.height(TasbiSpacing.lg))

                Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.sm)) {
                    if (showRounds) {
                        CounterStat(
                            label = stringResource(R.string.counter_rounds_label),
                            value = state.completedRounds.toString()
                        )
                    }
                    if (showPercent) {
                        CounterStat(
                            label = stringResource(R.string.counter_progress_label),
                            value = "${state.percentage}%"
                        )
                    }
                    if (showTotalCount) {
                        CounterStat(
                            label = stringResource(R.string.counter_total_count_label),
                            value = state.totalCount.toString()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(TasbiSpacing.xl))

                CounterControls(
                    canDecrement = state.count > 0,
                    canUndo = state.canUndo,
                    onIncrement = onIncrement,
                    onDecrement = onDecrement,
                    onUndo = onUndo
                )

                Spacer(modifier = Modifier.height(TasbiSpacing.lg))

                SessionFooter(
                    elapsedMillis = state.elapsedMillis,
                    target = state.target,
                    canReset = state.canReset,
                    onReset = onReset,
                    onSetCounterTarget = onSetCounterTarget
                )

                Spacer(modifier = Modifier.height(TasbiSpacing.lg))

                AutoCounterControls(
                    autoState = state.autoState,
                    intervalMillis = state.autoIntervalMillis,
                    onStart = onStartAuto,
                    onPause = onPauseAuto,
                    onResume = onResumeAuto,
                    onStop = onStopAuto,
                    onSetInterval = onSetAutoInterval
                )
            }
        }
    }
}

@Composable
private fun CounterTopBar(
    onOpenCounters: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenSettings: () -> Unit,
    soundCount: Boolean,
    onToggleSoundCount: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.xs)) {
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_sound_24),
                    contentDescription = stringResource(
                        if (soundCount) {
                            R.string.sound_count_on
                        } else {
                            R.string.sound_count_off
                        }
                    ),
                    onClick = onToggleSoundCount,
                    size = 44.dp,
                    style = if (soundCount) {
                        TasbiButtonStyle.Primary
                    } else {
                        TasbiButtonStyle.Glass
                    }
                )
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_list_24),
                    contentDescription = stringResource(R.string.nav_counters),
                    onClick = onOpenCounters,
                    size = 44.dp
                )
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_stats_24),
                    contentDescription = stringResource(R.string.nav_statistics),
                    onClick = onOpenStatistics,
                    size = 44.dp
                )
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_settings_24),
                    contentDescription = stringResource(R.string.nav_settings),
                    onClick = onOpenSettings,
                    size = 44.dp
                )
            }
        }
    }
}

@Composable
private fun DhikrHeader(
    name: String,
    arabicText: String?,
    index: Int,
    total: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TasbiIconButton(
            icon = painterResource(R.drawable.ic_chevron_left_24),
            contentDescription = stringResource(R.string.action_previous),
            onClick = onPrevious,
            size = 44.dp
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = TasbiSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!arabicText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(TasbiSpacing.xxs))
                Text(
                    text = arabicText,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(TasbiSpacing.xs))
            Text(
                text = stringResource(R.string.counter_position, index + 1, total),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        TasbiIconButton(
            icon = painterResource(R.drawable.ic_chevron_right_24),
            contentDescription = stringResource(R.string.action_next),
            onClick = onNext,
            size = 44.dp
        )
    }
}

@Composable
private fun CounterDial(
    state: CounterUiState,
    onIncrement: () -> Unit,
    showLapLimit: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    val accent = if (state.isRoundComplete) scheme.secondary else scheme.primary
    val accentSoft = lerp(accent, scheme.secondary, 0.6f)
    val trackColor = scheme.onSurface.copy(alpha = 0.10f)
    val progress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "counterDialProgress"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .widthIn(max = 320.dp)
            .aspectRatio(1f)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.action_increment),
                onClick = onIncrement
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 12.dp.toPx()
            val inset = strokeWidth / 2f + 10.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val arcTopLeft = Offset(inset, inset)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                    center = center,
                    radius = size.minDimension / 2f
                ),
                radius = size.minDimension / 2f
            )

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            if (progress > 0.001f) {
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(accent, accentSoft),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = state.count.toString(),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (showLapLimit) {
                Text(
                    text = stringResource(R.string.counter_of_target, state.target),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.6.sp
                )
            }
        }
    }
}

@Composable
private fun CounterStatusLine(state: CounterUiState) {
    Box(
        modifier = Modifier.height(18.dp),
        contentAlignment = Alignment.Center
    ) {
        if (state.isRoundComplete) {
            Text(
                text = stringResource(R.string.counter_round_complete, state.completedRounds),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                letterSpacing = 1.6.sp
            )
        } else {
            Text(
                text = stringResource(R.string.counter_tap_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                letterSpacing = 1.2.sp
            )
        }
    }
}

@Composable
private fun CounterStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassColors.current
    val shape = RoundedCornerShape(percent = 50)

    Column(
        modifier = modifier
            .clip(shape)
            .background(glass.fill)
            .border(1.dp, glass.border, shape)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.4.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CounterControls(
    canDecrement: Boolean,
    canUndo: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onUndo: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.md)
    ) {
        TasbiIconButton(
            icon = painterResource(R.drawable.ic_remove_24),
            contentDescription = stringResource(R.string.action_decrement),
            onClick = onDecrement,
            style = TasbiButtonStyle.Glass,
            size = 56.dp,
            enabled = canDecrement
        )
        TasbiButton(
            text = stringResource(R.string.action_undo),
            onClick = onUndo,
            style = TasbiButtonStyle.Glass,
            enabled = canUndo,
            icon = painterResource(R.drawable.ic_undo_24)
        )
        TasbiIconButton(
            icon = painterResource(R.drawable.ic_add_24),
            contentDescription = stringResource(R.string.action_increment),
            onClick = onIncrement,
            style = TasbiButtonStyle.Primary,
            size = 64.dp
        )
    }
}

@Composable
private fun SessionFooter(
    elapsedMillis: Long,
    target: Int,
    canReset: Boolean,
    onReset: () -> Unit,
    onSetCounterTarget: (Int) -> Unit
) {
    var showTargetDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(R.string.counter_session_label).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.4.sp
            )
            Text(
                text = formatElapsed(elapsedMillis),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        TasbiButton(
            text = stringResource(R.string.action_reset),
            onClick = onReset,
            style = TasbiButtonStyle.Quiet,
            enabled = canReset,
            icon = painterResource(R.drawable.ic_reset_24)
        )
        TasbiIconButton(
            icon = painterResource(R.drawable.ic_edit_24),
            contentDescription = stringResource(R.string.counter_set_target),
            onClick = { showTargetDialog = true },
            modifier = Modifier.padding(TasbiSpacing.sm)
        )
    }

    if (showTargetDialog) {
        SetTargetDialog(
            currentTarget = target,
            onConfirm = { newTarget ->
                showTargetDialog = false
                onSetCounterTarget(newTarget)
            },
            onDismiss = { showTargetDialog = false }
        )
    }
}

@Composable
private fun SetTargetDialog(
    currentTarget: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by rememberSaveable(currentTarget) {
        mutableStateOf(currentTarget.toString())
    }
    val parsed = input.toIntOrNull()
    val isValid = parsed != null && parsed in 1..1_000_000

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.counter_set_target)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.counter_set_target_message, currentTarget),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(TasbiSpacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.xs)) {
                    listOf(33, 100, 1000).forEach { preset ->
                        TasbiButton(
                            text = preset.toString(),
                            onClick = { input = preset.toString() },
                            style = if (parsed == preset) {
                                TasbiButtonStyle.Primary
                            } else {
                                TasbiButtonStyle.Glass
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(TasbiSpacing.sm))
                OutlinedTextField(
                    value = input,
                    onValueChange = { value ->
                        input = value.filter { it.isDigit() }.take(7)
                    },
                    label = { Text(text = stringResource(R.string.editor_target_label)) },
                    singleLine = true,
                    isError = input.isNotEmpty() && !isValid,
                    supportingText = {
                        Text(
                            text = if (input.isNotEmpty() && !isValid) {
                                stringResource(R.string.editor_target_error)
                            } else {
                                stringResource(R.string.editor_target_helper)
                            }
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let(onConfirm) },
                enabled = isValid
            ) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun RoundCompleteHaptic(state: CounterUiState) {
    val inPreview = LocalInspectionMode.current
    val haptic = LocalHapticFeedback.current
    var lastAnnouncedRound by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.completedRounds, state.count, inPreview) {
        if (inPreview) return@LaunchedEffect
        if (state.completedRounds < lastAnnouncedRound) {
            lastAnnouncedRound = 0
        }
        if (state.isRoundComplete && state.completedRounds > lastAnnouncedRound) {
            lastAnnouncedRound = state.completedRounds
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
}

/**
 * Stateful entry point used by navigation: owns the shared view model and the
 * reset confirmation dialog.
 */
@Composable
fun MainCounterRoute(
    viewModel: CounterViewModel,
    settingsViewModel: com.tasbi_master.app.ui.viewmodel.SettingsViewModel,
    onToggleSoundCount: () -> Unit,
    onOpenCounters: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddCounter: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val soundPlayer = remember(context) {
        CounterSoundPlayer(context.applicationContext)
    }

    // Feedback on count changes
    val haptic = LocalHapticFeedback.current
    var lastCount by remember { mutableStateOf<Long?>(null) }
    var lastRounds by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.count, state.completedRounds) {
        val prevCount = lastCount
        val prevRounds = lastRounds
        if (prevCount != null && state.count != prevCount) {
            if (settings.vibrationCount) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (settings.soundCount && state.count > prevCount) {
                soundPlayer.playCount()
            }
        }
        if (prevRounds != null && state.completedRounds > (prevRounds ?: 0)) {
            if (settings.vibrationRound) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            if (settings.soundRound) {
                soundPlayer.playRound()
            }
        }
        lastCount = state.count
        lastRounds = state.completedRounds
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopAutoCounter() }
    }

    DisposableEffect(soundPlayer) {
        onDispose { soundPlayer.release() }
    }

    MainCounterScreen(
        state = state,
        onIncrement = viewModel::increment,
        onDecrement = viewModel::decrement,
        onUndo = viewModel::undo,
        onReset = { showResetDialog = true },
        onPrevious = viewModel::previousCounter,
        onNext = viewModel::nextCounter,
        onOpenCounters = onOpenCounters,
        onOpenStatistics = onOpenStatistics,
        onOpenSettings = onOpenSettings,
        onAddCounter = onAddCounter,
        onStartAuto = viewModel::startAutoCounter,
        onPauseAuto = viewModel::pauseAutoCounter,
        onResumeAuto = viewModel::resumeAutoCounter,
        onStopAuto = viewModel::stopAutoCounter,
        onSetAutoInterval = viewModel::setAutoInterval,
        soundCount = settings.soundCount,
        onToggleSoundCount = onToggleSoundCount,
        onSetCounterTarget = viewModel::setCounterTarget,
        showCounterName = settings.displayShowName,
        showRounds = settings.displayShowRounds,
        showLapLimit = settings.displayShowLapLimit,
        showPercent = settings.displayShowPercent
    )

    if (showResetDialog) {
        TasbiDialog(
            title = stringResource(R.string.dialog_reset_title),
            message = stringResource(
                R.string.dialog_reset_message,
                state.counterName
            ),
            confirmLabel = stringResource(R.string.dialog_reset_confirm),
            onConfirm = {
                showResetDialog = false
                viewModel.reset()
            },
            onDismiss = { showResetDialog = false },
            destructive = true
        )
    }
}

@Composable
private fun AutoCounterControls(
    autoState: AutoCounterState,
    intervalMillis: Long,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onSetInterval: (Long) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalGlassColors.current
    val shape = RoundedCornerShape(percent = 12)

    TasbiCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.auto_counter_label).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                letterSpacing = 1.4.sp
            )
            Spacer(modifier = Modifier.weight(1f))
            if (autoState == AutoCounterState.RUNNING) {
                Text(
                    text = stringResource(R.string.auto_counter_active).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.secondary,
                    letterSpacing = 1.4.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(TasbiSpacing.sm))

        Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.xs)) {
            listOf(1_000L, 2_000L, 3_000L, 5_000L).forEach { ms ->
                val selected = intervalMillis == ms
                TasbiButton(
                    text = stringResource(R.string.auto_counter_seconds, ms / 1000),
                    onClick = { onSetInterval(ms) },
                    style = if (selected) TasbiButtonStyle.Primary else TasbiButtonStyle.Glass,
                    enabled = autoState == AutoCounterState.IDLE
                )
            }
        }

        Spacer(modifier = Modifier.height(TasbiSpacing.sm))

        Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.sm)) {
            when (autoState) {
                AutoCounterState.IDLE -> TasbiButton(
                    text = stringResource(R.string.auto_counter_start),
                    onClick = onStart,
                    icon = painterResource(R.drawable.ic_add_24),
                    modifier = Modifier.weight(1f)
                )
                AutoCounterState.RUNNING -> {
                    TasbiButton(
                        text = stringResource(R.string.auto_counter_pause),
                        onClick = onPause,
                        style = TasbiButtonStyle.Glass,
                        modifier = Modifier.weight(1f)
                    )
                    TasbiButton(
                        text = stringResource(R.string.auto_counter_stop),
                        onClick = onStop,
                        style = TasbiButtonStyle.Quiet,
                        modifier = Modifier.weight(1f)
                    )
                }
                AutoCounterState.PAUSED -> {
                    TasbiButton(
                        text = stringResource(R.string.auto_counter_resume),
                        onClick = onResume,
                        modifier = Modifier.weight(1f)
                    )
                    TasbiButton(
                        text = stringResource(R.string.auto_counter_stop),
                        onClick = onStop,
                        style = TasbiButtonStyle.Quiet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private val previewCounterState = CounterUiState(
    counterId = "subhanallah",
    counterName = "SubhanAllah",
    arabicText = "سُبْحَانَ ٱللَّٰهِ",
    count = 21,
    target = 33,
    completedRounds = 2,
    index = 0,
    totalCounters = 3,
    elapsedMillis = 4 * 60_000L + 12_000L,
    canUndo = true,
    canReset = true
)

@Preview(name = "Main counter - Ocean dark", showBackground = true, widthDp = 400, heightDp = 860)
@Composable
private fun MainCounterDarkPreview() {
    TasbiTheme(darkTheme = true) {
        MainCounterScreen(
            state = previewCounterState,
            onIncrement = {},
            onDecrement = {},
            onUndo = {},
            onReset = {},
            onPrevious = {},
            onNext = {},
            onOpenCounters = {},
            onOpenStatistics = {},
            onOpenSettings = {},
            onAddCounter = {},
            onStartAuto = {},
            onPauseAuto = {},
            onResumeAuto = {},
            onStopAuto = {},
            onSetAutoInterval = {}
        )
    }
}

@Preview(name = "Main counter - Ocean light", showBackground = true, widthDp = 400, heightDp = 860)
@Composable
private fun MainCounterLightPreview() {
    TasbiTheme(darkTheme = false) {
        MainCounterScreen(
            state = previewCounterState.copy(
                count = 33,
                completedRounds = 3,
                canUndo = true
            ),
            onIncrement = {},
            onDecrement = {},
            onUndo = {},
            onReset = {},
            onPrevious = {},
            onNext = {},
            onOpenCounters = {},
            onOpenStatistics = {},
            onOpenSettings = {},
            onAddCounter = {},
            onStartAuto = {},
            onPauseAuto = {},
            onResumeAuto = {},
            onStopAuto = {},
            onSetAutoInterval = {}
        )
    }
}

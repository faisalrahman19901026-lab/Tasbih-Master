package com.tasbi_master.app.ui.screens.counter

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tasbi_master.app.R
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
 * M04 counter management: browse, search, activate, reset, edit and delete 
 * counters. The screen is stateless; the route owns the search query and the 
 * confirmation dialogs.
 */
@Composable
fun CounterListScreen(
    counters: List<CounterSummary>,
    query: String,
    isLoading: Boolean = false,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onSelect: (String) -> Unit,
    onEdit: (String) -> Unit,
    onOpenStatistics: (String) -> Unit,
    onResetRequest: (CounterSummary) -> Unit,
    onDeleteRequest: (CounterSummary) -> Unit,
    onReorder: (Int, Int) -> Unit = { _, _ -> },
    onResetToDefault: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val visibleCounters = remember(counters, query) {
        val needle = query.trim()
        if (needle.isEmpty()) {
            counters
        } else {
            counters.filter { counter ->
                counter.name.contains(needle, ignoreCase = true) ||
                    counter.arabicText?.contains(needle, ignoreCase = true) == true
            }
        }
    }

    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val verticalSpacingPx = with(density) { TasbiSpacing.md.toPx() }
    val autoScrollEdgePx = with(density) { 96.dp.toPx() }
    val autoScrollMaxStepPx = with(density) { 14.dp.toPx() }

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dropVisibleIndex by remember { mutableIntStateOf(-1) }
    var draggedItemHeightPx by remember { mutableFloatStateOf(0f) }
    var autoScrollSpeed by remember { mutableFloatStateOf(0f) }

    // Keep the drag callbacks reading the freshest list without restarting the
    // pointer-input coroutine on every recomposition.
    val latestCounters by rememberUpdatedState(counters)
    val latestVisibleCounters by rememberUpdatedState(visibleCounters)
    val latestOnReorder by rememberUpdatedState(onReorder)
    val latestAutoScrollSpeed by rememberUpdatedState(autoScrollSpeed)

    fun recalculateDropTarget() {
        val id = draggingId ?: return
        val dragged = listState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == id } ?: return
        val draggedCenter = dragged.offset + dragged.size / 2f + dragOffsetY
        var target = dragged.index
        listState.layoutInfo.visibleItemsInfo.forEach { item ->
            if (item.index == dragged.index) return@forEach
            val itemCenter = item.offset + item.size / 2f
            if (item.index > dragged.index && draggedCenter > itemCenter) {
                if (item.index > target) target = item.index
            } else if (item.index < dragged.index && draggedCenter < itemCenter) {
                if (item.index < target) target = item.index
            }
        }
        dropVisibleIndex = target
    }

    fun updateAutoScroll() {
        val id = draggingId ?: return
        val info = listState.layoutInfo
        val dragged = info.visibleItemsInfo.firstOrNull { it.key == id } ?: return
        val top = dragged.offset + dragOffsetY
        val bottom = top + dragged.size
        autoScrollSpeed = when {
            top < info.viewportStartOffset + autoScrollEdgePx -> {
                val intensity =
                    ((info.viewportStartOffset + autoScrollEdgePx - top) / autoScrollEdgePx)
                        .coerceIn(0f, 1f)
                -autoScrollMaxStepPx * intensity
            }

            bottom > info.viewportEndOffset - autoScrollEdgePx -> {
                val intensity =
                    ((bottom - (info.viewportEndOffset - autoScrollEdgePx)) / autoScrollEdgePx)
                        .coerceIn(0f, 1f)
                autoScrollMaxStepPx * intensity
            }

            else -> 0f
        }
    }

    fun beginDrag(id: String) {
        if (draggingId == id) return
        val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id } ?: return
        draggingId = id
        dragOffsetY = 0f
        dropVisibleIndex = info.index
        draggedItemHeightPx = info.size.toFloat()
        autoScrollSpeed = 0f
    }

    fun updateDrag(deltaY: Float) {
        if (draggingId == null) return
        dragOffsetY += deltaY
        recalculateDropTarget()
        updateAutoScroll()
    }

    fun finishDrag(commit: Boolean) {
        val id = draggingId
        val targetVisibleIndex = dropVisibleIndex
        draggingId = null
        dragOffsetY = 0f
        dropVisibleIndex = -1
        autoScrollSpeed = 0f
        if (!commit || id == null || targetVisibleIndex < 0) return

        // The LazyColumn index is relative to the filtered list. Translate the
        // drop target back to the repository's full, sortOrder-based list so a
        // search query can never corrupt the persisted order.
        val targetId = latestVisibleCounters.getOrNull(targetVisibleIndex)?.id ?: return
        val fromIndex = latestCounters.indexOfFirst { it.id == id }
        val toIndex = latestCounters.indexOfFirst { it.id == targetId }
        if (fromIndex >= 0 && toIndex >= 0 && fromIndex != toIndex) {
            latestOnReorder(fromIndex, toIndex)
        }
    }

    // While a card is held near the top or bottom edge, keep scrolling so a
    // lower counter (for example Astaghfirullah) can be dragged all the way to
    // the top even when it starts outside the visible viewport. The dragged
    // card's translation is compensated by the scrolled amount so it keeps
    // following the finger instead of jumping with the list.
    LaunchedEffect(draggingId) {
        if (draggingId == null) return@LaunchedEffect
        while (true) {
            val speed = latestAutoScrollSpeed
            if (speed != 0f) {
                val consumed = listState.scrollBy(speed)
                if (consumed != 0f) {
                    dragOffsetY += consumed
                    recalculateDropTarget()
                }
            }
            withFrameNanos { }
        }
    }

    OceanBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = TasbiSpacing.screenGutter)
        ) {
            CounterListTopBar(
                counterCount = counters.size,
                onBack = onBack,
                onAdd = onAdd,
                onResetToDefault = onResetToDefault
            )

            Spacer(modifier = Modifier.height(TasbiSpacing.md))

            if (counters.isNotEmpty()) {
                CounterSearchField(
                    value = query,
                    onValueChange = onQueryChange
                )

                Spacer(modifier = Modifier.height(TasbiSpacing.md))
            }

            when {
                isLoading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator()
                }

                counters.isEmpty() -> EmptyCounters(onAdd = onAdd)

                visibleCounters.isEmpty() -> NoSearchResults(query = query)

                else -> LazyColumn(
                    state = listState,
                    // While a row is being dragged the list itself must not
                    // scroll, otherwise the drag offset and scroll offset fight.
                    userScrollEnabled = draggingId == null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(TasbiSpacing.md),
                    contentPadding = PaddingValues(
                        top = TasbiSpacing.xs,
                        bottom = TasbiSpacing.lg
                    )
                ) {
                    itemsIndexed(items = visibleCounters, key = { _, counter -> counter.id }) { index, counter ->
                        val draggingVisibleIndex = if (draggingId == null) {
                            -1
                        } else {
                            visibleCounters.indexOfFirst { it.id == draggingId }
                        }
                        val rowShift = when {
                            draggingVisibleIndex < 0 -> 0f
                            dropVisibleIndex > draggingVisibleIndex &&
                                index > draggingVisibleIndex &&
                                index <= dropVisibleIndex ->
                                -(draggedItemHeightPx + verticalSpacingPx)

                            dropVisibleIndex < draggingVisibleIndex &&
                                index >= dropVisibleIndex &&
                                index < draggingVisibleIndex ->
                                draggedItemHeightPx + verticalSpacingPx

                            else -> 0f
                        }
                        val isDragging = draggingId == counter.id
                        val animatedShift by animateFloatAsState(
                            targetValue = if (isDragging) 0f else rowShift,
                            animationSpec = tween(durationMillis = 160),
                            label = "counterRowShift"
                        )
                        CounterListItem(
                            counter = counter,
                            isDragging = isDragging,
                            rowTranslationY = if (isDragging) dragOffsetY else animatedShift,
                            onDragStart = { beginDrag(counter.id) },
                            onDragDelta = ::updateDrag,
                            onDragEnd = { finishDrag(commit = true) },
                            onDragCancel = { finishDrag(commit = false) },
                            onClick = {
                                if (draggingId == null) onSelect(counter.id)
                            },
                            onEdit = { onEdit(counter.id) },
                            onOpenStatistics = { onOpenStatistics(counter.id) },
                            onResetRequest = { onResetRequest(counter) },
                            onDeleteRequest = { onDeleteRequest(counter) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CounterListTopBar(
    counterCount: Int,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onResetToDefault: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = TasbiSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TasbiIconButton(
            icon = painterResource(R.drawable.ic_arrow_back_24),
            contentDescription = stringResource(R.string.action_back),
            onClick = onBack
        )
        Spacer(modifier = Modifier.width(TasbiSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.nav_counters),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = pluralStringResource(
                    R.plurals.counters_count,
                    counterCount,
                    counterCount
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TasbiIconButton(
            icon = painterResource(R.drawable.ic_reset_24),
            contentDescription = stringResource(R.string.reset_to_default),
            onClick = onResetToDefault,
            style = TasbiButtonStyle.Quiet
        )
        Spacer(modifier = Modifier.width(TasbiSpacing.xs))
        TasbiIconButton(
            icon = painterResource(R.drawable.ic_add_24),
            contentDescription = stringResource(R.string.action_new_counter),
            onClick = onAdd,
            style = TasbiButtonStyle.Primary
        )
    }
}

@Composable
private fun CounterSearchField(
    value: String,
    onValueChange: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalGlassColors.current
    val shape = RoundedCornerShape(percent = 50)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glass.fill)
            .border(1.dp, glass.border, shape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search_24),
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(TasbiSpacing.sm))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = stringResource(R.string.counters_search_placeholder),
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            TasbiIconButton(
                icon = painterResource(R.drawable.ic_close_24),
                contentDescription = stringResource(R.string.counters_search_clear),
                onClick = { onValueChange("") },
                style = TasbiButtonStyle.Quiet,
                size = 32.dp
            )
        }
    }
}

@Composable
private fun CounterListItem(
    counter: CounterSummary,
    isDragging: Boolean,
    rowTranslationY: Float,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onOpenStatistics: () -> Unit,
    onResetRequest: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = if (counter.isRoundComplete) scheme.secondary else scheme.primary

    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)

    TasbiCard(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 10f else 0f)
            .graphicsLayer {
                translationY = rowTranslationY
                val dragScale = if (isDragging) 1.02f else 1f
                scaleX = dragScale
                scaleY = dragScale
                alpha = if (isDragging) 0.97f else 1f
            }
            // The whole card is draggable: press and hold anywhere on the row
            // to start reordering. A long-press (instead of an immediate drag)
            // leaves normal vertical swipes to the LazyColumn, so list
            // scrolling still works smoothly. The "=" handle below keeps the
            // immediate drag shortcut for users who prefer it.
            .pointerInput(counter.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { currentOnDragStart() },
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragCancel() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        currentOnDragDelta(dragAmount.y)
                    }
                )
            },
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        onClick = { if (!isDragging) onClick() },
        onClickLabel = stringResource(R.string.action_open_counter, counter.name)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .pointerInput(counter.id) {
                        detectDragGestures(
                            onDragStart = { currentOnDragStart() },
                            onDragEnd = { currentOnDragEnd() },
                            onDragCancel = { currentOnDragCancel() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                currentOnDragDelta(dragAmount.y)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_drag_handle_24),
                    contentDescription = stringResource(
                        R.string.action_reorder_counter,
                        counter.name
                    ),
                    tint = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(TasbiSpacing.xs))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = counter.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (counter.isActive) scheme.primary else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!counter.arabicText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(TasbiSpacing.xxs))
                    Text(
                        text = counter.arabicText,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.primary.copy(alpha = if (counter.isActive) 1f else 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (counter.isActive) {
                ActiveBadge()
            }
        }

        Spacer(modifier = Modifier.height(TasbiSpacing.sm))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = counter.count.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = scheme.onSurface
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.counter_of_target, counter.target),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatElapsed(counter.elapsedMillis),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface
                )
                Text(
                    text = counterStatus(counter),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (counter.isActive) {
                        scheme.secondary
                    } else {
                        scheme.onSurfaceVariant
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(TasbiSpacing.sm))

        CounterProgressBar(progress = counter.progress, accent = accent)

        Spacer(modifier = Modifier.height(TasbiSpacing.xs))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = pluralStringResource(
                    R.plurals.counter_rounds_short,
                    counter.completedRounds,
                    counter.completedRounds
                ),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.xs)) {
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_reset_24),
                    contentDescription = stringResource(
                        R.string.action_reset_counter_for,
                        counter.name
                    ),
                    onClick = onResetRequest,
                    style = TasbiButtonStyle.Quiet,
                    size = 38.dp,
                    enabled = counter.canReset
                )
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_stats_24),
                    contentDescription = stringResource(
                        R.string.action_view_statistics_for,
                        counter.name
                    ),
                    onClick = onOpenStatistics,
                    style = TasbiButtonStyle.Quiet,
                    size = 38.dp
                )
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_edit_24),
                    contentDescription = stringResource(
                        R.string.action_edit_counter_for,
                        counter.name
                    ),
                    onClick = onEdit,
                    style = TasbiButtonStyle.Quiet,
                    size = 38.dp
                )
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_delete_24),
                    contentDescription = stringResource(
                        R.string.action_delete_counter_for,
                        counter.name
                    ),
                    onClick = onDeleteRequest,
                    style = TasbiButtonStyle.Quiet,
                    size = 38.dp
                )
            }
        }
    }
}

@Composable
private fun ActiveBadge() {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(percent = 50)

    Box(
        modifier = Modifier
            .clip(shape)
            .background(scheme.secondaryContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = stringResource(R.string.counters_active_badge).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSecondaryContainer,
            letterSpacing = 1.sp
        )
    }
}

@Composable
private fun CounterProgressBar(
    progress: Float,
    accent: androidx.compose.ui.graphics.Color
) {
    val trackShape = RoundedCornerShape(percent = 50)
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(trackShape)
            .background(track)
    ) {
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(trackShape)
                    .background(accent)
            )
        }
    }
}

@Composable
private fun counterStatus(counter: CounterSummary): String = when {
    counter.isActive -> stringResource(R.string.counters_status_active)
    counter.elapsedMillis > 0L -> stringResource(R.string.counters_status_in_progress)
    else -> stringResource(R.string.counters_status_not_started)
}

@Composable
private fun EmptyCounters(onAdd: () -> Unit) {
    TasbiCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
    ) {
        Text(
            text = stringResource(R.string.counters_empty_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(TasbiSpacing.sm))
        Text(
            text = stringResource(R.string.counters_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(TasbiSpacing.lg))
        TasbiButton(
            text = stringResource(R.string.action_add_counter),
            onClick = onAdd,
            icon = painterResource(R.drawable.ic_add_24)
        )
    }
}

@Composable
private fun NoSearchResults(query: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = TasbiSpacing.xl),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.counters_no_results, query.trim()),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Stateful list entry point: owns the search text and the reset/delete
 * confirmations so each counter is modified only after explicit approval.
 */
@Composable
fun CounterListRoute(
    state: CounterUiState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onSelect: (String) -> Unit,
    onOpenStatistics: (String) -> Unit,
    onReset: (String) -> Unit,
    onDelete: (String) -> Unit,
    onReorder: (Int, Int) -> Unit,
    onResetToDefault: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var pendingReset by remember { mutableStateOf<CounterSummary?>(null) }
    var pendingDelete by remember { mutableStateOf<CounterSummary?>(null) }
    var pendingResetToDefault by remember { mutableStateOf(false) }

    CounterListScreen(
        counters = state.counters,
        query = query,
        isLoading = state.isLoading,
        onQueryChange = { query = it },
        onBack = onBack,
        onAdd = onAdd,
        onSelect = onSelect,
        onEdit = onEdit,
        onOpenStatistics = onOpenStatistics,
        onResetRequest = { pendingReset = it },
        onDeleteRequest = { pendingDelete = it },
        onReorder = onReorder,
        onResetToDefault = { pendingResetToDefault = true }
    )

    pendingReset?.let { counter ->
        TasbiDialog(
            title = stringResource(R.string.dialog_reset_title),
            message = stringResource(R.string.dialog_reset_message, counter.name),
            confirmLabel = stringResource(R.string.dialog_reset_confirm),
            onConfirm = {
                pendingReset = null
                onReset(counter.id)
            },
            onDismiss = { pendingReset = null },
            destructive = true
        )
    }

    pendingDelete?.let { counter ->
        TasbiDialog(
            title = stringResource(R.string.dialog_delete_title),
            message = stringResource(R.string.dialog_delete_message, counter.name),
            confirmLabel = stringResource(R.string.dialog_delete_confirm),
            onConfirm = {
                pendingDelete = null
                onDelete(counter.id)
            },
            onDismiss = { pendingDelete = null },
            destructive = true
        )
    }

    if (pendingResetToDefault) {
        TasbiDialog(
            title = stringResource(R.string.dialog_reset_to_default_title),
            message = stringResource(R.string.dialog_reset_to_default_message),
            confirmLabel = stringResource(R.string.dialog_reset_to_default_confirm),
            onConfirm = {
                pendingResetToDefault = false
                onResetToDefault()
            },
            onDismiss = { pendingResetToDefault = false },
            destructive = true
        )
    }
}

private val previewCounters = listOf(
    CounterSummary(
        id = "subhanallah",
        name = "SubhanAllah",
        arabicText = "سُبْحَانَ ٱللَّٰهِ",
        count = 21,
        target = 33,
        completedRounds = 2,
        elapsedMillis = 4 * 60_000L + 12_000L,
        isActive = true,
        sortOrder = 1
    ),
    CounterSummary(
        id = "alhamdulillah",
        name = "Alhamdulillah",
        arabicText = "ٱلْحَمْدُ لِلَّٰهِ",
        count = 33,
        target = 33,
        completedRounds = 4,
        elapsedMillis = 11 * 60_000L,
        isActive = false,
        sortOrder = 2
    ),
    CounterSummary(
        id = "allahuakbar",
        name = "Allahu Akbar",
        arabicText = "ٱللَّٰهُ أَكْبَرُ",
        count = 0,
        target = 34,
        completedRounds = 0,
        elapsedMillis = 0L,
        isActive = false,
        sortOrder = 3
    )
)

private val previewListState = CounterUiState(
    counterId = "subhanallah",
    counterName = "SubhanAllah",
    count = 21,
    target = 33,
    completedRounds = 2,
    index = 0,
    totalCounters = 3,
    elapsedMillis = 4 * 60_000L + 12_000L,
    canUndo = true,
    canReset = true,
    counters = previewCounters
)

@Preview(name = "Counter list - Ocean dark", showBackground = true, widthDp = 400, heightDp = 860)
@Composable
private fun CounterListDarkPreview() {
    TasbiTheme(darkTheme = true) {
        CounterListScreen(
            counters = previewListState.counters,
            query = "",
            onQueryChange = {},
            onBack = {},
            onAdd = {},
            onSelect = {},
            onEdit = {},
            onOpenStatistics = {},
            onResetRequest = {},
            onDeleteRequest = {}
        )
    }
}

@Preview(name = "Counter list - Ocean light", showBackground = true, widthDp = 400, heightDp = 860)
@Composable
private fun CounterListLightPreview() {
    TasbiTheme(darkTheme = false) {
        CounterListScreen(
            counters = previewListState.counters,
            query = "",
            onQueryChange = {},
            onBack = {},
            onAdd = {},
            onSelect = {},
            onEdit = {},
            onOpenStatistics = {},
            onResetRequest = {},
            onDeleteRequest = {}
        )
    }
}
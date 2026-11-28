package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskTimeline
import it.matteopinna.myroutines.feature.tasks.domain.TimelineBar
import it.matteopinna.myroutines.feature.tasks.domain.TimelineWindow
import it.matteopinna.myroutines.feature.tasks.domain.canShiftDates
import it.matteopinna.myroutines.feature.tasks.domain.dateSpan
import it.matteopinna.myroutines.feature.tasks.domain.daysDragged
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.timeline_after
import it.matteopinna.myroutines.feature.tasks.resources.timeline_bar
import it.matteopinna.myroutines.feature.tasks.resources.timeline_bar_day
import it.matteopinna.myroutines.feature.tasks.resources.timeline_before
import it.matteopinna.myroutines.feature.tasks.resources.timeline_empty
import it.matteopinna.myroutines.feature.tasks.resources.timeline_next
import it.matteopinna.myroutines.feature.tasks.resources.timeline_outside
import it.matteopinna.myroutines.feature.tasks.resources.timeline_previous
import it.matteopinna.myroutines.feature.tasks.resources.timeline_range
import it.matteopinna.myroutines.feature.tasks.resources.timeline_today
import it.matteopinna.myroutines.feature.tasks.resources.timeline_undated
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val MIN_DAY_WIDTH = 72.dp
private const val MIN_DAYS = 7
private const val MAX_DAYS = 14
private val BAR_HEIGHT = 32.dp
private val DAY_HEADER_HEIGHT = 40.dp
private val WEEKDAYS = listOf("lun", "mar", "mer", "gio", "ven", "sab", "dom")

/** Callbacks of the timeline: open a task, move the window, tell how many days fit. */
internal class TimelineActions(
    val onOpen: (String) -> Unit,
    val onShift: (Int) -> Unit,
    val onToday: () -> Unit,
    val onDays: (Int) -> Unit,
    val onMoveDates: (Task, Int) -> Unit,
    val onMove: (Task, GroupKey) -> Unit,
)

internal class TimelineLaneDrag {
    var pointer by mutableStateOf(Offset.Zero)
        private set
    var active by mutableStateOf(false)
        private set

    private var targets by mutableStateOf(emptyList<GroupKey>())
    private val regions = mutableStateMapOf<String, LaneRegion>()

    val hovered: GroupKey?
        get() =
            if (active) {
                targets.firstOrNull { target ->
                    regions.values.any { region -> region.group == target && region.bounds.contains(pointer) }
                }
            } else {
                null
            }

    fun register(
        id: String,
        group: GroupKey,
        bounds: Rect,
    ) {
        regions[id] = LaneRegion(group, bounds)
    }

    fun unregister(id: String) {
        regions.remove(id)
    }

    fun start(
        at: Offset,
        targets: List<GroupKey>,
    ) {
        pointer = at
        this.targets = targets
        active = true
    }

    fun moveBy(amount: Offset) {
        pointer += amount
    }

    fun end(): GroupKey? {
        val target = hovered
        active = false
        targets = emptyList()
        return target
    }

    private data class LaneRegion(
        val group: GroupKey,
        val bounds: Rect,
    )
}

/**
 * Timeline layout (spec §3 Views): the days across, one lane per group, each open task with a date as a
 * bar from its planned day to its due day. Tasks outside the window or without a date are only counted.
 */
@Composable
internal fun TaskTimelineView(
    state: TasksUiState,
    selectedId: String?,
    actions: TimelineActions,
    modifier: Modifier = Modifier,
) {
    val timeline = state.timeline ?: return
    val spacing = AppTheme.spacing
    val laneDrag = remember { TimelineLaneDrag() }
    BoxWithConstraints(modifier) {
        val usable = maxWidth - spacing.pageHorizontal * 2
        val days = (usable / MIN_DAY_WIDTH).toInt().coerceIn(MIN_DAYS, MAX_DAYS)
        LaunchedEffect(days) { actions.onDays(days) }
        val dayWidth = usable / timeline.window.days
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = spacing.pageHorizontal,
                    end = spacing.pageHorizontal,
                    bottom = 96.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
        ) {
            item(key = "nav") { WindowNav(timeline.window, state.today, actions) }
            item(key = "days") { DayHeader(timeline.window, state.today, dayWidth) }
            if (timeline.isEmpty) {
                item(key = "empty") { EmptyState(stringResource(Res.string.timeline_empty)) }
            }
            timeline.lanes.forEach { lane ->
                item(key = "lane-${lane.key}") {
                    val regionId = "header-${lane.key}"
                    val hovered = laneDrag.active && laneDrag.hovered == lane.key
                    DisposableEffect(regionId) { onDispose { laneDrag.unregister(regionId) } }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { laneDrag.register(regionId, lane.key, it.boundsInRoot()) }
                            .then(
                                if (hovered) {
                                    Modifier
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        SectionHeader(
                            text = groupTitle(lane.key, state.projectNames, state.customFieldChoices),
                            color = groupColor(lane.key),
                        )
                    }
                }
                items(lane.bars, key = { it.task.id }) { bar ->
                    BarRow(
                        bar,
                        timeline.window,
                        state.today,
                        dayWidth,
                        bar.task.id == selectedId,
                        lane.key,
                        state.moveTargetsOf(bar.task),
                        laneDrag,
                        onOpen = { actions.onOpen(bar.task.id) },
                        onMoveDates = { days -> actions.onMoveDates(bar.task, days) },
                        onMove = { target -> actions.onMove(bar.task, target) },
                    )
                }
            }
            item(key = "outside") { OutsideNote(timeline) }
        }
    }
}

@Composable
private fun WindowNav(window: TimelineWindow, today: LocalDate, actions: TimelineActions) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { actions.onShift(-1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.timeline_previous),
            )
        }
        TextButton(onClick = actions.onToday, enabled = window.start != today) {
            Text(stringResource(Res.string.timeline_today))
        }
        IconButton(onClick = { actions.onShift(1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(Res.string.timeline_next),
            )
        }
        Text(
            text =
                stringResource(
                    Res.string.timeline_range,
                    shortDateLabel(window.start, today),
                    shortDateLabel(window.end, today),
                ),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun DayHeader(window: TimelineWindow, today: LocalDate, dayWidth: Dp) {
    Row(Modifier.height(DAY_HEADER_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
        window.dates.forEach { date ->
            val isToday = date == today
            Text(
                text = "${WEEKDAYS[date.dayOfWeek.ordinal]} ${date.day}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.width(dayWidth),
            )
        }
    }
}

/** One task: the day grid behind, today tinted, and the bar over the days it covers. */
@Composable
private fun BarRow(
    bar: TimelineBar,
    window: TimelineWindow,
    today: LocalDate,
    dayWidth: Dp,
    selected: Boolean,
    lane: GroupKey,
    moveTargets: List<GroupKey>,
    laneDrag: TimelineLaneDrag,
    onOpen: () -> Unit,
    onMoveDates: (Int) -> Unit,
    onMove: (GroupKey) -> Unit,
) {
    val dayPx = with(LocalDensity.current) { dayWidth.toPx() }
    var dragged by remember(bar.task.id, bar.first) { mutableFloatStateOf(0f) }
    var origin by remember(bar.task.id) { mutableStateOf(Offset.Zero) }
    val regionId = "task-${bar.task.id}"
    DisposableEffect(regionId) { onDispose { laneDrag.unregister(regionId) } }
    val dateDraggable =
        if (bar.task.canShiftDates()) {
            Modifier.pointerInput(bar.task.id, dayPx) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val days = daysDragged(dragged, dayPx)
                        dragged = 0f
                        if (days != 0) onMoveDates(days)
                    },
                    onDragCancel = { dragged = 0f },
                ) { change, amount ->
                    change.consume()
                    dragged += amount
                }
            }
        } else {
            Modifier
        }
    val laneDraggable =
        if (moveTargets.isNotEmpty()) {
            Modifier.pointerInput(bar.task.id, moveTargets) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset -> laneDrag.start(origin + offset, moveTargets) },
                    onDragEnd = { laneDrag.end()?.let(onMove) },
                    onDragCancel = { laneDrag.end() },
                ) { change, amount ->
                    change.consume()
                    laneDrag.moveBy(amount)
                }
            }
        } else {
            Modifier
        }
    val grid = MaterialTheme.colorScheme.outlineVariant
    val todayTint = MaterialTheme.colorScheme.primary.copy(alpha = TODAY_TINT_ALPHA)
    val todayIndex = window.dates.indexOf(today)
    val overdue = AppTheme.semanticColors.negative
    val container =
        if (bar.overdue) overdue.copy(alpha = OVERDUE_ALPHA) else MaterialTheme.colorScheme.secondaryContainer
    val content = if (bar.overdue) overdue else MaterialTheme.colorScheme.onSecondaryContainer
    val description = barDescription(bar, today)
    Box(
        Modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            .onGloballyPositioned { laneDrag.register(regionId, lane, it.boundsInRoot()) }
            .drawBehind { drawGrid(window.days, todayIndex, grid, todayTint) },
    ) {
        Surface(
            onClick = onOpen,
            shape = MaterialTheme.shapes.small,
            color = container,
            contentColor = content,
            border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
            modifier =
                Modifier
                    .offset { IntOffset((dayPx * bar.first + dragged).roundToInt(), 0) }
                    .width(dayWidth * (bar.last - bar.first + 1))
                    .height(BAR_HEIGHT)
                    .then(laneDraggable)
                    .then(dateDraggable)
                    .onGloballyPositioned { origin = it.positionInRoot() }
                    .padding(2.dp)
                    .semantics { contentDescription = description },
        ) {
            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 8.dp)) {
                Text(
                    text = (if (bar.startsBefore) "‹ " else "") + bar.task.title + (if (bar.endsAfter) " ›" else ""),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private const val TODAY_TINT_ALPHA = 0.06f
private const val OVERDUE_ALPHA = 0.16f

private fun DrawScope.drawGrid(days: Int, todayIndex: Int, line: Color, tint: Color) {
    val column = size.width / days
    if (todayIndex >= 0) drawRect(tint, topLeft = Offset(column * todayIndex, 0f), size = Size(column, size.height))
    for (index in 1 until days) {
        val x = column * index
        drawLine(line, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
    }
}

@Composable
private fun barDescription(bar: TimelineBar, today: LocalDate): String {
    val span = bar.task.dateSpan() ?: return bar.task.title
    val start = shortDateLabel(span.start, today)
    return if (span.start == span.end) {
        stringResource(Res.string.timeline_bar_day, bar.task.title, start)
    } else {
        stringResource(Res.string.timeline_bar, bar.task.title, start, shortDateLabel(span.end, today))
    }
}

@Composable
private fun OutsideNote(timeline: TaskTimeline) {
    val before = stringResource(Res.string.timeline_before, timeline.before)
    val after = stringResource(Res.string.timeline_after, timeline.after)
    val undated = stringResource(Res.string.timeline_undated, timeline.undated)
    val parts =
        buildList {
            if (timeline.before > 0) add(before)
            if (timeline.after > 0) add(after)
            if (timeline.undated > 0) add(undated)
        }
    if (parts.isEmpty()) return
    Text(
        text = "${stringResource(Res.string.timeline_outside)}: ${parts.joinToString(" · ")}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp),
    )
}

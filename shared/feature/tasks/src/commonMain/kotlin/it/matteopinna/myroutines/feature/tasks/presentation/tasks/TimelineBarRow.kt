package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.TimelineBar
import it.matteopinna.myroutines.feature.tasks.domain.TimelineWindow
import it.matteopinna.myroutines.feature.tasks.domain.canShiftDates
import it.matteopinna.myroutines.feature.tasks.domain.dateSpan
import it.matteopinna.myroutines.feature.tasks.domain.daysDragged
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.timeline_bar
import it.matteopinna.myroutines.feature.tasks.resources.timeline_bar_day
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val BAR_HEIGHT = 32.dp

/** One task: the day grid behind, today tinted, and the bar over the days it covers. */
@Composable
internal fun BarRow(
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

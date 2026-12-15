package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.math.roundToInt

private const val MINUTES_PER_HOUR = 60
private const val DAY_MINUTES = 24 * MINUTES_PER_HOUR
private val RESIZE_HANDLE = 10.dp
private const val HANDLE_SHARE = 3f

/** The minutes of a day covered by the range being dragged on free space; null when nothing is dragged. */
internal class RangeDrag {
    var range by mutableStateOf<IntRange?>(null)
}

/**
 * Dragging on free space of a day draws a range, in quarters of an hour, and creates something there when
 * released. A mouse starts at once; a finger needs a long press so the grid still scrolls.
 */
internal fun Modifier.dragToCreate(
    day: LocalDate,
    hourPx: Float,
    drag: RangeDrag,
    onCreate: State<((LocalDateTime, LocalDateTime) -> Unit)?>,
): Modifier =
    pointerInput(day, hourPx) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true)
            if (onCreate.value == null) return@awaitEachGesture
            val started =
                if (down.type == PointerType.Mouse) {
                    awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                } else {
                    awaitLongPressOrCancellation(down.id)
                }
            if (started == null) return@awaitEachGesture
            val anchor = minuteOf(down.position.y, hourPx)
            drag.range = quarterRange(anchor, anchor)
            val finished =
                drag(down.id) { change ->
                    change.consume()
                    drag.range = quarterRange(anchor, minuteOf(change.position.y, hourPx))
                }
            val range = drag.range
            drag.range = null
            if (finished && range != null) onCreate.value?.invoke(day.at(range.first), day.at(range.last))
        }
    }

private fun minuteOf(y: Float, hourPx: Float): Int = (y / hourPx * MINUTES_PER_HOUR).toInt().coerceIn(0, DAY_MINUTES)

/** The quarters of an hour from the one holding [a] to the one holding [b], at least one quarter long. */
internal fun quarterRange(a: Int, b: Int): IntRange {
    val low = minOf(a, b) / DRAG_SNAP_MINUTES * DRAG_SNAP_MINUTES
    val high = (maxOf(a, b) + DRAG_SNAP_MINUTES - 1) / DRAG_SNAP_MINUTES * DRAG_SNAP_MINUTES
    val end = maxOf(high, low + DRAG_SNAP_MINUTES).coerceAtMost(DAY_MINUTES)
    return minOf(low, end - DRAG_SNAP_MINUTES)..end
}

/** Minute of a day as a date-time; 24:00 is midnight of the next day. */
private fun LocalDate.at(minute: Int): LocalDateTime =
    if (minute >= DAY_MINUTES) {
        LocalDateTime(plus(1, DateTimeUnit.DAY), LocalTime(0, 0))
    } else {
        LocalDateTime(this, LocalTime(minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR))
    }

/** How far the bottom edge of an item is being dragged, in pixels. */
internal class ResizeState {
    var extra by mutableFloatStateOf(0f)
    var active by mutableStateOf(false)
}

/**
 * Dragging the bottom edge of an item with a mouse changes its length; released, it reports the change in
 * whole quarters. A finger never stretches an item already in the calendar: on a touch screen the edge is
 * too easy to catch while scrolling, so a finger only moves the item after holding it (like the move).
 */
internal fun Modifier.resizeByEdge(
    hourPx: Float,
    state: ResizeState,
    onResize: State<((Int) -> Unit)?>,
): Modifier =
    pointerInput(hourPx) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.type != PointerType.Mouse) return@awaitEachGesture
            // A short item keeps most of itself for moving.
            val handle = minOf(RESIZE_HANDLE.toPx(), size.height / HANDLE_SHARE)
            if (onResize.value == null || down.position.y < size.height - handle) return@awaitEachGesture
            val slop =
                awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                    ?: return@awaitEachGesture
            var total = slop.position.y - down.position.y
            state.active = true
            state.extra = total
            val finished =
                drag(slop.id) { change ->
                    change.consume()
                    total += change.position.y - change.previousPosition.y
                    state.extra = total
                }
            state.extra = 0f
            state.active = false
            if (finished) onResize.value?.invoke(dragToMove(0f, total, hourPx, 0f, 1).second)
        }
    }

/** Lays the item out taller (or shorter) than its slot while its bottom edge is dragged, without moving its neighbours. */
internal fun Modifier.stretchBottom(state: ResizeState): Modifier =
    layout { measurable, constraints ->
        val minimum = constraints.maxHeight.coerceAtMost(MIN_STRETCH_PX)
        val height = (constraints.maxHeight + state.extra.roundToInt()).coerceAtLeast(minimum)
        val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
    }

private const val MIN_STRETCH_PX = 24

/** The strip along the bottom edge that shows, under a mouse, that the item can be stretched. */
@Composable
internal fun BoxScope.ResizeHandle() {
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(RESIZE_HANDLE / 2)
            .pointerHoverIcon(resizeCursor),
    )
}

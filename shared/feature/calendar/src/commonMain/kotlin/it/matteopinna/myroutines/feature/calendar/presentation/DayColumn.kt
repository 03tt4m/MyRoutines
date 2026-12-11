package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import it.matteopinna.myroutines.core.time.MINUTES_PER_HOUR
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.MIN_VISIBLE_MINUTES
import it.matteopinna.myroutines.feature.calendar.domain.isMovable
import it.matteopinna.myroutines.feature.calendar.domain.isResizable
import it.matteopinna.myroutines.feature.calendar.domain.layoutColumns
import it.matteopinna.myroutines.feature.calendar.domain.overEvents
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

private const val SLOT_MINUTES = 30
private const val OVERLAY_INSET = 0.4f

@Composable
internal fun DayColumn(
    day: LocalDate,
    items: List<CalendarItem>,
    nowTime: LocalTime?,
    onItemClick: (CalendarItem) -> Unit,
    onSlotClick: (LocalDateTime) -> Unit,
    dayCount: Int,
    onItemMove: ((CalendarItem, Int, Int) -> Unit)?,
    onDragActive: (Boolean) -> Unit,
    modifier: Modifier,
    blocked: List<IntRange> = emptyList(),
    rest: List<IntRange> = emptyList(),
    drop: GridDrop? = null,
    onItemResize: ((CalendarItem, Int) -> Unit)? = null,
    onRangeCreate: ((LocalDateTime, LocalDateTime) -> Unit)? = null,
    preview: GridPreview? = null,
) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val density = LocalDensity.current
    val hourPx = with(density) { HOUR_HEIGHT.toPx() }
    val onTop = remember(items, day) { overEvents(items, day) }
    val columns =
        remember(items, day) {
            val (above, below) = items.partition { it.key in onTop }
            layoutColumns(below, day) + layoutColumns(above, day)
        }
    val currentOnSlotClick by rememberUpdatedState(onSlotClick)
    val currentOnCreate = rememberUpdatedState(onRangeCreate)
    val rangeDrag = remember { RangeDrag() }
    BoxWithConstraints(
        modifier
            .onGloballyPositioned { drop?.column(it, hourPx) }
            .drawBehind {
                drawBlocked(blocked + rest, hourPx, lineColor)
                repeat(24) { hour ->
                    val y = hour * hourPx
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
                drawLine(lineColor, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 1f)
            }.dragToCreate(day, hourPx, rangeDrag, currentOnCreate)
            .pointerInput(day) {
                detectTapGestures { offset ->
                    // A tap on free space proposes a new event on the half hour under the finger.
                    val minutes = ((offset.y / hourPx) * 60).toInt() / SLOT_MINUTES * SLOT_MINUTES
                    val clamped = minutes.coerceIn(0, 24 * 60 - SLOT_MINUTES)
                    currentOnSlotClick(LocalDateTime(day, LocalTime(clamped / 60, clamped % 60)))
                }
            },
    ) {
        val columnWidth = maxWidth
        rest.forEach { RestLabel(it) }
        items.forEach { item ->
            val (column, count) = columns[item.key] ?: (0 to 1)
            val range = item.minutesOn(day)
            val length = maxOf(range.last - range.first, MIN_VISIBLE_MINUTES)
            val above = item.key in onTop
            // Over an event: the right part only, so the event's title stays readable.
            val inset = if (above) columnWidth * OVERLAY_INSET else 0.dp
            val width = (columnWidth - inset) / count
            TimedItem(
                item = item,
                onClick = onItemClick,
                onMove =
                    onItemMove?.takeIf { item.isMovable }?.let { move ->
                        { days, minutes -> move(item, days, minutes) }
                    },
                onDragActive = onDragActive,
                onResize =
                    onItemResize?.takeIf { item.isResizable }?.let { resize ->
                        { minutes -> resize(item, minutes) }
                    },
                hourPx = hourPx,
                columnPx = with(density) { columnWidth.toPx() },
                columns = dayCount,
                modifier =
                    Modifier
                        .zIndex(if (above) 1f else 0f)
                        .offset(x = inset + width * column, y = minutesToDp(range.first))
                        .width(width)
                        .height(minutesToDp(length))
                        .padding(horizontal = 1.dp, vertical = 1.dp),
            )
        }
        rangeDrag.range?.let { range -> Ghost(range, MaterialTheme.colorScheme.primary) }
        preview?.minutesOn(day)?.let { range ->
            Ghost(range, preview.color.takeIf { it != 0 }?.let(::Color) ?: MaterialTheme.colorScheme.primary)
        }
        if (nowTime != null) {
            val nowColor = MaterialTheme.colorScheme.primary
            Box(
                Modifier
                    .offset(y = minutesToDp(nowTime.hour * 60 + nowTime.minute))
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(nowColor),
            )
        }
    }
}

internal fun minutesToDp(minutes: Int): Dp = HOUR_HEIGHT * (minutes / MINUTES_PER_HOUR.toFloat())

/** A translucent block with an outline: where something new would sit. */
@Composable
private fun Ghost(minutes: IntRange, color: Color) {
    Box(
        Modifier
            .offset(y = minutesToDp(minutes.first))
            .fillMaxWidth()
            .height(minutesToDp(maxOf(minutes.last - minutes.first, MIN_VISIBLE_MINUTES)))
            .padding(1.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .background(color.copy(alpha = GHOST_ALPHA))
            .border(2.dp, color, MaterialTheme.shapes.extraSmall),
    )
}

private const val GHOST_ALPHA = 0.25f

package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.MIN_VISIBLE_MINUTES
import it.matteopinna.myroutines.feature.calendar.domain.layoutColumns
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.more_items
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private val HOUR_HEIGHT = 56.dp
private val GUTTER = 48.dp
private const val ALL_DAY_VISIBLE = 3
private const val FIRST_VISIBLE_HOUR = 7
private const val SLOT_MINUTES = 30

/** Day, three-day and week views: an hour grid with the items placed at their times (spec §8). */
@Composable
internal fun TimeGrid(
    days: List<LocalDate>,
    items: List<CalendarItem>,
    today: LocalDate,
    now: LocalDateTime,
    onItemClick: (CalendarItem) -> Unit,
    onSlotClick: (LocalDateTime) -> Unit,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    LaunchedEffect(Unit) {
        val hour = if (today in days) maxOf(0, now.hour - 1) else FIRST_VISIBLE_HOUR
        scroll.scrollTo(with(density) { (HOUR_HEIGHT * hour).roundToPx() })
    }
    Column(modifier) {
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.width(GUTTER))
            days.forEach { day ->
                DayHeader(day, today, days.size == 1, Modifier.weight(1f).clickable { onDayClick(day) })
            }
        }
        val allDay = items.filter { it.allDay }
        if (allDay.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Box(Modifier.width(GUTTER))
                days.forEach { day ->
                    AllDayCell(allDay.filter { it.touches(day) }, onItemClick, { onDayClick(day) }, Modifier.weight(1f))
                }
            }
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll)) {
            HourLabels()
            val timed = items.filterNot { it.allDay }
            days.forEach { day ->
                DayColumn(
                    day = day,
                    items = timed.filter { it.touches(day) },
                    nowTime = now.time.takeIf { day == today },
                    onItemClick = onItemClick,
                    onSlotClick = onSlotClick,
                    modifier = Modifier.weight(1f).height(HOUR_HEIGHT * 24),
                )
            }
        }
    }
}

@Composable
private fun DayHeader(day: LocalDate, today: LocalDate, single: Boolean, modifier: Modifier) {
    val isToday = day == today
    Column(modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (single) day.longLabel(today) else day.dayOfWeek.shortName(),
            style = MaterialTheme.typography.labelMedium,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!single) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    day.day.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun AllDayCell(
    items: List<CalendarItem>,
    onItemClick: (CalendarItem) -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier.padding(horizontal = 1.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items.take(ALL_DAY_VISIBLE).forEach { item -> ItemChip(item, onItemClick) }
        val hidden = items.size - ALL_DAY_VISIBLE
        if (hidden > 0) {
            Text(
                stringResource(Res.string.more_items, hidden),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(onClick = onMoreClick).padding(horizontal = 4.dp),
            )
        }
    }
}

/** A one-line item, used for all-day items and in month cells. */
@Composable
internal fun ItemChip(item: CalendarItem, onClick: (CalendarItem) -> Unit, modifier: Modifier = Modifier) {
    val colors = item.colors()
    Text(
        item.title,
        style = MaterialTheme.typography.labelSmall,
        color = colors.content,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textDecoration = if (item.struckThrough) TextDecoration.LineThrough else null,
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraSmall)
                .background(colors.container)
                .clickable { onClick(item) }
                .padding(horizontal = 4.dp, vertical = 1.dp),
    )
}

@Composable
private fun HourLabels() {
    Column(Modifier.width(GUTTER)) {
        repeat(24) { hour ->
            Box(Modifier.height(HOUR_HEIGHT).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                if (hour > 0) {
                    Text(
                        timeText(LocalTime(hour, 0)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.offset(y = (-8).dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayColumn(
    day: LocalDate,
    items: List<CalendarItem>,
    nowTime: LocalTime?,
    onItemClick: (CalendarItem) -> Unit,
    onSlotClick: (LocalDateTime) -> Unit,
    modifier: Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val density = LocalDensity.current
    val hourPx = with(density) { HOUR_HEIGHT.toPx() }
    val columns = remember(items, day) { layoutColumns(items, day) }
    val currentOnSlotClick by rememberUpdatedState(onSlotClick)
    BoxWithConstraints(
        modifier
            .drawBehind {
                repeat(24) { hour ->
                    val y = hour * hourPx
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
                drawLine(lineColor, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 1f)
            }.pointerInput(day) {
                detectTapGestures { offset ->
                    // A tap on free space proposes a new event on the half hour under the finger.
                    val minutes = ((offset.y / hourPx) * 60).toInt() / SLOT_MINUTES * SLOT_MINUTES
                    val clamped = minutes.coerceIn(0, 24 * 60 - SLOT_MINUTES)
                    currentOnSlotClick(LocalDateTime(day, LocalTime(clamped / 60, clamped % 60)))
                }
            },
    ) {
        val columnWidth = maxWidth
        items.forEach { item ->
            val (column, count) = columns[item.key] ?: (0 to 1)
            val range = item.minutesOn(day)
            val length = maxOf(range.last - range.first, MIN_VISIBLE_MINUTES)
            val width = columnWidth / count
            TimedItem(
                item = item,
                onClick = onItemClick,
                modifier =
                    Modifier
                        .offset(x = width * column, y = minutesToDp(range.first))
                        .width(width)
                        .height(minutesToDp(length))
                        .padding(horizontal = 1.dp, vertical = 1.dp),
            )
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

private fun minutesToDp(minutes: Int): Dp = HOUR_HEIGHT * (minutes / 60f)

@Composable
private fun TimedItem(item: CalendarItem, onClick: (CalendarItem) -> Unit, modifier: Modifier) {
    val colors = item.colors()
    Column(
        modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(colors.container)
            .clickable { onClick(item) }
            .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        Text(
            item.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = colors.content,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (item.struckThrough) TextDecoration.LineThrough else null,
        )
        Text(
            timeRange(item.start, item.end),
            style = MaterialTheme.typography.labelSmall,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Done tasks and routines are struck through; actual activity is always "done" and stays readable. */
internal val CalendarItem.struckThrough: Boolean get() = done && type != ItemType.ACTIVITY

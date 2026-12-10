package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.all_day
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

internal val HOUR_HEIGHT = 56.dp

internal val GUTTER = 48.dp

private const val FIRST_VISIBLE_HOUR = 7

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
    /** Called with whole days and minutes when a movable item is dragged (or moved by keyboard or screen reader). */
    onItemMove: ((CalendarItem, days: Int, minutes: Int) -> Unit)? = null,
    /** Minutes of the day drawn as not to be proposed. */
    blocked: List<IntRange> = emptyList(),
    /** Minutes spent resting: drawn like [blocked] and named. */
    rest: List<IntRange> = emptyList(),
    /** Where something dragged from outside the grid may be dropped; one day only. */
    drop: GridDrop? = null,
    /** Called with whole minutes when the bottom edge of a resizable item is dragged. */
    onItemResize: ((CalendarItem, minutes: Int) -> Unit)? = null,
    /** Called with the range dragged on free space of one day, to create something there. */
    onRangeCreate: ((LocalDateTime, LocalDateTime) -> Unit)? = null,
    /** The form of a new event, shown as a ghost block while it is edited. */
    preview: GridPreview? = null,
) {
    val scroll = rememberScrollState()
    // The column being dragged in is drawn above its neighbours, so the item stays visible while crossing days.
    var draggingDay by remember { mutableStateOf<LocalDate?>(null) }
    val density = LocalDensity.current
    val autoScroll = remember { GridAutoScroll() }
    autoScroll.Follow(scroll)
    LaunchedEffect(Unit) {
        val hour = if (today in days) maxOf(0, now.hour - 1) else FIRST_VISIBLE_HOUR
        scroll.scrollTo(with(density) { (HOUR_HEIGHT * hour).roundToPx() })
    }
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)) {
            Box(Modifier.width(GUTTER))
            days.forEach { day ->
                DayHeader(
                    day,
                    today,
                    days.size == 1,
                    Modifier.weight(1f).clickable(role = Role.Button) { onDayClick(day) },
                )
            }
        }
        val allDay = items.filter { it.allDay }
        if (allDay.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                AllDayLabel()
                days.forEach { day ->
                    AllDayCell(allDay.filter { it.touches(day) }, onItemClick, { onDayClick(day) }, Modifier.weight(1f))
                }
            }
        }
        HorizontalDivider()
        val timed = items.filterNot { it.allDay }
        CompositionLocalProvider(LocalGridAutoScroll provides autoScroll) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onGloballyPositioned {
                        autoScroll.viewport = it.boundsInRoot()
                        drop?.viewport = it.boundsInRoot()
                    }.verticalScroll(scroll),
            ) {
                HourLabels()
                days.forEach { day ->
                    DayColumn(
                        day = day,
                        items = timed.filter { it.touches(day) },
                        nowTime = now.time.takeIf { day == today },
                        onItemClick = onItemClick,
                        onSlotClick = onSlotClick,
                        dayCount = days.size,
                        blocked = blocked,
                        rest = rest,
                        drop = drop,
                        onItemMove = onItemMove,
                        onItemResize = onItemResize,
                        onRangeCreate = onRangeCreate,
                        preview = preview,
                        onDragActive = { active -> draggingDay = if (active) day else null },
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(HOUR_HEIGHT * 24)
                                .zIndex(if (day == draggingDay) 1f else 0f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AllDayLabel() {
    Box(Modifier.width(GUTTER), contentAlignment = Alignment.CenterEnd) {
        Text(
            stringResource(Res.string.all_day),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 4.dp),
        )
    }
}

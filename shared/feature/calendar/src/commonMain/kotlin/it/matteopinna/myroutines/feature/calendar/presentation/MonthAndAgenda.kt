package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.agenda_empty
import it.matteopinna.myroutines.feature.calendar.resources.all_day
import it.matteopinna.myroutines.feature.calendar.resources.more_items
import it.matteopinna.myroutines.feature.calendar.resources.recurring
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val MONTH_VISIBLE = 3

/** Six weeks around the month; a tap on a day opens it in the day view. */
@Composable
internal fun MonthGrid(
    days: List<LocalDate>,
    anchor: LocalDate,
    items: List<CalendarItem>,
    today: LocalDate,
    onDayClick: (LocalDate) -> Unit,
    onItemClick: (CalendarItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { weekday ->
                Text(
                    weekday.shortName(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(4.dp),
                )
            }
        }
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth().weight(1f).heightIn(min = 64.dp)) {
                week.forEach { day ->
                    MonthCell(
                        day = day,
                        inMonth = day.month == anchor.month,
                        isToday = day == today,
                        items = items.filter { it.touches(day) },
                        onClick = { onDayClick(day) },
                        onItemClick = onItemClick,
                        modifier = Modifier.weight(1f).fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthCell(
    day: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    items: List<CalendarItem>,
    onClick: () -> Unit,
    onItemClick: (CalendarItem) -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .border(0.5.dp, colors.outlineVariant)
            .clipToBounds()
            .clickable(onClick = onClick)
            .padding(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(if (isToday) colors.primary else colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.day.toString(),
                style = MaterialTheme.typography.labelMedium,
                color =
                    when {
                        isToday -> colors.onPrimary
                        inMonth -> colors.onSurface
                        else -> colors.onSurfaceVariant.copy(alpha = 0.6f)
                    },
            )
        }
        items.take(MONTH_VISIBLE).forEach { item -> ItemChip(item, onItemClick) }
        val hidden = items.size - MONTH_VISIBLE
        if (hidden > 0) {
            Text(
                stringResource(Res.string.more_items, hidden),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** The next days as a list, only the days with something in them. */
@Composable
internal fun AgendaList(
    days: List<LocalDate>,
    items: List<CalendarItem>,
    today: LocalDate,
    onItemClick: (CalendarItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val byDay = days.map { day -> day to items.filter { it.touches(day) } }.filter { it.second.isNotEmpty() }
    if (byDay.isEmpty()) {
        EmptyState(stringResource(Res.string.agenda_empty), modifier.padding(top = 48.dp))
        return
    }
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 96.dp)) {
        byDay.forEach { (day, dayItems) ->
            item(key = "day-$day") {
                SectionHeader(
                    day.longLabel(today),
                    color =
                        if (day ==
                            today
                        ) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
            items(dayItems, key = { "${it.key}@$day" }) { item -> AgendaRow(item, onItemClick) }
        }
    }
}

@Composable
internal fun AgendaRow(item: CalendarItem, onClick: (CalendarItem) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .widthIn(max = LayoutWidths.contentMax)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { onClick(item) }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
    ) {
        Text(
            if (item.allDay) stringResource(Res.string.all_day) else timeRange(item.start, item.end),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            modifier = Modifier.width(112.dp),
        )
        ColorDot(item.markColor())
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (item.struckThrough) TextDecoration.LineThrough else null,
            )
            val detail = listOfNotNull(stringResource(item.typeLabel()), item.location.takeIf { it.isNotBlank() })
            Text(
                detail.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (item.recurring) {
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = stringResource(Res.string.recurring),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

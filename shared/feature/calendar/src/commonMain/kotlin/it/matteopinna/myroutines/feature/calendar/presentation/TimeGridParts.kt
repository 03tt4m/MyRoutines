package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.more_items
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private const val ALL_DAY_VISIBLE = 3

@Composable
internal fun DayHeader(day: LocalDate, today: LocalDate, single: Boolean, modifier: Modifier) {
    val isToday = day == today
    val colors = MaterialTheme.colorScheme
    val label = if (single) day.longLabel(today) else "${day.dayOfWeek.shortName()} ${day.day}"
    Box(
        modifier
            .background(if (isToday) colors.primaryContainer else colors.surfaceContainer)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isToday) colors.onPrimaryContainer else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun AllDayCell(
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
                modifier = Modifier.clickable(role = Role.Button, onClick = onMoreClick).padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
internal fun HourLabels() {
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

package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.TimelineSlot
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val MINUTES_PER_HOUR = 60

/** Today's events and blocks as entries of the day schedule on Oggi; a tap opens the Calendar. */
@Composable
fun todayEventSlots(onOpenCalendar: () -> Unit): List<TimelineSlot> {
    val viewModel = koinViewModel<TodayEventsViewModel>()
    val items by viewModel.items.collectAsStateWithLifecycle()
    return items.map { item ->
        TimelineSlot(
            key = "event-${item.key}",
            minute = item.start.hour * MINUTES_PER_HOUR + item.start.minute,
            allDay = item.allDay,
        ) { EventSlotContent(item, onOpenCalendar) }
    }
}

@Composable
private fun EventSlotContent(item: CalendarItem, onClick: () -> Unit) {
    Row(
        Modifier
            .widthIn(max = LayoutWidths.contentMax)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(36.dp)
                .clip(CircleShape)
                .background(item.markColor()),
        )
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (item.struckThrough) TextDecoration.LineThrough else null,
            )
            val detail =
                listOfNotNull(
                    timeRange(item.start, item.end).takeUnless { item.allDay },
                    item.location.takeIf { it.isNotBlank() },
                )
            Text(
                detail.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            stringResource(item.typeLabel()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier =
                Modifier
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

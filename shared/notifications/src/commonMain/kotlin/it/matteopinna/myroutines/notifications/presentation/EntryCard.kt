package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.completed
import it.matteopinna.myroutines.notifications.resources.silent
import it.matteopinna.myroutines.notifications.resources.snoozed_until
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun EntryCard(
    entry: NotificationEntry,
    zone: TimeZone,
    today: LocalDate,
    snoozeMinutes: Int,
    tomorrowMinute: Int,
    onOpen: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: (Int) -> Unit,
    onSnoozeTomorrow: () -> Unit,
    onRead: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        Modifier
            .widthIn(max = LayoutWidths.contentMax)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(
                start = AppTheme.spacing.cardPadding,
                top = AppTheme.spacing.cardPadding,
                end = 4.dp,
                bottom = 4.dp,
            ),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            EntryIcon(entry)
            Spacer(Modifier.width(12.dp))
            EntrySummary(entry, meta(entry, zone, today))
            EntryMenu(entry.isUnread, onRead, onDelete)
        }
        EntryActions(entry, snoozeMinutes, tomorrowMinute, onOpen, onComplete, onSnooze, onSnoozeTomorrow)
    }
}

@Composable
private fun meta(entry: NotificationEntry, zone: TimeZone, today: LocalDate): String {
    val parts = mutableListOf(ReminderLabels.clock(entry.deliveredAt.toLocalDateTime(zone).time))
    entry.snoozedUntil?.let { parts += stringResource(Res.string.snoozed_until, at(it, zone, today)) }
    if (entry.isCompleted) parts += stringResource(Res.string.completed)
    if (entry.silent) parts += stringResource(Res.string.silent)
    return parts.joinToString(" · ")
}

internal fun at(instant: Instant, zone: TimeZone, today: LocalDate): String {
    val local = instant.toLocalDateTime(zone)
    val time = ReminderLabels.clock(local.time)
    return if (local.date == today) time else "${shortDateLabel(local.date, today)} $time"
}

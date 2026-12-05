package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import it.matteopinna.myroutines.notifications.domain.NotificationKind
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.action_complete
import it.matteopinna.myroutines.notifications.resources.action_open
import it.matteopinna.myroutines.notifications.resources.action_read
import it.matteopinna.myroutines.notifications.resources.action_snooze
import it.matteopinna.myroutines.notifications.resources.completed
import it.matteopinna.myroutines.notifications.resources.delete
import it.matteopinna.myroutines.notifications.resources.more_actions
import it.matteopinna.myroutines.notifications.resources.reminder_important
import it.matteopinna.myroutines.notifications.resources.silent
import it.matteopinna.myroutines.notifications.resources.snooze_in
import it.matteopinna.myroutines.notifications.resources.snooze_tomorrow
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
    var menu by remember { mutableStateOf(false) }
    var snoozeMenu by remember { mutableStateOf(false) }
    Column(
        Modifier
            .widthIn(max = LayoutWidths.contentMax)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onOpen)
            .padding(
                start = AppTheme.spacing.cardPadding,
                top = AppTheme.spacing.cardPadding,
                end = 4.dp,
                bottom = 4.dp,
            ),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                when {
                    entry.isCompleted -> Icons.Rounded.CheckCircle
                    entry.kind == NotificationKind.TIMER -> Icons.Rounded.PlayArrow
                    entry.important -> Icons.Rounded.Warning
                    else -> Icons.Rounded.Notifications
                },
                contentDescription = if (entry.important) stringResource(Res.string.reminder_important) else null,
                tint =
                    if (entry.isUnread) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        entry.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (entry.isUnread) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (entry.isUnread) {
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                    }
                }
                if (entry.body.isNotBlank()) Muted(entry.body)
                Muted(meta(entry, zone, today))
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.more_actions))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (entry.isUnread) {
                        DropdownMenuItem(text = { Text(stringResource(Res.string.action_read)) }, onClick = {
                            menu = false
                            onRead()
                        })
                    }
                    DropdownMenuItem(text = { Text(stringResource(Res.string.delete)) }, onClick = {
                        menu = false
                        onDelete()
                    })
                }
            }
        }
        Row(Modifier.padding(start = 28.dp), horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
            if (entry.canComplete) {
                TextButton(onClick = onComplete) { Text(stringResource(Res.string.action_complete)) }
            }
            if (!entry.isCompleted && entry.kind == NotificationKind.REMINDER) {
                Box {
                    TextButton(onClick = { snoozeMenu = true }) { Text(stringResource(Res.string.action_snooze)) }
                    DropdownMenu(expanded = snoozeMenu, onDismissRequest = { snoozeMenu = false }) {
                        listOf(snoozeMinutes, 60, 180).distinct().forEach { minutes ->
                            DropdownMenuItem(
                                text = {
                                    Text(stringResource(Res.string.snooze_in, ReminderLabels.duration(minutes)))
                                },
                                onClick = {
                                    snoozeMenu = false
                                    onSnooze(minutes)
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(Res.string.snooze_tomorrow, ReminderLabels.clock(tomorrowMinute)))
                            },
                            onClick = {
                                snoozeMenu = false
                                onSnoozeTomorrow()
                            },
                        )
                    }
                }
            }
            if (entry.link != null) TextButton(onClick = onOpen) { Text(stringResource(Res.string.action_open)) }
        }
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

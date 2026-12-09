package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import it.matteopinna.myroutines.notifications.domain.NotificationKind
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.action_complete
import it.matteopinna.myroutines.notifications.resources.action_open
import it.matteopinna.myroutines.notifications.resources.action_read
import it.matteopinna.myroutines.notifications.resources.action_snooze
import it.matteopinna.myroutines.notifications.resources.delete
import it.matteopinna.myroutines.notifications.resources.more_actions
import it.matteopinna.myroutines.notifications.resources.reminder_important
import it.matteopinna.myroutines.notifications.resources.snooze_in
import it.matteopinna.myroutines.notifications.resources.snooze_tomorrow
import org.jetbrains.compose.resources.stringResource

private const val ONE_HOUR = 60
private const val THREE_HOURS = 180

@Composable
internal fun EntryIcon(entry: NotificationEntry) {
    Icon(
        entry.icon(),
        contentDescription = if (entry.important) stringResource(Res.string.reminder_important) else null,
        tint = if (entry.isUnread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
}

private fun NotificationEntry.icon(): ImageVector =
    when {
        isCompleted -> Icons.Rounded.CheckCircle
        kind == NotificationKind.TIMER -> Icons.Rounded.PlayArrow
        important -> Icons.Rounded.Warning
        else -> Icons.Rounded.Notifications
    }

/** Title with the unread dot, body and the line about when. */
@Composable
internal fun RowScope.EntrySummary(
    entry: NotificationEntry,
    details: String,
) {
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
        Muted(details)
    }
}

@Composable
internal fun EntryMenu(
    unread: Boolean,
    onRead: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menu = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.more_actions))
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            if (unread) {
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

@Composable
internal fun EntryActions(
    entry: NotificationEntry,
    snoozeMinutes: Int,
    tomorrowMinute: Int,
    onOpen: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: (Int) -> Unit,
    onSnoozeTomorrow: () -> Unit,
) {
    Row(Modifier.padding(start = 28.dp), horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        if (entry.canComplete) {
            TextButton(onClick = onComplete) { Text(stringResource(Res.string.action_complete)) }
        }
        if (!entry.isCompleted && entry.kind == NotificationKind.REMINDER) {
            SnoozeButton(snoozeMinutes, tomorrowMinute, onSnooze, onSnoozeTomorrow)
        }
        if (entry.link != null) TextButton(onClick = onOpen) { Text(stringResource(Res.string.action_open)) }
    }
}

@Composable
private fun SnoozeButton(
    snoozeMinutes: Int,
    tomorrowMinute: Int,
    onSnooze: (Int) -> Unit,
    onSnoozeTomorrow: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { menu = true }) { Text(stringResource(Res.string.action_snooze)) }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            listOf(snoozeMinutes, ONE_HOUR, THREE_HOURS).distinct().forEach { minutes ->
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.snooze_in, ReminderLabels.duration(minutes))) },
                    onClick = {
                        menu = false
                        onSnooze(minutes)
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.snooze_tomorrow, ReminderLabels.clock(tomorrowMinute))) },
                onClick = {
                    menu = false
                    onSnoozeTomorrow()
                },
            )
        }
    }
}

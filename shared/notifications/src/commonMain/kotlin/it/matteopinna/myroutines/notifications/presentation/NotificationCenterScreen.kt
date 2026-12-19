package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.notifications.domain.ReminderLabels
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.center_empty
import it.matteopinna.myroutines.notifications.resources.center_empty_filter
import it.matteopinna.myroutines.notifications.resources.delete
import it.matteopinna.myroutines.notifications.resources.delete_read
import it.matteopinna.myroutines.notifications.resources.delete_read_text
import it.matteopinna.myroutines.notifications.resources.delete_read_title
import it.matteopinna.myroutines.notifications.resources.filter_all
import it.matteopinna.myroutines.notifications.resources.filter_snoozed
import it.matteopinna.myroutines.notifications.resources.filter_unread
import it.matteopinna.myroutines.notifications.resources.mark_all_read
import it.matteopinna.myroutines.notifications.resources.reminders_disabled
import it.matteopinna.myroutines.notifications.resources.upcoming
import it.matteopinna.myroutines.notifications.resources.upcoming_at
import it.matteopinna.myroutines.notifications.resources.upcoming_empty
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Notification center (spec §13): what arrived, by day, with its actions, and what is coming. */
@Composable
fun NotificationCenterScreen(title: String, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<NotificationCenterViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    val today = viewModel.today()
    val zone = viewModel.zone
    var confirmingDeleteRead by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = AppTheme.spacing.pageHorizontal, vertical = 0.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
    ) {
        item { CenterHeader(title, state, viewModel::markAllRead) { confirmingDeleteRead = true } }
        item { CenterFilterRow(state.filter, viewModel::setFilter) }
        if (!state.preferences.enabled) {
            item { Muted(stringResource(Res.string.reminders_disabled), Modifier.padding(top = 8.dp)) }
        }
        if (state.filter in setOf(CenterFilter.ALL, CenterFilter.UPCOMING) && state.upcoming.isNotEmpty()) {
            item { SectionHeader(stringResource(Res.string.upcoming)) }
            items(state.upcoming) { next -> UpcomingRow(next, zone, today) }
        }
        val visible = state.visible
        if (state.loaded && state.filter == CenterFilter.UPCOMING && state.upcoming.isEmpty()) {
            item { EmptyState(stringResource(Res.string.upcoming_empty)) }
        } else if (state.loaded && state.filter != CenterFilter.UPCOMING && visible.isEmpty()) {
            item {
                EmptyState(
                    stringResource(
                        if (state.entries.isEmpty()) Res.string.center_empty else Res.string.center_empty_filter,
                    ),
                )
            }
        }
        visible.groupBy { it.deliveredAt.toLocalDateTime(zone).date }.forEach { (day, entries) ->
            item(key = "day:$day") { SectionHeader(dayTitle(day, today)) }
            items(entries, key = { it.id }) { entry ->
                EntryCard(
                    entry = entry,
                    zone = zone,
                    today = today,
                    snoozeMinutes = state.preferences.snoozeMinutes,
                    tomorrowMinute = state.preferences.defaultMinute,
                    onOpen = { viewModel.open(entry) },
                    onComplete = { viewModel.complete(entry) },
                    onSnooze = { viewModel.snooze(entry, it) },
                    onSnoozeTomorrow = { viewModel.snoozeTomorrow(entry) },
                    onRead = { viewModel.markRead(entry) },
                    onDelete = { viewModel.delete(entry) },
                )
            }
        }
        item { Spacer(Modifier.padding(bottom = AppTheme.spacing.sectionGap)) }
    }
    if (confirmingDeleteRead) {
        ConfirmDelete(Res.string.delete_read_title, Res.string.delete_read_text, { confirmingDeleteRead = false }) {
            viewModel.deleteRead()
            confirmingDeleteRead = false
        }
    }
}

@Composable
private fun CenterHeader(title: String, state: CenterState, onMarkAllRead: () -> Unit, onDeleteRead: () -> Unit) {
    PageHeader(title = title) {
        IconButton(onClick = onMarkAllRead, enabled = state.entries.any { it.isUnread }) {
            Icon(Icons.Rounded.Done, contentDescription = stringResource(Res.string.mark_all_read))
        }
        val anyRead = state.entries.any { it.readAt != null && !it.isSnoozed }
        IconButton(onClick = onDeleteRead, enabled = anyRead) {
            Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete_read))
        }
    }
}

@Composable
private fun CenterFilterRow(selected: CenterFilter, onSelected: (CenterFilter) -> Unit) {
    val filters = CenterFilter.entries
    val labels =
        mapOf(
            CenterFilter.ALL to stringResource(Res.string.filter_all),
            CenterFilter.UNREAD to stringResource(Res.string.filter_unread),
            CenterFilter.SNOOZED to stringResource(Res.string.filter_snoozed),
            CenterFilter.UPCOMING to stringResource(Res.string.upcoming),
        )
    SegmentedPills(
        options = filters.map { labels.getValue(it) },
        selected = filters.indexOf(selected),
        onSelected = { onSelected(filters[it]) },
    )
}

@Composable
private fun UpcomingRow(next: UpcomingReminder, zone: TimeZone, today: LocalDate) {
    val at = next.at.toLocalDateTime(zone)
    Row(Modifier.widthIn(max = LayoutWidths.contentMax), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (next.important) Icons.Rounded.Warning else Icons.Rounded.Notifications,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(next.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        val day = shortDateLabel(at.date, today)
        Muted(stringResource(Res.string.upcoming_at, day, ReminderLabels.clock(at.time)))
    }
}

private fun dayTitle(day: LocalDate, today: LocalDate): String =
    shortDateLabel(day, today).replaceFirstChar { it.uppercase() }

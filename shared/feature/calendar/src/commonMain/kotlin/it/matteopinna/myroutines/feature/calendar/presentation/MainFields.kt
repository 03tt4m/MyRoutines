package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.LabelColorPicker
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.TaskTarget
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.event_all_day
import it.matteopinna.myroutines.feature.calendar.resources.event_block_hint
import it.matteopinna.myroutines.feature.calendar.resources.event_color
import it.matteopinna.myroutines.feature.calendar.resources.event_end
import it.matteopinna.myroutines.feature.calendar.resources.event_goal_done
import it.matteopinna.myroutines.feature.calendar.resources.event_goal_hint
import it.matteopinna.myroutines.feature.calendar.resources.event_kind
import it.matteopinna.myroutines.feature.calendar.resources.event_location
import it.matteopinna.myroutines.feature.calendar.resources.event_notes
import it.matteopinna.myroutines.feature.calendar.resources.event_start
import it.matteopinna.myroutines.feature.calendar.resources.event_title
import it.matteopinna.myroutines.feature.calendar.resources.type_buffer
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.presentation.RemindersField
import org.jetbrains.compose.resources.stringResource

/** What every event needs: title, kind, when and how it repeats. Left column on a wide window. */
@Composable
internal fun MainFields(
    event: CalendarEvent,
    viewModel: EventEditorViewModel,
    tasks: List<TaskTarget>,
    conflicts: ConflictCheck,
    onOpenTask: (String) -> Unit,
) {
    // Free time has no title to write: it takes the name of its kind.
    val margin = stringResource(Res.string.type_buffer)
    LaunchedEffect(event.kind) {
        if (event.kind == EventKind.BUFFER && event.title.isBlank()) viewModel.update { it.copy(title = margin) }
    }
    if (event.kind != EventKind.BUFFER) {
        OutlinedTextField(
            value = event.title,
            onValueChange = { text -> viewModel.update { it.copy(title = text) } },
            label = { Text(stringResource(Res.string.event_title)) },
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    EditorCard {
        KindSelector(event.kind, viewModel::setKind)
        if (event.kind == EventKind.TRAVEL) TripFields(event, viewModel::update)
        if (event.kind == EventKind.BLOCK) {
            TaskPicker(tasks, event.taskId, onSelected = viewModel::setTask, onOpenTask = onOpenTask)
            Hint(stringResource(Res.string.event_block_hint))
        }
        if (event.kind == EventKind.BLOCK && event.goalId != null && !viewModel.isNew) {
            Hint(stringResource(Res.string.event_goal_hint))
            OutlinedButton(onClick = viewModel::markGoalBlockDone) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                Text(stringResource(Res.string.event_goal_done), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }

    EditorCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.event_all_day),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = event.allDay, onCheckedChange = viewModel::setAllDay)
        }
        DateTimeRow(
            label = stringResource(Res.string.event_start),
            date = event.startDate,
            time = event.startTime,
            today = viewModel.today,
            onChange = viewModel::setStart,
        )
        DateTimeRow(
            label = stringResource(Res.string.event_end),
            date = event.endDate,
            time = event.endTime,
            today = viewModel.today,
            onChange = viewModel::setEnd,
        )
        ConflictPanel(conflicts, viewModel.today, onMove = viewModel::moveTo)
    }

    EditorCard { RecurrenceFields(event, viewModel.today, onChange = viewModel::update) }
}

/** The occasional details: reminders, place, colour and notes. Right column on a wide window. */
@Composable
internal fun DetailFields(event: CalendarEvent, viewModel: EventEditorViewModel) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    EditorCard {
        RemindersField(
            type = ReminderTargetType.EVENT,
            reminders = reminders,
            anchors = listOf(ReminderAnchor.START),
            timed = { !event.allDay },
            onChange = viewModel::setReminders,
        )
    }

    EditorCard {
        OutlinedTextField(
            value = event.location,
            onValueChange = { text -> viewModel.update { it.copy(location = text) } },
            label = { Text(stringResource(Res.string.event_location)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        PlaceSuggestions(event, viewModel::update)
        if (event.kind == EventKind.EVENT) {
            LabelColorPicker(stringResource(Res.string.event_color), event.color) { color ->
                viewModel.update { it.copy(color = color) }
            }
            PresenceSelector(event.presence, viewModel::setPresence)
        }
    }

    OutlinedTextField(
        value = event.notes,
        onValueChange = { text -> viewModel.update { it.copy(notes = text) } },
        label = { Text(stringResource(Res.string.event_notes)) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun EditorCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
    ) { content() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KindSelector(kind: EventKind, onSelected: (EventKind) -> Unit) {
    Text(stringResource(Res.string.event_kind), style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        EventKind.entries.forEach { option ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = option == kind,
                onClick = { onSelected(option) },
                label = { Text(stringResource(option.label())) },
            )
        }
    }
}

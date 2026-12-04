package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.LabelColorPicker
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.component.TwoColumnForm
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.ConflictCheck
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.domain.TaskTarget
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.close
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.event_all_day
import it.matteopinna.myroutines.feature.calendar.resources.event_block_hint
import it.matteopinna.myroutines.feature.calendar.resources.event_color
import it.matteopinna.myroutines.feature.calendar.resources.event_end
import it.matteopinna.myroutines.feature.calendar.resources.event_goal_done
import it.matteopinna.myroutines.feature.calendar.resources.event_goal_hint
import it.matteopinna.myroutines.feature.calendar.resources.event_kind
import it.matteopinna.myroutines.feature.calendar.resources.event_location
import it.matteopinna.myroutines.feature.calendar.resources.event_notes
import it.matteopinna.myroutines.feature.calendar.resources.event_open_task
import it.matteopinna.myroutines.feature.calendar.resources.event_start
import it.matteopinna.myroutines.feature.calendar.resources.event_task
import it.matteopinna.myroutines.feature.calendar.resources.event_task_none
import it.matteopinna.myroutines.feature.calendar.resources.event_title
import it.matteopinna.myroutines.feature.calendar.resources.save
import it.matteopinna.myroutines.feature.calendar.resources.scope_delete_title
import it.matteopinna.myroutines.feature.calendar.resources.scope_edit_title
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.presentation.RemindersField
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** What the editor opens: an existing event at one of its occurrences, or a new one at a given time. */
internal data class EditorTarget(
    val eventId: String,
    val occurrence: String,
    val newStart: String,
) {
    fun encode(): String = "$eventId|$occurrence|$newStart"

    /** Local id of the Google event to open, when the target is one. */
    val googleEventId: String? get() = eventId.removePrefix(GOOGLE_PREFIX).takeIf { eventId.startsWith(GOOGLE_PREFIX) }

    /** Google calendar of a new Google event, when the target is one. */
    val googleNewCalendar: String? get() =
        eventId.removePrefix(GOOGLE_NEW_PREFIX).takeIf {
            eventId.startsWith(GOOGLE_NEW_PREFIX)
        }

    val isGoogle: Boolean get() = googleEventId != null || googleNewCalendar != null

    companion object {
        private const val GOOGLE_PREFIX = "google:"
        private const val GOOGLE_NEW_PREFIX = "google-new:"

        fun google(id: String) = EditorTarget(GOOGLE_PREFIX + id, "", "")

        fun newGoogle(calendarId: String, start: String) = EditorTarget(GOOGLE_NEW_PREFIX + calendarId, "", start)

        fun decode(value: String): EditorTarget {
            val parts = value.split('|')
            return EditorTarget(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" }, parts.getOrElse(2) { "" })
        }
    }
}

private enum class PendingAction { SAVE, DELETE }

/** Event editor. Saved with "Salva"; for a series it asks which occurrences change. */
@Composable
internal fun EventEditor(
    target: EditorTarget,
    onClose: () -> Unit,
    onOpenTask: (String) -> Unit,
    onSwitchCalendar: (calendarId: String?, start: LocalDateTime) -> Unit,
    modifier: Modifier = Modifier,
    prefill: InboxDraft? = null,
    onSaved: (String) -> Unit = {},
) {
    val googleCalendars by koinInject<GoogleEventRepository>()
        .observeWritableCalendars()
        .collectAsStateWithLifecycle(emptyList())
    val viewModel =
        koinViewModel<EventEditorViewModel>(key = "event-editor-${target.encode()}-${prefill?.requestId.orEmpty()}") {
            parametersOf(*listOfNotNull(target.eventId, target.occurrence, target.newStart, prefill).toTypedArray())
        }
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val projectId by viewModel.projectId.collectAsStateWithLifecycle()
    val conflicts by viewModel.conflicts.collectAsStateWithLifecycle()
    val conflictConfirmationPolicy by viewModel.conflictConfirmationPolicy.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var pending by remember { mutableStateOf<PendingAction?>(null) }
    var confirming by remember { mutableStateOf(false) }
    val save = { scope: EditScope ->
        viewModel.save(scope) { id ->
            onSaved(id)
            onClose()
        }
    }
    val saveOrAskScope = {
        if (viewModel.isRecurring) pending = PendingAction.SAVE else save(EditScope.ALL)
    }
    val current = draft
    val spacing = AppTheme.spacing

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = LayoutWidths.contentMax + LayoutWidths.sideMax + spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
            }
            Row(Modifier.weight(1f)) {}
            if (!viewModel.isNew) {
                IconButton(onClick = {
                    if (viewModel.isRecurring) {
                        pending = PendingAction.DELETE
                    } else {
                        viewModel.delete(
                            EditScope.ALL,
                            onClose,
                        )
                    }
                }) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
                }
            }
            Button(
                onClick = {
                    if (conflictConfirmationPolicy.requiresConfirmation(conflicts)) {
                        confirming = true
                    } else {
                        saveOrAskScope()
                    }
                },
                enabled = current != null,
            ) { Text(stringResource(Res.string.save)) }
        }
        if (current != null) {
            // A draft from the Inbox stays an internal event: the conversion can only be undone for those.
            if (viewModel.isNew && prefill == null) {
                CalendarChoice(googleCalendars, selected = null) { onSwitchCalendar(it, current.startDateTime()) }
            }
            TwoColumnForm(
                primary = { MainFields(current, viewModel, tasks, conflicts, onOpenTask) },
                secondary = {
                    DetailFields(current, viewModel)
                    ProjectSelector(projects, projectId, viewModel::setProject)
                },
            )
        }
    }

    if (confirming) {
        ConflictConfirmDialog(conflicts, conflictConfirmationPolicy, onDismiss = { confirming = false }) {
            confirming = false
            saveOrAskScope()
        }
    }

    pending?.let { action ->
        ScopeDialog(
            title =
                stringResource(
                    if (action ==
                        PendingAction.SAVE
                    ) {
                        Res.string.scope_edit_title
                    } else {
                        Res.string.scope_delete_title
                    },
                ),
            onDismiss = { pending = null },
            onScope = { scope ->
                pending = null
                if (action == PendingAction.SAVE) save(scope) else viewModel.delete(scope, onClose)
            },
        )
    }
}

/** What every event needs: title, kind, when and how it repeats. Left column on a wide window. */
@Composable
private fun MainFields(
    event: CalendarEvent,
    viewModel: EventEditorViewModel,
    tasks: List<TaskTarget>,
    conflicts: ConflictCheck,
    onOpenTask: (String) -> Unit,
) {
    OutlinedTextField(
        value = event.title,
        onValueChange = { text -> viewModel.update { it.copy(title = text) } },
        label = { Text(stringResource(Res.string.event_title)) },
        textStyle = MaterialTheme.typography.titleLarge,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )

    EditorCard {
        KindSelector(event.kind, viewModel::setKind)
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
private fun DetailFields(event: CalendarEvent, viewModel: EventEditorViewModel) {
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

@Composable
internal fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KindSelector(kind: EventKind, onSelected: (EventKind) -> Unit) {
    Text(stringResource(Res.string.event_kind), style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        EventKind.entries.forEach { option ->
            FilterChip(
                selected = option == kind,
                onClick = { onSelected(option) },
                label = { Text(stringResource(option.label())) },
            )
        }
    }
}

@Composable
private fun PresenceSelector(presence: Presence, onSelected: (Presence) -> Unit) {
    Text(text = "Partecipi", style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Presence.entries.forEach { option ->
            val label =
                when (option) {
                    Presence.PRESENT -> "Presente"
                    Presence.ABSENT -> "Non presente"
                    Presence.UNSURE -> "Non sicuro"
                }
            FilterChip(
                selected = option == presence,
                onClick = { onSelected(option) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun TaskPicker(
    tasks: List<TaskTarget>,
    selectedId: String?,
    onSelected: (TaskTarget?) -> Unit,
    onOpenTask: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val selected = tasks.firstOrNull { it.id == selectedId }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.event_task),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Column {
            TextButton(onClick = { open = true }) {
                Text(selected?.title ?: stringResource(Res.string.event_task_none), maxLines = 1)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                tasks.forEach { task ->
                    DropdownMenuItem(
                        text = { Text(task.title, maxLines = 1) },
                        onClick = {
                            open = false
                            onSelected(task)
                        },
                    )
                }
            }
        }
    }
    if (selectedId != null) {
        TextButton(onClick = { onOpenTask(selectedId) }) { Text(stringResource(Res.string.event_open_task)) }
    }
}

@Composable
internal fun DateTimeRow(
    label: String,
    date: LocalDate,
    time: LocalTime?,
    today: LocalDate,
    /** False for a whole Google series: its days stay with Google, only the time changes. */
    dateEditable: Boolean = true,
    onChange: (LocalDate, LocalTime?) -> Unit,
) {
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        TextButton(onClick = { pickingDate = true }, enabled = dateEditable) { Text(shortDateLabel(date, today)) }
        if (time != null) {
            TextButton(onClick = { pickingTime = true }) { Text(timeText(time)) }
        }
    }
    if (pickingDate) {
        DatePickDialog(date, onDismiss = { pickingDate = false }) {
            pickingDate = false
            onChange(it, time)
        }
    }
    if (pickingTime && time != null) {
        TimePickDialog(label, time, onDismiss = { pickingTime = false }) {
            pickingTime = false
            onChange(date, it)
        }
    }
}

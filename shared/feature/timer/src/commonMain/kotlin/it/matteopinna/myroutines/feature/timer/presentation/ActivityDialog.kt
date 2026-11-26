package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.cancel
import it.matteopinna.myroutines.feature.timer.resources.delete
import it.matteopinna.myroutines.feature.timer.resources.dialog_edit
import it.matteopinna.myroutines.feature.timer.resources.dialog_new
import it.matteopinna.myroutines.feature.timer.resources.error_end_before_start
import it.matteopinna.myroutines.feature.timer.resources.error_pause_too_long
import it.matteopinna.myroutines.feature.timer.resources.error_title
import it.matteopinna.myroutines.feature.timer.resources.field_duration
import it.matteopinna.myroutines.feature.timer.resources.field_end
import it.matteopinna.myroutines.feature.timer.resources.field_notes
import it.matteopinna.myroutines.feature.timer.resources.field_outcome
import it.matteopinna.myroutines.feature.timer.resources.field_pause
import it.matteopinna.myroutines.feature.timer.resources.field_reason
import it.matteopinna.myroutines.feature.timer.resources.field_start
import it.matteopinna.myroutines.feature.timer.resources.field_title
import it.matteopinna.myroutines.feature.timer.resources.linked_task_closed
import it.matteopinna.myroutines.feature.timer.resources.ok
import it.matteopinna.myroutines.feature.timer.resources.outcome_abandoned
import it.matteopinna.myroutines.feature.timer.resources.outcome_completed
import it.matteopinna.myroutines.feature.timer.resources.outcome_interrupted
import it.matteopinna.myroutines.feature.timer.resources.outcome_partial
import it.matteopinna.myroutines.feature.timer.resources.save
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal fun ActivityOutcome.label(): StringResource =
    when (this) {
        ActivityOutcome.COMPLETED -> Res.string.outcome_completed
        ActivityOutcome.PARTIAL -> Res.string.outcome_partial
        ActivityOutcome.INTERRUPTED -> Res.string.outcome_interrupted
        ActivityOutcome.ABANDONED -> Res.string.outcome_abandoned
    }

/** The same instant's day at [time]; for an end time, the next day if it would not come after [after]. */
internal fun atTime(day: LocalDate, time: LocalTime, timeZone: TimeZone, after: Instant? = null): Instant {
    val sameDay = LocalDateTime(day, time).toInstant(timeZone)
    return if (after != null && sameDay <= after) {
        LocalDateTime(day.plus(DatePeriod(days = 1)), time).toInstant(timeZone)
    } else {
        sameDay
    }
}

/**
 * Adds a manual session or corrects one. Times keep their seconds until the user changes them,
 * so opening and saving without edits records no correction.
 */
@Composable
internal fun ActivityDialog(
    initial: Activity?,
    day: LocalDate,
    isToday: Boolean,
    tasks: List<TaskOption>,
    now: Instant,
    onDismiss: () -> Unit,
    onSave: (ActivityDraft, String?) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val timeZone = remember { TimeZone.currentSystemDefault() }
    val defaultEnd = remember { if (isToday) now else atTime(day, LocalTime(10, 0), timeZone) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var taskId by remember { mutableStateOf(initial?.taskId) }
    var startedAt by remember { mutableStateOf(initial?.startedAt ?: (defaultEnd - 30.minutes)) }
    var endedAt by remember { mutableStateOf(initial?.endedAt ?: defaultEnd) }
    var pauseText by remember { mutableStateOf(initial?.pause?.inWholeMinutes?.toString() ?: "0") }
    var pauseEdited by remember { mutableStateOf(initial == null) }
    var outcome by remember { mutableStateOf(initial?.outcome ?: ActivityOutcome.COMPLETED) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var reason by remember { mutableStateOf("") }

    val pause: Duration =
        if (pauseEdited || initial == null) (pauseText.toIntOrNull() ?: 0).minutes else initial.pause
    val draft = ActivityDraft(title, taskId, startedAt, endedAt, pause, outcome, notes)
    val error = draft.validate()
    val errorText =
        when (error?.field) {
            null -> null
            "title" -> stringResource(Res.string.error_title)
            "endedAt" -> stringResource(Res.string.error_end_before_start)
            else -> stringResource(Res.string.error_pause_too_long)
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) Res.string.dialog_new else Res.string.dialog_edit)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(Res.string.field_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TaskSelector(
                    selected = tasks.firstOrNull { it.id == taskId },
                    tasks = tasks,
                    onSelected = { task ->
                        if (title.isBlank() || title == tasks.firstOrNull { it.id == taskId }?.title) {
                            title = task?.title.orEmpty()
                        }
                        taskId = task?.id
                    },
                    selectedFallback = if (taskId != null) stringResource(Res.string.linked_task_closed) else null,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeField(Res.string.field_start, startedAt, timeZone, Modifier.weight(1f)) { time ->
                        startedAt = atTime(startedAt.toLocalDateTime(timeZone).date, time, timeZone)
                    }
                    TimeField(Res.string.field_end, endedAt, timeZone, Modifier.weight(1f)) { time ->
                        endedAt = atTime(startedAt.toLocalDateTime(timeZone).date, time, timeZone, after = startedAt)
                    }
                }
                OutlinedTextField(
                    value = pauseText,
                    onValueChange = { text ->
                        pauseText = text.filter(Char::isDigit).take(4)
                        pauseEdited = true
                    },
                    label = { Text(stringResource(Res.string.field_pause)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    errorText ?: stringResource(Res.string.field_duration, durationText(draft.duration)),
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        if (errorText !=
                            null
                        ) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
                OutcomeSelector(outcome, onSelected = { outcome = it })
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(Res.string.field_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (initial != null) {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(stringResource(Res.string.field_reason)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft, reason) }, enabled = error == null) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
            }
        },
    )
}

@Composable
private fun TimeField(
    label: StringResource,
    value: Instant,
    timeZone: TimeZone,
    modifier: Modifier = Modifier,
    onChange: (LocalTime) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { picking = true }, modifier = modifier) {
        Text("${stringResource(label)} ${timeText(value, timeZone)}")
    }
    if (picking) {
        TimePickDialog(
            title = stringResource(label),
            initial = value.toLocalDateTime(timeZone).time,
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onChange(it)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimePickDialog(title: String, initial: LocalTime, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimeInput(state = state) },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(LocalTime(state.hour, state.minute)) },
            ) { Text(stringResource(Res.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
internal fun OutcomeSelector(outcome: ActivityOutcome, onSelected: (ActivityOutcome) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                "${stringResource(Res.string.field_outcome)}: ${stringResource(outcome.label())}",
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ActivityOutcome.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label())) },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    },
                )
            }
        }
    }
}

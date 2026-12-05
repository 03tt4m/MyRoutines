package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.AttributionOption
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.cancel
import it.matteopinna.myroutines.feature.timer.resources.delete
import it.matteopinna.myroutines.feature.timer.resources.dialog_edit
import it.matteopinna.myroutines.feature.timer.resources.dialog_new
import it.matteopinna.myroutines.feature.timer.resources.error_details
import it.matteopinna.myroutines.feature.timer.resources.error_end_before_start
import it.matteopinna.myroutines.feature.timer.resources.error_pause_too_long
import it.matteopinna.myroutines.feature.timer.resources.error_title
import it.matteopinna.myroutines.feature.timer.resources.error_weights
import it.matteopinna.myroutines.feature.timer.resources.field_duration
import it.matteopinna.myroutines.feature.timer.resources.field_end
import it.matteopinna.myroutines.feature.timer.resources.field_notes
import it.matteopinna.myroutines.feature.timer.resources.field_pause
import it.matteopinna.myroutines.feature.timer.resources.field_reason
import it.matteopinna.myroutines.feature.timer.resources.field_start
import it.matteopinna.myroutines.feature.timer.resources.field_title
import it.matteopinna.myroutines.feature.timer.resources.linked_task_closed
import it.matteopinna.myroutines.feature.timer.resources.save
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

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
    attributionOptions: List<AttributionOption>,
    now: Instant,
    onDismiss: () -> Unit,
    onSave: (ActivityDraft, String?) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val zones = koinInject<ZoneProvider>()
    val timeZone = remember { zones.current() }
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
    val extras = remember { ActivityExtrasForm(initial) }

    val pause: Duration =
        if (pauseEdited || initial == null) (pauseText.toIntOrNull() ?: 0).minutes else initial.pause
    val draft =
        ActivityDraft(title, taskId, startedAt, endedAt, pause, outcome, notes, extras.details, extras.attributions)
    val error = draft.validate()
    val errorText =
        when (error?.field) {
            null -> null
            "title" -> stringResource(Res.string.error_title)
            "endedAt" -> stringResource(Res.string.error_end_before_start)
            "details" -> stringResource(Res.string.error_details)
            "attributions" -> stringResource(Res.string.error_weights)
            else -> stringResource(Res.string.error_pause_too_long)
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) Res.string.dialog_new else Res.string.dialog_edit)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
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
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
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
                DurationLine(errorText, draft.duration)
                OutcomeSelector(outcome, onSelected = { outcome = it })
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(Res.string.field_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                ActivityDetailsFields(extras, attributionOptions)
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

/** The duration, or what is wrong with the draft. */
@Composable
private fun DurationLine(errorText: String?, duration: Duration) {
    val colors = MaterialTheme.colorScheme
    Text(
        errorText ?: stringResource(Res.string.field_duration, durationText(duration)),
        style = MaterialTheme.typography.bodyMedium,
        color = if (errorText != null) colors.error else colors.onSurfaceVariant,
    )
}

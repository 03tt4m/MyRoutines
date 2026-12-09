package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.AttributionOption
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.dialog_edit
import it.matteopinna.myroutines.feature.timer.resources.dialog_new
import it.matteopinna.myroutines.feature.timer.resources.field_notes
import it.matteopinna.myroutines.feature.timer.resources.field_reason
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
    val errorText = activityErrorText(error?.field)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) Res.string.dialog_new else Res.string.dialog_edit)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
            ) {
                ActivityTextField(Res.string.field_title, title, singleLine = true) { title = it }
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
                ActivityTimeRow(
                    startedAt = startedAt,
                    endedAt = endedAt,
                    timeZone = timeZone,
                    onStart = { time -> startedAt = atTime(startedAt.toLocalDateTime(timeZone).date, time, timeZone) },
                    onEnd = { time ->
                        endedAt = atTime(startedAt.toLocalDateTime(timeZone).date, time, timeZone, after = startedAt)
                    },
                )
                PauseField(pauseText) { text ->
                    pauseText = text.filter(Char::isDigit).take(4)
                    pauseEdited = true
                }
                DurationLine(errorText, draft.duration)
                OutcomeSelector(outcome, onSelected = { outcome = it })
                ActivityTextField(Res.string.field_notes, notes, minLines = 2) { notes = it }
                ActivityDetailsFields(extras, attributionOptions)
                if (initial != null) {
                    ActivityTextField(Res.string.field_reason, reason, singleLine = true) { reason = it }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft, reason) }, enabled = error == null) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = { ActivityDismissButtons(onDelete, onDismiss) },
    )
}

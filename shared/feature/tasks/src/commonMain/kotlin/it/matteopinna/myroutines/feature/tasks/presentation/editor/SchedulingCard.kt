package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.due_original
import it.matteopinna.myroutines.feature.tasks.resources.editor_card_when
import it.matteopinna.myroutines.feature.tasks.resources.editor_due
import it.matteopinna.myroutines.feature.tasks.resources.editor_due_time
import it.matteopinna.myroutines.feature.tasks.resources.editor_hard_deadline
import it.matteopinna.myroutines.feature.tasks.resources.editor_planned
import it.matteopinna.myroutines.feature.tasks.resources.editor_planned_time
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import org.jetbrains.compose.resources.stringResource

/** Dates and estimate. */
@Composable
internal fun SchedulingCard(
    viewModel: TaskEditorViewModel,
    task: Task,
    current: TaskDetails,
    update: (TaskDetails) -> Unit,
) {
    EditorCard(stringResource(Res.string.editor_card_when)) {
        QuickWhenChips(current, viewModel.today, update)
        DateRow(
            label = stringResource(Res.string.editor_due),
            date = current.dueDate,
            today = viewModel.today,
            onDateChange = {
                update(
                    current.copy(dueDate = it, hardDeadline = it != null && current.hardDeadline),
                )
            },
        )
        val original = task.originalDueDate
        if (original != null && original != current.dueDate) {
            Text(
                stringResource(Res.string.due_original, shortDateLabel(original, viewModel.today)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (current.startsAfterDue) StartAfterDueText()
        if (current.dueDate != null) {
            SwitchRow(
                title = stringResource(Res.string.editor_hard_deadline),
                hint = null,
                checked = current.hardDeadline,
                onCheckedChange = { update(current.copy(hardDeadline = it)) },
            )
        }
        if (current.dueDate != null) {
            TimeRow(stringResource(Res.string.editor_due_time), current.dueMinute) {
                update(current.copy(dueMinute = it))
            }
        }
        DateRow(
            label = stringResource(Res.string.editor_planned),
            date = current.plannedDate,
            today = viewModel.today,
            onDateChange = { update(current.copy(plannedDate = it)) },
        )
        if (current.plannedDate != null) {
            TimeRow(stringResource(Res.string.editor_planned_time), current.plannedMinute) {
                update(current.copy(plannedMinute = it))
            }
        }
        SizeSelector(current, update)
        QuickDurationChips(current, update)
        val suggested by viewModel.suggestedEstimateMinutes.collectAsStateWithLifecycle()
        EstimateBlock(viewModel.taskId, current, suggested, onChange = { details, _ -> update(details) })
        TimeLeftBlock(task, current, update)
    }
}

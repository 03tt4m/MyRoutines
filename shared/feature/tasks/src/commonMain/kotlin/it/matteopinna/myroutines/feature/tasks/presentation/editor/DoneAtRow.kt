package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.done_when_change
import it.matteopinna.myroutines.feature.tasks.resources.done_when_label
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/** When a completed task was done, with the way to correct it. */
@Composable
internal fun DoneAtRow(viewModel: TaskEditorViewModel, task: Task) {
    val done = task.completedAt?.takeIf { task.isCompleted } ?: return
    val at = done.toLocalDateTime(viewModel.zone)
    val time = "${at.hour.toString().padStart(2, '0')}:${at.minute.toString().padStart(2, '0')}"
    EditorCard {
        LabeledRow(stringResource(Res.string.done_when_label, shortDateLabel(at.date, viewModel.today), time)) {
            TextButton(onClick = { viewModel.actions.askWhenDone(task, at) }) {
                Text(stringResource(Res.string.done_when_change))
            }
        }
    }
}

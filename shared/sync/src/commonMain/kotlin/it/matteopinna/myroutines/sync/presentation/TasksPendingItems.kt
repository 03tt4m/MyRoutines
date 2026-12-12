package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.tasks_accept
import it.matteopinna.myroutines.sync.resources.tasks_dismiss
import it.matteopinna.myroutines.sync.resources.tasks_duplicate_hint
import it.matteopinna.myroutines.sync.resources.tasks_duplicate_keep
import it.matteopinna.myroutines.sync.resources.tasks_duplicate_remove
import it.matteopinna.myroutines.sync.resources.tasks_priority_high
import it.matteopinna.myroutines.sync.resources.tasks_priority_low
import it.matteopinna.myroutines.sync.resources.tasks_priority_medium
import it.matteopinna.myroutines.sync.resources.tasks_priority_none
import it.matteopinna.myroutines.sync.resources.tasks_waiting_in
import it.matteopinna.myroutines.sync.resources.tasks_waiting_subtask
import it.matteopinna.myroutines.sync.tasks.WaitingTask
import org.jetbrains.compose.resources.stringResource

/** A task found on Google: accept it, with its priority, or leave it there. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TasksWaitingItem(task: WaitingTask, viewModel: TasksAccountViewModel) {
    var priority by rememberSaveable(task.id) { mutableIntStateOf(0) }
    // In the order of the priority levels, 0 to 3.
    val priorities =
        listOf(
            Res.string.tasks_priority_none,
            Res.string.tasks_priority_low,
            Res.string.tasks_priority_medium,
            Res.string.tasks_priority_high,
        )
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(task.title, style = MaterialTheme.typography.bodyLarge)
        val where = if (task.isSubtask) Res.string.tasks_waiting_subtask else Res.string.tasks_waiting_in
        Hint(stringResource(where, task.listTitle) + task.due?.let { " · $it" }.orEmpty())
        if (task.duplicateOf != null) {
            Hint(stringResource(Res.string.tasks_duplicate_hint, task.duplicateTitle ?: task.duplicateOf))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Button(onClick = { viewModel.deleteDuplicate(task.id) }) {
                    Text(stringResource(Res.string.tasks_duplicate_remove))
                }
                OutlinedButton(onClick = { viewModel.dismiss(task.id) }) {
                    Text(stringResource(Res.string.tasks_duplicate_keep))
                }
            }
            return@Column
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            priorities.forEachIndexed { level, name ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = priority == level,
                    onClick = { priority = level },
                    label = { Text(stringResource(name)) },
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = { viewModel.accept(task.id, priority) }) { Text(stringResource(Res.string.tasks_accept)) }
            OutlinedButton(onClick = { viewModel.dismiss(task.id) }) { Text(stringResource(Res.string.tasks_dismiss)) }
        }
    }
}

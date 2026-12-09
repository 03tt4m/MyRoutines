package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.tasks_clash_app
import it.matteopinna.myroutines.sync.resources.tasks_clash_completed
import it.matteopinna.myroutines.sync.resources.tasks_clash_due
import it.matteopinna.myroutines.sync.resources.tasks_clash_google
import it.matteopinna.myroutines.sync.resources.tasks_clash_keep
import it.matteopinna.myroutines.sync.resources.tasks_clash_no_due
import it.matteopinna.myroutines.sync.resources.tasks_clash_notes
import it.matteopinna.myroutines.sync.resources.tasks_clash_open
import it.matteopinna.myroutines.sync.resources.tasks_clash_title
import it.matteopinna.myroutines.sync.resources.tasks_clash_use
import it.matteopinna.myroutines.sync.tasks.TaskClash
import it.matteopinna.myroutines.sync.tasks.TaskField
import org.jetbrains.compose.resources.stringResource

/** The values that lost a merge: put them back or forget them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TasksClashItem(clash: TaskClash, viewModel: TasksAccountViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(clash.title, style = MaterialTheme.typography.bodyLarge)
        Hint(stringResource(if (clash.fromApp) Res.string.tasks_clash_app else Res.string.tasks_clash_google))
        LostLines(clash)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = { viewModel.applyLost(clash.taskId) }) {
                Text(stringResource(Res.string.tasks_clash_use))
            }
            OutlinedButton(onClick = { viewModel.discardLost(clash.taskId) }) {
                Text(stringResource(Res.string.tasks_clash_keep))
            }
        }
    }
}

@Composable
private fun LostLines(clash: TaskClash) {
    if (TaskField.TITLE in clash.fields) Hint(stringResource(Res.string.tasks_clash_title, clash.lostTitle))
    if (TaskField.NOTES in clash.fields) Hint(stringResource(Res.string.tasks_clash_notes, clash.lostNotes))
    if (TaskField.DUE in clash.fields) {
        val due = clash.lostDue ?: stringResource(Res.string.tasks_clash_no_due)
        Hint(stringResource(Res.string.tasks_clash_due, due))
    }
    if (TaskField.COMPLETED in clash.fields) {
        val state = if (clash.lostCompleted) Res.string.tasks_clash_completed else Res.string.tasks_clash_open
        Hint(stringResource(state))
    }
}

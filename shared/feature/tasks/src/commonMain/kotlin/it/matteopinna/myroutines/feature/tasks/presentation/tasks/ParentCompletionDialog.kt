package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_ask_text
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_complete
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_leave
import it.matteopinna.myroutines.feature.tasks.resources.parent_completion_title
import org.jetbrains.compose.resources.stringResource

/**
 * Shown by every screen that completes tasks, when the parent-completion setting is "ask" and the
 * task has open subtasks: the user completes the subtasks too or leaves them open (spec §3).
 */
@Composable
fun ParentCompletionDialog(actions: TaskActions) {
    DoneWhenDialog(actions)
    val request by actions.parentCompletionRequest.collectAsStateWithLifecycle()
    val current = request ?: return
    AlertDialog(
        onDismissRequest = actions::dismissParentCompletion,
        title = { Text(stringResource(Res.string.parent_completion_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                Text(stringResource(Res.string.parent_completion_ask_text, current.task.title))
                TextButton(onClick = { actions.confirmParentCompletion(false) }) {
                    Text(stringResource(Res.string.parent_completion_leave))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { actions.confirmParentCompletion(true) }) {
                Text(stringResource(Res.string.parent_completion_complete))
            }
        },
        dismissButton = {
            TextButton(onClick = actions::dismissParentCompletion) { Text(stringResource(Res.string.cancel)) }
        },
    )
}

package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.delete
import it.matteopinna.myroutines.feature.tasks.resources.series_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.series_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.task_delete_confirm
import it.matteopinna.myroutines.feature.tasks.resources.task_delete_confirm_text
import org.jetbrains.compose.resources.stringResource

/** Deleting from the page: a repeating task first asks which ones go. */
@Composable
internal fun TaskDeleteDialog(viewModel: TaskEditorViewModel, task: Task, onDismiss: () -> Unit, onClose: () -> Unit) {
    val rule by viewModel.rule.collectAsStateWithLifecycle()
    if (rule != null && task.state.isOpen) {
        SeriesScopeDialog(
            onChoose = {
                onDismiss()
                viewModel.seriesSave.delete(it, onClose)
            },
            onDismiss = onDismiss,
            title = Res.string.series_delete_title,
            text = Res.string.series_delete_text,
        )
    } else {
        ConfirmTaskDelete(task.title, onDismiss) { viewModel.delete(onDeleted = onClose) }
    }
}

/** The confirmation before a task is deleted. */
@Composable
internal fun ConfirmTaskDelete(title: String, onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.task_delete_confirm, title)) },
        text = { Text(stringResource(Res.string.task_delete_confirm_text)) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onDelete()
            }) { Text(stringResource(Res.string.delete)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

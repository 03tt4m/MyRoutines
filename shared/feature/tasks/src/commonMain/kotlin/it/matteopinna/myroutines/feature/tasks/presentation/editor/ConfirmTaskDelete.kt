package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.delete
import it.matteopinna.myroutines.feature.tasks.resources.task_delete_confirm
import it.matteopinna.myroutines.feature.tasks.resources.task_delete_confirm_text
import org.jetbrains.compose.resources.stringResource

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

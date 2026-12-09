package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.inbox_edit_title
import it.matteopinna.myroutines.feature.tasks.resources.notes_cancel
import it.matteopinna.myroutines.feature.tasks.resources.notes_edit_body
import it.matteopinna.myroutines.feature.tasks.resources.notes_save
import org.jetbrains.compose.resources.stringResource

/** Changes the text of an Inbox entry; nothing is written until Salva. */
@Composable
internal fun InboxEditDialog(item: InboxItem, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember(item.id) { mutableStateOf(item.rawText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.inbox_edit_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(Res.string.notes_edit_body)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = { onSave(text.trim()) }) {
                Text(stringResource(Res.string.notes_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_cancel)) } },
    )
}

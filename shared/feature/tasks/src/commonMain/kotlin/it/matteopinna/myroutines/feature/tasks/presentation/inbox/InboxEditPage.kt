package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.FormPage
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.inbox_edit_title
import it.matteopinna.myroutines.feature.tasks.resources.notes_cancel
import it.matteopinna.myroutines.feature.tasks.resources.notes_edit_body
import it.matteopinna.myroutines.feature.tasks.resources.notes_save
import org.jetbrains.compose.resources.stringResource

/** Changes the text of an Inbox entry on its own page; nothing is written until Salva. */
@Composable
internal fun InboxEditPage(item: InboxItem, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember(item.id) { mutableStateOf(item.rawText) }
    FormPage(
        title = stringResource(Res.string.inbox_edit_title),
        saveLabel = stringResource(Res.string.notes_save),
        cancelLabel = stringResource(Res.string.notes_cancel),
        canSave = text.isNotBlank(),
        onSave = { onSave(text.trim()) },
        onCancel = onDismiss,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(Res.string.notes_edit_body)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

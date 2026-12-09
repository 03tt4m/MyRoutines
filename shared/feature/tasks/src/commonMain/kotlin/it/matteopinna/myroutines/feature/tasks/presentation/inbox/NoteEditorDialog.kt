package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.Note
import it.matteopinna.myroutines.feature.tasks.domain.NoteKind
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.notes_cancel
import it.matteopinna.myroutines.feature.tasks.resources.notes_edit_body
import it.matteopinna.myroutines.feature.tasks.resources.notes_edit_title
import it.matteopinna.myroutines.feature.tasks.resources.notes_edit_url
import it.matteopinna.myroutines.feature.tasks.resources.notes_save
import org.jetbrains.compose.resources.stringResource

/** Edits the kind, title, text and address of a kept note. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NoteEditorDialog(initial: Note, onSave: (Note) -> Unit, onDismiss: () -> Unit) {
    var note by remember(initial.id) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(note.kind.label())) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    NoteKind.entries.forEach { kind ->
                        FilterChip(
                            selected = kind == note.kind,
                            onClick = { note = note.copy(kind = kind) },
                            label = { Text(stringResource(kind.label())) },
                        )
                    }
                }
                OutlinedTextField(
                    value = note.title,
                    onValueChange = { note = note.copy(title = it) },
                    label = { Text(stringResource(Res.string.notes_edit_title)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note.body,
                    onValueChange = { note = note.copy(body = it) },
                    label = { Text(stringResource(Res.string.notes_edit_body)) },
                    minLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note.url,
                    onValueChange = { note = note.copy(url = it) },
                    label = { Text(stringResource(Res.string.notes_edit_url)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = note.title.isNotBlank(), onClick = { onSave(note) }) {
                Text(stringResource(Res.string.notes_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_cancel)) } },
    )
}

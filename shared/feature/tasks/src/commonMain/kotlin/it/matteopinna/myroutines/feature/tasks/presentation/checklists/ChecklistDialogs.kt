package it.matteopinna.myroutines.feature.tasks.presentation.checklists

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.checklist_cancel
import it.matteopinna.myroutines.feature.tasks.resources.checklist_confirm
import it.matteopinna.myroutines.feature.tasks.resources.checklist_name_field
import org.jetbrains.compose.resources.stringResource

/** Asks for a name; [suggestions] are one tap alternatives. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChecklistNameDialog(
    title: String,
    initial: String,
    suggestions: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(Res.string.checklist_name_field)) },
                    singleLine = true,
                )
                FlowRow {
                    suggestions.filter { it.isNotEmpty() }.forEach {
                        SuggestionChip(onClick = { onConfirm(it) }, label = { Text(it) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.trim()) }, enabled = name.isNotBlank()) {
                Text(stringResource(Res.string.checklist_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.checklist_cancel)) } },
    )
}

@Composable
internal fun ChecklistConfirmDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.checklist_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.checklist_cancel)) } },
    )
}

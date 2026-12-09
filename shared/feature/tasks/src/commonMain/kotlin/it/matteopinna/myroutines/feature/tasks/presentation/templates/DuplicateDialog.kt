package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.duplicate_confirm
import it.matteopinna.myroutines.feature.tasks.resources.duplicate_date
import it.matteopinna.myroutines.feature.tasks.resources.duplicate_name
import it.matteopinna.myroutines.feature.tasks.resources.duplicate_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * "Duplica con nuove date" for a task or a project: [onDuplicate] gets the new name and first day. [open] stays
 * true while the dialog is wanted; the result message shows even after it closes.
 */
@Composable
fun DuplicateDialog(
    open: Boolean,
    initialName: String,
    hint: String,
    onDismiss: () -> Unit,
    onDuplicate: DuplicateViewModel.(String, LocalDate) -> Unit,
) {
    val viewModel = koinViewModel<DuplicateViewModel>()
    ShowMessages(viewModel.messages)
    if (!open) return
    val today = remember { viewModel.today() }
    var name by rememberSaveable { mutableStateOf(initialName) }
    var date by remember { mutableStateOf(today) }
    var picking by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.duplicate_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(hint, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(Res.string.duplicate_name)) },
                    singleLine = true,
                )
                OutlinedButton(onClick = { picking = true }) {
                    Text(stringResource(Res.string.duplicate_date, shortDateLabel(date, today)))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    viewModel.onDuplicate(name, date)
                    onDismiss()
                },
            ) { Text(stringResource(Res.string.duplicate_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
    if (picking) {
        DatePickDialog(initial = date, onDismiss = { picking = false }) {
            date = it
            picking = false
        }
    }
}

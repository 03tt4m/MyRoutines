package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.google_delete_app_only
import it.matteopinna.myroutines.feature.calendar.resources.google_delete_first
import it.matteopinna.myroutines.feature.calendar.resources.google_delete_guests
import it.matteopinna.myroutines.feature.calendar.resources.google_delete_title
import org.jetbrains.compose.resources.stringResource

/**
 * One confirmation before a commitment goes: from the app and Google together, or from the app only. With guests
 * it says that Google tells them.
 */
@Composable
internal fun DeleteCommitmentDialog(
    guests: Int,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onHide: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.google_delete_title)) },
        text = {
            Column {
                Text(stringResource(Res.string.google_delete_first))
                if (guests > 0) Text(stringResource(Res.string.google_delete_guests))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onDelete()
            }) { Text(stringResource(Res.string.delete)) }
        },
        dismissButton = {
            TextButton(onClick = {
                onDismiss()
                onHide()
            }) { Text(stringResource(Res.string.google_delete_app_only)) }
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
    )
}

@Composable
internal fun GoogleDeleteDialog(
    guests: Int,
    viewModel: GoogleEventEditorViewModel,
    onClose: () -> Unit,
    onDismiss: () -> Unit,
) {
    DeleteCommitmentDialog(
        guests,
        onDismiss = onDismiss,
        onDelete = { viewModel.delete(onClose) },
        onHide = { viewModel.hide(onClose) },
    )
}

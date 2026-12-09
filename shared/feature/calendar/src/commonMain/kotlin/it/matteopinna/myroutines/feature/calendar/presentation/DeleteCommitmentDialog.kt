package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.delete
import it.matteopinna.myroutines.feature.calendar.resources.google_delete_first
import it.matteopinna.myroutines.feature.calendar.resources.google_delete_guests
import it.matteopinna.myroutines.feature.calendar.resources.google_delete_second
import it.matteopinna.myroutines.feature.calendar.resources.google_delete_title
import org.jetbrains.compose.resources.stringResource

/** A commitment is deleted from Google only after two confirmations (ADR 0046). */
@Composable
internal fun DeleteCommitmentDialog(guests: Int, onDismiss: () -> Unit, onDelete: () -> Unit) {
    var sure by remember { mutableStateOf(false) }
    val second = if (guests > 0) Res.string.google_delete_guests else Res.string.google_delete_second
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.google_delete_title)) },
        text = { Text(stringResource(if (sure) second else Res.string.google_delete_first)) },
        confirmButton = {
            TextButton(
                onClick = {
                    if (sure) {
                        onDismiss()
                        onDelete()
                    } else {
                        sure = true
                    }
                },
            ) {
                Text(stringResource(Res.string.delete))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

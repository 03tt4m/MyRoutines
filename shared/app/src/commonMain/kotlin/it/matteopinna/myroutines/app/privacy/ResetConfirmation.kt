package it.matteopinna.myroutines.app.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.cancel
import it.matteopinna.myroutines.app.resources.reset_confirm_cloud
import it.matteopinna.myroutines.app.resources.reset_confirm_device
import it.matteopinna.myroutines.app.resources.reset_confirm_title
import it.matteopinna.myroutines.app.resources.reset_continue
import it.matteopinna.myroutines.app.resources.reset_final
import it.matteopinna.myroutines.app.resources.reset_type_hint
import it.matteopinna.myroutines.app.resources.reset_type_title
import it.matteopinna.myroutines.app.resources.reset_word
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Two steps: what will be deleted, then a word to type. */
@Composable
internal fun ResetConfirmation(cloud: Boolean, device: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    var second by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    val word = stringResource(Res.string.reset_word)
    val title = if (second) Res.string.reset_type_title else Res.string.reset_confirm_title
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                if (second) {
                    Text(stringResource(Res.string.reset_type_hint, word))
                    OutlinedTextField(value = typed, onValueChange = { typed = it }, singleLine = true)
                } else {
                    if (cloud) Text(stringResource(Res.string.reset_confirm_cloud))
                    if (device) Text(stringResource(Res.string.reset_confirm_device))
                }
            }
        },
        confirmButton = {
            if (second) {
                TextButton(onClick = onConfirm, enabled = typed.trim().equals(word, ignoreCase = true)) {
                    Text(stringResource(Res.string.reset_final))
                }
            } else {
                TextButton(onClick = { second = true }) { Text(stringResource(Res.string.reset_continue)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

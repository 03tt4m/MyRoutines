package it.matteopinna.myroutines.designsystem.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.dialog_cancel
import it.matteopinna.myroutines.designsystem.resources.unsaved_discard
import it.matteopinna.myroutines.designsystem.resources.unsaved_keep
import it.matteopinna.myroutines.designsystem.resources.unsaved_text
import it.matteopinna.myroutines.designsystem.resources.unsaved_title
import org.jetbrains.compose.resources.stringResource

/**
 * Leaving an editor: returns what "Annulla" and the back arrow must call. With nothing changed it closes at
 * once; otherwise it asks first. System back (Esc on desktop) goes through the same question.
 * [onDiscard] must drop the draft and close.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun unsavedChangesGuard(dirty: Boolean, onDiscard: () -> Unit): () -> Unit {
    var asking by remember { mutableStateOf(false) }
    val leave = { if (dirty) asking = true else onDiscard() }
    BackHandler { leave() }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(Res.string.unsaved_title)) },
            text = { Text(stringResource(Res.string.unsaved_text)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    onDiscard()
                }) { Text(stringResource(Res.string.unsaved_discard)) }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text(stringResource(Res.string.unsaved_keep)) }
            },
        )
    }
    return leave
}

/** "Annulla", beside "Salva" in every editor. */
@Composable
fun CancelButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(Res.string.dialog_cancel)) }
}

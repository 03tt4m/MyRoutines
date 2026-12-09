package it.matteopinna.myroutines.feature.tasks.presentation.capture

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.capture_hint
import it.matteopinna.myroutines.feature.tasks.resources.capture_placeholder
import it.matteopinna.myroutines.feature.tasks.resources.capture_save
import it.matteopinna.myroutines.feature.tasks.resources.capture_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Reachable from every section (+ on Android, Ctrl+N on Windows). Enter saves, Esc closes. */
@Composable
fun QuickCaptureDialog(onDismiss: () -> Unit) {
    val viewModel = koinViewModel<QuickCaptureViewModel>()
    var text by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val save = {
        viewModel.capture(text)
        onDismiss()
    }
    LaunchedEffect(Unit) { focus.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.capture_title)) },
        text = { CaptureFields(text, { text = it }, focus, onDone = { if (text.isNotBlank()) save() }) },
        confirmButton = {
            TextButton(onClick = save, enabled = text.isNotBlank()) { Text(stringResource(Res.string.capture_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Capture without a dialog, for the Windows mini window: Enter saves, then [onDone] may close it. */
@Composable
fun QuickCapturePanel(onDone: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<QuickCaptureViewModel>()
    var text by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(modifier) {
        Text(stringResource(Res.string.capture_title), style = MaterialTheme.typography.titleMedium)
        CaptureFields(
            text = text,
            onTextChange = { text = it },
            focus = focus,
            onDone = {
                if (text.isNotBlank()) {
                    viewModel.capture(text)
                    // The full mini window stays open: the field must be ready for the next note.
                    text = ""
                    onDone()
                }
            },
        )
    }
}

@Composable
private fun CaptureFields(text: String, onTextChange: (String) -> Unit, focus: FocusRequester, onDone: () -> Unit) {
    Column {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            placeholder = { Text(stringResource(Res.string.capture_placeholder)) },
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        Text(
            stringResource(Res.string.capture_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Shows the "saved, undo?" snackbar after the dialog has closed. Place it once in the shell. */
@Composable
fun QuickCaptureMessages() {
    ShowMessages(koinViewModel<QuickCaptureViewModel>().messages)
}

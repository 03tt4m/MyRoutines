package it.matteopinna.myroutines.app.windows

import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.cancel
import it.matteopinna.myroutines.app.resources.windows_shortcut_record_hint
import it.matteopinna.myroutines.app.resources.windows_shortcut_record_title
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Asks for a new combination in a dialog of its own: the dialog owns the keyboard focus, so the window's
 * shortcuts and the focus changes of the settings page cannot swallow the keys. The global shortcuts are
 * released while it is open.
 */
@Composable
internal fun ShortcutRecorderDialog(
    action: ShortcutAction,
    integration: WindowsIntegration,
    onRecorded: (KeyChord) -> Unit,
    onCancel: () -> Unit,
) {
    DisposableEffect(integration) {
        integration.setShortcutsPaused(true)
        onDispose { integration.setShortcutsPaused(false) }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(Res.string.windows_shortcut_record_title, stringResource(action.label()))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(stringResource(Res.string.windows_shortcut_record_hint))
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                            .padding(AppTheme.spacing.cardPadding)
                            .focusRequester(focus)
                            .focusable()
                            .onPreviewKeyEvent { event -> handleRecorderKey(event, onRecorded, onCancel) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(action.label()), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) } },
    )
}

private fun handleRecorderKey(event: KeyEvent, onRecorded: (KeyChord) -> Unit, onCancel: () -> Unit): Boolean {
    if (event.type != KeyEventType.KeyDown) return true
    if (event.key == Key.Escape) {
        onCancel()
        return true
    }
    event.key.toChordKey()?.let { key ->
        onRecorded(
            KeyChord(
                ctrl = event.isCtrlPressed,
                alt = event.isAltPressed,
                shift = event.isShiftPressed,
                win = event.isMetaPressed,
                key = key,
            ),
        )
    }
    return true
}

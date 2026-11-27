package it.matteopinna.myroutines.android.quick

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.feature.tasks.domain.InboxSource
import it.matteopinna.myroutines.designsystem.theme.MyRoutinesTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import org.koin.mp.KoinPlatform

/**
 * Capture from widget, tile or shortcut: a dialog over whatever is on screen, without loading the app.
 * The write runs in [QuickActions]' own scope, so closing the dialog never cancels it.
 */
class CaptureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val actions = KoinPlatform.getKoin().get<QuickActions>()
        setContent {
            MyRoutinesTheme(style = PlatformStyle.MOBILE) {
                CaptureDialog(
                    onSave = { text ->
                        val context = applicationContext
                        actions.launch { context.toast(capture(text, captureSource()), R.string.toast_capture_saved) }
                        finish()
                    },
                    onDismiss = ::finish,
                )
            }
        }
    }

    private fun captureSource(): InboxSource =
        when {
            intent.action == ACTION_SHORTCUT_CAPTURE -> {
                InboxSource.ANDROID_SHORTCUT
            }

            else -> {
                InboxSource.values().firstOrNull { it.storedValue == intent.getStringExtra(EXTRA_SOURCE) }
                    ?: InboxSource.QUICK_CAPTURE
            }
        }

    companion object {
        const val EXTRA_SOURCE = "inbox_capture_source"
        const val ACTION_SHORTCUT_CAPTURE = "it.matteopinna.myroutines.android.CAPTURE_SHORTCUT"
    }
}

@Composable
private fun CaptureDialog(onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.capture_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.capture_placeholder)) },
                singleLine = true,
                keyboardOptions =
                    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) onSave(text) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }, enabled = text.isNotBlank()) {
                Text(stringResource(R.string.capture_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

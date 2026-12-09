package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.shortcuts_close
import it.matteopinna.myroutines.app.resources.shortcuts_list
import it.matteopinna.myroutines.app.resources.shortcuts_title
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.monoFontFamily
import org.jetbrains.compose.resources.stringResource

/** Keyboard shortcuts of the Windows app. Each line is "keys|what it does". */
@Composable
internal fun ShortcutsDialog(onDismiss: () -> Unit) {
    val lines = stringResource(Res.string.shortcuts_list).lines().filter { it.contains('|') }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.shortcuts_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                lines.forEach { line ->
                    val (keys, what) = line.split('|', limit = 2)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            keys.trim(),
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = monoFontFamily()),
                            modifier = Modifier.weight(0.4f),
                        )
                        Text(what.trim(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.6f))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.shortcuts_close)) } },
    )
}

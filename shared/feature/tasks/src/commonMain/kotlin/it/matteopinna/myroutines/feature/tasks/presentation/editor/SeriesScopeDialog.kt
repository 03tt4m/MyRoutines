package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.series_scope_following
import it.matteopinna.myroutines.feature.tasks.resources.series_scope_one
import it.matteopinna.myroutines.feature.tasks.resources.series_scope_text
import it.matteopinna.myroutines.feature.tasks.resources.series_scope_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SeriesScopeDialog(onChoose: (following: Boolean) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.series_scope_title)) },
        text = { Text(stringResource(Res.string.series_scope_text)) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = { onChoose(false) }) { Text(stringResource(Res.string.series_scope_one)) }
                TextButton(onClick = { onChoose(true) }) { Text(stringResource(Res.string.series_scope_following)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

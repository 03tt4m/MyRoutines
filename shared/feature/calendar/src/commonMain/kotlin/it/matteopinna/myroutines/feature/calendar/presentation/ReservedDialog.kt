package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.planner_band_name
import it.matteopinna.myroutines.feature.calendar.resources.reserved_free
import it.matteopinna.myroutines.feature.calendar.resources.reserved_place
import it.matteopinna.myroutines.feature.calendar.resources.save
import org.jetbrains.compose.resources.stringResource

/** A time the Planner keeps free: its name and where it is, or free it again. */
@Composable
internal fun ReservedDialog(
    name: String,
    location: String,
    onDismiss: () -> Unit,
    onSave: (name: String, location: String) -> Unit,
    onFree: () -> Unit,
) {
    var newName by remember { mutableStateOf(name) }
    var newPlace by remember { mutableStateOf(location) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.planner_band_name)) },
        text = {
            Column(
                verticalArrangement =
                    androidx.compose.foundation.layout.Arrangement
                        .spacedBy(AppTheme.spacing.item),
            ) {
                OutlinedTextField(newName, { newName = it }, Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(
                    newPlace,
                    { newPlace = it },
                    Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.reserved_place)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(newName, newPlace) },
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = {
            Column {
                TextButton(onClick = onFree) { Text(stringResource(Res.string.reserved_free)) }
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
            }
        },
    )
}

package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.places_filter
import it.matteopinna.myroutines.feature.tasks.resources.places_filter_none
import it.matteopinna.myroutines.feature.tasks.resources.places_merge_title
import org.jetbrains.compose.resources.stringResource

private val LIST_HEIGHT = 320.dp

/** Chooses the saved place a location written on Google stands for. */
@Composable
internal fun MergePlaceDialog(
    location: String,
    places: List<Place>,
    onPick: (Place) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val shown =
        places.filter { place ->
            val asked = query.trim().lowercase()
            place.address.isNotBlank() &&
                (asked.isEmpty() || asked in place.title.lowercase() || asked in place.address.lowercase())
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.places_merge_title, location)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(Res.string.places_filter)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (shown.isEmpty()) Hint(stringResource(Res.string.places_filter_none))
                Column(Modifier.heightIn(max = LIST_HEIGHT).verticalScroll(rememberScrollState())) {
                    shown.forEach { place ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { onPick(place) }
                                .padding(vertical = AppTheme.spacing.item),
                        ) {
                            Text(place.title, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                place.address,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

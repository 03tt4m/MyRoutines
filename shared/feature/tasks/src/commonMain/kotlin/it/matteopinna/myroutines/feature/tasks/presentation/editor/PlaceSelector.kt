package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.database.Place

@Composable
fun PlaceSelector(
    places: List<Place>,
    currentPlaceId: String?,
    currentNextPlaceId: String?,
    onPlaceChanged: (String?) -> Unit,
    onNextPlaceChanged: (String?) -> Unit,
    onDeletePlace: (String) -> Unit,
) {
    var selectedRole by remember { mutableStateOf<String?>(null) }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }
    var isDeletingPlace by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Luogo", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { selectedRole = "place" }) { Icon(Icons.Rounded.Check, contentDescription = null) }
            Text(
                text =
                    places
                        .firstOrNull {
                            it.id == currentPlaceId
                        }?.title ?: "Nessuno",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (currentPlaceId !=
                null
            ) {
                IconButton(onClick = {
                    confirmDeleteId = currentPlaceId
                    isDeletingPlace = true
                }) { Icon(Icons.Rounded.Delete, contentDescription = null) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Luogo successivo",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { selectedRole = "nextPlace" },
            ) { Icon(Icons.Rounded.Check, contentDescription = null) }
            Text(
                text =
                    places
                        .firstOrNull {
                            it.id == currentNextPlaceId
                        }?.title ?: "Nessuno",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (currentNextPlaceId !=
                null
            ) {
                IconButton(onClick = {
                    confirmDeleteId = currentNextPlaceId
                    isDeletingPlace = true
                }) { Icon(Icons.Rounded.Delete, contentDescription = null) }
            }
        }

        // Plain Column: the selector lives inside the editor's verticalScroll, where a LazyColumn
        // would be measured with an infinite max height and crash.
        Column(modifier = Modifier.fillMaxWidth()) {
            places.forEach { place: Place ->
                val isCurrent = place.id == currentPlaceId || place.id == currentNextPlaceId
                ListItem(
                    headlineContent = { Text(place.title) },
                    supportingContent = { Text(place.address.ifEmpty { "Nessun indirizzo" }) },
                    leadingContent = { if (isCurrent) Icon(Icons.Rounded.Check, contentDescription = null) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedRole ==
                                "place"
                            ) {
                                IconButton(onClick = {
                                    onPlaceChanged(place.id)
                                    selectedRole = null
                                }) { Icon(Icons.Rounded.Check, contentDescription = null) }
                            } else if (selectedRole ==
                                "nextPlace"
                            ) {
                                IconButton(onClick = {
                                    onNextPlaceChanged(place.id)
                                    selectedRole = null
                                }) { Icon(Icons.Rounded.Check, contentDescription = null) }
                            }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth().clickable { },
                )
            }
        }

        TextButton(onClick = { selectedRole = null }, modifier = Modifier.fillMaxWidth()) { Text("Annulla selezione") }

        if (confirmDeleteId != null && isDeletingPlace) {
            AlertDialog(
                onDismissRequest = {
                    confirmDeleteId = null
                    isDeletingPlace = false
                },
                title = { Text("Elimina luogo?") },
                confirmButton = {
                    TextButton(onClick = {
                        onDeletePlace(confirmDeleteId!!)
                        confirmDeleteId = null
                        isDeletingPlace = false
                    }) { Text("Elimina") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        confirmDeleteId = null
                        isDeletingPlace = false
                    }) { Text("Annulla") }
                },
            )
        }
    }
}

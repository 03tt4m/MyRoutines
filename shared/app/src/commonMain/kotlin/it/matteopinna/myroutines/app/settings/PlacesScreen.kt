package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceRepository
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlacesScreen(
    viewModel: PlaceViewModel = koinViewModel(),
    onBack: () -> Unit,
) {
    val places by viewModel.places.collectAsState(initial = emptyList())
    val movements by viewModel.movements.collectAsState(initial = emptyList())

    var newPlaceTitle by remember { mutableStateOf("") }
    var newPlaceAddress by remember { mutableStateOf("") }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }
    var isDeletingPlace by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            }
            Text(
                text = "Luoghi",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
        }

        Text("Luoghi", style = MaterialTheme.typography.titleMedium)
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(
                items = places,
                key = { it.id },
            ) { place: Place ->
                ListItem(
                    headlineContent = { Text(place.title) },
                    supportingContent = { Text(place.address.ifEmpty { "Nessun indirizzo" }) },
                    trailingContent = {
                        TextButton(onClick = {
                            confirmDeleteId = place.id
                            isDeletingPlace = true
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = null)
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth().clickable { },
                )
            }
        }

        Text("Spostamenti", style = MaterialTheme.typography.titleMedium)
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(
                items = movements,
                key = { it.id },
            ) { movement: Movement ->
                val fromPlace = places.firstOrNull { it.id == movement.from_place_id }
                val toPlace = places.firstOrNull { it.id == movement.to_place_id }
                ListItem(
                    headlineContent = { Text("${fromPlace?.title ?: "?"} → ${toPlace?.title ?: "?"}") },
                    supportingContent = { Text("${movement.duration_minutes} min") },
                    trailingContent = {
                        TextButton(onClick = { viewModel.deleteMovement(movement.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = null)
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth().clickable { },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = newPlaceTitle,
                onValueChange = { newPlaceTitle = it },
                placeholder = { Text("Nome luogo") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = newPlaceAddress,
                onValueChange = { newPlaceAddress = it },
                placeholder = { Text("Indirizzo") },
                singleLine = true,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Button(onClick = {
                if (newPlaceTitle.isNotBlank()) {
                    viewModel.savePlace(newPlaceTitle, newPlaceAddress)
                    newPlaceTitle =
                        ""
                    newPlaceAddress = ""
                }
            }) {
                Text("Aggiungi")
            }
        }
    }

    if (confirmDeleteId != null && isDeletingPlace) {
        AlertDialog(
            onDismissRequest = {
                confirmDeleteId = null
                isDeletingPlace = false
            },
            title = { Text("Elimina luogo?") },
            text = { Text("Gli spostamenti collegati a questo luogo verranno scollegati dalle attività.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePlace(confirmDeleteId!!)
                    confirmDeleteId = null
                    isDeletingPlace =
                        false
                }) {
                    Text("Elimina")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmDeleteId = null
                    isDeletingPlace = false
                }) {
                    Text("Annulla")
                }
            },
        )
    }
}

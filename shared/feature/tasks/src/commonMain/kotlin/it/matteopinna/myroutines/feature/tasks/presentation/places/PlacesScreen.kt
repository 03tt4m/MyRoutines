package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.movements_add
import it.matteopinna.myroutines.feature.tasks.resources.movements_choose
import it.matteopinna.myroutines.feature.tasks.resources.movements_delete
import it.matteopinna.myroutines.feature.tasks.resources.movements_from
import it.matteopinna.myroutines.feature.tasks.resources.movements_minutes
import it.matteopinna.myroutines.feature.tasks.resources.movements_need_places
import it.matteopinna.myroutines.feature.tasks.resources.movements_section
import it.matteopinna.myroutines.feature.tasks.resources.movements_to
import it.matteopinna.myroutines.feature.tasks.resources.movements_value
import it.matteopinna.myroutines.feature.tasks.resources.places_add
import it.matteopinna.myroutines.feature.tasks.resources.places_address
import it.matteopinna.myroutines.feature.tasks.resources.places_back
import it.matteopinna.myroutines.feature.tasks.resources.places_delete
import it.matteopinna.myroutines.feature.tasks.resources.places_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.places_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.places_edit
import it.matteopinna.myroutines.feature.tasks.resources.places_name
import it.matteopinna.myroutines.feature.tasks.resources.places_no_address
import it.matteopinna.myroutines.feature.tasks.resources.places_save
import it.matteopinna.myroutines.feature.tasks.resources.places_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The user's places and the usual movements between them (spec §3). */
@Composable
fun PlacesScreen(
    viewModel: PlaceViewModel = koinViewModel(),
    onBack: () -> Unit,
) {
    val places by viewModel.places.collectAsStateWithLifecycle()
    val movements by viewModel.movements.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    // The place being changed; blank while the form adds a new one.
    var editingId by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Place?>(null) }
    val clearForm = {
        editingId = ""
        title = ""
        address = ""
    }
    val names = places.associate { it.id to it.title }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = AppTheme.spacing.pageHorizontal),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(Res.string.places_back),
                    )
                }
                Text(stringResource(Res.string.places_title), style = MaterialTheme.typography.titleLarge)
            }
        }
        items(places, key = { "place-" + it.id }) { place ->
            PlaceItem(
                place = place,
                onEdit = {
                    editingId = place.id
                    title = place.title
                    address = place.address
                },
                onDelete = { deleting = place },
            )
        }
        item {
            PlaceForm(
                title = title,
                address = address,
                editing = editingId.isNotEmpty(),
                onTitle = { title = it },
                onAddress = { address = it },
                onCancel = clearForm,
                onSave = {
                    viewModel.savePlace(editingId, title, address)
                    clearForm()
                },
            )
        }
        item { SectionHeader(stringResource(Res.string.movements_section)) }
        items(movements, key = { "movement-" + it.id }) { movement ->
            MovementItem(movement, names, onDelete = { viewModel.deleteMovement(movement.id) })
        }
        item { MovementForm(places, onAdd = viewModel::saveMovement) }
    }

    deleting?.let { place ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(Res.string.places_delete_title, place.title)) },
            text = { Text(stringResource(Res.string.places_delete_text)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePlace(place.id)
                    if (editingId == place.id) clearForm()
                    deleting = null
                }) { Text(stringResource(Res.string.places_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}

@Composable
private fun PlaceItem(place: Place, onEdit: () -> Unit, onDelete: () -> Unit) {
    ListItem(
        headlineContent = { Text(place.title) },
        supportingContent = { Text(place.address.ifEmpty { stringResource(Res.string.places_no_address) }) },
        trailingContent = {
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.places_edit))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.places_delete))
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.widthIn(max = LayoutWidths.contentMax),
    )
}

@Composable
private fun PlaceForm(
    title: String,
    address: String,
    editing: Boolean,
    onTitle: (String) -> Unit,
    onAddress: (String) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        Modifier.widthIn(max = LayoutWidths.contentMax),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = onTitle,
            label = { Text(stringResource(Res.string.places_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = address,
            onValueChange = onAddress,
            label = { Text(stringResource(Res.string.places_address)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = onSave, enabled = title.isNotBlank()) {
                Text(stringResource(if (editing) Res.string.places_save else Res.string.places_add))
            }
            if (editing) TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) }
        }
    }
}

@Composable
private fun MovementItem(movement: Movement, names: Map<String, String>, onDelete: () -> Unit) {
    val from = names[movement.from_place_id] ?: "?"
    val to = names[movement.to_place_id] ?: "?"
    ListItem(
        headlineContent = { Text(stringResource(Res.string.movements_value, from, to)) },
        supportingContent = { Text(stringResource(Res.string.movements_minutes) + ": " + movement.duration_minutes) },
        trailingContent = {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.movements_delete))
            }
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.widthIn(max = LayoutWidths.contentMax),
    )
}

@Composable
private fun MovementForm(places: List<Place>, onAdd: (String, String, Int) -> Unit) {
    if (places.size < 2) {
        Text(
            stringResource(Res.string.movements_need_places),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        return
    }
    var fromId by rememberSaveable { mutableStateOf<String?>(null) }
    var toId by rememberSaveable { mutableStateOf<String?>(null) }
    var minutes by rememberSaveable { mutableStateOf("") }
    // A place deleted meanwhile is no longer a choice.
    val from = places.firstOrNull { it.id == fromId }
    val to = places.firstOrNull { it.id == toId }
    val duration = minutes.toIntOrNull() ?: 0
    Column(
        Modifier.widthIn(max = LayoutWidths.contentMax).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        PlaceChoice(stringResource(Res.string.movements_from), places, from, onSelected = { fromId = it })
        PlaceChoice(stringResource(Res.string.movements_to), places, to, onSelected = { toId = it })
        OutlinedTextField(
            value = minutes,
            onValueChange = { text -> minutes = text.filter(Char::isDigit).take(4) },
            label = { Text(stringResource(Res.string.movements_minutes)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                if (from != null && to != null) {
                    onAdd(from.id, to.id, duration)
                    minutes = ""
                }
            },
            enabled = from != null && to != null && from.id != to.id && duration > 0,
        ) { Text(stringResource(Res.string.movements_add)) }
    }
}

@Composable
private fun PlaceChoice(label: String, places: List<Place>, selected: Place?, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Box {
            OutlinedButton(onClick = { expanded = true }) {
                Text(selected?.title ?: stringResource(Res.string.movements_choose))
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                places.forEach { place ->
                    DropdownMenuItem(
                        text = { Text(place.title) },
                        onClick = {
                            expanded = false
                            onSelected(place.id)
                        },
                    )
                }
            }
        }
    }
}

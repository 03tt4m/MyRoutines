package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.component.CardTitle
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.movements_section
import it.matteopinna.myroutines.feature.tasks.resources.places_back
import it.matteopinna.myroutines.feature.tasks.resources.places_delete
import it.matteopinna.myroutines.feature.tasks.resources.places_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.places_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.places_edit
import it.matteopinna.myroutines.feature.tasks.resources.places_no_address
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
    var address by rememberSaveable(stateSaver = AddressSaver) { mutableStateOf(PostalAddress()) }
    var deleting by remember { mutableStateOf<Place?>(null) }
    val clearForm = {
        editingId = ""
        title = ""
        address = PostalAddress()
    }
    val names = places.associate { it.id to it.title }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier =
                Modifier
                    .widthIn(max = LayoutWidths.contentMax)
                    .fillMaxSize()
                    .padding(horizontal = AppTheme.spacing.pageHorizontal),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            item { PlacesHeader(onBack) }
            if (places.isNotEmpty()) {
                item {
                    RowsCard(places) { place ->
                        PlaceItem(
                            place = place,
                            onEdit = {
                                editingId = place.id
                                title = place.title
                                address = PostalAddress.parse(place.address)
                            },
                            onDelete = { deleting = place },
                        )
                    }
                }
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
                        viewModel.savePlace(editingId, title, address.joined())
                        clearForm()
                    },
                )
            }
            item { CardTitle(stringResource(Res.string.movements_section)) }
            item { Movements(movements, names, viewModel::deleteMovement) }
            item { MovementForm(places, onAdd = viewModel::saveMovement) }
        }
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
private fun Movements(movements: List<Movement>, names: Map<String, String>, onDelete: (String) -> Unit) {
    RowsCard(movements) { movement -> MovementItem(movement, names, onDelete = { onDelete(movement.id) }) }
}

@Composable
private fun PlacesHeader(onBack: () -> Unit) {
    PageHeader(
        title = stringResource(Res.string.places_title),
        leading = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.places_back))
            }
        },
    )
}

@Composable
private fun PlaceItem(place: Place, onEdit: () -> Unit, onDelete: () -> Unit) {
    ListItem(
        leadingContent = {
            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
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
    )
}

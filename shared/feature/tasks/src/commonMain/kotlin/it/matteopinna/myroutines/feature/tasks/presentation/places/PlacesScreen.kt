package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.component.CardTitle
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.NewPlaceDialog
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.presentation.templates.ConfirmDialog
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.movement_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.movement_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.movements_section
import it.matteopinna.myroutines.feature.tasks.resources.places_back
import it.matteopinna.myroutines.feature.tasks.resources.places_delete
import it.matteopinna.myroutines.feature.tasks.resources.places_delete_text
import it.matteopinna.myroutines.feature.tasks.resources.places_delete_title
import it.matteopinna.myroutines.feature.tasks.resources.places_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** The user's places and the usual movements between them (spec §3). */
@Composable
fun PlacesScreen(
    viewModel: PlaceViewModel = koinViewModel(),
    onBack: () -> Unit,
) {
    val places by viewModel.places.collectAsStateWithLifecycle()
    val movements by viewModel.movements.collectAsStateWithLifecycle()
    val waiting by viewModel.waiting.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    // The place being changed; blank while the form adds a new one.
    var editingId by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable(stateSaver = AddressSaver) { mutableStateOf(PostalAddress()) }
    var deleting by remember { mutableStateOf<Place?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    // A place saved before addresses were required: its address is looked up from here.
    var completing by remember { mutableStateOf<Place?>(null) }
    val search = koinInject<PlaceSearch>()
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
            if (waiting.isNotEmpty()) item { GoogleWaiting(waiting, viewModel) }
            if (places.isNotEmpty()) {
                item {
                    PlacesTree(places, query, onQuery = { query = it }) { place ->
                        PlaceItem(
                            place = place,
                            onEdit = {
                                editingId = place.id
                                title = place.title
                                address = PostalAddress.parse(place.address)
                            },
                            onDelete = { deleting = place },
                            onFindAddress = { completing = place },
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

    completing?.let { place ->
        NewPlaceDialog(place.title, search, onDismiss = { completing = null }) { name, found ->
            completing = null
            viewModel.savePlace(place.id, name, found)
        }
    }

    deleting?.let { place ->
        ConfirmPlaceDelete(place, onDismiss = { deleting = null }) {
            viewModel.deletePlace(place.id)
            if (editingId == place.id) clearForm()
            deleting = null
        }
    }
}

@Composable
private fun ConfirmPlaceDelete(place: Place, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.places_delete_title, place.title)) },
        text = { Text(stringResource(Res.string.places_delete_text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.places_delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun Movements(movements: List<Movement>, names: Map<String, String>, onDelete: (String) -> Unit) {
    // A trip does not go to the Trash and goes from the other devices too: asked first (E-A13-1).
    var deleting by remember { mutableStateOf<String?>(null) }
    RowsCard(movements) { movement -> MovementItem(movement, names, onDelete = { deleting = movement.id }) }
    deleting?.let { id ->
        val title = stringResource(Res.string.movement_delete_title)
        ConfirmDialog(title, stringResource(Res.string.movement_delete_text), { deleting = null }) {
            onDelete(id)
            deleting = null
        }
    }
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

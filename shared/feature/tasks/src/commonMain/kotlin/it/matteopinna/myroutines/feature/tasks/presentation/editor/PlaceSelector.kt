package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.component.NewPlaceDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_place
import it.matteopinna.myroutines.feature.tasks.resources.editor_place
import it.matteopinna.myroutines.feature.tasks.resources.link_new_place
import it.matteopinna.myroutines.feature.tasks.resources.link_new_place_action
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Where the task takes place. Addresses are added in Places; what comes next is read from the day's plan. */
@Composable
internal fun PlaceSelector(
    places: List<Place>,
    placeId: String?,
    onPlaceChanged: (String?) -> Unit,
    onNewPlace: (name: String, address: String) -> Unit,
) {
    val search = koinInject<PlaceSearch>()
    // The name typed for a new place: its address is looked up before it is saved.
    var wanted by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        PlaceRow(stringResource(Res.string.editor_place), places, placeId, onPlaceChanged) { wanted = it }
    }
    wanted?.let { name ->
        NewPlaceDialog(name, search, onDismiss = { wanted = null }, nameFromMaps = true) { title, address ->
            wanted = null
            onNewPlace(title, address)
        }
    }
}

@Composable
private fun PlaceRow(
    label: String,
    places: List<Place>,
    selectedId: String?,
    onSelected: (String?) -> Unit,
    onNew: (String) -> Unit,
) {
    LinkPicker(
        label = label,
        items = places,
        selected = places.firstOrNull { it.id == selectedId },
        noneLabel = stringResource(Res.string.editor_no_place),
        name = { it.title },
        color = null,
        onSelected = { onSelected(it?.id) },
        onAdd = onNew,
        newAction = Res.string.link_new_place_action,
        newTitle = Res.string.link_new_place,
    )
}

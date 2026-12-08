package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_next_place
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_place
import it.matteopinna.myroutines.feature.tasks.resources.editor_place
import it.matteopinna.myroutines.feature.tasks.resources.link_new_place
import it.matteopinna.myroutines.feature.tasks.resources.link_new_place_action
import org.jetbrains.compose.resources.stringResource

/** Where the task takes place and where to go afterwards (spec §3). Addresses are added in Places. */
@Composable
internal fun PlaceSelector(
    places: List<Place>,
    placeId: String?,
    nextPlaceId: String?,
    onPlaceChanged: (String?) -> Unit,
    onNextPlaceChanged: (String?) -> Unit,
    onNewPlace: (name: String, next: Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        PlaceRow(stringResource(Res.string.editor_place), places, placeId, onPlaceChanged) {
            onNewPlace(it, false)
        }
        PlaceRow(stringResource(Res.string.editor_next_place), places, nextPlaceId, onNextPlaceChanged) {
            onNewPlace(it, true)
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

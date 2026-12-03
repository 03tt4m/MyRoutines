package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_next_place
import it.matteopinna.myroutines.feature.tasks.resources.editor_no_place
import it.matteopinna.myroutines.feature.tasks.resources.editor_place
import it.matteopinna.myroutines.feature.tasks.resources.editor_places_hint
import org.jetbrains.compose.resources.stringResource

/** Where the task takes place and where to go afterwards (spec §3). Places are managed in their section. */
@Composable
internal fun PlaceSelector(
    places: List<Place>,
    placeId: String?,
    nextPlaceId: String?,
    onPlaceChanged: (String?) -> Unit,
    onNextPlaceChanged: (String?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        PlaceRow(stringResource(Res.string.editor_place), places, placeId, onPlaceChanged)
        PlaceRow(stringResource(Res.string.editor_next_place), places, nextPlaceId, onNextPlaceChanged)
        if (places.isEmpty()) {
            Text(
                stringResource(Res.string.editor_places_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlaceRow(label: String, places: List<Place>, selectedId: String?, onSelected: (String?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val none = stringResource(Res.string.editor_no_place)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Box {
            OutlinedButton(onClick = { expanded = true }, enabled = places.isNotEmpty()) {
                Text(places.firstOrNull { it.id == selectedId }?.title ?: none)
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text(none) },
                    onClick = {
                        expanded = false
                        onSelected(null)
                    },
                )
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

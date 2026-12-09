package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.travel_start_button
import org.jetbrains.compose.resources.stringResource

/** Where the day starts, always at hand on the Planner: one tap opens the places to choose from. */
@Composable
internal fun StartPlaceMenu(
    places: List<Place>,
    startId: String?,
    onPick: (String) -> Unit,
) {
    if (places.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    val title = places.firstOrNull { it.id == startId }?.title ?: "-"
    Box {
        TextButton(onClick = { open = true }) {
            Text(stringResource(Res.string.travel_start_button, title))
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            places.forEach { place ->
                DropdownMenuItem(
                    text = { Text(place.title) },
                    onClick = {
                        open = false
                        onPick(place.id)
                    },
                )
            }
        }
    }
}

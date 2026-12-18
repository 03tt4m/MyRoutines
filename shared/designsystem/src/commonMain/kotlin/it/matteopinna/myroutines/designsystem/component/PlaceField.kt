package it.matteopinna.myroutines.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.place_label
import it.matteopinna.myroutines.designsystem.resources.place_new
import it.matteopinna.myroutines.designsystem.resources.place_none
import org.jetbrains.compose.resources.stringResource

private sealed interface Choice {
    data object None : Choice

    data object New : Choice

    data class Named(
        val title: String,
    ) : Choice
}

/**
 * The place of something, by its name: one of the saved ones, none, or a new one with its address.
 * [selected] may be a name that is not saved, as the location written in an event.
 */
@Composable
fun PlaceField(
    places: List<String>,
    selected: String,
    search: PlaceSearch,
    onPick: (String) -> Unit,
    onCreate: (title: String, address: String) -> Unit,
) {
    var adding by remember { mutableStateOf(false) }
    val none = stringResource(Res.string.place_none)
    val new = stringResource(Res.string.place_new)
    val written = listOf(selected).filter { it.isNotBlank() && it !in places }
    ChoiceField(
        label = stringResource(Res.string.place_label),
        options = listOf(Choice.None) + (written + places).map(Choice::Named) + Choice.New,
        selected = if (selected.isBlank()) Choice.None else Choice.Named(selected),
        optionLabel = {
            when (it) {
                Choice.None -> none
                Choice.New -> new
                is Choice.Named -> it.title
            }
        },
        onSelected = {
            when (it) {
                Choice.None -> onPick("")
                Choice.New -> adding = true
                is Choice.Named -> onPick(it.title)
            }
        },
    )
    if (adding) {
        NewPlaceDialog("", search, onDismiss = { adding = false }, nameFromMaps = true) { title, address ->
            adding = false
            onCreate(title, address)
        }
    }
}

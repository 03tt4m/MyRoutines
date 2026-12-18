package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.designsystem.component.CardTitle
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.NewPlaceDialog
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.places_google_add
import it.matteopinna.myroutines.feature.tasks.resources.places_google_hint
import it.matteopinna.myroutines.feature.tasks.resources.places_google_ignore
import it.matteopinna.myroutines.feature.tasks.resources.places_google_merge
import it.matteopinna.myroutines.feature.tasks.resources.places_google_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** The locations of Google events whose address was not found, to be written by hand (ADR 0051). */
@Composable
internal fun GoogleWaiting(locations: List<String>, viewModel: PlaceViewModel) {
    var adding by remember { mutableStateOf<String?>(null) }
    var merging by remember { mutableStateOf<String?>(null) }
    val places by viewModel.places.collectAsStateWithLifecycle()
    val search = koinInject<PlaceSearch>()
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        CardTitle(stringResource(Res.string.places_google_title))
        Hint(stringResource(Res.string.places_google_hint))
        RowsCard(locations) { location ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(AppTheme.spacing.cardPadding),
            ) {
                Text(location, style = MaterialTheme.typography.bodyLarge)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item, Alignment.End),
                ) {
                    TextButton(onClick = { viewModel.ignoreGoogle(location) }) {
                        Text(stringResource(Res.string.places_google_ignore))
                    }
                    TextButton(onClick = { merging = location }) {
                        Text(stringResource(Res.string.places_google_merge))
                    }
                    TextButton(onClick = { adding = location }) {
                        Text(stringResource(Res.string.places_google_add))
                    }
                }
            }
        }
    }
    merging?.let { location ->
        MergePlaceDialog(
            location,
            places,
            onPick = { place ->
                merging = null
                viewModel.mergeGoogle(location, place.id)
            },
            onDismiss = { merging = null },
        )
    }
    adding?.let { location ->
        NewPlaceDialog(location, search, onDismiss = {
            adding = null
        }, takeSingleResult = false, nameFromMaps = true) { name, address ->
            adding = null
            viewModel.addForGoogle(location, name, address)
        }
    }
}

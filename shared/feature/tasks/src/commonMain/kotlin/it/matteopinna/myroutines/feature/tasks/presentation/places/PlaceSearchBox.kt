package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import it.matteopinna.myroutines.core.travel.PlaceHit
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.core.travel.PlaceSearchResult
import it.matteopinna.myroutines.core.travel.PlaceSource
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.places_search
import it.matteopinna.myroutines.feature.tasks.resources.places_search_button
import it.matteopinna.myroutines.feature.tasks.resources.places_search_none
import it.matteopinna.myroutines.feature.tasks.resources.places_search_unavailable
import it.matteopinna.myroutines.feature.tasks.resources.travel_refused
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Search by address or business name; picking a result fills the boxes. Hidden without a key. */
@Composable
internal fun PlaceSearchBox(onPick: (PlaceHit) -> Unit) {
    val search = koinInject<PlaceSearch>()
    if (!search.available) return
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PlaceSearchResult?>(null) }
    // One request for each press, never while typing: it keeps the use inside the free quota.
    val start = {
        if (text.isNotBlank() && !busy) {
            busy = true
            scope.launch {
                result = search.find(text.trim())
                busy = false
            }
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(Res.string.places_search)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { start() }),
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = { start() }, enabled = text.isNotBlank() && !busy) {
            Text(stringResource(Res.string.places_search_button))
        }
    }
    result?.let { found ->
        SearchResults(found) {
            onPick(it)
            result = null
            text = ""
        }
    }
}

@Composable
private fun SearchResults(result: PlaceSearchResult, onPick: (PlaceHit) -> Unit) {
    when (result) {
        is PlaceSearchResult.Found -> {
            if (result.hits.isEmpty()) {
                Hint(stringResource(Res.string.places_search_none))
                return
            }
            Column(Modifier.fillMaxWidth()) {
                result.hits.forEach { hit -> HitRow(hit) { onPick(hit) } }
                // Each service asks to be named next to its results.
                Hint(if (result.source == PlaceSource.GOOGLE) "Google Maps" else "© OpenStreetMap")
            }
        }

        PlaceSearchResult.Refused -> {
            Hint(stringResource(Res.string.travel_refused))
        }

        else -> {
            Hint(stringResource(Res.string.places_search_unavailable))
        }
    }
}

@Composable
private fun HitRow(hit: PlaceHit, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ).padding(vertical = AppTheme.spacing.item),
    ) {
        Text(hit.name.ifBlank { hit.toAddress().joined() }, style = MaterialTheme.typography.bodyLarge)
        Text(
            hit.toAddress().joined(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

internal fun PlaceHit.toAddress() = PostalAddress(street, number, postcode, town, province, country)

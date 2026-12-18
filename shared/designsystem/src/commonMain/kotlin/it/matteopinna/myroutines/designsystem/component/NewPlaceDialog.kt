package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.travel.PlaceHit
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.core.travel.PlaceSearchResult
import it.matteopinna.myroutines.core.travel.PlaceSource
import it.matteopinna.myroutines.core.travel.addressLine
import it.matteopinna.myroutines.core.travel.businessName
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.dialog_cancel
import it.matteopinna.myroutines.designsystem.resources.place_address
import it.matteopinna.myroutines.designsystem.resources.place_choose
import it.matteopinna.myroutines.designsystem.resources.place_name
import it.matteopinna.myroutines.designsystem.resources.place_new
import it.matteopinna.myroutines.designsystem.resources.place_not_found
import it.matteopinna.myroutines.designsystem.resources.place_save
import it.matteopinna.myroutines.designsystem.resources.place_search
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * A new place, or the address of one that has none. The name is looked up at once: a single result is taken,
 * several are offered, and with none the address is written by hand. A place is never saved without it.
 */
@Composable
fun NewPlaceDialog(
    name: String,
    search: PlaceSearch,
    onDismiss: () -> Unit,
    // False when a lone result must still be chosen by the user.
    takeSingleResult: Boolean = true,
    // True for a new place: it takes the name Google Maps gives to the business, which the user can still change.
    nameFromMaps: Boolean = false,
    onSave: (title: String, address: String) -> Unit,
) {
    var title by remember { mutableStateOf(name) }
    var address by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<PlaceSearchResult.Found?>(null) }
    var missing by remember { mutableStateOf(!search.available) }
    val scope = rememberCoroutineScope()

    // One request for each name asked, never while typing: it keeps the use inside the free quota.
    suspend fun lookUp() {
        if (!search.available || title.isBlank() || busy) return
        busy = true
        val result = search.find(title.trim()) as? PlaceSearchResult.Found
        busy = false
        val single = result?.hits?.singleOrNull()?.takeIf { takeSingleResult }
        if (single != null) {
            onSave(chosenName(title, single, nameFromMaps), single.addressLine())
            return
        }
        found = result?.takeIf { it.hits.isNotEmpty() }
        missing = found == null
    }
    LaunchedEffect(Unit) { lookUp() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.place_new)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(Res.string.place_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { scope.launch { lookUp() } }, enabled = search.available && !busy) {
                    Text(stringResource(Res.string.place_search))
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                found?.let { result ->
                    Hits(result) { hit ->
                        if (nameFromMaps) {
                            // Filled in, not saved: the name stays the user's to change.
                            title = chosenName(title, hit, true)
                            address = hit.addressLine()
                            found = null
                        } else {
                            onSave(title.trim(), hit.addressLine())
                        }
                    }
                }
                if (missing) Hint(stringResource(Res.string.place_not_found))
                if (!busy) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(stringResource(Res.string.place_address)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim(), address.trim()) },
                enabled = title.isNotBlank() && address.isNotBlank(),
            ) { Text(stringResource(Res.string.place_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.dialog_cancel)) } },
    )
}

/** The name for a place found on Maps: the one Maps gives to a business when [fromMaps], else what was typed. */
private fun chosenName(typed: String, hit: PlaceHit, fromMaps: Boolean): String =
    if (fromMaps) hit.businessName() ?: typed.trim() else typed.trim()

/** Opens [NewPlaceDialog] for a place that has no address yet. */
@Composable
fun FindAddressButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(Res.string.place_search)) }
}

@Composable
private fun Hits(result: PlaceSearchResult.Found, onPick: (PlaceHit) -> Unit) {
    Hint(stringResource(Res.string.place_choose))
    result.hits.forEach { hit ->
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { onPick(hit) }
                .padding(vertical = 6.dp),
        ) {
            Text(hit.name.ifBlank { hit.addressLine() }, style = MaterialTheme.typography.bodyLarge)
            Hint(hit.addressLine())
        }
    }
    // Each service asks to be named next to its results.
    Hint(if (result.source == PlaceSource.GOOGLE) "Google Maps" else "© OpenStreetMap")
}

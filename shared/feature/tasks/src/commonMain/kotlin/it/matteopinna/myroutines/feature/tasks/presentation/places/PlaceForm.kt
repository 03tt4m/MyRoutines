package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.places_add
import it.matteopinna.myroutines.feature.tasks.resources.places_country
import it.matteopinna.myroutines.feature.tasks.resources.places_name
import it.matteopinna.myroutines.feature.tasks.resources.places_number
import it.matteopinna.myroutines.feature.tasks.resources.places_postcode
import it.matteopinna.myroutines.feature.tasks.resources.places_province
import it.matteopinna.myroutines.feature.tasks.resources.places_save
import it.matteopinna.myroutines.feature.tasks.resources.places_street
import it.matteopinna.myroutines.feature.tasks.resources.places_town
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val ONE_LINE_FROM = 520.dp
private val SHORT_WIDTH = 104.dp
private val POSTCODE_WIDTH = 112.dp
private const val TOWN = 1.4f

@Composable
internal fun PlaceForm(
    title: String,
    address: PostalAddress,
    editing: Boolean,
    onTitle: (String) -> Unit,
    onAddress: (PostalAddress) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    FormCard {
        PlaceSearchBox { hit ->
            // A business gives its name to a new place; a plain address does not.
            val business = hit.street.isBlank() || !hit.name.startsWith(hit.street)
            if (title.isBlank() && business) onTitle(hit.name)
            onAddress(hit.toAddress())
        }
        PlaceBox(Res.string.places_name, title, Modifier.fillMaxWidth(), onTitle)
        AddressBoxes(address, onAddress)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item, Alignment.End),
        ) {
            Button(onClick = onSave, enabled = title.isNotBlank() && address.joined().isNotEmpty()) {
                Text(stringResource(if (editing) Res.string.places_save else Res.string.places_add))
            }
            if (editing) TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) }
        }
    }
}

/** Two lines when there is room; on a phone town and country take a line of their own. */
@Composable
private fun AddressBoxes(address: PostalAddress, onAddress: (PostalAddress) -> Unit) {
    @Composable
    fun box(label: StringResource, value: String, modifier: Modifier, change: (String) -> PostalAddress) =
        PlaceBox(label, value, modifier) { onAddress(change(it)) }

    val postcode: @Composable (Modifier) -> Unit = { modifier ->
        box(Res.string.places_postcode, address.postcode, modifier) { address.copy(postcode = it) }
    }
    val town: @Composable (Modifier) -> Unit = { modifier ->
        box(Res.string.places_town, address.town, modifier) { address.copy(town = it) }
    }
    val province: @Composable (Modifier) -> Unit = { modifier ->
        box(Res.string.places_province, address.province, modifier) { address.copy(province = it) }
    }
    val country: @Composable (Modifier) -> Unit = { modifier ->
        box(Res.string.places_country, address.country, modifier) { address.copy(country = it) }
    }
    val gap = Arrangement.spacedBy(AppTheme.spacing.item)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= ONE_LINE_FROM
        Column(verticalArrangement = gap) {
            Row(horizontalArrangement = gap) {
                box(Res.string.places_street, address.street, Modifier.weight(1f)) { address.copy(street = it) }
                box(Res.string.places_number, address.number, Modifier.width(SHORT_WIDTH)) { address.copy(number = it) }
            }
            if (wide) {
                Row(horizontalArrangement = gap) {
                    postcode(Modifier.width(POSTCODE_WIDTH))
                    town(Modifier.weight(TOWN))
                    province(Modifier.width(SHORT_WIDTH))
                    country(Modifier.weight(1f))
                }
            } else {
                Row(horizontalArrangement = gap) {
                    postcode(Modifier.weight(1f))
                    province(Modifier.weight(1f))
                }
                town(Modifier.fillMaxWidth())
                country(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun PlaceBox(label: StringResource, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        modifier = modifier,
    )
}

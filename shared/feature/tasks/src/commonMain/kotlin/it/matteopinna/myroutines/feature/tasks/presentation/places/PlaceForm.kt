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
import it.matteopinna.myroutines.feature.tasks.resources.places_name
import it.matteopinna.myroutines.feature.tasks.resources.places_number
import it.matteopinna.myroutines.feature.tasks.resources.places_save
import it.matteopinna.myroutines.feature.tasks.resources.places_street
import it.matteopinna.myroutines.feature.tasks.resources.places_town
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val ONE_LINE_FROM = 520.dp
private val NUMBER_WIDTH = 88.dp
private const val STREET = 1.2f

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
            onAddress(PostalAddress(hit.street, hit.number, hit.townWithPostcode))
        }
        PlaceBox(Res.string.places_name, title, Modifier.fillMaxWidth(), onTitle)
        AddressBoxes(address, onAddress)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item, Alignment.End),
        ) {
            Button(onClick = onSave, enabled = title.isNotBlank()) {
                Text(stringResource(if (editing) Res.string.places_save else Res.string.places_add))
            }
            if (editing) TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) }
        }
    }
}

/** Street, number and town on one line when there is room, one under the other on a phone. */
@Composable
private fun AddressBoxes(address: PostalAddress, onAddress: (PostalAddress) -> Unit) {
    val street: @Composable (Modifier) -> Unit = { modifier ->
        PlaceBox(Res.string.places_street, address.street, modifier) { onAddress(address.copy(street = it)) }
    }
    val number: @Composable (Modifier) -> Unit = { modifier ->
        PlaceBox(Res.string.places_number, address.number, modifier) { onAddress(address.copy(number = it)) }
    }
    val town: @Composable (Modifier) -> Unit = { modifier ->
        PlaceBox(Res.string.places_town, address.town, modifier) { onAddress(address.copy(town = it)) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= ONE_LINE_FROM) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                street(Modifier.weight(STREET))
                number(Modifier.width(NUMBER_WIDTH))
                town(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                street(Modifier.fillMaxWidth())
                number(Modifier.fillMaxWidth())
                town(Modifier.fillMaxWidth())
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

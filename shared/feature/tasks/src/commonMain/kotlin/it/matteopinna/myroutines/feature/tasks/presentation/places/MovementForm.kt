package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.ChoiceField
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.presentation.editor.DurationField
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import it.matteopinna.myroutines.feature.tasks.resources.movements_add
import it.matteopinna.myroutines.feature.tasks.resources.movements_choose
import it.matteopinna.myroutines.feature.tasks.resources.movements_delete
import it.matteopinna.myroutines.feature.tasks.resources.movements_duration_line
import it.matteopinna.myroutines.feature.tasks.resources.movements_from
import it.matteopinna.myroutines.feature.tasks.resources.movements_minutes
import it.matteopinna.myroutines.feature.tasks.resources.movements_need_places
import it.matteopinna.myroutines.feature.tasks.resources.movements_to
import it.matteopinna.myroutines.feature.tasks.resources.movements_value
import it.matteopinna.myroutines.feature.tasks.resources.places_add
import it.matteopinna.myroutines.feature.tasks.resources.places_address
import it.matteopinna.myroutines.feature.tasks.resources.places_name
import it.matteopinna.myroutines.feature.tasks.resources.places_save
import org.jetbrains.compose.resources.stringResource

private val FIELD_MIN = 260.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaceForm(
    title: String,
    address: String,
    editing: Boolean,
    onTitle: (String) -> Unit,
    onAddress: (String) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    FormCard {
        // Side by side as in the mockup; one under the other when there is no room.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            val half = Modifier.weight(1f).widthIn(min = FIELD_MIN)
            OutlinedTextField(
                value = title,
                onValueChange = onTitle,
                label = { Text(stringResource(Res.string.places_name)) },
                singleLine = true,
                modifier = half,
            )
            OutlinedTextField(
                value = address,
                onValueChange = onAddress,
                label = { Text(stringResource(Res.string.places_address)) },
                singleLine = true,
                modifier = half,
            )
        }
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

@Composable
internal fun MovementItem(movement: Movement, names: Map<String, String>, onDelete: () -> Unit) {
    val from = names[movement.from_place_id] ?: "?"
    val to = names[movement.to_place_id] ?: "?"
    ListItem(
        headlineContent = { Text(stringResource(Res.string.movements_value, from, to)) },
        supportingContent = {
            val mode = stringResource(TravelMode.fromStorage(movement.mode).label())
            Text(stringResource(Res.string.movements_duration_line, movement.duration_minutes, mode))
        },
        trailingContent = {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.movements_delete))
            }
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    )
}

@Composable
internal fun MovementForm(places: List<Place>, onAdd: (String, String, Int, TravelMode) -> Unit) {
    if (places.size < 2) {
        Text(
            stringResource(Res.string.movements_need_places),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        return
    }
    var fromId by rememberSaveable { mutableStateOf<String?>(null) }
    var toId by rememberSaveable { mutableStateOf<String?>(null) }
    var minutes by rememberSaveable { mutableStateOf("") }
    var modeName by rememberSaveable { mutableStateOf(TravelMode.CAR.name) }
    val mode = TravelMode.fromStorage(modeName)
    // A place deleted meanwhile is no longer a choice.
    val from = places.firstOrNull { it.id == fromId }
    val to = places.firstOrNull { it.id == toId }
    val duration = minutes.toIntOrNull() ?: 0
    FormCard {
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            PlaceChoice(stringResource(Res.string.movements_from), places, from, Modifier.weight(1f)) { fromId = it }
            PlaceChoice(stringResource(Res.string.movements_to), places, to, Modifier.weight(1f)) { toId = it }
        }
        ModeChoice(mode) { modeName = it.name }
        if (mode.calculated) TravelSection(from, to, mode) { minutes = it.toString() }
        DurationField(
            label = stringResource(Res.string.movements_minutes),
            minutes = minutes.toIntOrNull(),
            onMinutes = { minutes = it?.toString().orEmpty() },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            modifier = Modifier.align(Alignment.End),
            onClick = {
                if (from != null && to != null) {
                    onAdd(from.id, to.id, duration, mode)
                    minutes = ""
                }
            },
            enabled = from != null && to != null && from.id != to.id && duration > 0,
        ) { Text(stringResource(Res.string.movements_add)) }
    }
}

@Composable
private fun PlaceChoice(
    label: String,
    places: List<Place>,
    selected: Place?,
    modifier: Modifier,
    onSelected: (String) -> Unit,
) {
    val none = stringResource(Res.string.movements_choose)
    ChoiceField(
        label = label,
        options = places,
        selected = selected,
        optionLabel = { it?.title ?: none },
        onSelected = { place -> place?.let { onSelected(it.id) } },
        modifier = modifier,
    )
}

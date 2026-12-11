package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.component.FindAddressButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.places_delete
import it.matteopinna.myroutines.feature.tasks.resources.places_edit
import it.matteopinna.myroutines.feature.tasks.resources.places_no_address
import org.jetbrains.compose.resources.stringResource

/** One card with its rows, a line between one and the next. */
@Composable
internal fun <T> RowsCard(items: List<T>, row: @Composable (T) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)) {
        items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            row(item)
        }
    }
}

@Composable
internal fun FormCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        content = content,
    )
}

@Composable
internal fun PlaceItem(place: Place, onEdit: () -> Unit, onDelete: () -> Unit, onFindAddress: () -> Unit) {
    ListItem(
        leadingContent = {
            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        headlineContent = { Text(place.title) },
        supportingContent = {
            if (place.address.isEmpty()) {
                Column {
                    Text(stringResource(Res.string.places_no_address), color = MaterialTheme.colorScheme.error)
                    FindAddressButton(onFindAddress)
                }
            } else {
                Text(place.address)
            }
        },
        trailingContent = {
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.places_edit))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.places_delete))
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    )
}

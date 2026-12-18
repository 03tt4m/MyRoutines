package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.places_filter
import it.matteopinna.myroutines.feature.tasks.resources.places_filter_none
import it.matteopinna.myroutines.feature.tasks.resources.places_unknown_area
import org.jetbrains.compose.resources.stringResource

private val INDENT = 12.dp

/** The places by country, province and town, with a box to find one by name or address. */
@Composable
internal fun PlacesTree(
    places: List<Place>,
    query: String,
    onQuery: (String) -> Unit,
    row: @Composable (Place) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            label = { Text(stringResource(Res.string.places_filter)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        val groups = groupPlaces(places, query)
        if (groups.isEmpty()) Hint(stringResource(Res.string.places_filter_none))
        groups.forEach { country ->
            AreaTitle(country.country, MaterialTheme.typography.titleMedium, 0)
            country.provinces.forEach { province ->
                AreaTitle(province.province, MaterialTheme.typography.titleSmall, 1)
                province.towns.forEach { town ->
                    AreaTitle(town.town, MaterialTheme.typography.labelLarge, 2, town.places.size)
                    RowsCard(town.places, row)
                }
            }
        }
    }
}

@Composable
private fun AreaTitle(
    name: String,
    style: androidx.compose.ui.text.TextStyle,
    level: Int,
    count: Int? = null,
) {
    val label = name.ifBlank { stringResource(Res.string.places_unknown_area) }
    Text(
        text = if (count == null) label else "$label · $count",
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = INDENT * level, top = AppTheme.spacing.item),
    )
}

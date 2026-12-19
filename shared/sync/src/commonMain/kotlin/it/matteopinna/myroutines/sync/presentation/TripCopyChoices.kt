package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.calendar.GoogleEventColors
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.copy_travel_calendar
import it.matteopinna.myroutines.sync.resources.copy_travel_color
import it.matteopinna.myroutines.sync.resources.copy_travel_color_calendar
import it.matteopinna.myroutines.sync.resources.copy_travel_same
import org.jetbrains.compose.resources.stringResource

/** In which Google calendar an approved trip goes, and with which of Google's colours. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TripCopyChoices(
    destinations: List<Google_calendar>,
    state: CopyState,
    onCalendar: (String) -> Unit,
    onColor: (String) -> Unit,
) {
    Hint(stringResource(Res.string.copy_travel_calendar))
    CopyDestinationChips(destinations, state.travelCalendarId, onCalendar, stringResource(Res.string.copy_travel_same))
    Hint(stringResource(Res.string.copy_travel_color))
    GoogleColorChips(state.travelColorId, onColor, stringResource(Res.string.copy_travel_color_calendar))
}

/** One of Google's event colours, or none ([noneLabel]): [selected] is its colorId, empty for none. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoogleColorChips(selected: String, onColor: (String) -> Unit, noneLabel: String) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = selected.isBlank(),
            onClick = { onColor("") },
            label = { Text(noneLabel) },
        )
        GoogleEventColors.all.forEach { color ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = selected == color.id,
                onClick = { onColor(color.id) },
                label = { Text(color.name) },
                leadingIcon = { Box(Modifier.size(12.dp).background(Color(color.argb), CircleShape)) },
            )
        }
    }
}

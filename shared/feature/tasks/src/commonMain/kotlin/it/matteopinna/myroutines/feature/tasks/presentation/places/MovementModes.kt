package it.matteopinna.myroutines.feature.tasks.presentation.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.travel_bike
import it.matteopinna.myroutines.feature.tasks.resources.travel_car
import it.matteopinna.myroutines.feature.tasks.resources.travel_foot
import it.matteopinna.myroutines.feature.tasks.resources.travel_plane
import it.matteopinna.myroutines.feature.tasks.resources.travel_ship
import it.matteopinna.myroutines.feature.tasks.resources.travel_train
import org.jetbrains.compose.resources.stringResource

internal fun TravelMode.label() =
    when (this) {
        TravelMode.CAR -> Res.string.travel_car
        TravelMode.BIKE -> Res.string.travel_bike
        TravelMode.FOOT -> Res.string.travel_foot
        TravelMode.TRAIN -> Res.string.travel_train
        TravelMode.PLANE -> Res.string.travel_plane
        TravelMode.SHIP -> Res.string.travel_ship
    }

/** Car, bike and on foot are worked out from the addresses; train, plane and ship are typed by hand. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ModeChoice(mode: TravelMode, onMode: (TravelMode) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        TravelMode.entries.forEach {
            FilterChip(selected = mode == it, onClick = { onMode(it) }, label = { Text(stringResource(it.label())) })
        }
    }
}

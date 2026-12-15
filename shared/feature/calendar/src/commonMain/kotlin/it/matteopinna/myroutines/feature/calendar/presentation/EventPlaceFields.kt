package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceRepository
import it.matteopinna.myroutines.database.TravelBook
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.PlaceField
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.domain.planner.withMargin
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.travel_from
import it.matteopinna.myroutines.feature.calendar.resources.travel_time_unknown
import it.matteopinna.myroutines.feature.calendar.resources.travel_to
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun savedPlaces(): List<Place> {
    val repository = koinInject<PlaceRepository>()
    val places by remember { repository.observeAllPlaces() }.collectAsStateWithLifecycle(emptyList())
    return places
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaceChips(
    places: List<Place>,
    selected: String?,
    onPick: (Place) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        places.forEach { place ->
            FilterChip(selected = place.title == selected, onClick = { onPick(place) }, label = { Text(place.title) })
        }
    }
}

/** The names of the saved places, with the way to add one: its address is looked up first. */
@Composable
internal fun SavedPlaceField(selected: String, onPick: (String) -> Unit) {
    val repository = koinInject<PlaceRepository>()
    val search = koinInject<PlaceSearch>()
    val scope = rememberCoroutineScope()
    PlaceField(savedPlaces().map { it.title }, selected, search, onPick) { title, address ->
        onPick(title)
        scope.launch { repository.savePlace(newPlace(title, address)) }
    }
}

private fun newPlace(title: String, address: String) =
    Place(id = "", title = title, address = address, created_at = 0, updated_at = 0, deleted_at = null, version = 0)

/** The saved places under the location field: choosing one writes it there. */
@Composable
internal fun PlaceSuggestions(event: CalendarEvent, onChange: ((CalendarEvent) -> CalendarEvent) -> Unit) {
    SavedPlaceField(event.location) { name -> onChange { it.copy(location = name) } }
}

/** A trip: from where to where; the end follows from the time it takes, with its margin. */
@Composable
internal fun TripFields(event: CalendarEvent, onChange: ((CalendarEvent) -> CalendarEvent) -> Unit) {
    val all = savedPlaces()
    val book = koinInject<TravelBook>()
    val scope = rememberCoroutineScope()
    var from by remember { mutableStateOf<Place?>(null) }
    var to by remember { mutableStateOf<Place?>(null) }
    var unknown by remember { mutableStateOf(false) }

    fun apply() {
        val start = from ?: return
        val end = to ?: return
        onChange { it.copy(title = "${start.title} → ${end.title}", location = end.title) }
        scope.launch {
            val minutes = book.minutes(start, end)?.let(::withMargin)
            unknown = minutes == null
            if (minutes != null) onChange { it.lasting(minutes) }
        }
    }

    Text(stringResource(Res.string.travel_from))
    PlaceChips(all, from?.title ?: event.title.substringBefore(" → ")) {
        from = it
        apply()
    }
    Text(stringResource(Res.string.travel_to))
    PlaceChips(all, to?.title ?: event.location) {
        to = it
        apply()
    }
    if (unknown) Hint(stringResource(Res.string.travel_time_unknown))
}

private const val MINUTES_PER_HOUR = 60
private const val LAST_MINUTE = 1439

private fun CalendarEvent.lasting(minutes: Int): CalendarEvent {
    val start = startTime ?: return this
    val end = (start.hour * MINUTES_PER_HOUR + start.minute + minutes).coerceAtMost(LAST_MINUTE)
    return copy(endDate = startDate, endTime = end.toTime())
}

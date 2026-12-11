package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.travel.placeKey
import it.matteopinna.myroutines.database.PlaceAliases
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** A location from Google shows, and counts for trips, as the saved place it stands for (ADR 0051). */
private fun <T> Flow<List<T>>.named(
    aliases: PlaceAliases?,
    location: (T) -> String,
    rename: (T, String) -> T,
): Flow<List<T>> {
    if (aliases == null) return this
    return combine(this, aliases.observeTitles()) { list, titles ->
        list.map { item -> titles[placeKey(location(item))]?.let { rename(item, it) } ?: item }
    }
}

internal fun Flow<List<CalendarItem>>.itemsAtSavedPlaces(aliases: PlaceAliases?): Flow<List<CalendarItem>> =
    named(aliases, { it.location }) { item, title -> item.copy(location = title) }

internal fun Flow<List<CalendarEvent>>.eventsAtSavedPlaces(aliases: PlaceAliases?): Flow<List<CalendarEvent>> =
    named(aliases, { it.location }) { event, title -> event.copy(location = title) }

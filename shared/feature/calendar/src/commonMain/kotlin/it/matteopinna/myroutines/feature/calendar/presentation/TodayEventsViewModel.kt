package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.CalendarLayer
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock

/** Today's events and blocks, Google Calendar included, for the Oggi page. Tasks and routines are shown there in their own sections. */
class TodayEventsViewModel(
    events: EventRepository,
    google: GoogleEventRepository,
    clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val today = clock.today(zones.current())
    private val zone = zones.current()

    val items: StateFlow<List<CalendarItem>> =
        combine(events.observeBetween(today, today), google.observeItems(today, today, zone)) { list, external ->
            (list.flatMap { it.toItems(today, today, zone) } + external)
                .filter { it.touches(today) }
                .filter { it.type.layer == CalendarLayer.EVENTS || it.type.layer == CalendarLayer.BLOCKS }
                .sortedWith(compareBy({ !it.allDay }, { it.start }))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())
}

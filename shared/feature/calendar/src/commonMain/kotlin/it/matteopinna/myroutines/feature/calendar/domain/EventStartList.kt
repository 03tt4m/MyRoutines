package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.core.rule.EventStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/**
 * When the events of the calendar start, for the automations. Only real events: all-day ones have no moment,
 * blocks and margins are the plan itself, and an event the user skips does not happen to them.
 */
object EventStartList {
    private val TYPES = setOf(ItemType.EVENT, ItemType.GOOGLE)

    fun of(items: List<CalendarItem>, zone: TimeZone): List<EventStart> =
        items
            .filter { !it.allDay && it.type in TYPES && it.presence != Presence.ABSENT }
            .map { EventStart(it.key, it.title, it.start.toInstant(zone)) }
            .sortedBy { it.at }

    fun observe(
        events: EventRepository,
        google: GoogleEventRepository,
        from: LocalDate,
        to: LocalDate,
        zone: TimeZone,
    ): Flow<List<EventStart>> =
        combine(events.observeBetween(from, to), google.observeItems(from, to, zone)) { internal, external ->
            of(internal.flatMap { it.toItems(from, to, zone) } + external, zone)
        }
}

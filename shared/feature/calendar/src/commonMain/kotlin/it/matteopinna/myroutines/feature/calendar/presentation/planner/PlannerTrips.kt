package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayRoute
import it.matteopinna.myroutines.feature.calendar.domain.planner.RouteStop
import kotlinx.datetime.LocalDate

/** Where a day starts when the user did not say. */
internal const val HOME = "casa"

/** The places and the travel times already known, as the plan needs them. */
internal data class PlannerTrips(
    val places: List<Place> = emptyList(),
    val movements: List<Movement> = emptyList(),
) {
    fun routeOf(day: LocalDate, items: List<CalendarItem>, startPlaceId: String?): DayRoute {
        val start =
            places.firstOrNull { it.id == startPlaceId }
                ?: places.firstOrNull { it.title.equals(HOME, ignoreCase = true) }
        val stops =
            items
                .filter { !it.allDay && it.touches(day) && it.location.isNotBlank() }
                .filter { it.type != ItemType.TRAVEL && it.presence != Presence.ABSENT }
                .mapNotNull { item ->
                    places.named(item.location)?.let {
                        val minutes = item.minutesOn(day)
                        RouteStop(minutes.first, minutes.last, it.id)
                    }
                }
        // As TravelBook does: of a route kept twice, the first one counts.
        val known = movements.groupBy { it.from_place_id to it.to_place_id }
        return DayRoute(start?.id, stops) { from, to -> known[from to to]?.first()?.duration_minutes?.toInt() }
    }

    fun placesOf(tasks: List<ScheduledTask>): Map<String, String> =
        tasks
            .mapNotNull { task ->
                val own = task.spots.firstOrNull { it.minutes == 0 } ?: return@mapNotNull null
                places.named(own.title)?.let { task.id to it.id }
            }.toMap()
}

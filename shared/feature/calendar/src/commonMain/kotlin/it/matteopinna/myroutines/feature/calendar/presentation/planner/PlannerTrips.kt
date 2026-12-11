package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayEntry
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayRoute
import it.matteopinna.myroutines.feature.calendar.domain.planner.RouteStop
import it.matteopinna.myroutines.feature.calendar.domain.planner.TripAlert
import it.matteopinna.myroutines.feature.calendar.domain.planner.TripAlerts
import kotlinx.datetime.LocalDate

/** Where a day starts when the user did not say. */
internal const val HOME = "casa"

/** The places and the travel times already known, as the plan needs them. */
internal data class PlannerTrips(
    val places: List<Place> = emptyList(),
    val movements: List<Movement> = emptyList(),
) {
    fun routeOf(
        day: LocalDate,
        items: List<CalendarItem>,
        startPlaceId: String?,
        taskPlaces: Map<String, String> = emptyMap(),
    ): DayRoute {
        val stops =
            items.committed(day).filter { it.type != ItemType.TRAVEL }.mapNotNull { item ->
                placeOf(item, taskPlaces)?.let {
                    val minutes = item.minutesOn(day)
                    RouteStop(minutes.first, minutes.last, it)
                }
            }
        return DayRoute(startOf(startPlaceId), stops, known())
    }

    /** What the user fixed that leaves no time to get around. */
    fun alertsOf(
        day: LocalDate,
        items: List<CalendarItem>,
        startPlaceId: String?,
        taskPlaces: Map<String, String>,
        fromMinute: Int,
    ): List<TripAlert> {
        val entries =
            items.committed(day).map { item ->
                val minutes = item.minutesOn(day)
                val trip = item.type == ItemType.TRAVEL
                val place = if (trip) null else placeOf(item, taskPlaces)
                DayEntry(item.title, minutes.first, minutes.last, place, trip)
            }
        return TripAlerts.of(entries, startOf(startPlaceId), fromMinute, known())
    }

    private fun List<CalendarItem>.committed(day: LocalDate) =
        filter { !it.allDay && it.touches(day) && it.presence != Presence.ABSENT }
            .filter { it.type == ItemType.TRAVEL || it.takesPlanTime }

    private fun placeOf(item: CalendarItem, taskPlaces: Map<String, String>): String? {
        if (item.location.isNotBlank()) return places.named(item.location)?.id
        val task = (item.ref as? ItemRef.Task)?.id ?: item.taskId
        return task?.let(taskPlaces::get)
    }

    private fun startOf(chosen: String?): String? {
        val start =
            places.firstOrNull { it.id == chosen }
                ?: places.firstOrNull { it.title.equals(HOME, ignoreCase = true) }
        return start?.id
    }

    private fun known(): (String, String) -> Int? {
        // As TravelBook does: of a route kept twice, the first one counts.
        val times = movements.groupBy { it.from_place_id to it.to_place_id }
        return { from, to -> times[from to to]?.first()?.duration_minutes?.toInt() }
    }

    fun placesOf(tasks: List<ScheduledTask>): Map<String, String> =
        tasks
            .mapNotNull { task ->
                val own = task.spots.firstOrNull { it.minutes == 0 } ?: return@mapNotNull null
                places.named(own.title)?.let { task.id to it.id }
            }.toMap()
}

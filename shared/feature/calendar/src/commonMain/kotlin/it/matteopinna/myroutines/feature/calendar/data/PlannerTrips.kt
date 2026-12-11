package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.isMovable
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayEntry
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayRoute
import it.matteopinna.myroutines.feature.calendar.domain.planner.RouteStop
import it.matteopinna.myroutines.feature.calendar.domain.planner.TripAlert
import it.matteopinna.myroutines.feature.calendar.domain.planner.TripAlerts
import it.matteopinna.myroutines.feature.calendar.domain.planner.isSamePlace
import it.matteopinna.myroutines.feature.calendar.domain.planner.withMargin
import kotlinx.datetime.LocalDate

/** An alert as shown: with [move] and [toMinute] when moving that item solves it. */
data class TripNotice(
    val alert: TripAlert,
    val move: CalendarItem? = null,
    val toMinute: Int? = null,
    /** When the trip still to be put in the calendar arrives. */
    val arriveMinute: Int? = null,
)

/** The moment to leave for something somewhere else. */
internal data class Departure(
    /** The key of the calendar item to reach. */
    val key: String,
    val title: String,
    val place: String,
    val leaveMinute: Int,
    val arriveMinute: Int,
)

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

    /**
     * What the user fixed that leaves no time to get around, with the time that would solve each one.
     * [kept] are the rest and kept-free times: nothing is moved onto them.
     */
    fun alertsOf(
        day: LocalDate,
        items: List<CalendarItem>,
        startPlaceId: String?,
        taskPlaces: Map<String, String>,
        fromMinute: Int,
        kept: List<IntRange> = emptyList(),
    ): List<TripNotice> {
        // A time only proposed is not something the user fixed.
        val committed = items.filterNot { it.proposed }.committed(day)
        val entries = committed.map { it.entry(day, taskPlaces) }
        val start = startOf(startPlaceId)
        val minutes = known()
        val busy =
            entries + kept.mapIndexed { index, range -> DayEntry("", range.first, range.last, key = "kept$index") }
        return TripAlerts.issuesOf(entries, start, fromMinute, minutes).map { issue ->
            val moved = entries.firstOrNull { it.key == issue.moveKey }
            val to =
                moved
                    ?.let { TripAlerts.firstFit(busy, it, start, fromMinute, minutes) }
                    ?.takeIf { it != moved.startMinute }
            val item = to?.let { committed.firstOrNull { item -> item.key == issue.moveKey } }
            TripNotice(issue.alert, item, to, issue.arriveMinute)
        }
    }

    /** When to leave for each thing of [day] that is somewhere else than where the user is before it. */
    fun departuresOf(
        day: LocalDate,
        items: List<CalendarItem>,
        startPlaceId: String?,
        taskPlaces: Map<String, String>,
    ): List<Departure> {
        val (trips, stops) =
            items
                .filterNot { it.proposed }
                .committed(day)
                .sortedBy { it.minutesOn(day).first }
                .partition { it.type == ItemType.TRAVEL }
        val minutes = known()
        var here = startOf(startPlaceId)
        return stops.mapNotNull { item ->
            val to = placeOf(item, taskPlaces) ?: return@mapNotNull null
            val from = here
            here = to
            if (from == null || from == to) return@mapNotNull null
            val arrive = item.minutesOn(day).first
            val length = minutes(from, to)?.let(::withMargin)
            // A trip already in the calendar says when to leave better than the estimate.
            val planned =
                trips.lastOrNull {
                    val end = it.minutesOn(day).last
                    end <= arrive && end > arrive - (length ?: 1)
                }
            val leave = planned?.minutesOn(day)?.first ?: length?.let { arrive - it } ?: return@mapNotNull null
            val place = places.firstOrNull { it.id == to }?.title.orEmpty()
            Departure(item.key, item.title, place, leave.coerceAtLeast(0), arrive)
        }
    }

    private fun CalendarItem.entry(day: LocalDate, taskPlaces: Map<String, String>): DayEntry {
        val minutes = minutesOn(day)
        val trip = type == ItemType.TRAVEL
        val place = if (trip) null else placeOf(this, taskPlaces)
        return DayEntry(title, minutes.first, minutes.last, place, trip, key, isMovable && !trip)
    }

    private fun List<CalendarItem>.committed(day: LocalDate) =
        filter { !it.allDay && it.touches(day) && it.presence != Presence.ABSENT }
            .filter { it.type == ItemType.TRAVEL || it.takesPlanTime }

    private fun placeOf(item: CalendarItem, taskPlaces: Map<String, String>): String? {
        if (item.location.isNotBlank()) return places.named(item.location)?.id
        val task = (item.ref as? ItemRef.Task)?.id ?: item.taskId
        return task?.let(taskPlaces::get)
    }

    fun startOf(chosen: String?): String? {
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

    /** The items with the place of their task written on them, so its trip is still seen once it has a time. */
    fun located(items: List<CalendarItem>, taskPlaces: Map<String, String>): List<CalendarItem> =
        items.map { item ->
            val place = item.ownTask?.takeIf { item.location.isBlank() }?.let(taskPlaces::get)
            val title = places.firstOrNull { it.id == place }?.title
            if (title == null) item else item.copy(location = title)
        }

    fun placesOf(tasks: List<ScheduledTask>): Map<String, String> =
        tasks
            .mapNotNull { task ->
                val own = task.spots.firstOrNull { it.minutes == 0 } ?: return@mapNotNull null
                places.named(own.title)?.let { task.id to it.id }
            }.toMap()
}

/** A place named by its title or its address, however the commitment wrote it. */
internal fun List<Place>.named(location: String): Place? {
    // The exact name first: "Casa" must not lose to a place whose address merely appears in the text.
    return firstOrNull { it.title.equals(location.trim(), ignoreCase = true) }
        ?: firstOrNull { isSamePlace(location, it.title, it.address) }
}

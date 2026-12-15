package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/** How far a trip may end before, or start after, the commitment it belongs to. */
const val TRIP_LINK_MINUTES = 15

/** The separator of a trip title, "Casa → Palestra". */
const val TRIP_ARROW = " → "

/** Where a trip leaves from, read from its title. */
val CalendarEvent.tripOrigin: String get() = title.substringBefore(TRIP_ARROW, missingDelimiterValue = "")

/**
 * The trips that belong to a commitment at [place] that took [before] and now takes [after], each with where it
 * goes: the one arriving there right before it follows the start, the one leaving from there right after it
 * follows the end. Only single trips of the app with times; nothing when [place] is blank.
 */
fun followedTrips(
    trips: List<CalendarEvent>,
    place: String,
    before: TimeSlot,
    after: TimeSlot,
): List<Pair<CalendarEvent, CalendarEvent>> {
    if (place.isBlank()) return emptyList()
    val startShift = minutesBetween(before.start, after.start)
    val endShift = minutesBetween(before.end, after.end)
    return trips
        .filter { it.kind == EventKind.TRAVEL && !it.recurrence.repeats && it.startTime != null && it.endTime != null }
        .mapNotNull { trip ->
            val shift =
                when {
                    startShift != 0 && trip.arrivesAt(place, before.start) -> startShift
                    endShift != 0 && trip.leavesFrom(place, before.end) -> endShift
                    else -> return@mapNotNull null
                }
            trip to trip.movedBy(0, shift)
        }
}

private fun CalendarEvent.arrivesAt(place: String, start: LocalDateTime): Boolean {
    val gap = minutesBetween(LocalDateTime(endDate, endTime!!), start)
    return location.trim().equals(place.trim(), ignoreCase = true) && gap in 0..TRIP_LINK_MINUTES
}

private fun CalendarEvent.leavesFrom(place: String, end: LocalDateTime): Boolean {
    val gap = minutesBetween(end, LocalDateTime(startDate, startTime!!))
    return tripOrigin.trim().equals(place.trim(), ignoreCase = true) && gap in 0..TRIP_LINK_MINUTES
}

// Wall-clock minutes, as the moves count them.
private fun minutesBetween(from: LocalDateTime, to: LocalDateTime): Int =
    (to.toInstant(TimeZone.UTC) - from.toInstant(TimeZone.UTC)).inWholeMinutes.toInt()

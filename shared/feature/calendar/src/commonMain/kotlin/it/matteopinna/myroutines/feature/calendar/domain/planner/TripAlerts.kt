package it.matteopinna.myroutines.feature.calendar.domain.planner

/** Something with a time of its own in the day: a commitment, or a trip already in the calendar. */
data class DayEntry(
    val title: String,
    val startMinute: Int,
    val endMinute: Int,
    /** Where it happens; null when it has no known place. */
    val placeId: String? = null,
    val isTrip: Boolean = false,
)

/** What the user fixed that does not work with getting around. */
sealed interface TripAlert {
    /** Between the end of [from] and the start of [to] there is less than the trip takes. */
    data class NoTime(
        val from: String,
        val to: String,
        val needed: Int,
        val available: Int,
    ) : TripAlert

    /** [title] is on top of [trip], a trip already in the calendar. */
    data class OverTrip(
        val title: String,
        val trip: String,
    ) : TripAlert

    /** [title] takes the time needed to get to [destination]. */
    data class OverWay(
        val title: String,
        val destination: String,
    ) : TripAlert
}

object TripAlerts {
    /**
     * Alerts for [entries], ignoring trips that are over by [fromMinute]. [minutes] gives the time between
     * two places without margin, null when not known: nothing is said about that trip.
     */
    fun of(
        entries: List<DayEntry>,
        startPlaceId: String?,
        fromMinute: Int,
        minutes: (from: String, to: String) -> Int?,
    ): List<TripAlert> {
        val (trips, others) = entries.sortedBy { it.startMinute }.partition { it.isTrip }
        val onTrips =
            trips.filter { it.endMinute > fromMinute }.flatMap { trip ->
                others
                    .filter { it.overlaps(trip.startMinute, trip.endMinute) }
                    .map { TripAlert.OverTrip(it.title, trip.title) }
            }
        return onTrips + ways(others, trips, startPlaceId, fromMinute, minutes)
    }

    /** The trips still to be put in the calendar, one for each change of place. */
    private fun ways(
        others: List<DayEntry>,
        trips: List<DayEntry>,
        startPlaceId: String?,
        fromMinute: Int,
        minutes: (from: String, to: String) -> Int?,
    ): List<TripAlert> {
        var here = startPlaceId
        var previous: DayEntry? = null
        val alerts = mutableListOf<TripAlert>()
        others.filter { it.placeId != null }.forEach { stop ->
            val to = stop.placeId ?: return@forEach
            val from = here
            val before = previous
            here = to
            previous = stop
            val length = if (from == null || from == to) 0 else minutes(from, to)?.let(::withMargin) ?: 0
            val leave = stop.startMinute - length
            // A trip already in the calendar for this arrival has its own alerts.
            val planned = trips.any { it.endMinute > leave && it.endMinute <= stop.startMinute }
            if (length == 0 || planned || stop.startMinute <= fromMinute) return@forEach
            if (before != null && before.endMinute > leave) {
                val available = (stop.startMinute - before.endMinute).coerceAtLeast(0)
                alerts += TripAlert.NoTime(before.title, stop.title, length, available)
            }
            others
                .filter { it !== stop && it !== before && it.overlaps(leave, stop.startMinute) }
                .forEach { alerts += TripAlert.OverWay(it.title, stop.title) }
        }
        return alerts
    }

    private fun DayEntry.overlaps(from: Int, to: Int): Boolean = startMinute < to && endMinute > from
}

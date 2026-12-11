package it.matteopinna.myroutines.feature.calendar.domain.planner

private const val DAY_END = 24 * 60
private const val STEP = 5

/** Something with a time of its own in the day: a commitment, or a trip already in the calendar. */
data class DayEntry(
    val title: String,
    val startMinute: Int,
    val endMinute: Int,
    /** Where it happens; null when it has no known place. */
    val placeId: String? = null,
    val isTrip: Boolean = false,
    val key: String = "",
    /** Whether the app may change its time. */
    val movable: Boolean = false,
)

/** An alert with what can be done about it. */
data class TripIssue(
    val alert: TripAlert,
    /** The entry to move to solve it; null when none of those involved can be moved. */
    val moveKey: String? = null,
    /** When the trip still to be put in the calendar arrives. */
    val arriveMinute: Int? = null,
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
    ): List<TripAlert> = issuesOf(entries, startPlaceId, fromMinute, minutes).map { it.alert }

    fun issuesOf(
        entries: List<DayEntry>,
        startPlaceId: String?,
        fromMinute: Int,
        minutes: (from: String, to: String) -> Int?,
    ): List<TripIssue> {
        val (trips, others) = entries.sortedBy { it.startMinute }.partition { it.isTrip }
        val onTrips =
            trips.filter { it.endMinute > fromMinute }.flatMap { trip ->
                others
                    .filter { it.overlaps(trip.startMinute, trip.endMinute) }
                    .map { TripIssue(TripAlert.OverTrip(it.title, trip.title), it.movingKey()) }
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
    ): List<TripIssue> {
        var here = startPlaceId
        var previous: DayEntry? = null
        val alerts = mutableListOf<TripIssue>()
        others.filter { it.placeId != null }.forEach { stop ->
            val to = stop.placeId ?: return@forEach
            val from = here
            val before = previous
            here = to
            previous = stop
            val length = tripLength(from, to, minutes)
            val leave = stop.startMinute - length
            // A trip already in the calendar for this arrival has its own alerts.
            val planned = trips.any { it.endMinute > leave && it.endMinute <= stop.startMinute }
            if (length == 0 || planned || stop.startMinute <= fromMinute) return@forEach
            if (before != null && before.endMinute > leave) {
                val available = (stop.startMinute - before.endMinute).coerceAtLeast(0)
                val alert = TripAlert.NoTime(before.title, stop.title, length, available)
                // The arrival moves later; when it cannot, what comes before it moves earlier.
                alerts += TripIssue(alert, stop.movingKey() ?: before.movingKey(), stop.startMinute)
            }
            others
                .filter { it !== stop && it !== before && it.overlaps(leave, stop.startMinute) }
                .forEach {
                    alerts += TripIssue(TripAlert.OverWay(it.title, stop.title), it.movingKey(), stop.startMinute)
                }
        }
        return alerts
    }

    private fun tripLength(from: String?, to: String, minutes: (String, String) -> Int?): Int =
        if (from == null || from == to) 0 else minutes(from, to)?.let(::withMargin) ?: 0

    private fun DayEntry.movingKey(): String? = key.takeIf { movable }

    /**
     * The first time from its own on, or else earlier, where [moved] works with everything else and with
     * getting around; null when the day has none.
     */
    fun firstFit(
        entries: List<DayEntry>,
        moved: DayEntry,
        startPlaceId: String?,
        fromMinute: Int,
        minutes: (from: String, to: String) -> Int?,
    ): Int? {
        val others = entries.filter { it.key != moved.key }
        val taken = others.map { it.startMinute..it.endMinute }
        val stops =
            others.filter { !it.isTrip }.mapNotNull { entry ->
                entry.placeId?.let { RouteStop(entry.startMinute, entry.endMinute, it) }
            }
        val route = DayRoute(startPlaceId, stops, minutes)
        val length = moved.endMinute - moved.startMinute
        val steps = (0..DAY_END - length step STEP).filter { it >= fromMinute }
        val (later, earlier) = steps.partition { it >= moved.startMinute }
        return (later + earlier.reversed()).firstOrNull { start ->
            val end = start + length
            taken.none { start < it.last && end > it.first } &&
                route.fits(start, end, moved.placeId, taken, fromMinute)
        }
    }

    private fun DayEntry.overlaps(from: Int, to: Int): Boolean = startMinute < to && endMinute > from
}

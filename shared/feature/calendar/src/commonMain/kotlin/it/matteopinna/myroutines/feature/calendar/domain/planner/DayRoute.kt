package it.matteopinna.myroutines.feature.calendar.domain.planner

/** A commitment or a proposed block that takes the user somewhere. */
data class RouteStop(
    val startMinute: Int,
    val endMinute: Int,
    val placeId: String,
)

/**
 * Where the day goes and how long it takes to get there, so that nothing is proposed on top of a trip.
 * A trip ends when the next stop starts and carries the same margin as the proposed one.
 */
class DayRoute(
    private val startPlaceId: String? = null,
    stops: List<RouteStop> = emptyList(),
    /** Minutes between two places, without margin; null when not known: no time is kept for it. */
    private val minutes: (from: String, to: String) -> Int? = { _, _ -> null },
) {
    private val stops = stops.sortedBy { it.startMinute }.toMutableList()

    /** A copy a second plan can fill without touching this one. */
    fun copy(): DayRoute = DayRoute(startPlaceId, stops, minutes)

    /**
     * Whether a block can go from [start] to [end] at [placeId] (null: wherever the user is), leaving from
     * [earliest] on and keeping the trips clear of everything in [taken].
     */
    fun fits(start: Int, end: Int, placeId: String?, taken: List<IntRange>, earliest: Int): Boolean {
        if (placeId == null) return trips().none { start < it.last && end > it.first }
        val before = stops.lastOrNull { it.startMinute < start }
        val after = stops.firstOrNull { it.startMinute >= start }
        if (before != null && before.endMinute > start) return false
        val going = trip(before?.placeId ?: startPlaceId, placeId)
        val arrives =
            going == 0 ||
                (start - going >= maxOf(before?.endMinute ?: 0, earliest) && taken.clear(start - going, start))
        return arrives && (after == null || leavesInTime(end, placeId, after, taken))
    }

    fun add(stop: RouteStop) {
        val index = stops.indexOfFirst { it.startMinute > stop.startMinute }
        stops.add(if (index < 0) stops.size else index, stop)
    }

    private fun leavesInTime(end: Int, from: String, next: RouteStop, taken: List<IntRange>): Boolean {
        val length = trip(from, next.placeId)
        return length == 0 ||
            (end + length <= next.startMinute && taken.clear(next.startMinute - length, next.startMinute))
    }

    /** The trips between one stop and the next, as busy minutes. */
    private fun trips(): List<IntRange> {
        var here = startPlaceId
        return stops.mapNotNull { stop ->
            val length = trip(here, stop.placeId)
            here = stop.placeId
            if (length == 0) null else (stop.startMinute - length).coerceAtLeast(0)..stop.startMinute
        }
    }

    private fun trip(from: String?, to: String): Int =
        if (from == null || from == to) 0 else minutes(from, to)?.let(::withMargin) ?: 0

    private fun List<IntRange>.clear(from: Int, to: Int): Boolean = none { from < it.last && to > it.first }
}

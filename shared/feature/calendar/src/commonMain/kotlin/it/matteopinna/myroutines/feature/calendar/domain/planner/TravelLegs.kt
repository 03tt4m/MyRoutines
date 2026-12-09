package it.matteopinna.myroutines.feature.calendar.domain.planner

/** Somewhere the day takes the user: a commitment at a known place. */
data class TravelStop(
    val startMinute: Int,
    val placeId: String,
)

/** A trip to propose, ending when the commitment starts. [minutes] is null when the time is not known. */
data class TravelLeg(
    val fromId: String,
    val toId: String,
    val arriveMinute: Int,
    val minutes: Int?,
) {
    val departMinute: Int? get() = minutes?.let { (arriveMinute - it).coerceAtLeast(0) }
}

private const val EXTRA_PERCENT = 20
private const val MINIMUM_EXTRA = 5
private const val PERCENT = 100

/** The trip with its margin: 20% more, and never less than five minutes more. */
fun withMargin(minutes: Int): Int =
    minutes + maxOf((minutes * EXTRA_PERCENT + PERCENT - 1) / PERCENT, MINIMUM_EXTRA)

/**
 * The trips of a day that starts at [startPlaceId]: one before every stop in another place than the one
 * before. Stops that already have a trip arriving on time ([arrivals]) are not proposed again.
 */
fun travelLegs(
    startPlaceId: String?,
    stops: List<TravelStop>,
    arrivals: Set<Int>,
    minutes: (from: String, to: String) -> Int?,
): List<TravelLeg> {
    var here = startPlaceId
    return stops.sortedBy { it.startMinute }.mapNotNull { stop ->
        val from = here
        here = stop.placeId
        if (from == null || from == stop.placeId || stop.startMinute in arrivals) {
            null
        } else {
            TravelLeg(from, stop.placeId, stop.startMinute, minutes(from, stop.placeId)?.let(::withMargin))
        }
    }
}

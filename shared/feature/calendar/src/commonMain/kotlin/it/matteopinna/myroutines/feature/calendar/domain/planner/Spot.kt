package it.matteopinna.myroutines.feature.calendar.domain.planner

/** Where a block goes: in the free slot [index], from [start]. */
internal data class Spot(
    val index: Int,
    val start: Int,
)

/** Takes [length] minutes at [spot] out of the free time, leaving [buffer] around the block. */
internal fun MutableList<IntRange>.take(spot: Spot, length: Int, buffer: Int) {
    val slot = removeAt(spot.index)
    val left = slot.first..(spot.start - buffer)
    val right = (spot.start + length + buffer)..slot.last
    addAll(spot.index, listOf(left, right).filter { it.last > it.first })
}

/**
 * A spot next to a commitment where the task can be done: ending right before it, else starting right after
 * it, leaving the time of the trip when the places differ. The same place comes before a close one.
 */
internal fun spotNear(
    slots: List<IntRange>,
    candidate: Candidate,
    anchors: List<PlaceAnchor>,
    length: Int,
    buffer: Int,
): Spot? =
    candidate.spots.sortedBy { it.minutes }.firstNotNullOfOrNull { place ->
        val there = anchors.filter { isSamePlace(it.place, place.title, place.address) }
        val gap = if (place.minutes == 0) buffer else maxOf(buffer, withMargin(place.minutes))
        there.firstNotNullOfOrNull { anchor -> slots.before(anchor, length, buffer, gap) }
            ?: there.firstNotNullOfOrNull { anchor -> slots.after(anchor, length, buffer, gap) }
    }

private fun List<IntRange>.before(anchor: PlaceAnchor, length: Int, buffer: Int, gap: Int): Spot? {
    val index = indexOfFirst { it.last == anchor.startMinute - buffer }
    if (index < 0) return null
    val start = anchor.startMinute - gap - length
    return Spot(index, start).takeIf { start >= this[index].first }
}

private fun List<IntRange>.after(anchor: PlaceAnchor, length: Int, buffer: Int, gap: Int): Spot? {
    val index = indexOfFirst { it.first == anchor.endMinute + buffer }
    if (index < 0) return null
    val start = anchor.endMinute + gap
    return Spot(index, start).takeIf { start + length <= this[index].last }
}

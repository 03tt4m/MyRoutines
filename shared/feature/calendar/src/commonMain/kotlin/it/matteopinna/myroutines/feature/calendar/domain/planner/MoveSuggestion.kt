package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.core.travel.isSamePlace
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import kotlinx.datetime.LocalDate

/** Why a task the user already placed would be better at another time. */
sealed interface MoveReason {
    data object BeforeDeadline : MoveReason

    data object SamePlace : MoveReason

    /** Its time is the one [title] needs to get into the day. */
    data class MakesRoom(
        val title: String,
    ) : MoveReason
}

/** A new time proposed for a placed task: never applied on its own (ADR 0046). */
data class MoveSuggestion(
    val taskId: String,
    val title: String,
    val fromMinute: Int,
    val toMinute: Int,
    val reason: MoveReason,
)

/** A task with a time of its own on the day looked at. */
data class PlacedTask(
    val task: ScheduledTask,
    val minutes: IntRange,
    /** A quick task the user put over an event: it stays there unless a hard deadline asks. */
    val onEvent: Boolean = false,
)

/** What the day offers around the placed tasks. */
data class DayRoom(
    val day: LocalDate,
    val availability: Availability,
    val fromMinute: Int,
    val busy: List<IntRange>,
    val anchors: List<PlaceAnchor>,
    val plan: DayPlan,
    val route: DayRoute = DayRoute(),
    /** The place of each placed task that has one. */
    val taskPlaces: Map<String, String> = emptyMap(),
)

/**
 * The placed tasks not yet started that would do better elsewhere in the day: in time for a hard
 * deadline, next to a commitment at their place, or leaving their time to a task that stays out.
 */
fun suggestMoves(room: DayRoom, placed: List<PlacedTask>): List<MoveSuggestion> =
    placed
        .filter { it.minutes.first >= room.fromMinute }
        .mapNotNull { room.betterFor(it) }

private fun DayRoom.betterFor(placed: PlacedTask): MoveSuggestion? {
    val buffer = availability.bufferMinutes
    val others = busy.toMutableList().apply { remove(placed.minutes) }
    val free =
        DayPlanner.freeSlots(
            maxOf(availability.start.minuteOfDay(), fromMinute),
            availability.end.minuteOfDay(),
            others.map { (it.first - buffer)..(it.last + buffer) },
        )
    val length = placed.minutes.last - placed.minutes.first
    val limit = placed.task.deadline?.limitOn(day) ?: Int.MAX_VALUE
    val found =
        inTime(placed, free, length, limit)
            ?: if (placed.onEvent) {
                null
            } else {
                nextToPlace(placed, free, length, limit) ?: makingRoom(placed, free, length, limit)
            }
    val place = taskPlaces[placed.task.id]
    val reachable = found?.takeIf { (start, _) -> route.fits(start, start + length, place, others, fromMinute) }
    return reachable?.let { (start, reason) ->
        MoveSuggestion(placed.task.id, placed.task.title, placed.minutes.first, start, reason)
    }
}

private fun inTime(placed: PlacedTask, free: List<IntRange>, length: Int, limit: Int): Pair<Int, MoveReason>? {
    if (placed.minutes.last <= limit) return null
    val slot = free.firstOrNull { minOf(it.last, limit) - it.first >= length } ?: return null
    return slot.first to MoveReason.BeforeDeadline
}

private fun DayRoom.nextToPlace(
    placed: PlacedTask,
    free: List<IntRange>,
    length: Int,
    limit: Int,
): Pair<Int, MoveReason>? {
    val buffer = availability.bufferMinutes
    if (isNextToPlace(placed, buffer)) return null
    val spot = spotNear(free, placed.task.spots, anchors, length, buffer) ?: return null
    return (spot.start to MoveReason.SamePlace).takeIf { spot.start + length <= limit }
}

private fun DayRoom.isNextToPlace(placed: PlacedTask, buffer: Int): Boolean =
    placed.task.spots.any { place ->
        val gap = if (place.minutes == 0) buffer else maxOf(buffer, withMargin(place.minutes))
        anchors.any { anchor ->
            isSamePlace(anchor.place, place.title, place.address) &&
                (
                    anchor.startMinute - placed.minutes.last in 0..gap ||
                        placed.minutes.first - anchor.endMinute in 0..gap
                )
        }
    }

private fun DayRoom.makingRoom(
    placed: PlacedTask,
    free: List<IntRange>,
    length: Int,
    limit: Int,
): Pair<Int, MoveReason>? =
    plan.left.firstNotNullOfOrNull { out ->
        val needed = out.candidate.plannedLength ?: availability.defaultTaskMinutes
        // Left out for the capacity and not for the room: moving would not help.
        if (plan.plannedMinutes + needed > plan.capacityMinutes) return@firstNotNullOfOrNull null
        val slots = free.toMutableList()
        val first = slots.firstFit(needed) ?: return@firstNotNullOfOrNull null
        slots.take(first, needed, availability.bufferMinutes)
        val own = slots.firstFit(length) ?: return@firstNotNullOfOrNull null
        (own.start to MoveReason.MakesRoom(out.candidate.title))
            .takeIf { own.start != placed.minutes.first && own.start + length <= limit }
    }

private fun List<IntRange>.firstFit(length: Int): Spot? {
    val index = indexOfFirst { it.last - it.first >= length }
    return if (index < 0) null else Spot(index, this[index].first)
}

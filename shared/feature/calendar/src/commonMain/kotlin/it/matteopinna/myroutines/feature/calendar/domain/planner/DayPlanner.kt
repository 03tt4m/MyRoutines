package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.time.HOURS_PER_DAY
import it.matteopinna.myroutines.core.time.MINUTES_PER_HOUR
import it.matteopinna.myroutines.core.time.minuteOfDay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Builds a realistic day: free time is the availability window minus commitments and their buffers;
 * only [Availability.capacityPercent] of it gets planned. Essential tasks go first and may use the
 * reserve, optional ones go last and are the first to stay out, and opportunistic ones only take what is
 * left after those. Each task goes in the earliest slot where it fits whole, with a buffer after it.
 *
 * The order the user gave to some tasks ([Scored.rank]) wins over tiers and score.
 *
 * A hard deadline that falls on [day][plan] or has passed comes before all of that: those tasks are placed
 * first, nearest deadline first, in a slot that ends in time and beyond the capacity if needed. When no slot
 * ends in time the block is marked [ProposedBlock.late].
 */
object DayPlanner {
    fun plan(
        availability: Availability,
        fromMinute: Int,
        busy: List<IntRange>,
        candidates: List<Scored>,
        anchors: List<PlaceAnchor> = emptyList(),
        day: LocalDate? = null,
        route: DayRoute = DayRoute(),
    ): DayPlan {
        val buffer = availability.bufferMinutes
        val start = maxOf(availability.start.minuteOfDay(), fromMinute)
        val end = availability.end.minuteOfDay()
        val slots = freeSlots(start, end, busy.map { (it.first - buffer)..(it.last + buffer) })
        val free = slots.sumOf { it.last - it.first }
        val capacity = free * availability.capacityPercent / 100
        val limits = hardLimits(candidates, day)
        val ordered = inOrder(candidates, limits)
        val taken = busy.toMutableList()
        val blocks = mutableListOf<ProposedBlock>()
        val left = mutableListOf<Scored>()
        var used = 0
        ordered.forEach { scored ->
            val length = scored.candidate.plannedLength ?: availability.defaultTaskMinutes
            val essential = scored.candidate.tier == PlanTier.ESSENTIAL
            val limit = limits[scored.candidate.id]
            val placeId = scored.candidate.placeId
            val reachable = { at: Int -> route.fits(at, at + length, placeId, taken, fromMinute) }
            val near =
                spotNear(slots, scored.candidate.spots, anchors, length, buffer)
                    ?.takeIf { (limit == null || it.start + length <= limit) && reachable(it.start) }
            val spot = near ?: firstSpot(slots, length, limit, reachable)
            // Essential tasks and hard deadlines may use the reserve.
            val overCapacity = !essential && limit == null && used + length > capacity
            if (spot == null || overCapacity) {
                left += scored
                return@forEach
            }
            val late = limit != null && spot.start + length > limit
            blocks += ProposedBlock(scored, spot.start, spot.start + length, late)
            slots.take(spot, length, buffer)
            taken.add(spot.start..(spot.start + length))
            placeId?.let { route.add(RouteStop(spot.start, spot.start + length, it)) }
            used += length
        }
        return DayPlan(
            blocks.sortedBy {
                it.startMinute
            },
            left.sortedByDescending { it.score },
            free,
            capacity,
            availability.defaultTaskMinutes,
        )
    }

    /** By task, the minute of [day] its hard deadline gives it; only those whose deadline is that day or gone. */
    private fun hardLimits(candidates: List<Scored>, day: LocalDate?): Map<String, Int> =
        candidates
            .mapNotNull { scored ->
                val limit = day?.let { scored.candidate.deadline?.limitOn(it) }
                limit?.let { scored.candidate.id to it }
            }.toMap()

    /** Hard deadlines first, nearest first; then tiers and score, with tasks of one place together. */
    private fun inOrder(candidates: List<Scored>, limits: Map<String, Int>): List<Scored> {
        val (urgent, others) = candidates.partition { it.candidate.id in limits }
        // What the user arranged comes next, in their order.
        val (chosen, free) = others.partition { it.rank != null }
        val ranked =
            free.sortedWith(
                compareBy<Scored>(
                    { it.candidate.fillsLeftoverOnly },
                    { it.candidate.tier.ordinal },
                    { -it.score },
                    { it.candidate.title },
                    // The id last: the order rows are read in differs between devices (E-A9-4).
                    { it.candidate.id },
                ),
            )
        return urgent.sortedWith(compareBy({ limits[it.candidate.id] }, { -it.score }, { it.candidate.id })) +
            chosen.sortedBy { it.rank } + ranked.groupedByPlace()
    }

    /** The first spot that ends in time for [limit], else the first where the task fits at all. */
    private fun firstSpot(slots: List<IntRange>, length: Int, limit: Int?, reachable: (Int) -> Boolean): Spot? =
        limit?.let { slots.firstReachable(length, it, reachable) }
            ?: slots.firstReachable(length, Int.MAX_VALUE, reachable)

    /**
     * Tasks of the same place stay together, where the best of them is; those without a place keep their
     * own rank. Tiers are not mixed.
     */
    private fun List<Scored>.groupedByPlace(): List<Scored> =
        groupBy { it.candidate.fillsLeftoverOnly to it.candidate.tier }
            .values
            .flatMap { band ->
                band.groupBy { it.candidate.placeId ?: "task:${it.candidate.id}" }.values.flatten()
            }

    /** [start]..[end] minus the busy ranges, as a mutable list of free ranges. */
    internal fun freeSlots(start: Int, end: Int, busy: List<IntRange>): MutableList<IntRange> {
        val slots = mutableListOf<IntRange>()
        var cursor = start
        busy.sortedBy { it.first }.forEach { range ->
            if (range.first > cursor) slots += cursor..minOf(range.first, end)
            cursor = maxOf(cursor, range.last)
        }
        if (cursor < end) slots += cursor..end
        return slots.filterTo(mutableListOf()) { it.last > it.first }
    }
}

internal fun Int.toTime(): LocalTime =
    LocalTime(
        (this / MINUTES_PER_HOUR).coerceIn(0, HOURS_PER_DAY - 1),
        this % MINUTES_PER_HOUR,
    )

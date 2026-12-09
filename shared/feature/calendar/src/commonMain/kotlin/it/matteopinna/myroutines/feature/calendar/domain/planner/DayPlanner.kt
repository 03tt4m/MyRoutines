package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.time.HOURS_PER_DAY
import it.matteopinna.myroutines.core.time.MINUTES_PER_HOUR
import it.matteopinna.myroutines.core.time.minuteOfDay
import kotlinx.datetime.LocalTime

/**
 * Builds a realistic day: free time is the availability window minus commitments and their buffers;
 * only [Availability.capacityPercent] of it gets planned. Essential tasks go first and may use the
 * reserve, optional ones go last and are the first to stay out, and opportunistic ones only take what is
 * left after those. Each task goes in the earliest slot where it fits whole, with a buffer after it.
 */
object DayPlanner {
    fun plan(
        availability: Availability,
        fromMinute: Int,
        busy: List<IntRange>,
        candidates: List<Scored>,
        anchors: List<PlaceAnchor> = emptyList(),
    ): DayPlan {
        val buffer = availability.bufferMinutes
        val start = maxOf(availability.start.minuteOfDay(), fromMinute)
        val end = availability.end.minuteOfDay()
        val slots = freeSlots(start, end, busy.map { (it.first - buffer)..(it.last + buffer) })
        val free = slots.sumOf { it.last - it.first }
        val capacity = free * availability.capacityPercent / 100
        val ordered =
            candidates
                .sortedWith(
                    compareBy<Scored>(
                        { it.candidate.fillsLeftoverOnly },
                        { it.candidate.tier.ordinal },
                        { -it.score },
                        { it.candidate.title },
                    ),
                ).groupedByPlace()
        val blocks = mutableListOf<ProposedBlock>()
        val left = mutableListOf<Scored>()
        var used = 0
        ordered.forEach { scored ->
            val length = scored.candidate.plannedLength ?: availability.defaultTaskMinutes
            val essential = scored.candidate.tier == PlanTier.ESSENTIAL
            val before = slotBeforeSamePlace(slots, scored.candidate, anchors, length, buffer)
            val index = before ?: slots.indexOfFirst { it.last - it.first >= length }
            if (index < 0 || (!essential && used + length > capacity)) {
                left += scored
                return@forEach
            }
            val slot = slots[index]
            if (before != null) {
                // Right before the commitment of the same place, so the trip is made once, before both.
                blocks += ProposedBlock(scored, slot.last - length, slot.last)
                val rest = slot.last - length - buffer
                if (rest > slot.first) slots[index] = slot.first..rest else slots.removeAt(index)
            } else {
                blocks += ProposedBlock(scored, slot.first, slot.first + length)
                val rest = slot.first + length + buffer
                if (rest < slot.last) slots[index] = rest..slot.last else slots.removeAt(index)
            }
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

    /** The free slot that ends where a commitment at the task's own place begins, when the task fits in it. */
    private fun slotBeforeSamePlace(
        slots: List<IntRange>,
        candidate: Candidate,
        anchors: List<PlaceAnchor>,
        length: Int,
        buffer: Int,
    ): Int? {
        val place = candidate.placeTitle ?: return null
        val starts = anchors.filter { it.place.equals(place, ignoreCase = true) }.map { it.startMinute - buffer }
        return slots.indexOfFirst { it.last in starts && it.last - it.first >= length }.takeIf { it >= 0 }
    }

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

package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.database.Routine
import it.matteopinna.myroutines.database.Routine_step
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private const val DEFAULT_ROUTINE_MINUTES = 30

// Same bits as the routines module's Variant.
private val VARIANT_BITS = mapOf("SHORT" to 1L, "STANDARD" to 2L, "FULL" to 4L)

internal fun Routine.toRoutineItems(
    steps: List<Routine_step>,
    closedRuns: Set<Pair<String, String>>,
    from: LocalDate,
    to: LocalDate,
    zone: TimeZone,
    now: LocalTime,
): List<CalendarItem> {
    val schedule =
        RoutineSchedule.fromStorage(
            days,
            repeat_unit,
            repeat_interval,
            anchor_day,
            excluded_dates,
            schedule_history,
        )
    val trigger = RoutineTrigger.fromStorage(trigger_mode, trigger_conditions)
    // A routine that no longer repeats keeps its past days as history (they come from schedule.past).
    if (!schedule.isScheduled && schedule.past.isEmpty() && trigger.isEmpty) return emptyList()
    // Routines show from the day they were created, not on days before they existed.
    val created = Instant.fromEpochMilliseconds(created_at).toLocalDateTime(zone).date
    val minutes = plannedMinutes(steps)
    return generateSequence(maxOf(from, created)) { it.plus(1, DateTimeUnit.DAY) }
        .takeWhile { it <= to }
        .filter { day -> dueOn(schedule, trigger, day, now, closedRuns) }
        .map { day ->
            val minute = preferred_minute?.toInt()
            val start = if (minute == null) day.atTime(0, 0) else day.atTime(minute / 60, minute % 60)
            val end =
                if (minute == null) {
                    start
                } else {
                    start.toInstant(zone).plus(minutes.minutes).toLocalDateTime(zone)
                }
            CalendarItem(
                key = "routine-$id-$day",
                ref = ItemRef.Routine(id),
                type = ItemType.ROUTINE,
                title = title,
                start = start,
                end = end,
                allDay = minute == null,
                done = (id to day.toString()) in closedRuns,
                recurring = true,
            )
        }.toList()
}

/** Minutes of the default variant's steps; a routine without estimates gets a nominal slot. */
private fun Routine.plannedMinutes(steps: List<Routine_step>): Int {
    val variantBit = VARIANT_BITS[default_variant] ?: VARIANT_BITS.getValue("STANDARD")
    val total =
        steps
            .filter { it.is_phase == 0L && it.variants and variantBit != 0L }
            .sumOf { it.minutes ?: 0L }
            .toInt()
    return if (total > 0) total else DEFAULT_ROUTINE_MINUTES
}

/**
 * Whether a routine is due on [day]: its weekly/day schedule, or a trigger that fires (spec §4, ADR 0011).
 * A trigger is evaluated with the current time and the routines already closed that day; profile and energy
 * are day settings the Planner owns, so they are not considered here.
 */
private fun dueOn(
    schedule: RoutineSchedule,
    trigger: RoutineTrigger,
    day: LocalDate,
    now: LocalTime,
    closedRuns: Set<Pair<String, String>>,
): Boolean {
    if (schedule.isPlannedOn(day)) return true
    if (trigger.isEmpty) return false
    val completed =
        closedRuns.mapNotNullTo(mutableSetOf()) { (id, runDay) -> id.takeIf { runDay == day.toString() } }
    return trigger.matches(RuleContext(now = now, completed = completed))
}

package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.routine.RoutineTriggerContext
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Routine
import it.matteopinna.myroutines.database.Routine_step
import it.matteopinna.myroutines.database.SelectBetween
import it.matteopinna.myroutines.database.SelectDated
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.TaskTarget
import it.matteopinna.myroutines.feature.calendar.domain.TaskTargets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Reads tasks, routines and the Activity Ledger straight from the shared schema, so the calendar
 * does not depend on other feature modules (ADR 0002).
 */
internal class SqlCalendarFeed(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
    private val google: GoogleEventRepository,
    private val clock: Clock,
) : CalendarFeed,
    TaskTargets {
    override fun observe(from: LocalDate, to: LocalDate, zone: TimeZone): Flow<List<CalendarItem>> {
        val days = from.toString() to to.toString()
        val tasks =
            database.taskQueries
                .selectDated(
                    from = days.first,
                    to = days.second,
                ).asFlow()
                .mapToList(dispatchers.io)
        val routines =
            database.routineQueries
                .selectAll()
                .asFlow()
                .mapToList(dispatchers.io)
        val steps =
            database.routineStepQueries
                .selectAll()
                .asFlow()
                .mapToList(dispatchers.io)
        val runs =
            database.routineRunQueries
                .selectDays(
                    from = days.first,
                    to = days.second,
                ).asFlow()
                .mapToList(dispatchers.io)
        // Sessions that started the day before can still run into the range.
        val activity =
            database.activityEntryQueries
                .selectBetween(
                    from = from.atStartOfDayIn(zone).toEpochMilliseconds() - DAY_MS,
                    to = to.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds(),
                ).asFlow()
                .mapToList(dispatchers.io)
        val local =
            combine(tasks, routines, steps, runs, activity) { taskRows, routineRows, stepRows, runRows, entries ->
                val closedRuns =
                    runRows.filter { it.state in CLOSED_RUN_STATES }.mapTo(mutableSetOf()) {
                        it.routine_id to
                            it.day
                    }
                val now = clock.now().toLocalDateTime(zone).time
                buildList {
                    taskRows.forEach { addAll(it.toItems(from, to)) }
                    val stepsByRoutine = stepRows.groupBy { it.routine_id }
                    routineRows.forEach { routine ->
                        addAll(routine.toItems(stepsByRoutine[routine.id].orEmpty(), closedRuns, from, to, zone, now))
                    }
                    entries.forEach { add(it.toItem(zone)) }
                }
            }
        // Google Calendar events come from their own cache (ADR 0008).
        return combine(local, google.observeItems(from, to, zone)) { mine, external -> mine + external }
    }

    override fun observeOpen(): Flow<List<TaskTarget>> =
        database.taskQueries
            .selectOpenTitles()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { TaskTarget(it.id, it.title) } }

    private fun SelectDated.toItems(from: LocalDate, to: LocalDate): List<CalendarItem> {
        val due = due_date?.let(LocalDate::parse)
        val planned = planned_date?.let(LocalDate::parse)
        val done = state == "COMPLETED"
        return buildList {
            if (due != null && due in from..to) {
                add(taskItem("deadline", due, ItemType.DEADLINE, done, hardDeadline = hard_deadline != 0L))
            }
            if (planned != null && planned != due && planned in from..to) {
                add(taskItem("planned", planned, ItemType.PLANNED_TASK, done, hardDeadline = false))
            }
        }
    }

    private fun SelectDated.taskItem(
        prefix: String,
        day: LocalDate,
        type: ItemType,
        done: Boolean,
        hardDeadline: Boolean,
    ) = CalendarItem(
        key = "$prefix-$id",
        ref = ItemRef.Task(id),
        type = type,
        title = title,
        start = day.atTime(0, 0),
        end = day.atTime(0, 0),
        allDay = true,
        done = done,
        hardDeadline = hardDeadline,
    )

    private fun Routine.toItems(
        steps: List<Routine_step>,
        closedRuns: Set<Pair<String, String>>,
        from: LocalDate,
        to: LocalDate,
        zone: TimeZone,
        now: LocalTime,
    ): List<CalendarItem> {
        val schedule = RoutineSchedule.fromStorage(days, repeat_unit, repeat_interval, anchor_day, excluded_dates)
        val trigger = RoutineTrigger.fromStorage(trigger_mode, trigger_conditions)
        if (!schedule.isScheduled && trigger.isEmpty) return emptyList()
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

    private fun SelectBetween.toItem(zone: TimeZone) =
        CalendarItem(
            key = "activity-$id",
            ref = ItemRef.Activity(id),
            type = ItemType.ACTIVITY,
            title = title,
            start = Instant.fromEpochMilliseconds(started_at).toLocalDateTime(zone),
            end = Instant.fromEpochMilliseconds(ended_at).toLocalDateTime(zone),
            allDay = false,
            done = true,
        )

    private companion object {
        const val DAY_MS = 24 * 60 * 60 * 1000L
        const val DEFAULT_ROUTINE_MINUTES = 30
        val CLOSED_RUN_STATES = setOf("COMPLETED", "PARTIAL", "SKIPPED")

        // Same bits as the routines module's Variant.
        val VARIANT_BITS = mapOf("SHORT" to 1L, "STANDARD" to 2L, "FULL" to 4L)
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
        return trigger.matches(RoutineTriggerContext(now = now, completedRoutineIds = completed))
    }
}

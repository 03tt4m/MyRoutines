package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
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
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private const val QUICK_MINUTES = 5
private const val NORMAL_MINUTES = 15
private const val MINUTES_PER_HOUR = 60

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
                        addAll(
                            routine.toRoutineItems(
                                stepsByRoutine[routine.id].orEmpty(),
                                closedRuns,
                                from,
                                to,
                                zone,
                                now,
                            ),
                        )
                    }
                    entries.forEach { add(it.toItem(zone)) }
                }
            }
        // Google Calendar events come from their own cache (ADR 0008).
        val replaced =
            database.taskQueries
                .selectShownOrigins()
                .asFlow()
                .mapToList(dispatchers.io)
        return combine(local, google.observeItems(from, to, zone), replaced) { mine, external, origins ->
            val hidden = origins.toSet()
            mine + external.filterNot { it.projectReference?.encode() in hidden }
        }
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
            val minute = planned_minute?.toInt()
            // With a time it is shown even on its deadline day, which is only an all-day mark.
            val shown = minute != null || planned != due
            if (planned != null && planned in from..to && shown) {
                val item = taskItem("planned", planned, ItemType.PLANNED_TASK, done, hardDeadline = false)
                add(if (minute == null) item else item.fixedAt(planned, minute, fixedLength()))
            }
        }
    }

    /** The time a fixed task takes: its duration, or the usual one of its size (ADR 0046). */
    private fun SelectDated.fixedLength(): Int =
        duration_minutes?.toInt()?.takeIf { it > 0 } ?: if (size == "QUICK") QUICK_MINUTES else NORMAL_MINUTES

    private fun CalendarItem.fixedAt(day: LocalDate, minute: Int, length: Int): CalendarItem {
        val end = minute + length
        return copy(
            start = day.atTime(minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR),
            end =
                day
                    .plus(end / CalendarItem.MINUTES_PER_DAY, DateTimeUnit.DAY)
                    .atTime(end % CalendarItem.MINUTES_PER_DAY / MINUTES_PER_HOUR, end % MINUTES_PER_HOUR),
            allDay = false,
        )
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
        color = category_color.toInt(),
    )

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
        val CLOSED_RUN_STATES = setOf("COMPLETED", "PARTIAL", "SKIPPED")
    }
}

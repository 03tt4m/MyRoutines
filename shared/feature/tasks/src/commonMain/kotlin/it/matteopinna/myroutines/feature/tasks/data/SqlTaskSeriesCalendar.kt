package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.task.CalendarSeries
import it.matteopinna.myroutines.core.task.SeriesContent
import it.matteopinna.myroutines.core.task.SeriesDate
import it.matteopinna.myroutines.core.task.SeriesStretch
import it.matteopinna.myroutines.core.task.TaskSeriesCalendar
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import it.matteopinna.myroutines.database.Task as TaskRow

/** Reads the series as recurring events: what repeats, from when, and which occurrences differ. */
internal class SqlTaskSeriesCalendar(
    private val database: MyRoutinesDatabase,
) : TaskSeriesCalendar {
    override fun series(today: LocalDate): List<CalendarSeries> =
        database.taskRecurrenceQueries
            .selectActive()
            .executeAsList()
            .mapNotNull { read(it, today) }

    private fun read(row: Task_recurrence, today: LocalDate): CalendarSeries? {
        val stored = row.toRule()
        if (stored.anchor != RepeatAnchor.SCHEDULE || stored.condition != null) return null
        val all = database.taskQueries.selectOccurrences(row.id).executeAsList()
        val current =
            all.lastOrNull { it.occurrence_date.orEmpty() <= today.toString() && it.keepsPlannedDay() }
                ?: all.firstOrNull { it.keepsPlannedDay() }
        if (current == null || !current.keepsPlannedDay() || current.origin_event != null) return null
        val start = LocalDate.parse(row.start_date)
        val rule = stored.copy(until = lastDate(row, stored, all, start))
        return CalendarSeries(
            recurrenceId = row.id,
            rule = rule.toRfc(start),
            until = rule.until,
            stretches = stretches(rule, start, current, all, today),
            occurrences = all.mapNotNull { it.seriesDate(rule, start) },
        )
    }

    /** The end date and the number of times, as one last day. */
    private fun lastDate(row: Task_recurrence, rule: RecurrenceRule, all: List<TaskRow>, start: LocalDate): LocalDate? {
        val times = rule.maxCount ?: return rule.until
        var remaining = times - row.generated.toInt()
        var day = row.next_date?.let(LocalDate::parse)
        var last = all.mapNotNull { it.occurrence_date }.maxOrNull()?.let(LocalDate::parse)
        while (remaining > 0 && day != null) {
            last = day
            day = rule.nextAfter(day, start)
            remaining--
        }
        return listOfNotNull(rule.until, last).minOrNull()
    }

    /** What the series reads from today on: a later occurrence with other content starts a new stretch. */
    private fun stretches(
        rule: RecurrenceRule,
        start: LocalDate,
        current: TaskRow,
        all: List<TaskRow>,
        today: LocalDate,
    ): List<SeriesStretch> {
        val first = rule.nextAfter(today.minus(1, DateTimeUnit.DAY), start) ?: return emptyList()
        val found = mutableListOf(SeriesStretch(first, current.id, current.passedOn()))
        all
            .filter { it.occurrence_date.orEmpty() > today.toString() }
            .forEach { row ->
                val content = row.passedOn()
                val date = LocalDate.parse(row.occurrence_date!!)
                if (content != found.last().content && rule.has(date, start)) {
                    if (date <= found.last().start) found.removeAt(found.lastIndex)
                    found += SeriesStretch(maxOf(date, first), row.id, content)
                }
            }
        return found
    }

    private fun TaskRow.seriesDate(rule: RecurrenceRule, start: LocalDate): SeriesDate? {
        val date = occurrence_date?.let(LocalDate::parse) ?: return null
        val state = TaskState.fromStorage(state)
        val reason =
            database.taskStateChangeQueries
                .selectForTask(id)
                .executeAsList()
                .lastOrNull()
                ?.reason
        return SeriesDate(
            taskId = id,
            date = date,
            day = planned_date?.let(LocalDate::parse),
            content = content(),
            // A skipped occurrence is historical: keep its unticked event so it can be corrected later.
            removed =
                (
                    state == TaskState.CANCELLED &&
                        reason !in setOf(TaskRecurrences.REASON_MISSED, TaskRecurrences.REASON_SKIPPED)
                ) ||
                    state == TaskState.ARCHIVED,
            onRule = rule.has(date, start),
            done = state == TaskState.COMPLETED,
        )
    }

    private fun RecurrenceRule.has(date: LocalDate, start: LocalDate): Boolean =
        nextAfter(date.minus(1, DateTimeUnit.DAY), start) == date

    /** The content the occurrence passes on, which a change of only this one leaves as it was. */
    private fun TaskRow.passedOn(): SeriesContent? = (SeriesFields.decode(series_base)?.onto(this) ?: this).content()

    private fun TaskRow.content(): SeriesContent? {
        // A day without a time is a whole-day event; a task not planned on any day shows nothing.
        val minute = planned_minute
        if (minute == null && planned_date == null) return null
        return SeriesContent(
            title = title,
            notes = notes,
            minute = minute?.toInt() ?: 0,
            allDay = minute == null,
            durationMinutes = (estimate_minutes ?: estimate_min_minutes)?.toInt(),
            quick = size == QUICK,
            placeId = place_id,
            projectId = project_id,
            categoryId = category_id,
        )
    }

    private companion object {
        const val QUICK = "QUICK"
    }
}

package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import it.matteopinna.myroutines.database.Task as TaskRow

/** After every ISO date. */
internal const val END = "9999-12-31"

/** Changes to the days of a series: moving or removing more than one occurrence at once. */
internal class SeriesMoves(
    private val store: SeriesStore,
) {
    private val tasks = store.tasks

    /**
     * The day of [taskId] was changed from [plannedFrom] or [dueFrom], whichever the series keeps. Unless
     * [reach] is only this one, the others and the days still to come move the same way.
     */
    fun move(taskId: String, plannedFrom: LocalDate?, dueFrom: LocalDate?, requested: SeriesReach) {
        val row = tasks.selectById(taskId).executeAsOneOrNull() ?: return
        val series = store.activeSeries(row) ?: return
        // A series that has only its first occurrence has nothing else to leave in place: the start moves too.
        val reach = if (requested == SeriesReach.THIS && isJustStarted(series)) SeriesReach.ALL else requested
        if (reach == SeriesReach.THIS) return
        val planned = row.keepsPlannedDay()
        val from = (if (planned) plannedFrom else dueFrom) ?: return
        val to = (if (planned) row.planned_date else row.due_date)?.let(LocalDate::parse) ?: return
        val day = row.occurrence_date?.let(LocalDate::parse) ?: return
        if (from == to || day == to) return
        val rule = series.toRule()
        val sequential = sequentialIds(series)
        setDays(row, row.due_date, row.planned_date, to.toString())
        moveOthers(row, rule, day, day.daysUntil(to), reach)
        realign(series, rule.onWeekday(day, to), to, sequential)
    }

    private fun isJustStarted(series: Task_recurrence): Boolean =
        series.generated <= 1 && tasks.selectOccurrences(series.id).executeAsList().size == 1

    /** This one and those after it go, and the series ends the day before. */
    fun removeFollowing(taskId: String, today: LocalDate) {
        val row = tasks.selectById(taskId).executeAsOneOrNull() ?: return
        val series = store.activeSeries(row) ?: return
        val day = row.occurrence_date?.let(LocalDate::parse) ?: return
        val until = day.minus(1, DateTimeUnit.DAY).toString()
        drop(store.openOccurrences(series.id).filter { it.occurrence_date.orEmpty() > until }, today)
        save(series, series.start_date, series.days, series.next_date?.takeIf { it <= until }, until)
    }

    /** Every open one goes; the ones already closed stay as history. */
    fun removeOpen(recurrenceId: String, today: LocalDate) = drop(store.openOccurrences(recurrenceId), today)

    /**
     * Open occurrences of days still to come are deleted. Those of days gone by were not done: they stay in
     * the calendar as history, closed as skipped, so they do not come back among the tasks to do.
     */
    private fun drop(open: List<TaskRow>, today: LocalDate) {
        val (past, coming) = open.partition { it.occurrence_date?.let { day -> day < today.toString() } == true }
        store.skip(past, TaskRecurrences.REASON_SKIPPED)
        store.delete(coming, store.now())
    }

    fun setDays(row: TaskRow, due: String?, planned: String?, occurrence: String?) {
        tasks.setDays(
            dueDate = due,
            plannedDate = planned,
            occurrenceDate = occurrence,
            updatedAt = store.now(),
            id = row.id,
        )
        store.record(row.id)
    }

    fun save(series: Task_recurrence, start: String, days: Long, next: String?, until: String?) {
        store.series.moveSchedule(
            startDate = start,
            days = days,
            nextDate = next,
            untilDate = until,
            updatedAt = store.now(),
            id = series.id,
        )
        store.recordSeries(series.id)
    }

    private fun moveOthers(row: TaskRow, rule: RecurrenceRule, day: LocalDate, shift: Int, reach: SeriesReach) {
        val severalDays = rule.frequency == RepeatFrequency.WEEKLY && rule.days.size > 1
        val planned = row.keepsPlannedDay()
        val moved = { value: String? -> value?.let { LocalDate.parse(it).plus(shift, DateTimeUnit.DAY).toString() } }
        store
            .openOccurrences(row.recurrence_id!!)
            .filter { other ->
                val date = other.occurrence_date?.let(LocalDate::parse) ?: return@filter false
                val covered = reach == SeriesReach.ALL || date > day
                // With more weekdays only the one that was moved changes.
                other.id != row.id && covered && (!severalDays || date.dayOfWeek == day.dayOfWeek)
            }.forEach {
                setDays(
                    it,
                    if (planned) it.due_date else moved(it.due_date),
                    if (planned) moved(it.planned_date) else it.planned_date,
                    moved(it.occurrence_date),
                )
            }
    }

    private fun RecurrenceRule.onWeekday(from: LocalDate, to: LocalDate): RecurrenceRule =
        if (frequency == RepeatFrequency.WEEKLY && days.isNotEmpty()) {
            copy(days = days - from.dayOfWeek + to.dayOfWeek)
        } else {
            this
        }

    /** The occurrences the series reached one by one, not the ones made ahead of time. */
    private fun sequentialIds(series: Task_recurrence): Set<String> =
        tasks
            .selectOccurrences(series.id)
            .executeAsList()
            .filter { it.occurrence_date.orEmpty() < (series.next_date ?: END) }
            .mapTo(mutableSetOf()) { it.id }

    private fun realign(series: Task_recurrence, rule: RecurrenceRule, start: LocalDate, sequential: Set<String>) {
        val reached =
            tasks
                .selectOccurrences(series.id)
                .executeAsList()
                .filter { it.id in sequential }
                .mapNotNull { it.occurrence_date?.let(LocalDate::parse) }
                .maxOrNull()
        val next =
            if (rule.anchor == RepeatAnchor.SCHEDULE) {
                rule.nextAfter(maxOf(reached ?: start, start), start)?.toString()
            } else {
                series.next_date
            }
        save(series, start.toString(), rule.storedDays(), next, series.until_date)
    }
}

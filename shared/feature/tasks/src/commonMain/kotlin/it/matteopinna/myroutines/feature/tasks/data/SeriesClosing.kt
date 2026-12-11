package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.LocalDate
import it.matteopinna.myroutines.database.Task as TaskRow

/** What closing or reopening an occurrence does to the others of its series. */
internal class SeriesClosing(
    private val store: SeriesStore,
) {
    private val series = store.series
    private val tasks = store.tasks

    /**
     * Moves on a series counted from completion after an occurrence was closed on [closedOn].
     * Returns the series to generate from, or null when the task belongs to no active series.
     */
    fun close(task: TaskRow, closedOn: LocalDate): String? {
        val row = store.activeSeries(task) ?: return null
        if (RepeatAnchor.fromStorage(row.anchor) == RepeatAnchor.COMPLETION) rebase(row, closedOn)
        return row.id
    }

    private fun rebase(row: Task_recurrence, closedOn: LocalDate) {
        val rebaseHorizon = row.horizon_days > 0
        // A repetition made ahead of time is not the copy still to be done.
        val day = closedOn.toString()
        val waiting = store.openOccurrences(row.id).any { it.occurrence_date.orEmpty() <= day }
        if (!rebaseHorizon && waiting) return
        val untouched = if (rebaseHorizon) untouchedAfter(row.id, closedOn.toString()) else emptyList()
        val timestamp = store.now()
        store.delete(untouched, timestamp)
        val next = row.toRule().nextFromCompletion(closedOn)
        series.advance(
            nextDate = next?.toString(),
            generated = row.generated - untouched.size,
            updatedAt = timestamp,
            id = row.id,
        )
        store.recordSeries(row.id)
    }

    /**
     * An occurrence was reopened (often an undo): the occurrences created after it are taken back while
     * nobody touched them, so the series does not end up with two open copies.
     */
    fun reopen(task: TaskRow) {
        val row = store.activeSeries(task) ?: return
        val date = task.occurrence_date ?: return
        val schedule = RepeatAnchor.fromStorage(row.anchor) == RepeatAnchor.SCHEDULE
        // Occurrences created ahead by the horizon belong to the plan, not to this completion.
        if (schedule && row.horizon_days > 0) return
        val untouched = untouchedAfter(row.id, date)
        if (untouched.isEmpty()) return
        val now = store.now()
        store.delete(untouched, now)
        val earliest = untouched.minOf { it.occurrence_date.orEmpty() }
        val next = if (schedule) listOfNotNull(row.next_date, earliest).min() else null
        series.advance(nextDate = next, generated = row.generated - untouched.size, updatedAt = now, id = row.id)
        store.recordSeries(row.id)
    }

    /** Occurrences after [date] that nobody has touched since they were created. */
    private fun untouchedAfter(recurrenceId: String, date: String): List<TaskRow> =
        tasks
            .selectOccurrences(recurrenceId)
            .executeAsList()
            .filter { it.occurrence_date.orEmpty() > date && it.state == TaskState.TODO.name && it.version == 1L }
}

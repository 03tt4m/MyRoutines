package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** Closes the occurrences a series skips and removes the old completed ones it does not keep. */
internal class SeriesUpkeep(
    private val store: SeriesStore,
) {
    private val tasks = store.tasks

    /**
     * Open occurrences are closed as missed once a newer one is due, but yesterday's stays open all day: a task
     * for 23:45 can still be ticked at 00:02. Closed ones stay in the Calendar and can still be completed there.
     */
    fun skipMissed(recurrenceId: String, today: LocalDate) {
        val open = store.openOccurrences(recurrenceId).filter { it.occurrence_date != null }
        val latestDue =
            open.mapNotNull { it.occurrence_date?.let(LocalDate::parse) }.filter { it <= today }.maxOrNull() ?: return
        val yesterday = today.minus(1, DateTimeUnit.DAY)
        val missed =
            open.filter { row ->
                val day = LocalDate.parse(row.occurrence_date!!)
                day < latestDue && day < yesterday
            }
        store.skip(missed, TaskRecurrences.REASON_MISSED)
    }

    /**
     * Occurrences made with an hour but only a deadline day (before series with an hour were planned on each
     * day) become planned on that day, so they leave Tasks for Calendar.
     */
    fun plantTimedDays(recurrenceId: String) {
        val now = store.now()
        store
            .openOccurrences(recurrenceId)
            .filter { it.planned_minute != null && it.planned_date == null && it.original_due_date == null }
            .filter { it.occurrence_date != null && it.due_date == it.occurrence_date }
            .forEach {
                tasks.setDays(
                    dueDate = null,
                    plannedDate = it.occurrence_date,
                    occurrenceDate = it.occurrence_date,
                    updatedAt = now,
                    id = it.id,
                )
                store.record(it.id)
            }
    }

    /**
     * Completed occurrences older than the series keeps are removed. Open ones always stay, and so do the
     * skipped or missed ones: what was not done stays in the calendar as history.
     */
    fun purge(row: Task_recurrence) {
        val keep = row.keep_days ?: return
        val now = store.now()
        val limit = now - keep * MILLIS_PER_DAY
        val old =
            tasks
                .selectOccurrences(row.id)
                .executeAsList()
                .filter {
                    TaskState.fromStorage(it.state) == TaskState.COMPLETED &&
                        (it.completed_at ?: it.updated_at) < limit
                }
                // A skipped day still to be reached stays, or the series would make it again.
                .filter { it.occurrence_date.orEmpty() < (row.next_date ?: END) }
        store.delete(old, now)
    }

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}

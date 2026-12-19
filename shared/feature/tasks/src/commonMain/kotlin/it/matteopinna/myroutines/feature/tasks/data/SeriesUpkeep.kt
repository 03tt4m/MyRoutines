package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.LocalDate

/** Closes the occurrences a series skips and removes the old completed ones it does not keep. */
internal class SeriesUpkeep(
    private val store: SeriesStore,
) {
    private val tasks = store.tasks

    /**
     * Two tasks for the same repetition, made by two devices before the ids were shared: one stays, a completed one
     * if there is, and the others go to the trash. Every device keeps the same one.
     */
    fun removeDoubles(recurrenceId: String) {
        val extras =
            tasks
                .selectOccurrences(recurrenceId)
                .executeAsList()
                .filter { it.occurrence_date != null }
                .groupBy { listOf(it.occurrence_date, it.title, it.planned_minute, it.due_minute) }
                .values
                .flatMap { same ->
                    same
                        .sortedWith(compareBy({ TaskState.fromStorage(it.state) != TaskState.COMPLETED }, { it.id }))
                        .drop(1)
                }
        store.delete(extras, store.now())
    }

    /**
     * "Si salta": an occurrence not done by the end of its day is closed as missed, so no later plan proposes it.
     * It stays in the Calendar on its day and can still be ticked there afterwards. Its day is the latest of the
     * occurrence, the planned day and the deadline: one moved to a later day waits for that day (E-A9-3).
     */
    fun skipMissed(recurrenceId: String, today: LocalDate) {
        val day = today.toString()
        val missed =
            store.openOccurrences(recurrenceId).filter { row ->
                val last = listOfNotNull(row.occurrence_date, row.planned_date, row.due_date).maxOrNull()
                row.occurrence_date != null && last != null && last < day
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

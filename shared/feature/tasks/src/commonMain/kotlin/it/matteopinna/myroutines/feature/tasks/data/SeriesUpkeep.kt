package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.LocalDate

/** Closes the occurrences a series skips and removes the old ones it does not keep. */
internal class SeriesUpkeep(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val store: SeriesStore,
) {
    private val tasks = store.tasks

    /** Open occurrences before today are closed as missed once a newer one is due. */
    fun skipMissed(recurrenceId: String, today: LocalDate) {
        val open = store.openOccurrences(recurrenceId).filter { it.occurrence_date != null }
        val latestDue =
            open.mapNotNull { it.occurrence_date?.let(LocalDate::parse) }.filter { it <= today }.maxOrNull() ?: return
        val now = store.now()
        open
            .filter { LocalDate.parse(it.occurrence_date!!) < latestDue }
            .forEach {
                tasks.updateState(state = TaskState.CANCELLED.name, completedAt = null, updatedAt = now, id = it.id)
                database.taskStateChangeQueries.insert(
                    it.id,
                    it.state,
                    TaskState.CANCELLED.name,
                    now,
                    outbox.deviceId(),
                    TaskRecurrences.REASON_MISSED,
                )
                store.record(it.id)
            }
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

    /** Closed occurrences older than the series keeps are removed; open ones always stay. */
    fun purge(row: Task_recurrence) {
        val keep = row.keep_days ?: return
        val now = store.now()
        val limit = now - keep * MILLIS_PER_DAY
        val old =
            tasks
                .selectOccurrences(row.id)
                .executeAsList()
                .filter { !TaskState.fromStorage(it.state).isOpen && (it.completed_at ?: it.updated_at) < limit }
                // A skipped day still to be reached stays, or the series would make it again.
                .filter { it.occurrence_date.orEmpty() < (row.next_date ?: END) }
        store.delete(old, now)
    }

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}

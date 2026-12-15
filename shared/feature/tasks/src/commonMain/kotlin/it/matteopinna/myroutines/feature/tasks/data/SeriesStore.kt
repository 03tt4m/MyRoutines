package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.Task_recurrence
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import it.matteopinna.myroutines.database.Task as TaskRow

/** The rows of tasks and series that the recurrence collaborators share, with their sync records. */
internal class SeriesStore(
    database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val clock: Clock,
) {
    val series = database.taskRecurrenceQueries
    val tasks = database.taskQueries
    private val changes = database.taskStateChangeQueries

    fun now(): Long = clock.now().toEpochMilliseconds()

    fun activeSeries(task: TaskRow): Task_recurrence? =
        task.recurrence_id
            ?.let { series.selectById(it).executeAsOneOrNull() }
            ?.takeIf { it.deleted_at == null && it.ended_at == null }

    fun openOccurrences(recurrenceId: String): List<TaskRow> =
        tasks.selectOccurrences(recurrenceId).executeAsList().filter { TaskState.fromStorage(it.state).isOpen }

    /** The latest day of the series, not counting what was made ahead of time past [upTo]. */
    fun latestDate(recurrenceId: String, upTo: LocalDate): LocalDate? =
        tasks
            .selectOccurrences(recurrenceId)
            .executeAsList()
            .mapNotNull { it.occurrence_date?.let(LocalDate::parse) }
            .filter { it <= upTo }
            .maxOrNull()

    /**
     * The occurrence the next ones are copied from: the latest one before [day], so that a repetition made ahead
     * of time and then changed does not pass its changes on.
     */
    fun template(recurrenceId: String, day: String?): TaskRow? {
        val all = tasks.selectOccurrences(recurrenceId).executeAsList()
        return all.lastOrNull { day != null && it.occurrence_date.orEmpty() < day } ?: all.lastOrNull()
    }

    /**
     * Closes occurrences that were not done, with the [reason] in their history. They are not deleted: the
     * calendar keeps showing them on their day, not done.
     */
    fun skip(occurrences: List<TaskRow>, reason: String) {
        val at = now()
        occurrences.forEach {
            tasks.updateState(state = TaskState.CANCELLED.name, completedAt = null, updatedAt = at, id = it.id)
            changes.insert(it.id, it.state, TaskState.CANCELLED.name, at, outbox.deviceId(), reason)
            record(it.id)
        }
    }

    /** Soft deletes occurrences and queues them for sync. */
    fun delete(occurrences: List<TaskRow>, at: Long) {
        occurrences.forEach {
            tasks.setDeleted(deletedAt = at, updatedAt = at, id = it.id)
            record(it.id)
        }
    }

    fun record(taskId: String) {
        val row = tasks.selectById(taskId).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.TASK,
            taskId,
            row.version,
            operation,
            SyncPayloads.task(row),
            TaskSync.PAYLOAD_VERSION,
        )
    }

    fun recordSeries(id: String) {
        val row = series.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.TASK_RECURRENCE,
            id,
            row.version,
            operation,
            SyncPayloads.recurrence(row),
            SyncPayloads.VERSION,
        )
    }
}

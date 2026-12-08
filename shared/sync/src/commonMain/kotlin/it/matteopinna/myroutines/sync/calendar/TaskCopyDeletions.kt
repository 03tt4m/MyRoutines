package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.calendar.recordGoogleCopy
import it.matteopinna.myroutines.database.task.TaskSync
import kotlinx.serialization.json.JsonObject
import kotlin.time.Clock

/**
 * Deleting on Google the copy of a task takes the task off the plan: no day and no time, not deleted (ADR 0046).
 * Only the copying device acts: it is the one that removes copies itself, so its links are up to date.
 */
internal class TaskCopyDeletions(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val presence: CopyPresence,
    private val clock: Clock,
) {
    private val tasks = TaskSync(database, outbox, clock)

    /** Reads the raw events of an incremental download of [calendarId]. */
    suspend fun apply(calendarId: String, events: List<JsonObject>) {
        val gone = events.filter { it.string("status") == "cancelled" }.mapNotNull { it.string("id") }.toSet()
        if (gone.isEmpty() || !presence.isCopier(clock.now().toEpochMilliseconds())) return
        database.transaction {
            database.googleCopyQueries
                .selectLiveCopies()
                .executeAsList()
                .filter { it.id.startsWith(TASK_COPY_PREFIX) && it.calendar_id == calendarId }
                .forEach { copy ->
                    val taskId = copy.id.removePrefix(TASK_COPY_PREFIX)
                    if (EventCopies.googleId(taskId) !in gone) return@forEach
                    database.googleCopyQueries.markCopyDeleted(clock.now().toEpochMilliseconds(), copy.id)
                    outbox.recordGoogleCopy(database.googleCopyQueries.selectCopy(copy.id).executeAsOne())
                    if (database.taskQueries.selectById(taskId).executeAsOneOrNull() != null) {
                        tasks.setPlannedDate(taskId, null)
                    }
                }
        }
    }
}

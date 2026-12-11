package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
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
        if (gone.isEmpty()) return
        val copier = presence.isCopier(clock.now().toEpochMilliseconds())
        database.transaction {
            database.googleCopyQueries
                .selectLiveCopies()
                .executeAsList()
                .filter { it.id.startsWith(TASK_COPY_PREFIX) && it.calendar_id == calendarId }
                // Its own event was removed by the app, when the series took its place.
                .filterNot { it.content_hash.startsWith(SERIES_MARK) }
                .forEach { copy ->
                    val taskId = copy.id.removePrefix(TASK_COPY_PREFIX)
                    val task = database.taskQueries.selectById(taskId).executeAsOneOrNull()
                    // A converted commitment is removed by the user only: any device may take note.
                    val origin = task?.origin_event?.let(ProjectCalendarEventReference::decode)?.eventId
                    val eventId = origin ?: EventCopies.googleId(taskId).takeIf { copier }
                    if (eventId !in gone) return@forEach
                    database.googleCopyQueries.markCopyDeleted(clock.now().toEpochMilliseconds(), copy.id)
                    outbox.recordGoogleCopy(database.googleCopyQueries.selectCopy(copy.id).executeAsOne())
                    if (origin != null) {
                        database.taskQueries.setOrigin(null, clock.now().toEpochMilliseconds(), taskId)
                    }
                    if (task != null) tasks.setPlannedDate(taskId, null)
                }
        }
    }
}

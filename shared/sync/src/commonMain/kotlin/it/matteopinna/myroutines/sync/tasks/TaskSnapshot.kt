package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Task
import it.matteopinna.myroutines.sync.calendar.TASK_COPY_PREFIX
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The fields the app and Google Tasks share (ADR 0016). */
@Serializable
internal data class TaskSnapshot(
    val title: String = "",
    val notes: String = "",
    val due: String? = null,
    val completed: Boolean = false,
)

private val closedStates = setOf("COMPLETED", "CANCELLED", "ARCHIVED")

internal fun Task.isClosed(): Boolean = state in closedStates

/**
 * A task with a fixed day and time has its place on Calendar once its copy is there (ADR 0046): without a copy
 * (copy off, or excluded by a rule) it stays on Tasks with its day. [TaskPlacement] adds the day it was due.
 */
internal fun Task.hasCalendarCopy(database: MyRoutinesDatabase): Boolean {
    if (planned_date == null || planned_minute == null) return false
    // A converted commitment is on Calendar already: its event is the one it came from.
    if (origin_event != null) return true
    val copy = database.googleCopyQueries.selectCopy(TASK_COPY_PREFIX + id).executeAsOneOrNull()
    return copy != null && copy.deleted_at == null
}

/** The shared fields as Google can hold them. */
internal fun Task.snapshot(): TaskSnapshot =
    TaskSnapshot(title.take(TITLE_LIMIT), notes.take(NOTES_LIMIT), planned_date ?: due_date, isClosed())

private val snapshotJson = Json { ignoreUnknownKeys = true }

internal fun TaskSnapshot.encode(): String = snapshotJson.encodeToString(TaskSnapshot.serializer(), this)

/** Null when unreadable. */
internal fun decodeSnapshot(text: String): TaskSnapshot? =
    runCatching { snapshotJson.decodeFromString(TaskSnapshot.serializer(), text) }.getOrNull()

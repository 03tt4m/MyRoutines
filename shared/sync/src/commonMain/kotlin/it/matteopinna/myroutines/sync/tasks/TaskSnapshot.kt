package it.matteopinna.myroutines.sync.tasks

import it.matteopinna.myroutines.database.Task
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

/** An estimate, fixed or as a range, makes the task a block of time: it does not belong on Google Tasks. */
internal fun Task.hasDuration(): Boolean =
    estimate_minutes != null || estimate_min_minutes != null || estimate_max_minutes != null

/** The shared fields as Google can hold them. */
internal fun Task.snapshot(): TaskSnapshot =
    TaskSnapshot(title.take(TITLE_LIMIT), notes.take(NOTES_LIMIT), due_date, isClosed())

private val snapshotJson = Json { ignoreUnknownKeys = true }

internal fun TaskSnapshot.encode(): String = snapshotJson.encodeToString(TaskSnapshot.serializer(), this)

/** Null when unreadable. */
internal fun decodeSnapshot(text: String): TaskSnapshot? =
    runCatching { snapshotJson.decodeFromString(TaskSnapshot.serializer(), text) }.getOrNull()

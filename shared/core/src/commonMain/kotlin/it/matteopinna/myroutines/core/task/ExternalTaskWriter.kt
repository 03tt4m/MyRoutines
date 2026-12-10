package it.matteopinna.myroutines.core.task

import it.matteopinna.myroutines.core.error.Outcome

/** A task that arrived from outside, to be created with an id the sender computed. */
data class ImportedTask(
    val id: String,
    val parentId: String?,
    val title: String,
    val notes: String,
    /** ISO day, or null. */
    val dueDate: String?,
    val projectId: String? = null,
    val categoryId: String? = null,
    /** Priority level, 0 when none. */
    val priority: Int = 0,
    /** ISO day and minutes after midnight the task is fixed at (ADR 0046). */
    val plannedDate: String? = null,
    val plannedMinute: Int? = null,
    val durationMinutes: Int? = null,
    /** QUICK, NORMAL or TIMED when the sender chose it; otherwise the duration decides. */
    val size: String? = null,
    /** The Google commitment the task replaces. */
    val originEvent: String? = null,
    /** What the commitment looked like at conversion, so a later change made on Google can be told apart. */
    val originCopy: OriginCopy? = null,
    /** The user still has to look at it: it stays in "Da sistemare" until edited. */
    val needsReview: Boolean = false,
)

/** The link kept for a converted commitment: its calendar, a fingerprint of its content and whether guests agreed. */
data class OriginCopy(
    val calendarId: String,
    val fingerprint: String,
    val guestsConfirmed: Boolean,
)

/** What changed outside; null fields stay as they are. */
data class ExternalTaskChange(
    val title: String? = null,
    val notes: String? = null,
    val dueChanged: Boolean = false,
    val dueDate: String? = null,
    val completed: Boolean? = null,
) {
    val touchesFields: Boolean get() = title != null || notes != null || dueChanged

    val isEmpty: Boolean get() = !touchesFields && completed == null
}

/**
 * Task changes coming from an external service (Google Tasks, ADR 0016), applied with the app's own rules:
 * history, repeating series and sync. Implemented by `feature/tasks`, used by `shared/sync` (ADR 0002).
 */
interface ExternalTaskWriter {
    /** Creates the task; nothing happens if one with that id already exists. */
    suspend fun create(task: ImportedTask): Outcome<Unit>

    suspend fun change(id: String, change: ExternalTaskChange): Outcome<Unit>

    /** Moves the task and its subtasks to the Trash (ADR 0014). */
    suspend fun trash(id: String): Outcome<Unit>
}

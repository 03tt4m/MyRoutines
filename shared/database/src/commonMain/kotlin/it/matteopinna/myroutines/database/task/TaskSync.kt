package it.matteopinna.myroutines.database.task

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.Task
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock

/**
 * The task's sync payload, shared by every area that changes tasks: the tasks module and the Planner,
 * which moves planned days (ADR 0002, like the Activity Ledger). Call it inside the change's transaction.
 */
class TaskSync(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val clock: Clock,
) {
    fun record(id: String) {
        val row = database.taskQueries.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(ENTITY, id, row.version, operation, payload(row), PAYLOAD_VERSION)
    }

    /** Sets or clears the day a task is planned for. */
    fun setPlannedDate(id: String, day: String?) {
        database.taskQueries.setPlannedDate(plannedDate = day, updatedAt = clock.now().toEpochMilliseconds(), id = id)
        record(id)
    }

    /** Moves a task to [day]: planned for it and, unless the deadline is hard, due on it. The first deadline stays. */
    fun reschedule(id: String, day: String) {
        val row = database.taskQueries.selectById(id).executeAsOne()
        database.taskQueries.reschedule(
            dueDate = if (row.hard_deadline != 0L) row.due_date else row.due_date?.let { day },
            plannedDate = day,
            updatedAt = clock.now().toEpochMilliseconds(),
            id = id,
        )
        record(id)
    }

    /** The day and time the user chose (ADR 0046). */
    fun setShape(id: String, size: String, minutes: Int?) {
        database.taskQueries.setShape(
            size = size,
            minutes = minutes?.toLong(),
            updatedAt = clock.now().toEpochMilliseconds(),
            id = id,
        )
        record(id)
    }

    fun rename(id: String, title: String) {
        database.taskQueries.rename(title = title, updatedAt = clock.now().toEpochMilliseconds(), id = id)
        record(id)
    }

    fun setPlace(id: String, placeId: String?) {
        database.taskQueries.setPlace(placeId = placeId, updatedAt = clock.now().toEpochMilliseconds(), id = id)
        record(id)
    }

    fun planAt(id: String, day: String, minute: Int?) {
        database.taskQueries.planAt(
            plannedDate = day,
            plannedMinute = minute?.toLong(),
            updatedAt = clock.now().toEpochMilliseconds(),
            id = id,
        )
        record(id)
    }

    /** Closes or reopens a task from outside its pages, keeping the change in its history; returns the state it had. */
    fun setState(id: String, state: String, reason: String): String {
        val row = database.taskQueries.selectById(id).executeAsOne()
        val at = clock.now().toEpochMilliseconds()
        database.taskQueries.updateState(state = state, completedAt = null, updatedAt = at, id = id)
        database.taskStateChangeQueries.insert(id, row.state, state, at, outbox.deviceId(), reason)
        record(id)
        return row.state
    }

    companion object {
        const val ENTITY = "task"

        /**
         * 3: tier added. 4: recurrenceId, occurrenceDate, originalDueDate; series and dependencies added.
         * 5: context and energy. 6: milestoneId. 7: unchanged task, new project and template payloads.
         * 8: startDate, preferredDate, estimate range, opportunistic and difficulty (ADR 0019).
         * 9: earliestDate and the time left written by hand (ADR 0022).
         * 10: templateId (ADR 0037).
         * 11: completionRule (ADR 0043).
         * 12: size, plannedMinute, dueMinute and originEvent (ADR 0046).
         * 13: canAnticipate.
         * 14: seriesBase.
         * 15: needsReview (ADR 0016).
         */
        const val PAYLOAD_VERSION = 15L

        private val json =
            Json {
                encodeDefaults = true
                ignoreUnknownKeys = true
            }

        fun payload(row: Task): String =
            json.encodeToString(
                TaskPayload(
                    id = row.id,
                    parentId = row.parent_id,
                    title = row.title,
                    notes = row.notes,
                    state = row.state,
                    priority = row.priority,
                    asap = row.asap != 0L,
                    dueDate = row.due_date,
                    hardDeadline = row.hard_deadline != 0L,
                    plannedDate = row.planned_date,
                    estimateMinutes = row.estimate_minutes,
                    position = row.position,
                    sourceInboxId = row.source_inbox_id,
                    createdAt = row.created_at,
                    updatedAt = row.updated_at,
                    completedAt = row.completed_at,
                    deletedAt = row.deleted_at,
                    version = row.version,
                    projectId = row.project_id,
                    categoryId = row.category_id,
                    tier = row.tier,
                    recurrenceId = row.recurrence_id,
                    occurrenceDate = row.occurrence_date,
                    originalDueDate = row.original_due_date,
                    context = row.context,
                    energy = row.energy,
                    milestoneId = row.milestone_id,
                    startDate = row.start_date,
                    preferredDate = row.preferred_date,
                    estimateMinMinutes = row.estimate_min_minutes,
                    estimateMaxMinutes = row.estimate_max_minutes,
                    opportunistic = row.opportunistic != 0L,
                    difficulty = row.difficulty,
                    earliestDate = row.earliest_date,
                    remainingMinutes = row.remaining_minutes,
                    remainingBaselineMinutes = row.remaining_baseline_minutes,
                    templateId = row.template_id,
                    completionRule = row.completion_rule,
                    size = row.size,
                    plannedMinute = row.planned_minute,
                    dueMinute = row.due_minute,
                    originEvent = row.origin_event,
                    canAnticipate = row.can_anticipate != 0L,
                    seriesBase = row.series_base,
                    needsReview = row.needs_review != 0L,
                ),
            )
    }
}

@Serializable
internal data class TaskPayload(
    val id: String,
    val parentId: String?,
    val title: String,
    val notes: String,
    val state: String,
    val priority: Long,
    val asap: Boolean,
    val dueDate: String?,
    val hardDeadline: Boolean,
    val plannedDate: String?,
    val estimateMinutes: Long?,
    val position: Long,
    val sourceInboxId: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long?,
    val deletedAt: Long?,
    val version: Long,
    val projectId: String?,
    val categoryId: String?,
    val tier: String,
    val recurrenceId: String? = null,
    val occurrenceDate: String? = null,
    val originalDueDate: String? = null,
    val context: String? = null,
    val energy: String? = null,
    val milestoneId: String? = null,
    val startDate: String? = null,
    val preferredDate: String? = null,
    val estimateMinMinutes: Long? = null,
    val estimateMaxMinutes: Long? = null,
    val opportunistic: Boolean = false,
    val difficulty: Long? = null,
    val earliestDate: String? = null,
    val remainingMinutes: Long? = null,
    val remainingBaselineMinutes: Long? = null,
    val templateId: String? = null,
    val completionRule: String = "",
    val size: String = "NORMAL",
    val plannedMinute: Long? = null,
    val dueMinute: Long? = null,
    val originEvent: String? = null,
    val canAnticipate: Boolean = false,
    val seriesBase: String = "",
    val needsReview: Boolean = false,
)

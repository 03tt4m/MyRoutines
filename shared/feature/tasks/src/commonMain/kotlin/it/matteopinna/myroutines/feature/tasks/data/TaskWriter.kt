package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.task.ExternalTaskChange
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.database.toLong
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import it.matteopinna.myroutines.database.Task as TaskRow

/** Writes task rows and queues them for sync. Every method runs inside the caller's transaction. */
internal class TaskWriter(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    private val tasks = database.taskQueries
    private val history = database.taskStateChangeQueries

    /** Creates a task inside the caller's transaction; templates build on it. */
    fun insert(
        details: TaskDetails,
        parentId: String?,
        sourceInboxId: String?,
        fixedId: String? = null,
    ): String {
        val id = fixedId ?: ids.newId()
        val now = now()
        tasks.insert(
            id = id,
            parent_id = parentId,
            title = details.title.trim(),
            notes = details.notes,
            state = TaskState.TODO.name,
            priority = details.priority.level.toLong(),
            asap = details.asap.toLong(),
            due_date = details.dueDate?.toString(),
            hard_deadline = details.hardDeadline.toLong(),
            planned_date = details.plannedDate?.toString(),
            estimate_minutes = details.estimateMinutes?.toLong(),
            position = tasks.maxPosition(parentId).executeAsOne() + 1,
            source_inbox_id = sourceInboxId,
            created_at = now,
            updated_at = now,
            project_id = details.projectId,
            category_id = details.categoryId,
            tier = details.tier.name,
            place_id = livePlace(details.placeId),
            next_place_id = livePlace(details.nextPlaceId),
        )
        if (details.context != null || details.energy != null) {
            tasks.setContextEnergy(context = details.context?.name, energy = details.energy?.name, id = id)
        }
        milestoneOf(details)?.let { tasks.setMilestone(milestoneId = it, id = id) }
        tasks.setSchedule(
            startDate = details.startDate?.toString(),
            preferredDate = details.preferredDate?.toString(),
            estimateMin = details.estimateMinMinutes?.toLong(),
            estimateMax = details.estimateMaxMinutes?.toLong(),
            opportunistic = details.opportunistic.toLong(),
            difficulty = details.difficulty?.toLong(),
            earliestDate = details.earliestDate?.toString(),
            remainingMinutes = details.remainingMinutes?.toLong(),
            remainingBaseline = details.remainingMinutes?.let { 0L },
            id = id,
        )
        tasks.setKind(
            size = details.keptSize.name,
            plannedMinute = details.plannedMinute?.takeIf { details.plannedDate != null }?.toLong(),
            dueMinute = details.dueMinute?.takeIf { details.dueDate != null }?.toLong(),
            id = id,
        )
        history.insert(id, null, TaskState.TODO.name, now, outbox.deviceId(), null)
        record(id)
        return id
    }

    fun update(current: TaskRow, details: TaskDetails) {
        tasks.updateDetails(
            title = details.title.trim(),
            notes = details.notes,
            priority = details.priority.level.toLong(),
            asap = details.asap.toLong(),
            dueDate = details.dueDate?.toString(),
            hardDeadline = details.hardDeadline.toLong(),
            plannedDate = details.plannedDate?.toString(),
            estimateMinutes = details.estimateMinutes?.toLong(),
            projectId = details.projectId,
            categoryId = details.categoryId,
            tier = details.tier.name,
            originalDueDate = originalDueAfter(current, details.dueDate),
            context = details.context?.name,
            energy = details.energy?.name,
            milestoneId = milestoneOf(details),
            placeId = livePlace(details.placeId),
            nextPlaceId = livePlace(details.nextPlaceId),
            startDate = details.startDate?.toString(),
            preferredDate = details.preferredDate?.toString(),
            estimateMin = details.estimateMinMinutes?.toLong(),
            estimateMax = details.estimateMaxMinutes?.toLong(),
            opportunistic = details.opportunistic.toLong(),
            difficulty = details.difficulty?.toLong(),
            earliestDate = details.earliestDate?.toString(),
            remainingMinutes = details.remainingMinutes?.toLong(),
            remainingBaseline = remainingBaseline(current, details.remainingMinutes),
            size = details.keptSize.name,
            plannedMinute = details.plannedMinute?.takeIf { details.plannedDate != null }?.toLong(),
            dueMinute = details.dueMinute?.takeIf { details.dueDate != null }?.toLong(),
            updatedAt = now(),
            id = current.id,
        )
        record(current.id)
    }

    /** Writes the fields changed outside the app (ADR 0016), keeping the rest of the task. */
    fun applyExternal(current: TaskRow, change: ExternalTaskChange) {
        // The date Google shows is the planned day when there is one, otherwise the deadline (ADR 0046).
        val movesPlan = change.dueChanged && current.planned_date != null
        if (movesPlan) tasks.setPlannedDate(plannedDate = change.dueDate, updatedAt = now(), id = current.id)
        val due = if (change.dueChanged && !movesPlan) change.dueDate else current.due_date
        tasks.applyExternal(
            title = change.title?.trim()?.ifEmpty { null } ?: current.title,
            notes = change.notes ?: current.notes,
            dueDate = due,
            originalDueDate = originalDueAfter(current, due?.let(LocalDate::parse)),
            updatedAt = now(),
            id = current.id,
        )
        record(current.id)
    }

    /** Marks the inbox capture as turned into the task [taskId]. */
    fun markConverted(inboxItemId: String, taskId: String) {
        val inbox = database.inboxItemQueries
        inbox.markProcessed(
            processedAt = now(),
            convertedType = SyncPayloads.TASK,
            convertedId = taskId,
            id = inboxItemId,
        )
        val row = inbox.selectById(inboxItemId).executeAsOne()
        outbox.record(
            SyncPayloads.INBOX_ITEM,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            SyncPayloads.inboxItem(row),
            SyncPayloads.VERSION,
        )
    }

    /** A new time left counts from the ledger time of now; an untouched one keeps its starting point (ADR 0022). */
    private fun remainingBaseline(current: TaskRow, written: Int?): Long? =
        when {
            written == null -> null
            written.toLong() == current.remaining_minutes -> current.remaining_baseline_minutes
            else -> minutesOf(tasks.selectTrackedTimeOf(current.id).executeAsOne()).toLong()
        }

    /** [id] if that place still exists: an editor draft may hold one deleted meanwhile. */
    private fun livePlace(id: String?): String? =
        id?.takeIf {
            database.placeQueries
                .selectById(it)
                .executeAsOneOrNull()
                ?.let { row -> row.deleted_at == null } ==
                true
        }

    /** The milestone of [details] if it belongs to its project and still exists; otherwise none. */
    private fun milestoneOf(details: TaskDetails): String? {
        val id = details.milestoneId ?: return null
        val milestone = database.projectMilestoneQueries.selectById(id).executeAsOneOrNull() ?: return null
        return id.takeIf { milestone.deleted_at == null && milestone.project_id == details.projectId }
    }

    fun record(id: String) {
        val row = tasks.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(SyncPayloads.TASK, id, row.version, operation, SyncPayloads.task(row), TaskSync.PAYLOAD_VERSION)
    }

    /** Moving a deadline that has already passed keeps the first one (spec §3 Overdue). */
    private fun originalDueAfter(current: TaskRow, newDue: LocalDate?): String? {
        val oldDue = current.due_date ?: return current.original_due_date
        val moved = newDue?.toString() != oldDue && LocalDate.parse(oldDue) < clock.today(zones.current())
        return current.original_due_date ?: oldDue.takeIf { moved }
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}

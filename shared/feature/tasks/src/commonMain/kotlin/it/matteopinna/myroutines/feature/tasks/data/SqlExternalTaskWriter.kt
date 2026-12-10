package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.task.ExternalTaskChange
import it.matteopinna.myroutines.core.task.ExternalTaskWriter
import it.matteopinna.myroutines.core.task.ImportedTask
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.calendar.recordGoogleCopy
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskSize
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** Applies changes from Google Tasks (ADR 0016) with the same rules as the app's own screens. */
internal class SqlExternalTaskWriter(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    ids: IdGenerator,
    private val clock: Clock,
    zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
    private val repository: SqlTaskRepository,
) : ExternalTaskWriter {
    private val tasks = database.taskQueries
    private val writer = TaskWriter(database, outbox, ids, clock, zones)

    override suspend fun create(task: ImportedTask): Outcome<Unit> =
        database.write(dispatchers) {
            if (tasks.selectById(task.id).executeAsOneOrNull() != null) return@write
            val details =
                TaskDetails(
                    title = task.title,
                    notes = task.notes,
                    priority = Priority.entries.firstOrNull { it.level == task.priority } ?: Priority.NONE,
                    dueDate = task.dueDate?.let(LocalDate::parse),
                    projectId = task.projectId,
                    categoryId = task.categoryId,
                    plannedDate = task.plannedDate?.let(LocalDate::parse),
                    plannedMinute = task.plannedMinute,
                    estimateMinutes = task.durationMinutes?.takeIf { it >= TaskSize.TIMED_FROM_MINUTES },
                    size = TaskSize.fromStorage(task.size),
                )
            writer.insert(details, topLevelParent(task.parentId), sourceInboxId = null, fixedId = task.id)
            if (task.needsReview) {
                tasks.markForReview(updatedAt = clock.now().toEpochMilliseconds(), id = task.id)
                writer.record(task.id)
            }
            task.originEvent?.let {
                tasks.setOrigin(originEvent = it, updatedAt = clock.now().toEpochMilliseconds(), id = task.id)
                writer.record(task.id)
            }
            task.originCopy?.let { copy ->
                val now = clock.now().toEpochMilliseconds()
                val key = TASK_COPY_PREFIX + task.id
                val mark = if (copy.guestsConfirmed) GUESTS_CONFIRMED else ""
                database.googleCopyQueries.upsertCopy(key, copy.calendarId, mark + copy.fingerprint, now)
                database.googleCopyQueries
                    .selectCopy(key)
                    .executeAsOneOrNull()
                    ?.let(outbox::recordGoogleCopy)
            }
        }

    override suspend fun change(id: String, change: ExternalTaskChange): Outcome<Unit> {
        if (change.touchesFields) {
            val written =
                database.write(dispatchers) {
                    val current = tasks.selectById(id).executeAsOneOrNull() ?: return@write
                    writer.applyExternal(current, change)
                }
            if (written is Outcome.Failure) return written
        }
        val completed = change.completed ?: return Outcome.Success(Unit)
        val row = tasks.selectById(id).executeAsOneOrNull() ?: return Outcome.Success(Unit)
        if (completed != TaskState.fromStorage(row.state).isOpen) return Outcome.Success(Unit)
        val state = if (completed) TaskState.COMPLETED else TaskState.TODO
        return repository.setState(id, state, REASON)
    }

    override suspend fun trash(id: String): Outcome<Unit> = repository.delete(id)

    /** [id] when it can hold a subtask: an existing top-level task. */
    private fun topLevelParent(id: String?): String? =
        id?.takeIf {
            val parent = tasks.selectById(it).executeAsOneOrNull()
            parent != null && parent.deleted_at == null && parent.parent_id == null
        }

    private companion object {
        const val REASON = "Google Tasks"
        const val TASK_COPY_PREFIX = "task:"
        const val GUESTS_CONFIRMED = "g|"
    }
}

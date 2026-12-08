package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.error.map
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlin.time.Clock

private const val NOON_MINUTE = 12 * 60
private const val SECONDS_PER_MINUTE = 60

/** Changes of state and deletion of tasks, with their history and what they do to a repeating series. */
internal class TaskLifecycle(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
    private val recurrences: TaskRecurrences,
    private val reminders: ReminderCopier,
    private val writer: TaskWriter,
) {
    private val tasks = database.taskQueries
    private val history = database.taskStateChangeQueries

    suspend fun setState(id: String, state: TaskState, reason: String?): Outcome<Unit> {
        val outcome =
            writing {
                val current = tasks.selectById(id).executeAsOneOrNull() ?: return@writing emptyList()
                if (current.state == state.name) return@writing emptyList()
                val now = now()
                tasks.updateState(
                    state = state.name,
                    completedAt = if (state == TaskState.COMPLETED) now else null,
                    updatedAt = now,
                    id = id,
                )
                history.insert(id, current.state, state.name, now, outbox.deviceId(), reason)
                writer.record(id)
                val wasOpen = TaskState.fromStorage(current.state).isOpen
                when {
                    wasOpen && !state.isOpen -> {
                        val today = clock.today(zones.current())
                        recurrences.onClosed(current, today, today)
                    }

                    !wasOpen && state.isOpen -> {
                        emptyList<CreatedOccurrence>().also { recurrences.onReopened(current) }
                    }

                    else -> {
                        emptyList()
                    }
                }
            }
        return outcome.map { created -> created.forEach { reminders.copy(it.templateId, it.id) } }
    }

    suspend fun recordDone(id: String, day: LocalDate, minute: Int?): Outcome<Unit> =
        writing {
            val current = tasks.selectById(id).executeAsOneOrNull()
            if (current?.state == TaskState.COMPLETED.name) {
                val at = LocalDateTime(day, LocalTime.fromSecondOfDay((minute ?: NOON_MINUTE) * SECONDS_PER_MINUTE))
                tasks.setDone(
                    completedAt = at.toInstant(zones.current()).toEpochMilliseconds(),
                    plannedDate = day.toString(),
                    plannedMinute = minute?.toLong(),
                    updatedAt = now(),
                    id = id,
                )
                writer.record(id)
            }
            emptyList<CreatedOccurrence>()
        }.map {}

    suspend fun completeWithChildren(id: String): Outcome<Unit> {
        val outcome =
            writing {
                val current = tasks.selectById(id).executeAsOneOrNull() ?: return@writing emptyList()
                val children =
                    tasks
                        .selectChildren(id)
                        .executeAsList()
                        .filter { it.deleted_at == null && TaskState.fromStorage(it.state).isOpen }
                val now = now()
                // Complete the parent and every open subtask, recording each state change.
                val toComplete = listOf(current) + children
                toComplete.forEach { row ->
                    if (row.state != TaskState.COMPLETED.name) {
                        tasks.updateState(
                            state = TaskState.COMPLETED.name,
                            completedAt = now,
                            updatedAt = now,
                            id = row.id,
                        )
                        history.insert(row.id, row.state, TaskState.COMPLETED.name, now, outbox.deviceId(), null)
                        writer.record(row.id)
                    }
                }
                val wasOpen = TaskState.fromStorage(current.state).isOpen
                when {
                    wasOpen -> {
                        val today = clock.today(zones.current())
                        recurrences.onClosed(current, today, today)
                    }

                    else -> {
                        emptyList()
                    }
                }
            }
        return outcome.map { created -> created.forEach { reminders.copy(it.templateId, it.id) } }
    }

    /** Deleting an occurrence also stops its series: otherwise the task would come back the next day. */
    suspend fun setDeleted(id: String, deleted: Boolean): Outcome<Unit> =
        writing {
            val deletedAt = if (deleted) now() else null
            val affected = listOf(id) + tasks.selectChildrenIncludingDeleted(id).executeAsList()
            tasks.setDeleted(deletedAt = deletedAt, updatedAt = now(), id = id)
            affected.forEach(writer::record)
            tasks.selectById(id).executeAsOneOrNull()?.recurrence_id?.let {
                if (deletedAt != null) recurrences.stop(it) else recurrences.resume(it)
            }
        }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private suspend fun <T> writing(block: () -> T): Outcome<T> = database.write(dispatchers, block)
}

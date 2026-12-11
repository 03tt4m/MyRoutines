package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.error.map
import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

class SqlRecurrenceRepository(
    private val database: MyRoutinesDatabase,
    private val recurrences: TaskRecurrences,
    private val tasks: TaskRepository,
    private val reminders: ReminderCopier,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
) : RecurrenceRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeRule(taskId: String): Flow<RecurrenceRule?> =
        database.taskQueries
            .selectById(taskId)
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.recurrence_id }
            .flatMapLatest { id ->
                if (id == null) {
                    flowOf(null)
                } else {
                    database.taskRecurrenceQueries.selectById(id).asFlow().mapToOneOrNull(dispatchers.io).map { row ->
                        row?.takeIf { it.deleted_at == null && it.ended_at == null }?.toRule()
                    }
                }
            }

    override suspend fun setRule(taskId: String, rule: RecurrenceRule): Outcome<Unit> {
        val outcome =
            database.write(dispatchers) {
                val task = database.taskQueries.selectById(taskId).executeAsOne()
                if (task.parent_id !=
                    null
                ) {
                    throw ValidationException(
                        AppError.Validation("parent", "Subtasks do not repeat", AppError.Validation.Reason.INVALID),
                    )
                }
                val start =
                    (task.occurrence_date ?: task.due_date ?: task.planned_date)?.let(LocalDate::parse)
                        ?: clock.today(zones.current())
                rule.validate(start)?.let { throw ValidationException(it) }
                recurrences.setRule(task, rule, clock.today(zones.current()))
            }
        return outcome.unwrapValidation().map { created -> created.forEach { reminders.copy(it.templateId, it.id) } }
    }

    override suspend fun snapshot(taskId: String): String? =
        withContext(dispatchers.io) { recurrences.snapshot(taskId) }

    override suspend fun applyEdit(taskId: String, before: String, reach: SeriesReach): Outcome<Unit> =
        database.write(dispatchers) { recurrences.applyEdit(taskId, before, reach) }

    override suspend fun createOccurrence(recurrenceId: String, day: LocalDate): Outcome<String> {
        val outcome =
            database.write(dispatchers) {
                recurrences.createOccurrence(recurrenceId, day)
                    ?: throw ValidationException(
                        AppError.Validation("series", "The series is over", AppError.Validation.Reason.INVALID),
                    )
            }
        return outcome.unwrapValidation().map { created ->
            if (created.templateId != created.id) reminders.copy(created.templateId, created.id)
            created.id
        }
    }

    override suspend fun carriesPlannedDay(taskId: String): Boolean =
        withContext(dispatchers.io) { recurrences.carriesPlannedDay(taskId) }

    override suspend fun moveDays(
        taskId: String,
        plannedFrom: LocalDate?,
        dueFrom: LocalDate?,
        reach: SeriesReach,
    ): Outcome<Unit> = database.write(dispatchers) { recurrences.moveDays(taskId, plannedFrom, dueFrom, reach) }

    override suspend fun delete(taskId: String, reach: SeriesReach): Outcome<Unit> =
        when (reach) {
            SeriesReach.THIS -> {
                skip(taskId)
            }

            SeriesReach.FOLLOWING -> {
                database.write(dispatchers) { recurrences.removeFollowing(taskId) }
            }

            SeriesReach.ALL -> {
                database.write(dispatchers) {
                    database.taskQueries
                        .selectById(taskId)
                        .executeAsOneOrNull()
                        ?.recurrence_id
                        ?.let(recurrences::removeAll)
                    Unit
                }
            }
        }

    override suspend fun isNewSeries(taskId: String): Boolean =
        withContext(dispatchers.io) { recurrences.isNewSeries(taskId) }

    override suspend fun restartIfNew(taskId: String): Outcome<Boolean> =
        database.write(dispatchers) { recurrences.restartIfNew(taskId, clock.today(zones.current())) }

    override suspend fun capture(taskId: String): String? =
        withContext(dispatchers.io) { recurrences.capture(taskId) }

    override suspend fun restore(captured: String): Outcome<Unit> =
        database.write(dispatchers) { recurrences.restore(captured) }

    override suspend fun stop(taskId: String): Outcome<Unit> =
        database.write(dispatchers) {
            database.taskQueries
                .selectById(taskId)
                .executeAsOneOrNull()
                ?.recurrence_id
                ?.let(recurrences::stop)
            Unit
        }

    override suspend fun skip(taskId: String): Outcome<Unit> =
        tasks.setState(taskId, TaskState.CANCELLED, TaskRecurrences.REASON_SKIPPED)
}

/** Lets a validation failure leave a transaction (rolling it back) and come out as a typed error. */
class ValidationException(
    val error: AppError.Validation,
) : Exception(error.toString())

fun <T> Outcome<T>.unwrapValidation(): Outcome<T> {
    if (this !is Outcome.Failure) return this
    val cause = (error as? AppError.Storage)?.cause as? ValidationException ?: return this
    return Outcome.Failure(cause.error)
}

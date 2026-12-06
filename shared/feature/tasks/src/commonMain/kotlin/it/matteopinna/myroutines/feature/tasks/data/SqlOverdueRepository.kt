package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.OverdueRepository
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

internal class SqlOverdueRepository(
    private val database: MyRoutinesDatabase,
    private val tasks: SqlTaskRepository,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : OverdueRepository {
    override fun observeOverdue(today: LocalDate): Flow<List<Task>> =
        database.taskQueries
            .selectOverdue(today.toString())
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain(Progress.NONE) } }

    override suspend fun reschedule(ids: List<String>, day: LocalDate): Outcome<Unit> =
        database.write(dispatchers) { ids.forEach { rescheduleWithin(database, tasks, it, day, clock) } }
}

/** Moves the deadline to [day] keeping the first one; a planned day left behind moves along. Call inside a transaction. */
internal fun rescheduleWithin(
    database: MyRoutinesDatabase,
    tasks: SqlTaskRepository,
    id: String,
    day: LocalDate,
    clock: Clock,
) {
    val row = database.taskQueries.selectById(id).executeAsOneOrNull() ?: return
    val planned = row.planned_date?.let(LocalDate::parse)?.let { if (it < day) day else it }
    database.taskQueries.reschedule(
        dueDate = day.toString(),
        plannedDate = planned?.toString(),
        updatedAt = clock.now().toEpochMilliseconds(),
        id = id,
    )
    tasks.shared.recordTask(id)
}

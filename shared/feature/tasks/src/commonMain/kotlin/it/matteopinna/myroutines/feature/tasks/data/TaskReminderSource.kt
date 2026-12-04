package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.notifications.domain.AnchorOccurrence
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/** Deadlines and planned days of open tasks, for their reminders. Completed tasks stay quiet. */
internal class TaskReminderSource(
    private val database: MyRoutinesDatabase,
    private val tasks: TaskRepository,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
) : ReminderSource {
    override val type = ReminderTargetType.TASK
    override val canComplete = true

    // Any query on the table is notified of every change to it.
    override fun observeChanges(): Flow<Unit> =
        database.taskQueries
            .selectOpenTitles()
            .asFlow()
            .map { }

    override suspend fun occurrences(ids: Set<String>, from: LocalDate, to: LocalDate): List<AnchorOccurrence> =
        withContext(dispatchers.io) {
            val zone = zones.current()
            val range = from..to
            ids
                .mapNotNull { database.taskQueries.selectById(it).executeAsOneOrNull() }
                .filter { it.deleted_at == null && TaskState.fromStorage(it.state).isOpen }
                .flatMap { row ->
                    listOfNotNull(
                        row.due_date
                            ?.let(LocalDate::parse)
                            ?.takeIf { it in range }
                            ?.let { ReminderAnchor.DUE to it },
                        row.planned_date?.let(LocalDate::parse)?.takeIf { it in range }?.let {
                            ReminderAnchor.PLANNED to
                                it
                        },
                    ).map { (anchor, day) -> AnchorOccurrence(row.id, anchor, day, null, zone, row.title) }
                }
        }

    override suspend fun complete(id: String): Boolean = tasks.setState(id, TaskState.COMPLETED) is Outcome.Success
}

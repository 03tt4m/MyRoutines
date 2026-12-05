package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.details
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDate
import java.util.Properties
import kotlin.test.assertIs
import kotlin.time.Clock

abstract class SqlProjectDetailsRepositoryFixture {
    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, Clock.System)

    internal val tasks =
        SqlTaskRepository(
            database,
            outbox,
            ids,
            Clock.System,
            SystemZoneProvider,
            dispatchers,
            TaskRecurrences(database, outbox, ids, Clock.System, SystemZoneProvider),
            { _, _ -> },
        )

    internal val events = ProjectEvents(database, outbox, ids)

    internal val details = SqlProjectDetailsRepository(database, outbox, tasks, events, ids, Clock.System, dispatchers)

    internal val projects =
        SqlProjectRepository(database, outbox, tasks, details, events, ids, Clock.System, dispatchers)

    internal suspend fun <T> ok(outcome: Outcome<T>): T = assertIs<Outcome.Success<T>>(outcome).value

    internal fun queued(entity: String): Set<String> =
        database.syncOutboxQueries
            .selectSendable(1_000)
            .executeAsList()
            .filter { it.entity_type == entity }
            .mapTo(mutableSetOf()) { it.entity_id }

    internal suspend fun newMilestone(projectId: String, title: String, due: LocalDate? = null): String =
        ok(details.saveMilestone(ProjectMilestone(id = "", projectId = projectId, title = title, dueDate = due)))

    internal fun logTime(taskId: String, startedAt: Long, minutes: Long) {
        database.activityEntryQueries.insert(
            id = "entry-${++counter}",
            source = "TIMER",
            title = "Lavoro",
            task_id = taskId,
            session_id = null,
            started_at = startedAt,
            ended_at = startedAt + minutes * MINUTE_MS,
            duration_ms = minutes * MINUTE_MS,
            pause_ms = 0,
            outcome = "COMPLETED",
            notes = "",
            device_id = "device",
            created_at = startedAt,
            updated_at = startedAt,
            interruptions = 0,
            routine_id = null,
            goal_id = null,
        )
    }

    internal companion object {
        const val MINUTE_MS = 60_000L
    }
}

package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.projects.domain.ProjectTime
import it.matteopinna.myroutines.feature.tasks.data.SqlCustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlLabelRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlRecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

class SqlProjectAndLabelRepositoryTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, Clock.System)
    private val tasks =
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
    private val events = ProjectEvents(database, outbox, ids)
    private val details = SqlProjectDetailsRepository(database, outbox, tasks, events, ids, Clock.System, dispatchers)
    private val projects =
        SqlProjectRepository(database, outbox, tasks, details, events, ids, Clock.System, dispatchers)
    private val labels = SqlLabelRepository(database, outbox, tasks, ids, Clock.System, dispatchers)

    private suspend fun <T> ok(outcome: Outcome<T>): T = assertIs<Outcome.Success<T>>(outcome).value

    @Test
    fun projectProgressCountsItsTopLevelTasks() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Tesi")))
            val first = ok(tasks.create(TaskDetails(title = "Capitolo 1", projectId = projectId)))
            ok(tasks.create(TaskDetails(title = "Capitolo 2", projectId = projectId)))
            ok(tasks.create(TaskDetails(title = "Altro")))
            tasks.setState(first, TaskState.COMPLETED)

            assertEquals(Progress(done = 1, total = 2), projects.observe(projectId).first()!!.progress)
            // Open tasks come first.
            assertEquals(listOf("Capitolo 2", "Capitolo 1"), projects.observeTasks(projectId).first().map { it.title })
        }

    @Test
    fun deletingAProjectKeepsItsTasks() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Trasloco")))
            val task = ok(tasks.create(TaskDetails(title = "Scatoloni", projectId = projectId)))
            ok(projects.delete(projectId))

            assertNull(projects.observe(projectId).first())
            assertNull(tasks.observeTask(task).first()!!.projectId)
        }

    @Test
    fun projectDueBeforeStartIsRejected() =
        runTest {
            val outcome =
                projects.save(
                    Project(id = "", name = "X", startDate = LocalDate(2026, 12, 10), dueDate = LocalDate(2026, 12, 1)),
                )
            assertIs<AppError.Validation>(assertIs<Outcome.Failure>(outcome).error)
        }

    @Test
    fun tagsAreReusedByNameAndLinkedExactly() =
        runTest {
            val task = ok(tasks.create(TaskDetails(title = "Leggere")))
            val uni = ok(labels.tagNamed("Università"))
            assertEquals(uni, ok(labels.tagNamed("  università ")))
            val home = ok(labels.tagNamed("Casa"))

            ok(labels.setTaskTags(task, setOf(uni, home)))
            assertEquals(
                setOf("Università", "Casa"),
                tasks
                    .observeTask(task)
                    .first()!!
                    .tags
                    .map { it.name }
                    .toSet(),
            )

            ok(labels.setTaskTags(task, setOf(home)))
            assertEquals(
                listOf("Casa"),
                tasks
                    .observeTask(task)
                    .first()!!
                    .tags
                    .map { it.name },
            )

            ok(labels.deleteTag(home))
            assertTrue(
                tasks
                    .observeTask(task)
                    .first()!!
                    .tags
                    .isEmpty(),
            )
        }

    @Test
    fun deletingACategoryUnlinksItsTasks() =
        runTest {
            val category = ok(labels.saveCategory(Label("", "Studio", 0)))
            val task = ok(tasks.create(TaskDetails(title = "Esercizi", categoryId = category)))
            assertEquals(category, tasks.observeTask(task).first()!!.categoryId)

            ok(labels.deleteCategory(category))
            assertNull(tasks.observeTask(task).first()!!.categoryId)
            assertTrue(labels.observeCategories().first().isEmpty())
        }

    private fun logTime(taskId: String, startedAt: Long, minutes: Long) {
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

    @Test
    fun projectTimeCountsTasksAndSubtasksAndSplitsTheRecentWindow() =
        runTest {
            val projectId = ok(projects.save(Project(id = "", name = "Tesi")))
            val task = ok(tasks.create(TaskDetails(title = "Capitolo 1", projectId = projectId)))
            val subtask = ok(tasks.create(TaskDetails(title = "Bibliografia"), parentId = task))
            val other = ok(tasks.create(TaskDetails(title = "Altro")))
            logTime(task, startedAt = 1_000, minutes = 30)
            logTime(subtask, startedAt = 10_000_000, minutes = 15)
            logTime(other, startedAt = 10_000_000, minutes = 99)

            val time = projects.observeTime(projectId, sinceMs = 5_000_000).first()

            assertEquals(ProjectTime(totalMinutes = 45, recentMinutes = 15), time)
            assertEquals(ProjectTime.NONE, projects.observeTime("missing", sinceMs = 0).first())
        }

    private companion object {
        const val MINUTE_MS = 60_000L
    }
}

package it.matteopinna.myroutines.feature.tasks.presentation.editor

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.TaskDurationLearner
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.data.SqlCustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlDependencyRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlLabelRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlRecurrenceRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.domain.MilestoneSource
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.presentation.MemoryStore
import it.matteopinna.myroutines.feature.tasks.presentation.NoTemplates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Clock
import kotlin.time.Instant

/** The task page and its form, over an in-memory database. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class TaskEditorViewModelFixture {
    internal val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(1_800_000_000_000)
        }

    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val recurrences = TaskRecurrences(database, outbox, ids, clock, SystemZoneProvider)

    internal val tasks =
        SqlTaskRepository(database, outbox, ids, clock, SystemZoneProvider, dispatchers, recurrences, { _, _ -> })

    internal val labels = SqlLabelRepository(database, outbox, tasks, ids, clock, dispatchers)

    internal val fields = SqlCustomFieldRepository(database, outbox, ids, clock, dispatchers)

    internal val dependencies = SqlDependencyRepository(database, outbox, ids, clock, dispatchers)

    internal val recurrence =
        SqlRecurrenceRepository(database, recurrences, tasks, { _, _ -> }, clock, SystemZoneProvider, dispatchers)

    internal val store = MemoryStore()

    internal val projects =
        object : ProjectCatalog {
            override suspend fun createNamed(name: String): Outcome<String> = Outcome.Success(name)

            override fun observeAll() = flowOf(emptyList<Project>())
        }

    internal val milestones =
        object : MilestoneSource {
            override fun observeMilestones(projectId: String) = flowOf(emptyList<ProjectMilestone>())
        }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    internal suspend fun create(title: String): String =
        (tasks.create(TaskDetails(title = title)) as Outcome.Success<String>).value

    internal suspend fun TestScope.editor(id: String): TaskEditorViewModel {
        val viewModel =
            TaskEditorViewModel(
                id,
                tasks,
                clock,
                SystemZoneProvider,
                projects,
                labels,
                dependencies,
                recurrence,
                milestones,
                fields,
                NoTemplates,
                NoPlaces,
                ParentCompletionSettings(store),
                TaskDurationLearner(database, store),
            )
        viewModel.task.launchIn(backgroundScope)
        viewModel.checklist.launchIn(backgroundScope)
        viewModel.subtasks.launchIn(backgroundScope)
        viewModel.task.first { it != null }
        viewModel.startEdit()
        return viewModel
    }

    internal suspend fun stored(id: String): Task = tasks.observeTask(id).first()!!
}

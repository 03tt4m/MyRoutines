package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.data.SavedViewStore
import it.matteopinna.myroutines.feature.tasks.data.SqlCustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlDependencyRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlLabelRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskListSettings
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Clock
import kotlin.time.Instant

/** Characterization of the list state as it behaves today, before the ViewModel is split (R3). */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class TasksViewModelFixture {
    internal val today = LocalDate(2027, 1, 15)

    internal val clock =
        object : Clock {
            override fun now(): Instant =
                LocalDateTime(today, LocalTime(12, 0)).toInstant(TimeZone.currentSystemDefault())
        }

    internal val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)

    internal val database = MyRoutinesDatabase(driver)

    internal var counter = 0

    internal val ids = IdGenerator { "id-${++counter}" }

    internal val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)

    internal val outbox = DeviceIdentityFactory.outbox(database, ids, clock)

    internal val tasks =
        SqlTaskRepository(
            database,
            outbox,
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
            TaskRecurrences(database, outbox, ids, clock, SystemZoneProvider),
            { _, _ -> },
        )

    internal val labels = SqlLabelRepository(database, outbox, tasks, ids, clock, dispatchers)

    internal val fields = SqlCustomFieldRepository(database, outbox, ids, clock, dispatchers)

    internal val dependencies = SqlDependencyRepository(database, outbox, ids, clock, dispatchers)

    internal val projects =
        object : ProjectCatalog {
            override suspend fun createNamed(name: String): Outcome<String> = Outcome.Success(name)

            override fun observeAll() = flowOf(listOf(Project(id = "thesis", name = "Tesi")))
        }

    internal val store = MemoryStore()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    internal suspend fun create(details: TaskDetails): String =
        (tasks.create(details) as Outcome.Success<String>).value

    internal suspend fun TestScope.viewModel(): TasksViewModel {
        val viewModel =
            TasksViewModel(
                tasks,
                clock,
                SystemZoneProvider,
                projects,
                labels,
                fields,
                dependencies,
                TaskListSettings(store),
                SavedViewStore(store),
                ids,
                NoTemplates,
                ParentCompletionSettings(store),
            )
        viewModel.state.launchIn(backgroundScope)
        viewModel.await { true }
        return viewModel
    }

    internal suspend fun TasksViewModel.await(condition: (TasksUiState) -> Boolean): TasksUiState =
        state.first { it != null && condition(it) }!!

    internal val TasksUiState.titles: Set<String> get() = visibleTasks.mapTo(mutableSetOf()) { it.title }

    internal suspend fun seed() {
        create(TaskDetails(title = "Capitolo", projectId = "thesis", context = WorkContext.entries.first()))
        create(TaskDetails(title = "Spesa", plannedDate = today))
        val waiting = create(TaskDetails(title = "Risposta"))
        tasks.setState(waiting, TaskState.WAITING, null)
    }
}

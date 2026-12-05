package it.matteopinna.myroutines.feature.projects.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.projects.data.ProjectEvents
import it.matteopinna.myroutines.feature.projects.data.SqlProjectDetailsRepository
import it.matteopinna.myroutines.feature.projects.data.SqlProjectRepository
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.data.RepositoryReminderCopier
import it.matteopinna.myroutines.feature.tasks.data.SqlCustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlLabelRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTemplateRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.data.TemplateParts
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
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

/** Characterization of the project list and editor as they behave today, before they are split (R3). */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class ProjectViewModelsFixture {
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

    internal val reminders = NoReminders

    internal val copier = RepositoryReminderCopier(reminders)

    internal val recurrences = TaskRecurrences(database, outbox, ids, clock, SystemZoneProvider)

    internal val tasks =
        SqlTaskRepository(database, outbox, ids, clock, SystemZoneProvider, dispatchers, recurrences, copier)

    internal val events = ProjectEvents(database, outbox, ids)

    internal val details = SqlProjectDetailsRepository(database, outbox, tasks, events, ids, clock, dispatchers)

    internal val projects = SqlProjectRepository(database, outbox, tasks, details, events, ids, clock, dispatchers)

    internal val labels = SqlLabelRepository(database, outbox, tasks, ids, clock, dispatchers)

    internal val fields = SqlCustomFieldRepository(database, outbox, ids, clock, dispatchers)

    internal val templates =
        SqlTemplateRepository(
            database,
            outbox,
            TemplateParts(tasks, projects, projects, labels, fields, recurrences, reminders, copier),
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
        )

    internal val calendarLinks = MemoryCalendarLinks()

    internal val store = MemoryStore()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    internal fun <T> ok(outcome: Outcome<T>): T = (outcome as Outcome.Success<T>).value

    internal suspend fun project(name: String, parentId: String? = null, state: ProjectState = ProjectState.ACTIVE) =
        ok(projects.save(Project(id = "", name = name, parentId = parentId, state = state)))

    internal suspend fun <T> StateFlow<T>.await(condition: (T) -> Boolean): T = first(condition)

    internal fun TestScope.listViewModel(): ProjectsViewModel {
        val viewModel = ProjectsViewModel(projects, labels, templates, clock, SystemZoneProvider)
        viewModel.state.launchIn(backgroundScope)
        viewModel.projectTemplates.launchIn(backgroundScope)
        return viewModel
    }

    internal suspend fun TestScope.editor(id: String, prefill: InboxDraft? = null): ProjectEditorViewModel {
        val viewModel =
            ProjectEditorViewModel(
                id,
                projects,
                tasks,
                labels,
                clock,
                SystemZoneProvider,
                NoDependencies,
                details,
                fields,
                templates,
                calendarLinks,
                ParentCompletionSettings(store),
                prefill,
            )
        with(viewModel) {
            listOf(
                projectTasks,
                stored,
                categories,
                time,
                overview,
                milestones,
                links,
                calendarEventLinks,
                goals,
                entries,
                routines,
                history,
                tags,
                parents,
                subprojects,
                weeks,
            ).forEach { it.launchIn(backgroundScope) }
        }
        viewModel.draft.await { it != null }
        if (!viewModel.isNew) viewModel.stored.await { it != null }
        return viewModel
    }
}

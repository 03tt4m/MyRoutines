package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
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
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.TaskTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_deleted
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_saved
import it.matteopinna.myroutines.feature.tasks.resources.template_error
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private class MemoryStore : KeyValueStore {
    private val values = MutableStateFlow(emptyMap<String, String>())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
}

/** The list only observes templates and creates tasks from them: here every template is missing. */
private object NoTemplates : TemplateRepository {
    override fun observe(kind: TemplateKind): Flow<List<ItemTemplate>> = flowOf(emptyList())

    override suspend fun createTask(templateId: String, projectId: String?): Outcome<String> =
        Outcome.Failure(
            it.matteopinna.myroutines.core.error.AppError
                .NotFound("template", templateId),
        )

    override suspend fun createBlank(kind: TemplateKind, name: String, description: String) = error("unused")

    override suspend fun createTaskFromScratch(name: String, description: String, content: TaskTemplateContent) =
        error("unused")

    override suspend fun createProjectFromScratch(name: String, description: String, content: ProjectTemplateContent) =
        error("unused")

    override suspend fun saveTask(taskId: String, name: String, description: String) = error("unused")

    override suspend fun saveProject(projectId: String, name: String, description: String) = error("unused")

    override suspend fun rename(id: String, name: String, description: String) = error("unused")

    override suspend fun delete(id: String) = error("unused")

    override suspend fun createProject(templateId: String, name: String, start: LocalDate) = error("unused")
}

/** Characterization of the list state as it behaves today, before the ViewModel is split (R3). */
@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModelTest {
    private val today = LocalDate(2027, 1, 15)
    private val clock =
        object : Clock {
            override fun now(): Instant =
                LocalDateTime(today, LocalTime(12, 0)).toInstant(TimeZone.currentSystemDefault())
        }
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val tasks =
        SqlTaskRepository(
            database,
            outbox,
            ids,
            clock,
            dispatchers,
            TaskRecurrences(database, outbox, ids, clock),
            { _, _ -> },
        )
    private val labels = SqlLabelRepository(database, outbox, tasks, ids, clock, dispatchers)
    private val fields = SqlCustomFieldRepository(database, outbox, ids, clock, dispatchers)
    private val dependencies = SqlDependencyRepository(database, outbox, ids, clock, dispatchers)
    private val projects =
        object : ProjectCatalog {
            override fun observeAll() = flowOf(listOf(Project(id = "thesis", name = "Tesi")))
        }
    private val store = MemoryStore()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    private suspend fun create(details: TaskDetails): String =
        (tasks.create(details) as Outcome.Success<String>).value

    private suspend fun TestScope.viewModel(): TasksViewModel {
        val viewModel =
            TasksViewModel(
                tasks,
                clock,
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

    private suspend fun TasksViewModel.await(condition: (TasksUiState) -> Boolean): TasksUiState =
        state.first { it != null && condition(it) }!!

    private val TasksUiState.titles: Set<String> get() = visibleTasks.mapTo(mutableSetOf()) { it.title }

    private suspend fun seed() {
        create(TaskDetails(title = "Capitolo", projectId = "thesis", context = WorkContext.entries.first()))
        create(TaskDetails(title = "Spesa", plannedDate = today))
        val waiting = create(TaskDetails(title = "Risposta"))
        tasks.setState(waiting, TaskState.WAITING, null)
    }

    @Test
    fun anEmptyListSaysSo() =
        runTest {
            val state = viewModel().await { true }

            assertTrue(state.isEmpty)
            assertEquals(false, state.hasTasks)
            assertEquals(today, state.today)
        }

    @Test
    fun viewProjectAndFitFiltersNarrowTheList() =
        runTest {
            seed()
            val viewModel = viewModel()
            viewModel.await { it.titles.size == 3 }

            viewModel.setView(TaskView.WAITING)
            assertEquals(setOf("Risposta"), viewModel.await { it.view == TaskView.WAITING }.titles)
            viewModel.setView(TaskView.ALL)
            viewModel.setFilter(TaskFilter.ByProject("thesis"))
            assertEquals(setOf("Capitolo"), viewModel.await { it.filter != null }.titles)
            viewModel.setFilter(null)
            viewModel.setFit(FitFilter(context = WorkContext.entries.first()))
            val fitted = viewModel.await { it.fit.isActive }

            assertEquals(setOf("Capitolo"), fitted.titles)
            assertTrue(fitted.hasTasks)
        }

    @Test
    fun aFilterOnSomethingMissingShowsEverything() =
        runTest {
            seed()
            val viewModel = viewModel()
            viewModel.await { it.titles.size == 3 }

            viewModel.setFilter(TaskFilter.ByTag("gone"))
            runCurrent()

            val state = viewModel.state.value!!
            assertNull(state.filter)
            assertEquals(3, state.titles.size)
        }

    @Test
    fun groupingAndLayoutAreRemembered() =
        runTest {
            seed()
            val viewModel = viewModel()

            viewModel.setGrouping(TaskGrouping.PRIORITY)
            viewModel.setLayout(TaskLayout.BOARD)
            viewModel.await { it.grouping == TaskGrouping.PRIORITY && it.layout == TaskLayout.BOARD }

            val reopened = viewModel().await { it.layout == TaskLayout.BOARD }
            assertEquals(TaskGrouping.PRIORITY, reopened.grouping)
        }

    @Test
    fun aMissingCustomFieldGroupingFallsBackToDates() =
        runTest {
            seed()
            val viewModel = viewModel()

            viewModel.setCustomFieldGrouping("gone")
            runCurrent()

            val state = viewModel.state.value!!
            assertEquals(TaskGrouping.DATE, state.grouping)
            assertNull(state.customFieldGroupingId)
        }

    @Test
    fun theTimelineMovesByWholeWindowsAndGoesBackToToday() =
        runTest {
            seed()
            val viewModel = viewModel()
            assertNull(viewModel.state.value!!.timeline)
            viewModel.setLayout(TaskLayout.TIMELINE)
            viewModel.await { it.timeline != null }
            viewModel.setTimelineDays(10)
            viewModel.setTimelineDays(0)
            assertEquals(
                10,
                viewModel
                    .await { it.timeline?.window?.days == 10 }
                    .timeline!!
                    .window.days,
            )

            viewModel.shiftTimeline(1)
            viewModel.await { it.timeline?.window?.start == today.plus(DatePeriod(days = 10)) }
            viewModel.timelineToday()

            viewModel.await { it.timeline?.window?.start == today }
            viewModel.startSelecting()
            viewModel.selectAll()
            runCurrent()
            assertTrue(
                viewModel.state.value!!
                    .selectedTasks
                    .isEmpty(),
                "no selection on the timeline",
            )
        }

    @Test
    fun aSavedViewIsRecognisedAppliedDeletedAndRestored() =
        runTest {
            seed()
            val viewModel = viewModel()
            viewModel.setView(TaskView.WAITING)
            viewModel.await { it.view == TaskView.WAITING }

            viewModel.saveCurrentView(" In sospeso ")
            val saved = viewModel.await { it.activeSavedView != null }.activeSavedView!!
            assertEquals("In sospeso", saved.name)
            assertEquals(Res.string.saved_view_saved, viewModel.messages.first().text)

            viewModel.setView(TaskView.ALL)
            viewModel.await { it.activeSavedView == null }
            viewModel.applySavedView(saved)
            viewModel.await { it.view == TaskView.WAITING && it.activeSavedView?.id == saved.id }

            viewModel.deleteSavedView(saved)
            viewModel.await { it.savedViews.isEmpty() }
            val message = viewModel.messages.first()
            assertEquals(Res.string.saved_view_deleted, message.text)
            assertNotNull(message.undo).invoke()

            viewModel.await { it.savedViews.map { view -> view.id } == listOf(saved.id) }
        }

    @Test
    fun aBatchWaitsForConfirmationAndThenClearsTheSelection() =
        runTest {
            seed()
            val viewModel = viewModel()
            viewModel.await { it.titles.size == 3 }
            viewModel.startSelecting()
            viewModel.selectAll()
            viewModel.await { it.selectedTasks.size == 3 }

            viewModel.requestBatch(BatchAction.Delete)
            viewModel.await { it.preview != null }
            viewModel.dismissPreview()
            assertEquals(3, viewModel.await { it.preview == null }.titles.size)

            viewModel.requestBatch(BatchAction.Delete)
            viewModel.await { it.preview != null }
            viewModel.confirmBatch()

            val after = viewModel.await { it.isEmpty }
            assertTrue(after.selectedTasks.isEmpty())
            assertNull(after.preview)
        }

    @Test
    fun tasksFilteredOutLeaveTheSelection() =
        runTest {
            seed()
            val viewModel = viewModel()
            viewModel.await { it.titles.size == 3 }
            viewModel.startSelecting()
            viewModel.selectAll()
            viewModel.await { it.selectedTasks.size == 3 }

            viewModel.setView(TaskView.WAITING)
            assertEquals(1, viewModel.await { it.view == TaskView.WAITING }.selectedTasks.size)
            viewModel.clearSelection()

            assertTrue(viewModel.await { it.selectedTasks.isEmpty() }.preview == null)
        }

    @Test
    fun aNewTaskTakesTheFilteredProjectAndABlankTitleIsIgnored() =
        runTest {
            val viewModel = viewModel()
            viewModel.add("   ")
            runCurrent()
            assertTrue(viewModel.state.value!!.isEmpty)
            viewModel.setFilter(TaskFilter.ByProject("thesis"))
            viewModel.await { it.filter != null }
            var created: String? = null

            viewModel.add("Bibliografia") { created = it }

            val task = viewModel.await { it.titles == setOf("Bibliografia") }.visibleTasks.single()
            assertEquals("thesis", task.projectId)
            assertEquals(task.id, created)
        }

    @Test
    fun aMissingTemplateIsReported() =
        runTest {
            val viewModel = viewModel()
            val template = viewModel.taskTemplates.value
            assertTrue(template.isEmpty())

            viewModel.addFromTemplate(
                ItemTemplate(id = "gone", kind = TemplateKind.TASK, name = "Modello"),
            ) {}

            assertEquals(Res.string.template_error, viewModel.messages.first().text)
        }
}

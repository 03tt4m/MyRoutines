package it.matteopinna.myroutines.feature.tasks.presentation.editor

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceRepository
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
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.deps_cycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private object NoPlaces : PlaceRepository {
    override fun observeAllPlaces(): Flow<List<Place>> = flowOf(emptyList())

    override fun observePlace(id: String): Flow<Place?> = flowOf(null)

    override fun observeMovements(fromPlaceId: String?, toPlaceId: String?): Flow<List<Movement>> = flowOf(emptyList())

    override fun observeMovement(id: String): Flow<Movement?> = flowOf(null)

    override suspend fun savePlace(place: Place) = error("unused")

    override suspend fun saveMovement(movement: Movement) = error("unused")

    override suspend fun deletePlace(id: String) = error("unused")

    override suspend fun deleteMovement(id: String) = error("unused")
}

/** Characterization of the task editor as it behaves today. */
@OptIn(ExperimentalCoroutinesApi::class)
class TaskEditorViewModelTest {
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(1_800_000_000_000)
        }
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val recurrences = TaskRecurrences(database, outbox, ids, clock, SystemZoneProvider)
    private val tasks =
        SqlTaskRepository(database, outbox, ids, clock, SystemZoneProvider, dispatchers, recurrences, { _, _ -> })
    private val labels = SqlLabelRepository(database, outbox, tasks, ids, clock, dispatchers)
    private val fields = SqlCustomFieldRepository(database, outbox, ids, clock, dispatchers)
    private val dependencies = SqlDependencyRepository(database, outbox, ids, clock, dispatchers)
    private val recurrence =
        SqlRecurrenceRepository(database, recurrences, tasks, { _, _ -> }, clock, SystemZoneProvider, dispatchers)
    private val store = MemoryStore()
    private val projects =
        object : ProjectCatalog {
            override fun observeAll() = flowOf(emptyList<Project>())
        }
    private val milestones =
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

    private suspend fun create(title: String): String =
        (tasks.create(TaskDetails(title = title)) as Outcome.Success<String>).value

    private suspend fun TestScope.editor(id: String): TaskEditorViewModel {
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
        viewModel.draft.first { it != null }
        return viewModel
    }

    private suspend fun stored(id: String): Task = tasks.observeTask(id).first()!!

    @Test
    fun theDraftStartsFromTheStoredTask() =
        runTest {
            val viewModel = editor(create("Relazione"))

            assertEquals("Relazione", viewModel.draft.value!!.title)
        }

    @Test
    fun typedTextIsSavedOnlyAfterAPause() =
        runTest {
            val id = create("Relazione")
            val viewModel = editor(id)

            viewModel.update(viewModel.draft.value!!.copy(title = "Relazione finale"), debounce = true)
            advanceTimeBy(200)
            assertEquals("Relazione", stored(id).title)
            advanceTimeBy(300)
            runCurrent()

            assertEquals("Relazione finale", stored(id).title)
        }

    @Test
    fun closingTheEditorSavesWhatIsPending() =
        runTest {
            val id = create("Relazione")
            val viewModel = editor(id)
            viewModel.update(viewModel.draft.value!!.copy(notes = "bozza"), debounce = true)

            viewModel.flush()
            runCurrent()

            assertEquals("bozza", stored(id).notes)
        }

    @Test
    fun aBlankTitleIsShownButNeverStored() =
        runTest {
            val id = create("Relazione")
            val viewModel = editor(id)

            viewModel.update(viewModel.draft.value!!.copy(title = " "))
            runCurrent()

            assertEquals(" ", viewModel.draft.value!!.title)
            assertEquals("Relazione", stored(id).title)
        }

    @Test
    fun theChecklistIsEditedAndReorderedWithinItsLimits() =
        runTest {
            val viewModel = editor(create("Valigia"))
            viewModel.addChecklistItem("Passaporto")
            viewModel.addChecklistItem("Biglietti")
            val items = viewModel.checklist.first { it.size == 2 }

            viewModel.moveChecklistItem(items[0], -1)
            viewModel.moveChecklistItem(items[0], 1)
            val moved = viewModel.checklist.first { it.first().title == "Biglietti" }
            viewModel.toggleChecklistItem(moved.first())
            val done = viewModel.checklist.first { it.first().done }
            viewModel.deleteChecklistItem(done.first())

            assertEquals(listOf("Passaporto"), viewModel.checklist.first { it.size == 1 }.map { it.title })
        }

    @Test
    fun subtasksAndTagsAreAddedAndBlankNamesIgnored() =
        runTest {
            val viewModel = editor(create("Trasloco"))

            viewModel.addSubtask(" ")
            viewModel.addSubtask("Scatole")
            assertEquals(listOf("Scatole"), viewModel.subtasks.first { it.isNotEmpty() }.map { it.title })
            viewModel.addTag("  ")
            viewModel.addTag("casa")
            val tag =
                viewModel.task
                    .first { it?.tags?.isNotEmpty() == true }!!
                    .tags
                    .single()
            viewModel.toggleTag(tag)

            assertTrue(viewModel.task.first { it?.tags?.isEmpty() == true } != null)
        }

    @Test
    fun aDependencyThatClosesALoopIsReported() =
        runTest {
            val first = create("Primo")
            val second = create("Secondo")
            dependencies.add(second, first)
            val viewModel = editor(first)

            viewModel.addPrerequisite(stored(second))

            assertEquals(Res.string.deps_cycle, viewModel.messages.first().text)
        }

    @Test
    fun deletingRemovesTheTaskAndClosesTheEditor() =
        runTest {
            val id = create("Vecchia")
            val viewModel = editor(id)
            viewModel.task.first { it != null }
            var closed = false

            viewModel.delete { closed = true }
            runCurrent()

            assertTrue(closed)
            assertNull(tasks.observeTask(id).first())
        }
}

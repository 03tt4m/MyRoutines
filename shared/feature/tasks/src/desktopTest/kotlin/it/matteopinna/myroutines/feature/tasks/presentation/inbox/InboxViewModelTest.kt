package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.data.SqlInboxRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class InboxViewModelTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, Clock.System)
    private val inbox = SqlInboxRepository(database, outbox, ids, Clock.System, dispatchers)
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

    private val today = LocalDate(2026, 12, 4)
    private val clock =
        object : Clock {
            override fun now() = LocalDateTime(today, LocalTime(12, 0)).toInstant(TimeZone.currentSystemDefault())
        }
    private val projects =
        object : ProjectCatalog {
            override fun observeAll() = flowOf(listOf(Project(id = "t", name = "Tesi")))
        }

    private fun viewModel() = InboxViewModel(inbox, tasks, projects, clock, SystemZoneProvider)

    private suspend fun capture(text: String) = (inbox.capture(text) as Outcome.Success<InboxItem>).value

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun convertToTaskEmitsOpenTaskEventOnSuccess() =
        runTest {
            val viewModel = viewModel()

            // Capture an inbox item
            val capture = (inbox.capture("Chiamare il medico") as Outcome.Success<InboxItem>).value

            // Collect the openTaskEvents flow
            val events = Channel<String>(Channel.UNLIMITED)
            val collector = viewModel.openTaskEvents.onEach { events.trySend(it) }.launchIn(backgroundScope)

            // Convert to task
            viewModel.convertToTask(capture)

            // Verify the event is emitted
            val taskId = events.receive()
            assertNotNull(taskId)

            // Verify the inbox is now empty
            assertEquals(emptyList(), inbox.observeOpen().first())

            // Verify the task was created with the correct title
            val createdTask = tasks.observeTopLevel().first().single()
            assertEquals("Chiamare il medico", createdTask.title)
            assertEquals(taskId, createdTask.id)

            collector.cancel()
        }

    @Test
    fun convertToTaskDoesNotEmitOnFailure() =
        runTest {
            val viewModel = viewModel()

            // Try to convert a non-existent inbox item (should fail)
            val fakeItem =
                InboxItem(
                    id = "non-existent",
                    rawText = "Test",
                    createdAt = Clock.System.now(),
                )

            val events = Channel<String>(Channel.UNLIMITED)
            val collector = viewModel.openTaskEvents.onEach { events.trySend(it) }.launchIn(backgroundScope)

            viewModel.convertToTask(fakeItem)

            // No event should be emitted - verify inbox and tasks are unchanged
            assertEquals(emptyList(), inbox.observeOpen().first())
            assertEquals(emptyList(), tasks.observeTopLevel().first())

            collector.cancel()
        }

    @Test
    fun convertToEmitsADraftAndLeavesTheCaptureOpen() =
        runTest {
            val viewModel = viewModel()
            val item = capture("Tesi nuova\nprimo capitolo domani alle 10")

            viewModel.convertTo(item, ConversionType.PROJECT)
            val draft = viewModel.conversionEvents.first()

            assertEquals(item.id, draft.itemId)
            assertEquals(ConversionType.PROJECT, draft.type)
            assertEquals("Tesi nuova", draft.title)
            assertEquals("primo capitolo domani alle 10", draft.notes)
            // From the menu nothing recognised in the text is applied.
            assertNull(draft.date)
            assertNull(draft.time)
            assertNull(draft.projectId)
            assertEquals(1, inbox.observeOpen().first().size)
        }

    @Test
    fun convertToIgnoresAnEmptyText() =
        runTest {
            val viewModel = viewModel()
            viewModel.convertTo(InboxItem("x", "  \n ", Clock.System.now()), ConversionType.GOAL)
            viewModel.convertTo(InboxItem("y", "Vero", Clock.System.now()), ConversionType.GOAL)

            assertEquals("y", viewModel.conversionEvents.first().itemId)
        }

    @Test
    fun anEventSuggestionOpensTheEditorWithDayTimeAndProject() =
        runTest {
            val viewModel = viewModel()
            val item = capture("Ricevimento tesi domani alle 15")
            val suggestion = viewModel.suggestions.first { it.isNotEmpty() }.getValue(item.id)
            assertEquals("Tesi", suggestion.projectName)

            viewModel.apply(item, suggestion.hint)
            val draft = viewModel.conversionEvents.first()

            assertEquals(ConversionType.EVENT, draft.type)
            assertEquals(LocalDate(2026, 12, 5), draft.date)
            assertEquals(LocalTime(15, 0), draft.time)
            assertEquals("t", draft.projectId)
            assertEquals(1, inbox.observeOpen().first().size)
        }

    @Test
    fun aTaskSuggestionCreatesTheTaskWithTheDay() =
        runTest {
            val viewModel = viewModel()
            val item = capture("Comprare i toner domani")
            val suggestion = viewModel.suggestions.first { it.isNotEmpty() }.getValue(item.id)

            viewModel.apply(item, suggestion.hint)
            viewModel.openTaskEvents.first()

            val task = tasks.observeTopLevel().first().single()
            assertEquals("Comprare i toner domani", task.title)
            assertEquals(LocalDate(2026, 12, 5), task.plannedDate)
            assertEquals(emptyList(), inbox.observeOpen().first())
        }

    @Test
    fun capturesWithNothingToReadHaveNoSuggestion() =
        runTest {
            val viewModel = viewModel()
            capture("Comprare il latte")
            val dated = capture("Latte oggi")

            assertEquals(setOf(dated.id), viewModel.suggestions.first { it.isNotEmpty() }.keys)
        }
}

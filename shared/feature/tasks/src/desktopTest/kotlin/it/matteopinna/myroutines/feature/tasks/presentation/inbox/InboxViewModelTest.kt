package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.data.SqlInboxRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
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
            dispatchers,
            TaskRecurrences(database, outbox, ids, Clock.System),
            { _, _ -> },
        )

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
            val viewModel = InboxViewModel(inbox, tasks)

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
            val viewModel = InboxViewModel(inbox, tasks)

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
}

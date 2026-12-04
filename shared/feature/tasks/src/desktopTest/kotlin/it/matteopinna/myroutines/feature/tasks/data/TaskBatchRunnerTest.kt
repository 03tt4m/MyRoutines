package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.previewBatch
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskBatchRunner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock

class TaskBatchRunnerTest {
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

    private suspend fun create(title: String) = (tasks.create(TaskDetails(title = title)) as Outcome.Success).value

    @Test
    fun completingABatchThenUndoRestoresEveryTask() =
        runTest {
            create("a")
            create("b")
            val queue = MessageQueue()
            val runner = TaskBatchRunner(tasks, queue, this)

            runner.run(previewBatch(BatchAction.Complete, tasks.observeTopLevel().first()))
            advanceUntilIdle()
            assertTrue(tasks.observeTopLevel().first().all { it.state == TaskState.COMPLETED })

            val message = queue.messages.first()
            assertEquals(listOf<Any>(2), message.args)
            assertNotNull(message.undo).invoke()
            advanceUntilIdle()
            assertTrue(tasks.observeTopLevel().first().all { it.state == TaskState.TODO })
        }

    @Test
    fun priorityBatchKeepsOtherFieldsAndUndoRestoresThePriority() =
        runTest {
            tasks.create(TaskDetails(title = "a", priority = Priority.LOW, notes = "note"))
            val queue = MessageQueue()
            val runner = TaskBatchRunner(tasks, queue, this)

            runner.run(previewBatch(BatchAction.SetPriority(Priority.HIGH), tasks.observeTopLevel().first()))
            advanceUntilIdle()
            val changed = tasks.observeTopLevel().first().single()
            assertEquals(Priority.HIGH, changed.priority)
            assertEquals("note", changed.notes)

            assertNotNull(queue.messages.first().undo).invoke()
            advanceUntilIdle()
            assertEquals(
                Priority.LOW,
                tasks
                    .observeTopLevel()
                    .first()
                    .single()
                    .priority,
            )
        }

    @Test
    fun deleteBatchCanBeUndone() =
        runTest {
            create("a")
            create("b")
            val queue = MessageQueue()
            val runner = TaskBatchRunner(tasks, queue, this)

            runner.run(previewBatch(BatchAction.Delete, tasks.observeTopLevel().first()))
            advanceUntilIdle()
            assertTrue(tasks.observeTopLevel().first().isEmpty())

            assertNotNull(queue.messages.first().undo).invoke()
            advanceUntilIdle()
            assertEquals(2, tasks.observeTopLevel().first().size)
        }

    @Test
    fun noOpBatchWritesAndAnnouncesNothing() =
        runTest {
            create("a")
            val queue = MessageQueue()
            val runner = TaskBatchRunner(tasks, queue, this)
            val before = database.syncOutboxQueries.countPending().executeAsOne()

            runner.run(previewBatch(BatchAction.Reopen, tasks.observeTopLevel().first()))
            advanceUntilIdle()
            assertEquals(before, database.syncOutboxQueries.countPending().executeAsOne())
        }
}

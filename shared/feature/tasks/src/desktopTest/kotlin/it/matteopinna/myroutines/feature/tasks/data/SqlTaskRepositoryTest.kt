package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.asFixedEstimate
import it.matteopinna.myroutines.feature.tasks.domain.asRangeEstimate
import it.matteopinna.myroutines.feature.tasks.domain.details
import it.matteopinna.myroutines.feature.tasks.domain.storableOver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

class SqlTaskRepositoryTest {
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
    private val inbox = SqlInboxRepository(database, outbox, ids, Clock.System, dispatchers)

    private fun pendingSync() = database.syncOutboxQueries.countPending().executeAsOne()

    @Test
    fun createdTaskIsListedAndQueuedForSync() =
        runTest {
            val id =
                assertIs<Outcome.Success<String>>(
                    tasks.create(TaskDetails(title = "  Studiare  ", dueDate = LocalDate(2026, 12, 1))),
                ).value
            val listed = tasks.observeTopLevel().first().single()
            assertEquals(id, listed.id)
            assertEquals("Studiare", listed.title)
            assertEquals(LocalDate(2026, 12, 1), listed.dueDate)
            assertEquals(1, pendingSync())
        }

    @Test
    fun contextAndEnergyAreSavedAndCleared() =
        runTest {
            val id =
                assertIs<Outcome.Success<String>>(
                    tasks.create(TaskDetails(title = "Leggere", context = WorkContext.LIBRARY, energy = Energy.LOW)),
                ).value
            val created = tasks.observeTopLevel().first().single()
            assertEquals(WorkContext.LIBRARY, created.context)
            assertEquals(Energy.LOW, created.energy)
            val row = database.taskQueries.selectById(id).executeAsOne()
            assertEquals(1, row.version)
            assertTrue(database.syncOutboxQueries.countPending().executeAsOne() == 1L)

            tasks.updateDetails(id, created.details().copy(context = null, energy = Energy.HIGH))
            val updated = tasks.observeTopLevel().first().single()
            assertNull(updated.context)
            assertEquals(Energy.HIGH, updated.energy)
            assertEquals(
                "HIGH",
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .energy,
            )
        }

    @Test
    fun blankTitleIsRejected() =
        runTest {
            assertIs<Outcome.Failure>(tasks.create(TaskDetails(title = "   ")))
            assertTrue(tasks.observeTopLevel().first().isEmpty())
        }

    @Test
    fun convertingInboxItemCreatesTaskAndEmptiesInbox() =
        runTest {
            val capture = (inbox.capture("Chiamare il medico") as Outcome.Success<InboxItem>).value
            tasks.createFromInbox(capture.id, TaskDetails(title = capture.rawText))
            assertTrue(inbox.observeOpen().first().isEmpty())
            assertEquals(
                "Chiamare il medico",
                tasks
                    .observeTopLevel()
                    .first()
                    .single()
                    .title,
            )

            inbox.reopen(capture.id)
            assertEquals(1, inbox.observeOpen().first().size)
        }

    @Test
    fun completingRecordsHistoryAndTimestamp() =
        runTest {
            val id = (tasks.create(TaskDetails(title = "Palestra")) as Outcome.Success<String>).value
            tasks.setState(id, TaskState.COMPLETED)
            val task = tasks.observeTask(id).first()
            assertNotNull(task?.completedAt)
            assertEquals(TaskState.COMPLETED, task?.state)
            val history =
                database.taskStateChangeQueries
                    .selectForTask(id)
                    .executeAsList()
                    .map { it.to_state }
            assertEquals(listOf("TODO", "COMPLETED"), history)

            tasks.setState(id, TaskState.TODO)
            assertNull(tasks.observeTask(id).first()?.completedAt)
        }

    @Test
    fun deleteHidesTaskWithSubtasksAndRestoreBringsThemBack() =
        runTest {
            val parent = (tasks.create(TaskDetails(title = "Tesi")) as Outcome.Success<String>).value
            tasks.create(TaskDetails(title = "Capitolo 1"), parentId = parent)
            tasks.delete(parent)
            assertTrue(tasks.observeTopLevel().first().isEmpty())
            assertNull(tasks.observeTask(parent).first())

            tasks.restore(parent)
            assertEquals(1, tasks.observeSubtasks(parent).first().size)
        }

    @Test
    fun progressCombinesSubtasksAndChecklist() =
        runTest {
            val parent = (tasks.create(TaskDetails(title = "Trasloco")) as Outcome.Success<String>).value
            val child =
                (
                    tasks.create(
                        TaskDetails(title = "Scatoloni"),
                        parentId = parent,
                    ) as Outcome.Success<String>
                ).value
            tasks.addChecklistItem(parent, "Chiavi")
            tasks.addChecklistItem(parent, "Contratto")
            tasks.setState(child, TaskState.COMPLETED)
            val first = tasks.observeChecklist(parent).first().first()
            tasks.setChecklistItemDone(first.id, true)

            assertEquals(Progress(done = 2, total = 3), tasks.observeTask(parent).first()?.progress)
        }

    @Test
    fun reorderChecklistPersistsOrder() =
        runTest {
            val id = (tasks.create(TaskDetails(title = "Spesa")) as Outcome.Success<String>).value
            tasks.addChecklistItem(id, "Pane")
            tasks.addChecklistItem(id, "Latte")
            val items = tasks.observeChecklist(id).first()
            tasks.reorderChecklist(id, items.reversed().map { it.id })
            assertEquals(listOf("Latte", "Pane"), tasks.observeChecklist(id).first().map { it.title })
        }

    @Test
    fun setParentMovesTaskUnderAnotherAndBackToTopLevel() =
        runTest {
            val parent = (tasks.create(TaskDetails(title = "Parent")) as Outcome.Success<String>).value
            val child = (tasks.create(TaskDetails(title = "Child")) as Outcome.Success<String>).value
            val before = pendingSync()

            // Move child under parent.
            assertIs<Outcome.Success<Unit>>(tasks.setParent(child, parent))
            assertEquals(parent, tasks.observeTask(child).first()?.parentId)
            assertEquals(listOf(child), tasks.observeSubtasks(parent).first().map { it.id })
            assertTrue(pendingSync() > before)

            // Make it independent again.
            assertIs<Outcome.Success<Unit>>(tasks.setParent(child, null))
            assertNull(tasks.observeTask(child).first()?.parentId)
            assertTrue(tasks.observeSubtasks(parent).first().isEmpty())
        }

    @Test
    fun setParentKeepsChecklistAndHistory() =
        runTest {
            val parent = (tasks.create(TaskDetails(title = "Parent")) as Outcome.Success<String>).value
            val child = (tasks.create(TaskDetails(title = "Child")) as Outcome.Success<String>).value
            tasks.addChecklistItem(child, "Step")
            tasks.setState(child, TaskState.IN_PROGRESS)

            assertIs<Outcome.Success<Unit>>(tasks.setParent(child, parent))

            assertEquals(1, tasks.observeChecklist(child).first().size)
            assertEquals(TaskState.IN_PROGRESS, tasks.observeTask(child).first()?.state)
        }

    @Test
    fun setParentRejectsSelfAndDescendant() =
        runTest {
            val parent = (tasks.create(TaskDetails(title = "Parent")) as Outcome.Success<String>).value
            val child = (tasks.create(TaskDetails(title = "Child")) as Outcome.Success<String>).value
            assertIs<Outcome.Success<Unit>>(tasks.setParent(child, parent))

            // A task cannot be its own parent.
            assertIs<Outcome.Failure>(tasks.setParent(parent, parent))
            // A parent cannot be a descendant of the task.
            assertIs<Outcome.Failure>(tasks.setParent(parent, child))
        }

    @Test
    fun setParentRejectsSecondLevel() =
        runTest {
            val grandparent = (tasks.create(TaskDetails(title = "Grandparent")) as Outcome.Success<String>).value
            val parent = (tasks.create(TaskDetails(title = "Parent")) as Outcome.Success<String>).value
            val child = (tasks.create(TaskDetails(title = "Child")) as Outcome.Success<String>).value
            assertIs<Outcome.Success<Unit>>(tasks.setParent(parent, grandparent))

            // Parent is already a subtask: child cannot go under it (one level only).
            assertIs<Outcome.Failure>(tasks.setParent(child, parent))
        }

    @Test
    fun completeWithChildrenCompletesOnlyOpenChildrenAndRecordsHistory() =
        runTest {
            val parent = (tasks.create(TaskDetails(title = "Parent")) as Outcome.Success<String>).value
            val openChild =
                (
                    tasks.create(
                        TaskDetails(title = "Open"),
                        parentId = parent,
                    ) as Outcome.Success<String>
                ).value
            val doneChild =
                (
                    tasks.create(
                        TaskDetails(title = "Done"),
                        parentId = parent,
                    ) as Outcome.Success<String>
                ).value
            tasks.setState(doneChild, TaskState.COMPLETED)

            assertIs<Outcome.Success<Unit>>(tasks.completeWithChildren(parent))

            // Parent and open child are completed; the already-done child stays completed.
            assertEquals(TaskState.COMPLETED, tasks.observeTask(parent).first()?.state)
            assertEquals(TaskState.COMPLETED, tasks.observeTask(openChild).first()?.state)
            assertEquals(TaskState.COMPLETED, tasks.observeTask(doneChild).first()?.state)

            // History recorded for parent and open child (done child already had its own).
            val parentHistory =
                database.taskStateChangeQueries
                    .selectForTask(
                        parent,
                    ).executeAsList()
                    .map { it.to_state }
            val openHistory =
                database.taskStateChangeQueries
                    .selectForTask(
                        openChild,
                    ).executeAsList()
                    .map { it.to_state }
            assertEquals(listOf("TODO", "COMPLETED"), parentHistory)
            assertEquals(listOf("TODO", "COMPLETED"), openHistory)
        }

    @Test
    fun stateReasonIsSavedAndReadBack() =
        runTest {
            val id = (tasks.create(TaskDetails(title = "Task")) as Outcome.Success<String>).value
            assertIs<Outcome.Success<Unit>>(tasks.setState(id, TaskState.CANCELLED, "Non serve più"))
            val history = tasks.observeStateHistory(id).first()
            assertEquals(2, history.size)
            assertEquals(TaskState.CANCELLED, history.last().toState)
            assertEquals("Non serve più", history.last().reason)
        }

    private val schedule =
        TaskDetails(
            title = "Tesi",
            dueDate = LocalDate(2026, 12, 20),
            startDate = LocalDate(2026, 12, 10),
            preferredDate = LocalDate(2026, 12, 12),
            estimateMinMinutes = 30,
            estimateMaxMinutes = 90,
            opportunistic = true,
            difficulty = 4,
        )

    @Test
    fun scheduleAndEffortAreSavedReadBackAndCleared() =
        runTest {
            val id = assertIs<Outcome.Success<String>>(tasks.create(schedule)).value
            val created = tasks.observeTopLevel().first().single()
            assertEquals(schedule, created.details())
            assertEquals(60, created.expectedMinutes)
            assertEquals(
                1,
                database.taskQueries
                    .selectById(id)
                    .executeAsOne()
                    .version,
            )
            assertEquals(1, pendingSync())

            val cleared = TaskDetails(title = "Tesi")
            assertIs<Outcome.Success<Unit>>(tasks.updateDetails(id, cleared))
            assertEquals(
                cleared,
                tasks
                    .observeTopLevel()
                    .first()
                    .single()
                    .details(),
            )
        }

    @Test
    fun scheduleRulesAreChecked() =
        runTest {
            val reason = { outcome: Outcome<*> -> ((outcome as Outcome.Failure).error as AppError.Validation).reason }
            val day = LocalDate(2026, 12, 20)
            val base = TaskDetails(title = "x", dueDate = day)
            val before = AppError.Validation.Reason.END_BEFORE_START
            val range = AppError.Validation.Reason.OUT_OF_RANGE
            assertEquals(before, reason(tasks.create(base.copy(startDate = LocalDate(2026, 12, 21)))))
            assertEquals(before, reason(tasks.create(base.copy(estimateMinMinutes = 31, estimateMaxMinutes = 30))))
            assertEquals(range, reason(tasks.create(base.copy(estimateMinMinutes = 0))))
            assertEquals(range, reason(tasks.create(base.copy(estimateMaxMinutes = -5))))
            assertEquals(range, reason(tasks.create(base.copy(difficulty = 0))))
            assertEquals(range, reason(tasks.create(base.copy(difficulty = 6))))
            // The limits themselves are fine, and so is a start without a deadline.
            assertIs<Outcome.Success<String>>(
                tasks.create(
                    base.copy(startDate = day, estimateMinMinutes = 1, estimateMaxMinutes = 1, difficulty = 1),
                ),
            )
            assertIs<Outcome.Success<String>>(tasks.create(TaskDetails(title = "y", startDate = day, difficulty = 5)))
        }

    @Test
    fun aStartAlreadyAfterTheDeadlineDoesNotBlockOtherEdits() =
        runTest {
            val id = assertIs<Outcome.Success<String>>(tasks.create(schedule)).value
            // What an older version on another device can leave behind: it moves the deadline only.
            driver.execute(null, "UPDATE task SET due_date = '2026-12-01' WHERE id = '$id'", 0)
            val stored = tasks.observeTask(id).first()!!

            assertIs<Outcome.Success<Unit>>(tasks.updateDetails(id, stored.details().copy(title = "Tesi 2")))
            assertIs<Outcome.Failure>(
                tasks.updateDetails(id, stored.details().copy(startDate = LocalDate(2026, 12, 5))),
            )
            assertIs<Outcome.Success<Unit>>(tasks.updateDetails(id, stored.details().copy(startDate = null)))
        }

    @Test
    fun fieldsThatContradictEachOtherKeepTheStoredValues() =
        runTest {
            val id = assertIs<Outcome.Success<String>>(tasks.create(schedule)).value
            val stored = tasks.observeTask(id).first()!!
            val typing =
                stored.details().copy(title = "Nuovo", startDate = LocalDate(2026, 12, 25), estimateMaxMinutes = 9)

            val storable = typing.storableOver(stored)

            assertEquals(stored.details().copy(title = "Nuovo"), storable)
            assertIs<Outcome.Success<Unit>>(tasks.updateDetails(id, storable))
        }

    @Test
    fun theEstimateIsEitherFixedOrARange() {
        val fixed = TaskDetails(title = "x", estimateMinutes = 40)
        val range = fixed.asRangeEstimate()
        assertEquals(TaskDetails(title = "x", estimateMinMinutes = 40), range)
        assertEquals(fixed, range.asFixedEstimate())
        assertEquals(46, range.copy(estimateMaxMinutes = 51).asFixedEstimate().estimateMinutes)
        assertNull(TaskDetails(title = "x").asRangeEstimate().asFixedEstimate().estimateMinutes)
        assertNull(TaskDetails(title = "x", estimateMinutes = 0).asRangeEstimate().estimateMinMinutes)
    }
}

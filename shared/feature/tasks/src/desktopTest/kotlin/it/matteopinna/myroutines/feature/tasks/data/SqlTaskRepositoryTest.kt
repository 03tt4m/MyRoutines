package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.feature.tasks.domain.InboxItem
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.details
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlTaskRepositoryTest : SqlTaskRepositoryFixture() {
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
    fun tickingAParentTicksItsStepsAndResetClearsThem() =
        runTest {
            val id = (tasks.create(TaskDetails(title = "Valigia")) as Outcome.Success<String>).value
            tasks.addChecklistItem(id, "Bagno", section = "Da prendere")
            val parent = tasks.observeChecklist(id).first().single()
            tasks.addChecklistItem(id, "Spazzolino", parent.id, parent.section)
            val child = tasks.observeChecklist(id).first().first { it.id != parent.id }

            tasks.setChecklistItemDone(child.id, true)
            assertEquals(listOf(false, true), tasks.observeChecklist(id).first().map { it.done })
            tasks.setChecklistItemDone(parent.id, true)
            assertEquals(listOf(true, true), tasks.observeChecklist(id).first().map { it.done })
            tasks.setChecklistItemDone(parent.id, false)
            assertEquals(listOf(false, true), tasks.observeChecklist(id).first().map { it.done })

            tasks.resetChecklist(id)
            tasks.resetChecklist(id)
            assertEquals(listOf(false, false), tasks.observeChecklist(id).first().map { it.done })

            tasks.deleteChecklistItem(parent.id)
            assertEquals(
                null,
                tasks
                    .observeChecklist(id)
                    .first()
                    .single()
                    .parentId,
            )
        }

    @Test
    fun reorderChecklistPersistsOrder() =
        runTest {
            val id = (tasks.create(TaskDetails(title = "Spesa")) as Outcome.Success<String>).value
            tasks.addChecklistItem(id, "Pane")
            tasks.addChecklistItem(id, "Latte")
            val items = tasks.observeChecklist(id).first()
            tasks.arrangeChecklist(id, items.reversed().map { ChecklistPlace(it.id, null, "") })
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
}

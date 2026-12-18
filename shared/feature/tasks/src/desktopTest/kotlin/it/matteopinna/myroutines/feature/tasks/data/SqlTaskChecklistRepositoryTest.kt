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

class SqlTaskChecklistRepositoryTest : SqlTaskRepositoryFixture() {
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
}

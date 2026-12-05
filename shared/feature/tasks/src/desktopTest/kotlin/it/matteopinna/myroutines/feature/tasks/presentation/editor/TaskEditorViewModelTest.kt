package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.deps_cycle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TaskEditorViewModelTest : TaskEditorViewModelFixture() {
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

package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.core.checklist.ChecklistPlace
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.deps_cycle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TaskEditorViewModelTest : TaskEditorViewModelFixture() {
    private val TaskEditorViewModel.form get() = draft.value!!.details

    @Test
    fun theFormStartsCleanFromTheStoredTask() =
        runTest {
            val viewModel = editor(create("Relazione"))

            assertEquals("Relazione", viewModel.form.title)
            assertFalse(viewModel.dirty.value)
        }

    @Test
    fun nothingIsWrittenBeforeSave() =
        runTest {
            val id = create("Relazione")
            val viewModel = editor(id)

            viewModel.update(viewModel.form.copy(title = "Relazione finale"))
            advanceTimeBy(1_000)
            runCurrent()
            assertTrue(viewModel.dirty.value)
            assertEquals("Relazione", stored(id).title)

            var saved = false
            viewModel.save { saved = true }
            runCurrent()

            assertTrue(saved)
            assertEquals("Relazione finale", stored(id).title)
            assertNull(viewModel.draft.value)
        }

    @Test
    fun cancelDropsTheChangesAndTheNextFormStartsFromTheStoredTask() =
        runTest {
            val id = create("Relazione")
            val viewModel = editor(id)
            viewModel.update(viewModel.form.copy(notes = "bozza"))

            viewModel.discard()
            viewModel.startEdit()

            assertEquals("", viewModel.form.notes)
            assertEquals("", stored(id).notes)
        }

    @Test
    fun aBlankTitleCannotBeSaved() =
        runTest {
            val id = create("Relazione")
            val viewModel = editor(id)
            viewModel.update(viewModel.form.copy(title = " "))

            viewModel.save {}
            runCurrent()

            assertEquals(" ", viewModel.form.title)
            assertEquals("Relazione", stored(id).title)
        }

    @Test
    fun tagsAreLinkedOnSave() =
        runTest {
            val id = create("Trasloco")
            val viewModel = editor(id)

            viewModel.addTag("  ")
            viewModel.addTag("casa")
            runCurrent()
            assertTrue(stored(id).tags.isEmpty())
            viewModel.save {}
            runCurrent()

            assertEquals(listOf("casa"), stored(id).tags.map { it.name })
        }

    @Test
    fun theChecklistIsEditedAndReorderedWithinItsLimits() =
        runTest {
            val viewModel = editor(create("Valigia"))
            val events = viewModel.checklistActions.events
            events.onAdd("Passaporto", null, "")
            viewModel.checklist.first { it.size == 1 }
            events.onAdd("Biglietti", null, "")
            val items = viewModel.checklist.first { it.size == 2 }

            events.onArrange(items.reversed().map { ChecklistPlace(it.id, null, "") })
            val moved = viewModel.checklist.first { it.first().title == "Biglietti" }
            events.onToggle(moved.first().id, true)
            val done = viewModel.checklist.first { it.first().done }
            events.onDelete(done.first().id)

            assertEquals(listOf("Passaporto"), viewModel.checklist.first { it.size == 1 }.map { it.title })
        }

    @Test
    fun subtasksAreAddedAtOnceAndBlankNamesIgnored() =
        runTest {
            val viewModel = editor(create("Trasloco"))

            viewModel.addSubtask(" ")
            viewModel.addSubtask("Scatole")

            assertEquals(listOf("Scatole"), viewModel.subtasks.first { it.isNotEmpty() }.map { it.title })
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

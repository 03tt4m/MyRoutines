package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.template_error
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModelSelectionTest : TasksViewModelFixture() {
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

package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.feature.projects.domain.ANALYSIS_WEEKS
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.milestone_error_title
import it.matteopinna.myroutines.feature.projects.resources.project_error_dates
import it.matteopinna.myroutines.feature.projects.resources.project_error_name
import it.matteopinna.myroutines.feature.projects.resources.project_error_parent
import it.matteopinna.myroutines.feature.projects.resources.template_error
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectViewModelsTest : ProjectViewModelsFixture() {
    @Test
    fun theListSplitsOpenAndClosedProjectsAndShowsCategories() =
        runTest {
            project("Tesi")
            project("Trasloco", state = ProjectState.ON_HOLD)
            project("Vecchio", state = ProjectState.COMPLETED)
            ok(labels.saveCategory(Label("", "Studio", 0)))

            val viewModel = listViewModel()
            val state = viewModel.state.await { it != null && it.categories.isNotEmpty() }!!

            assertEquals(setOf("Tesi", "Trasloco"), state.open.map { it.name }.toSet())
            assertEquals(listOf("Vecchio"), state.closed.map { it.name })
            assertEquals(listOf("Studio"), state.categories.map { it.name })
            assertEquals(today, viewModel.today)
        }

    @Test
    fun aProjectIsCreatedFromATemplateAndAMissingOneIsReported() =
        runTest {
            val source = project("Esame")
            ok(templates.saveProject(source, "Esame", ""))
            val viewModel = listViewModel()
            val template = viewModel.projectTemplates.await { it.isNotEmpty() }.single()

            var created: String? = null
            viewModel.createFromTemplate(template, "Analisi", today) { created = it }
            val state = viewModel.state.await { it != null && it.open.size == 2 }!!
            assertEquals("Analisi", state.open.single { it.id == created }.name)

            viewModel.createFromTemplate(template.copy(id = "missing"), "X", today) { created = "no" }
            assertEquals(Res.string.template_error, viewModel.messages.first().text)
            assertTrue(created != "no")
        }

    @Test
    fun aNewProjectStartsFromTheInboxDraftAndIgnoresActionsUntilSaved() =
        runTest {
            val viewModel = editor("", InboxDraft("inbox", ConversionType.PROJECT, "Garage", "Scaffali"))

            assertTrue(viewModel.isNew)
            assertEquals("Garage" to "Scaffali", viewModel.draft.value!!.let { it.name to it.notes })
            assertNull(viewModel.overview.value)
            assertTrue(viewModel.weeks.value.isEmpty())

            viewModel.addTaskTo("Compito", null)
            viewModel.addMilestone("Tappa")
            viewModel.addTag("casa")
            viewModel.addCategory("Casa")
            viewModel.linkRoutine(RoutineChoice("r", "Routine"))
            viewModel.linkCalendarEvent(ProjectCalendarEventReference.internal("e"))
            viewModel.saveAsTemplate("Modello", "")
            var deleted = false
            viewModel.delete { deleted = true }

            assertTrue(deleted)
            assertTrue(tasks.observeTopLevel().first().isEmpty())
            assertTrue(labels.observeTags().first().isEmpty())
            assertTrue(labels.observeCategories().first().isEmpty())
            assertTrue(calendarLinks.values.value.isEmpty())
            assertTrue(templates.observe(TemplateKind.PROJECT).first().isEmpty())
        }

    @Test
    fun savingReportsTheWrongFieldAndClearsTheDraftOfANewProject() =
        runTest {
            val viewModel = editor("")
            var saved: String? = null

            viewModel.save { saved = it }
            assertEquals(Res.string.project_error_name, viewModel.messages.first().text)

            viewModel.update { it.copy(name = "Tesi", startDate = today, dueDate = today.minus(1, DateTimeUnit.DAY)) }
            viewModel.save { saved = it }
            assertEquals(Res.string.project_error_dates, viewModel.messages.first().text)
            assertNull(saved)

            viewModel.update { it.copy(dueDate = today) }
            viewModel.save { saved = it }

            assertEquals("Tesi", projects.observe(saved!!).first()!!.name)
            assertEquals("", viewModel.draft.value!!.name)
        }

    @Test
    fun aProjectCannotSitInsideItsOwnChild() =
        runTest {
            val root = project("Radice")
            val child = project("Figlio", parentId = root)
            val other = project("Altro")
            project("Chiuso", state = ProjectState.ARCHIVED)
            val viewModel = editor(root)

            assertEquals(listOf(other), viewModel.parents.await { it.isNotEmpty() }.map { it.id })
            assertEquals(listOf(child), viewModel.subprojects.await { it.isNotEmpty() }.map { it.id })

            viewModel.update { it.copy(parentId = child) }
            viewModel.save {}
            assertEquals(Res.string.project_error_parent, viewModel.messages.first().text)
        }

    @Test
    fun changingTheStateIsSavedAtOnceAndDeletingRemovesTheProject() =
        runTest {
            val id = project("Tesi")
            val viewModel = editor(id)

            viewModel.setState(ProjectState.COMPLETED)
            assertEquals(ProjectState.COMPLETED, viewModel.stored.await { it?.state == ProjectState.COMPLETED }!!.state)
            assertEquals("Tesi", viewModel.draft.value!!.name)

            var deleted = false
            viewModel.delete { deleted = true }
            assertTrue(deleted)
            assertNull(projects.observe(id).first())
        }

    @Test
    fun tasksAndMilestonesAreSavedAsTheyChange() =
        runTest {
            val id = project("Tesi")
            val viewModel = editor(id)

            viewModel.addMilestone("Bozza")
            val milestone = viewModel.milestones.await { it.isNotEmpty() }.single()
            viewModel.addTaskTo("Capitolo", milestone.id)
            viewModel.addTaskTo("  ", null)
            val task = viewModel.projectTasks.await { it.isNotEmpty() }.single()
            assertEquals(milestone.id, task.milestoneId)

            viewModel.toggleTask(task)
            viewModel.projectTasks.await { it.single().state == TaskState.COMPLETED }
            // Completing a task leaves its own message (with Annulla) in the same queue.
            viewModel.messages.first()
            assertTrue(viewModel.overview.await { it != null } != null)
            assertEquals(ANALYSIS_WEEKS, viewModel.weeks.await { it.isNotEmpty() }.size)

            viewModel.setReached(milestone, true)
            assertTrue(
                viewModel.milestones
                    .await { it.single().isReached }
                    .single()
                    .isReached,
            )

            viewModel.saveMilestone(milestone.copy(title = " "))
            assertEquals(Res.string.milestone_error_title, viewModel.messages.first().text)

            viewModel.deleteMilestone(milestone)
            assertTrue(viewModel.milestones.await { it.isEmpty() }.isEmpty())
            assertTrue(viewModel.history.await { it.isNotEmpty() }.isNotEmpty())
        }
}

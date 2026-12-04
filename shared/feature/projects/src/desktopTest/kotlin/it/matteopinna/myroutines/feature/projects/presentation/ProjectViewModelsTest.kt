package it.matteopinna.myroutines.feature.projects.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarLink
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.projects.data.ProjectEvents
import it.matteopinna.myroutines.feature.projects.data.SqlProjectDetailsRepository
import it.matteopinna.myroutines.feature.projects.data.SqlProjectRepository
import it.matteopinna.myroutines.feature.projects.domain.ANALYSIS_WEEKS
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.docs_error_url
import it.matteopinna.myroutines.feature.projects.resources.docs_open_error
import it.matteopinna.myroutines.feature.projects.resources.milestone_error_title
import it.matteopinna.myroutines.feature.projects.resources.project_error_dates
import it.matteopinna.myroutines.feature.projects.resources.project_error_name
import it.matteopinna.myroutines.feature.projects.resources.project_error_parent
import it.matteopinna.myroutines.feature.projects.resources.template_error
import it.matteopinna.myroutines.feature.projects.resources.template_error_name
import it.matteopinna.myroutines.feature.projects.resources.template_saved
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.data.RepositoryReminderCopier
import it.matteopinna.myroutines.feature.tasks.data.SqlCustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlLabelRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.SqlTemplateRepository
import it.matteopinna.myroutines.feature.tasks.data.TaskRecurrences
import it.matteopinna.myroutines.feature.tasks.data.TemplateParts
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.TaskDependencies
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.notifications.domain.Reminder
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** Characterization of the project list and editor as they behave today, before they are split (R3). */
@OptIn(ExperimentalCoroutinesApi::class)
class ProjectViewModelsTest {
    private val today = LocalDate(2027, 1, 15)
    private val clock =
        object : Clock {
            override fun now(): Instant =
                LocalDateTime(today, LocalTime(12, 0)).toInstant(TimeZone.currentSystemDefault())
        }
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val reminders = NoReminders
    private val copier = RepositoryReminderCopier(reminders)
    private val recurrences = TaskRecurrences(database, outbox, ids, clock, SystemZoneProvider)
    private val tasks =
        SqlTaskRepository(database, outbox, ids, clock, SystemZoneProvider, dispatchers, recurrences, copier)
    private val events = ProjectEvents(database, outbox, ids)
    private val details = SqlProjectDetailsRepository(database, outbox, tasks, events, ids, clock, dispatchers)
    private val projects = SqlProjectRepository(database, outbox, tasks, details, events, ids, clock, dispatchers)
    private val labels = SqlLabelRepository(database, outbox, tasks, ids, clock, dispatchers)
    private val fields = SqlCustomFieldRepository(database, outbox, ids, clock, dispatchers)
    private val templates =
        SqlTemplateRepository(
            database,
            outbox,
            TemplateParts(tasks, projects, projects, labels, fields, recurrences, reminders, copier),
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
        )
    private val calendarLinks = MemoryCalendarLinks()
    private val store = MemoryStore()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        driver.close()
    }

    private fun <T> ok(outcome: Outcome<T>): T = (outcome as Outcome.Success<T>).value

    private suspend fun project(name: String, parentId: String? = null, state: ProjectState = ProjectState.ACTIVE) =
        ok(projects.save(Project(id = "", name = name, parentId = parentId, state = state)))

    private suspend fun <T> StateFlow<T>.await(condition: (T) -> Boolean): T = first(condition)

    private fun TestScope.listViewModel(): ProjectsViewModel {
        val viewModel = ProjectsViewModel(projects, labels, templates, clock, SystemZoneProvider)
        viewModel.state.launchIn(backgroundScope)
        viewModel.projectTemplates.launchIn(backgroundScope)
        return viewModel
    }

    private suspend fun TestScope.editor(id: String, prefill: InboxDraft? = null): ProjectEditorViewModel {
        val viewModel =
            ProjectEditorViewModel(
                id,
                projects,
                tasks,
                labels,
                clock,
                SystemZoneProvider,
                NoDependencies,
                details,
                fields,
                templates,
                calendarLinks,
                ParentCompletionSettings(store),
                prefill,
            )
        with(viewModel) {
            listOf(
                projectTasks,
                stored,
                categories,
                time,
                overview,
                milestones,
                links,
                calendarEventLinks,
                goals,
                entries,
                routines,
                history,
                tags,
                parents,
                subprojects,
                weeks,
            ).forEach { it.launchIn(backgroundScope) }
        }
        viewModel.draft.await { it != null }
        if (!viewModel.isNew) viewModel.stored.await { it != null }
        return viewModel
    }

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

    @Test
    fun linksAreCheckedNamedChangedAndRemoved() =
        runTest {
            val viewModel = editor(project("Tesi"))

            assertFalse(viewModel.addLink("", "non un indirizzo"))
            assertEquals(Res.string.docs_error_url, viewModel.messages.first().text)

            assertTrue(viewModel.addLink(" ", "www.example.org/pagina"))
            val link = viewModel.links.await { it.isNotEmpty() }.single()
            assertEquals("example.org" to "https://www.example.org/pagina", link.title to link.url)

            assertFalse(viewModel.updateLink(link, "Nuovo", "ftp://example.org"))
            assertEquals(Res.string.docs_error_url, viewModel.messages.first().text)

            assertTrue(viewModel.updateLink(link, "Nuovo", null))
            val renamed = viewModel.links.await { it.single().title == "Nuovo" }.single()
            assertEquals(link.url, renamed.url)

            assertTrue(viewModel.updateLink(renamed, " ", "docs.google.com/x"))
            viewModel.links.await { it.single().title == "docs.google.com" }

            viewModel.removeLink(link)
            assertTrue(viewModel.links.await { it.isEmpty() }.isEmpty())

            viewModel.reportOpenFailure()
            assertEquals(Res.string.docs_open_error, viewModel.messages.first().text)
        }

    @Test
    fun calendarEventsAreLinkedAndUnlinked() =
        runTest {
            val id = project("Tesi")
            val viewModel = editor(id)
            val reference = ProjectCalendarEventReference.internal("event")

            viewModel.linkCalendarEvent(reference)
            assertEquals(
                reference,
                viewModel.calendarEventLinks
                    .await { it.isNotEmpty() }
                    .single()
                    .reference,
            )

            viewModel.unlinkCalendarEvent(reference)
            assertTrue(viewModel.calendarEventLinks.await { it.isEmpty() }.isEmpty())
        }

    @Test
    fun tagsAndCategoriesAreCreatedFromTheirNames() =
        runTest {
            val viewModel = editor(project("Tesi"))

            viewModel.addTag("studio")
            val tag =
                viewModel.stored
                    .await { it!!.tags.isNotEmpty() }!!
                    .tags
                    .single()
            assertEquals("studio", tag.name)
            viewModel.addTag("urgente")
            viewModel.stored.await { it!!.tags.size == 2 }

            viewModel.toggleTag(tag)
            assertEquals(
                listOf("urgente"),
                viewModel.stored
                    .await { it!!.tags.size == 1 }!!
                    .tags
                    .map { it.name },
            )
            viewModel.toggleTag(tag)
            viewModel.stored.await { it!!.tags.size == 2 }

            viewModel.addCategory("Lavoro")
            viewModel.addCategory(" ")
            assertEquals(listOf("Lavoro"), viewModel.categories.await { it.isNotEmpty() }.map { it.name })
            assertEquals(2, viewModel.tags.await { it.size == 2 }.size)
        }

    @Test
    fun theSavedProjectBecomesATemplateOnlyWithAName() =
        runTest {
            val viewModel = editor(project("Tesi"))

            viewModel.saveAsTemplate(" ", "")
            assertEquals(Res.string.template_error_name, viewModel.messages.first().text)

            viewModel.saveAsTemplate("Modello", "")
            assertEquals(Res.string.template_saved, viewModel.messages.first().text)
        }
}

private class MemoryStore : KeyValueStore {
    private val values = MutableStateFlow(emptyMap<String, String>())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
}

/** The editor only hands the dependencies to the task actions, which these cases never block. */
private object NoDependencies : DependencyRepository {
    override fun observe(taskId: String): Flow<TaskDependencies> = flowOf()

    override fun observeTree(taskId: String): Flow<DependencyNode?> = flowOf(null)

    override suspend fun saveTree(taskId: String, node: DependencyNode?) = error("unused")

    override suspend fun add(taskId: String, prerequisiteId: String, kind: DependencyKind) = error("unused")

    override suspend fun setKind(dependencyId: String, kind: DependencyKind) = error("unused")

    override suspend fun setOperator(taskId: String, operator: DependencyOperator) = error("unused")

    override suspend fun remove(dependencyId: String) = error("unused")
}

private object NoReminders : ReminderRepository {
    override fun observeAll(): Flow<List<Reminder>> = flowOf(emptyList())

    override fun observe(target: ReminderTarget): Flow<List<ReminderSpec>> = flowOf(emptyList())

    override suspend fun replace(target: ReminderTarget, specs: List<ReminderSpec>): Outcome<Unit> =
        Outcome.Success(Unit)
}

private class MemoryCalendarLinks : ProjectCalendarLinkRepository {
    val values = MutableStateFlow<Map<ProjectCalendarEventReference, String>>(emptyMap())

    override fun observeProjects(): Flow<List<ProjectCalendarProject>> = flowOf(emptyList())

    override fun observeProjectEventLinks(projectId: String): Flow<List<ProjectCalendarLink>> =
        values.map { all ->
            all.filterValues { it == projectId }.keys.map { ProjectCalendarLink(it.encode(), it) }
        }

    override fun observeProjectId(reference: ProjectCalendarEventReference): Flow<String?> =
        values.map { it[reference] }

    override suspend fun setProject(reference: ProjectCalendarEventReference, projectId: String?): Outcome<Unit> {
        values.value = if (projectId == null) values.value - reference else values.value + (reference to projectId)
        return Outcome.Success(Unit)
    }
}

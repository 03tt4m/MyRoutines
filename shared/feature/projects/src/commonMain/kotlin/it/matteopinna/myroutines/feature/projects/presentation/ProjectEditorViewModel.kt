package it.matteopinna.myroutines.feature.projects.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.project.ProjectCalendarLink
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.projects.domain.LinkedGoal
import it.matteopinna.myroutines.feature.projects.domain.ProjectDetailsRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectEntry
import it.matteopinna.myroutines.feature.projects.domain.ProjectHistoryItem
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.domain.ProjectOverview
import it.matteopinna.myroutines.feature.projects.domain.ProjectRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectTime
import it.matteopinna.myroutines.feature.projects.domain.ProjectWeek
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.docs_open_error
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomValues
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskActions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** One project: its fields in a draft saved with "Salva", its tasks saved as they change. */
class ProjectEditorViewModel(
    private val projectId: String,
    private val projects: ProjectRepository,
    private val tasks: TaskRepository,
    labels: LabelRepository,
    clock: Clock,
    private val zones: ZoneProvider,
    dependencies: DependencyRepository,
    private val details: ProjectDetailsRepository,
    fields: CustomFieldRepository,
    private val templates: TemplateRepository,
    calendarLinks: ProjectCalendarLinkRepository,
    private val parentCompletion: ParentCompletionSettings,
    private val prefill: InboxDraft? = null,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val actions = TaskActions(tasks, dependencies, parentCompletion, queue, viewModelScope)
    internal val customValues = CustomValues(fields, projectId, FieldScope.PROJECT, queue, viewModelScope)
    private val mutableDraft = MutableStateFlow<Project?>(null)
    val draft: StateFlow<Project?> = mutableDraft
    val today: LocalDate = clock.today(zones.current())
    val isNew: Boolean get() = projectId.isBlank()

    private val streams =
        ProjectEditorStreams(
            projectId,
            projects,
            labels,
            clock,
            zones,
            details,
            calendarLinks,
            mutableDraft,
            today,
            viewModelScope,
        )
    internal val linkActions = ProjectLinkActions(projectId, details, calendarLinks, queue, viewModelScope)
    private val milestoneActions = ProjectMilestoneActions(projectId, tasks, details, queue, viewModelScope)
    internal val tagActions =
        ProjectTagActions(projectId, labels, streams.stored, queue, viewModelScope) { id ->
            update { it.copy(categoryId = id) }
        }

    val projectTasks: StateFlow<List<Task>> = streams.projectTasks

    /** Live progress, which the draft does not track. */
    val stored: StateFlow<Project?> = streams.stored
    val categories: StateFlow<List<Label>> = streams.categories

    /** Ledger time on the project: all of it and the last seven days. */
    val time: StateFlow<ProjectTime> = streams.time

    /** Where the project stands, from its saved fields and tasks (not the draft being edited). */
    val overview: StateFlow<ProjectOverview?> = streams.overview
    val milestones: StateFlow<List<ProjectMilestone>> = streams.milestones
    val links: StateFlow<List<ProjectLink>> = streams.links
    val calendarEventLinks: StateFlow<List<ProjectCalendarLink>> = streams.calendarEventLinks
    val goals: StateFlow<List<LinkedGoal>> = streams.goals
    val entries: StateFlow<List<ProjectEntry>> = streams.entries
    val routines: StateFlow<List<RoutineChoice>> = streams.routines
    val history: StateFlow<List<ProjectHistoryItem>> = streams.history
    val tags: StateFlow<List<Label>> = streams.tags

    /** Where the project can sit: open projects that are neither this one nor inside it. */
    val parents: StateFlow<List<Project>> = streams.parents

    /** Projects directly inside this one. */
    val subprojects: StateFlow<List<Project>> = streams.subprojects

    /** The last weeks of Ledger time and completed tasks, oldest first. */
    val weeks: StateFlow<List<ProjectWeek>> = streams.weeks

    init {
        viewModelScope.launch {
            mutableDraft.value =
                if (isNew) {
                    Project(id = "", name = prefill?.title.orEmpty(), notes = prefill?.notes.orEmpty())
                } else {
                    projects.observe(projectId).first()
                }
        }
    }

    fun update(transform: (Project) -> Project) = mutableDraft.update { it?.let(transform) }

    fun save(onSaved: (String) -> Unit) {
        val current = mutableDraft.value ?: return
        viewModelScope.launch {
            when (val outcome = projects.save(current)) {
                is Outcome.Success<String> -> {
                    if (isNew) mutableDraft.value = Project(id = "", name = "")
                    onSaved(outcome.value)
                }

                is Outcome.Failure -> {
                    queue.reportProjectFailure(outcome)
                }
            }
        }
    }

    /** Changing the state is saved at once, like closing a task. */
    fun setState(state: ProjectState) {
        update { it.copy(state = state) }
        if (!isNew) save {}
    }

    fun delete(onDeleted: () -> Unit) {
        if (isNew) return onDeleted()
        viewModelScope.launch {
            val outcome = projects.delete(projectId)
            if (outcome is Outcome.Success<*>) onDeleted() else queue.reportFailure(outcome)
        }
    }

    fun toggleTask(task: Task) = actions.toggleCompleted(task)

    fun addTaskTo(title: String, milestoneId: String?) = milestoneActions.addTask(title, milestoneId)

    fun addMilestone(title: String) = milestoneActions.addMilestone(title)

    fun saveMilestone(milestone: ProjectMilestone) = milestoneActions.saveMilestone(milestone)

    fun setReached(milestone: ProjectMilestone, reached: Boolean) = milestoneActions.setReached(milestone, reached)

    fun deleteMilestone(milestone: ProjectMilestone) = milestoneActions.deleteMilestone(milestone)

    /** Copies the project as it is saved now into a new template. */
    fun saveAsTemplate(name: String, description: String) {
        if (isNew) return
        customValues.flush()
        viewModelScope.launch {
            queue.saveProjectTemplate(templates, projectId, name, description)
        }
    }

    fun reportOpenFailure() {
        viewModelScope.launch { queue.send(UserMessage(Res.string.docs_open_error)) }
    }
}

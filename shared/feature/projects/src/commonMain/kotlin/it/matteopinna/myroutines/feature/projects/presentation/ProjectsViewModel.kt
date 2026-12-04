package it.matteopinna.myroutines.feature.projects.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarLink
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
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
import it.matteopinna.myroutines.feature.projects.domain.analysisStart
import it.matteopinna.myroutines.feature.projects.domain.normalizeUrl
import it.matteopinna.myroutines.feature.projects.domain.parentCandidates
import it.matteopinna.myroutines.feature.projects.domain.projectOverview
import it.matteopinna.myroutines.feature.projects.domain.projectWeeks
import it.matteopinna.myroutines.feature.projects.domain.titleFromUrl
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
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomValues
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskActions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

private const val RECENT_DAYS = 7

/** Entries shown in the project's Registro. */
internal const val LOG_LIMIT = 50L

/** Lines shown in the project Storico. */
internal const val HISTORY_LIMIT = 100

data class ProjectsUiState(
    val open: List<Project>,
    val closed: List<Project>,
    val categories: List<Label>,
)

class ProjectsViewModel(
    projects: ProjectRepository,
    labels: LabelRepository,
    private val templates: TemplateRepository,
    clock: Clock,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    val today: LocalDate = clock.today()

    val state: StateFlow<ProjectsUiState?> =
        combine(projects.observeAll(), labels.observeCategories()) { all, categories ->
            val (open, closed) = all.partition { it.state.isOpen }
            ProjectsUiState(open, closed, categories)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val projectTemplates: StateFlow<List<ItemTemplate>> =
        templates
            .observe(TemplateKind.PROJECT)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun createFromTemplate(template: ItemTemplate, name: String, start: LocalDate, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            when (val outcome = templates.createProject(template.id, name, start)) {
                is Outcome.Success -> onCreated(outcome.value)
                is Outcome.Failure -> queue.send(UserMessage(Res.string.template_error))
            }
        }
    }
}

/** One project: its fields in a draft saved with "Salva", its tasks saved as they change. */
class ProjectEditorViewModel(
    private val projectId: String,
    private val projects: ProjectRepository,
    private val tasks: TaskRepository,
    private val labels: LabelRepository,
    clock: Clock,
    dependencies: DependencyRepository,
    private val details: ProjectDetailsRepository,
    fields: CustomFieldRepository,
    private val templates: TemplateRepository,
    private val calendarLinks: ProjectCalendarLinkRepository,
    private val parentCompletion: ParentCompletionSettings,
    private val prefill: InboxDraft? = null,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    internal val actions = TaskActions(tasks, dependencies, parentCompletion, queue, viewModelScope)
    internal val customValues = CustomValues(fields, projectId, FieldScope.PROJECT, queue, viewModelScope)
    private val mutableDraft = MutableStateFlow<Project?>(null)
    val draft: StateFlow<Project?> = mutableDraft
    val today: LocalDate = clock.today()
    val isNew: Boolean get() = projectId.isBlank()

    val projectTasks: StateFlow<List<Task>> =
        (if (isNew) flowOf(emptyList()) else projects.observeTasks(projectId))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Live progress, which the draft does not track. */
    val stored: StateFlow<Project?> =
        (if (isNew) flowOf(null) else projects.observe(projectId))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val categories: StateFlow<List<Label>> =
        labels.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Ledger time on the project: all of it and the last seven days. */
    val time: StateFlow<ProjectTime> =
        (
            if (isNew) {
                flowOf(ProjectTime.NONE)
            } else {
                projects.observeTime(projectId, (clock.now() - RECENT_DAYS.days).toEpochMilliseconds())
            }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ProjectTime.NONE)

    /** Where the project stands, from its saved fields and tasks (not the draft being edited). */
    val overview: StateFlow<ProjectOverview?> =
        combine(stored, projectTasks) { project, list ->
            project?.let { projectOverview(it, list, today) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private fun <T> live(empty: T, source: () -> Flow<T>): StateFlow<T> =
        (if (isNew) flowOf(empty) else source())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), empty)

    val milestones: StateFlow<List<ProjectMilestone>> = live(emptyList()) { details.observeMilestones(projectId) }
    val links: StateFlow<List<ProjectLink>> = live(emptyList()) { details.observeLinks(projectId) }
    val calendarEventLinks: StateFlow<List<ProjectCalendarLink>> =
        live(emptyList()) { calendarLinks.observeProjectEventLinks(projectId) }
    val goals: StateFlow<List<LinkedGoal>> = live(emptyList()) { details.observeGoals(projectId) }
    val entries: StateFlow<List<ProjectEntry>> = live(emptyList()) { details.observeEntries(projectId, LOG_LIMIT) }
    val routines: StateFlow<List<RoutineChoice>> = live(emptyList()) { details.observeRoutines() }
    val history: StateFlow<List<ProjectHistoryItem>> =
        live(emptyList()) { details.observeHistory(projectId, HISTORY_LIMIT) }

    val tags: StateFlow<List<Label>> =
        labels.observeTags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val allProjects: StateFlow<List<Project>> =
        projects.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Where the project can sit: open projects that are neither this one nor inside it. */
    val parents: StateFlow<List<Project>> =
        combine(allProjects, mutableDraft) { all, draft ->
            parentCandidates(projectId, all).filter { it.state.isOpen || it.id == draft?.parentId }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Projects directly inside this one. */
    val subprojects: StateFlow<List<Project>> =
        live(emptyList()) { allProjects.map { all -> all.filter { it.parentId == projectId } } }

    /** The last weeks of Ledger time and completed tasks, oldest first. */
    val weeks: StateFlow<List<ProjectWeek>> =
        live(emptyList()) {
            val zone = TimeZone.currentSystemDefault()
            val since = analysisStart(today).atStartOfDayIn(zone).toEpochMilliseconds()
            combine(details.observeEntryTimes(projectId, since), projects.observeTasks(projectId)) { times, list ->
                projectWeeks(times, list, today, zone)
            }
        }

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
                    val error = outcome.error
                    when {
                        error is AppError.Validation && error.field == "name" -> {
                            queue.send(
                                UserMessage(Res.string.project_error_name),
                            )
                        }

                        error is AppError.Validation && error.field == "parent" -> {
                            queue.send(UserMessage(Res.string.project_error_parent))
                        }

                        error is AppError.Validation -> {
                            queue.send(UserMessage(Res.string.project_error_dates))
                        }

                        else -> {
                            queue.reportFailure(outcome)
                        }
                    }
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

    fun addTaskTo(title: String, milestoneId: String?) {
        if (title.isBlank() || isNew) return
        viewModelScope.launch {
            queue.reportFailure(
                tasks.create(TaskDetails(title = title, projectId = projectId, milestoneId = milestoneId)),
            )
        }
    }

    fun addMilestone(title: String) = saveMilestone(ProjectMilestone(id = "", projectId = projectId, title = title))

    fun saveMilestone(milestone: ProjectMilestone) {
        if (isNew) return
        viewModelScope.launch {
            when (val outcome = details.saveMilestone(milestone)) {
                is Outcome.Failure -> {
                    if (outcome.error is AppError.Validation) {
                        queue.send(UserMessage(Res.string.milestone_error_title))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }

                is Outcome.Success<*> -> {}
            }
        }
    }

    fun setReached(milestone: ProjectMilestone, reached: Boolean) {
        viewModelScope.launch { queue.reportFailure(details.setReached(milestone.id, reached)) }
    }

    fun deleteMilestone(milestone: ProjectMilestone) {
        viewModelScope.launch { queue.reportFailure(details.deleteMilestone(milestone.id)) }
    }

    /** Adds a link from what the user typed; false (with a message) when the address is not valid. */
    fun addLink(title: String, address: String): Boolean {
        val url = normalizeUrl(address)
        if (url == null || isNew) {
            viewModelScope.launch { queue.send(UserMessage(Res.string.docs_error_url)) }
            return false
        }
        val name = title.trim().ifEmpty { titleFromUrl(url) }
        viewModelScope.launch { queue.reportFailure(details.addUrl(projectId, name, url)) }
        return true
    }

    /** Changes a link; false (with a message) when the new address is not valid. */
    fun updateLink(link: ProjectLink, title: String, address: String?): Boolean {
        val url = address?.let(::normalizeUrl)
        if (address != null && url == null) {
            viewModelScope.launch { queue.send(UserMessage(Res.string.docs_error_url)) }
            return false
        }
        val name = title.trim().ifEmpty { url?.let(::titleFromUrl) ?: link.title }
        viewModelScope.launch { queue.reportFailure(details.updateLink(link.id, name, url)) }
        return true
    }

    fun linkRoutine(routine: RoutineChoice) {
        if (isNew) return
        viewModelScope.launch { queue.reportFailure(details.addRoutine(projectId, routine.id)) }
    }

    fun removeLink(link: ProjectLink) {
        viewModelScope.launch { queue.reportFailure(details.deleteLink(link.id)) }
    }

    fun linkCalendarEvent(reference: ProjectCalendarEventReference) {
        if (isNew) return
        viewModelScope.launch { queue.reportFailure(calendarLinks.setProject(reference, projectId)) }
    }

    fun unlinkCalendarEvent(reference: ProjectCalendarEventReference) {
        if (isNew) return
        viewModelScope.launch { queue.reportFailure(calendarLinks.setProject(reference, null)) }
    }

    fun toggleTag(tag: Label) {
        val current =
            stored.value
                ?.tags
                .orEmpty()
                .map { it.id }
                .toSet()
        setTags(if (tag.id in current) current - tag.id else current + tag.id)
    }

    /** Links the tag with this name, creating it when it does not exist yet. */
    fun addTag(name: String) {
        if (name.isBlank() || isNew) return
        viewModelScope.launch {
            when (val outcome = labels.tagNamed(name)) {
                is Outcome.Success<String> -> {
                    setTags(
                        stored.value
                            ?.tags
                            .orEmpty()
                            .map { it.id }
                            .toSet() + outcome.value,
                    )
                }

                is Outcome.Failure -> {
                    queue.reportFailure(outcome)
                }
            }
        }
    }

    /** Creates a new category with this name and saves it. The list is refreshed via the categories flow. */
    fun addCategory(name: String) {
        if (name.isBlank() || isNew) return
        viewModelScope.launch {
            when (val outcome = labels.saveCategory(Label("", name, 0))) {
                is Outcome.Success -> {}

                is Outcome.Failure -> {
                    queue.reportFailure(outcome)
                }
            }
        }
    }

    private fun setTags(ids: Set<String>) {
        if (isNew) return
        viewModelScope.launch { queue.reportFailure(labels.setProjectTags(projectId, ids)) }
    }

    /** Copies the project as it is saved now into a new template. */
    fun saveAsTemplate(name: String, description: String) {
        if (isNew) return
        customValues.flush()
        viewModelScope.launch {
            when (val outcome = templates.saveProject(projectId, name, description)) {
                is Outcome.Success<*> -> {
                    queue.send(UserMessage(Res.string.template_saved))
                }

                is Outcome.Failure -> {
                    if (outcome.error is AppError.Validation) {
                        queue.send(UserMessage(Res.string.template_error_name))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }
            }
        }
    }

    fun reportOpenFailure() {
        viewModelScope.launch { queue.send(UserMessage(Res.string.docs_open_error)) }
    }
}

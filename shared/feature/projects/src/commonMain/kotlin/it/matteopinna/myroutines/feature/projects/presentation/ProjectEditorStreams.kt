package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.core.project.ProjectCalendarLink
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.projects.domain.ChecklistChoice
import it.matteopinna.myroutines.feature.projects.domain.LinkedGoal
import it.matteopinna.myroutines.feature.projects.domain.ProjectDetailsRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectEntry
import it.matteopinna.myroutines.feature.projects.domain.ProjectFamily
import it.matteopinna.myroutines.feature.projects.domain.ProjectHistoryItem
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.domain.ProjectOverview
import it.matteopinna.myroutines.feature.projects.domain.ProjectRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectTime
import it.matteopinna.myroutines.feature.projects.domain.ProjectWeek
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.projects.domain.analysisStart
import it.matteopinna.myroutines.feature.projects.domain.descendantsOf
import it.matteopinna.myroutines.feature.projects.domain.parentCandidates
import it.matteopinna.myroutines.feature.projects.domain.projectFamily
import it.matteopinna.myroutines.feature.projects.domain.projectOverview
import it.matteopinna.myroutines.feature.projects.domain.projectWeeks
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

private const val RECENT_DAYS = 7

/** Entries shown in the project's Registro. */
internal const val LOG_LIMIT = 50L

/** Lines shown in the project Storico. */
internal const val HISTORY_LIMIT = 100

/** Everything the editor of one project reads; a new project has nothing stored yet. */
internal class ProjectEditorStreams(
    private val projectId: String,
    projects: ProjectRepository,
    labels: LabelRepository,
    clock: Clock,
    private val zones: ZoneProvider,
    private val details: ProjectDetailsRepository,
    calendarLinks: ProjectCalendarLinkRepository,
    draft: StateFlow<Project?>,
    today: LocalDate,
    private val scope: CoroutineScope,
) {
    private val isNew: Boolean = projectId.isBlank()

    val projectTasks: StateFlow<List<Task>> =
        (if (isNew) flowOf(emptyList()) else projects.observeTasks(projectId))
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Live progress, which the draft does not track. */
    val stored: StateFlow<Project?> =
        (if (isNew) flowOf(null) else projects.observe(projectId))
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val categories: StateFlow<List<Label>> =
        labels.observeCategories().stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Ledger time on the project: all of it and the last seven days. */
    val time: StateFlow<ProjectTime> =
        (
            if (isNew) {
                flowOf(ProjectTime.NONE)
            } else {
                projects.observeTime(projectId, (clock.now() - RECENT_DAYS.days).toEpochMilliseconds())
            }
        ).stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ProjectTime.NONE)

    /** Where the project stands, from its saved fields and tasks (not the draft being edited). */
    val overview: StateFlow<ProjectOverview?> =
        combine(stored, projectTasks) { project, list ->
            project?.let { projectOverview(it, list, today) }
        }.stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private fun <T> live(empty: T, source: () -> Flow<T>): StateFlow<T> =
        (if (isNew) flowOf(empty) else source())
            .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), empty)

    val milestones: StateFlow<List<ProjectMilestone>> = live(emptyList()) { details.observeMilestones(projectId) }
    val links: StateFlow<List<ProjectLink>> = live(emptyList()) { details.observeLinks(projectId) }
    val calendarEventLinks: StateFlow<List<ProjectCalendarLink>> =
        live(emptyList()) { calendarLinks.observeProjectEventLinks(projectId) }
    val goals: StateFlow<List<LinkedGoal>> = live(emptyList()) { details.observeGoals(projectId) }
    val entries: StateFlow<List<ProjectEntry>> = live(emptyList()) { details.observeEntries(projectId, LOG_LIMIT) }
    val routines: StateFlow<List<RoutineChoice>> = live(emptyList()) { details.observeRoutines() }
    val checklists: StateFlow<List<ChecklistChoice>> = live(emptyList()) { details.observeChecklists() }
    val history: StateFlow<List<ProjectHistoryItem>> =
        live(emptyList()) { details.observeHistory(projectId, HISTORY_LIMIT) }

    val tags: StateFlow<List<Label>> =
        labels.observeTags().stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val allProjects: StateFlow<List<Project>> =
        projects.observeAll().stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Where the project can sit: open projects that are neither this one nor inside it. */
    val parents: StateFlow<List<Project>> =
        combine(allProjects, draft) { all, draft ->
            parentCandidates(projectId, all).filter { it.state.isOpen || it.id == draft?.parentId }
        }.stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Projects directly inside this one. */
    val subprojects: StateFlow<List<Project>> =
        live(emptyList()) { allProjects.map { all -> all.filter { it.parentId == projectId } } }

    /** The project with its sub-projects; null when it has none. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val family: StateFlow<ProjectFamily?> =
        live(null) {
            allProjects.flatMapLatest { all ->
                val inside = descendantsOf(projectId, all)
                val own = all.firstOrNull { it.id == projectId }
                if (own == null || inside.isEmpty()) {
                    flowOf(null)
                } else {
                    val members = listOf(own) + all.filter { it.id in inside }
                    combine(members.map { projects.observeTasks(it.id) }) { projectFamily(members, it.toList()) }
                }
            }
        }

    /** The last weeks of Ledger time and completed tasks, oldest first. */
    val weeks: StateFlow<List<ProjectWeek>> =
        live(emptyList()) {
            val zone = zones.current()
            val since = analysisStart(today).atStartOfDayIn(zone).toEpochMilliseconds()
            combine(details.observeEntryTimes(projectId, since), projects.observeTasks(projectId)) { times, list ->
                projectWeeks(times, list, today, zone)
            }
        }
}

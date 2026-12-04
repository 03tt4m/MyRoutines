package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.designsystem.component.Selection
import it.matteopinna.myroutines.feature.tasks.domain.BatchPreview
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.SavedTaskView
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskGroup
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskTimeline
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.domain.moveTargets
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Shows only the tasks of one project or with one tag. */
sealed interface TaskFilter {
    data class ByProject(
        val id: String,
    ) : TaskFilter

    data class ByTag(
        val id: String,
    ) : TaskFilter
}

data class TasksUiState(
    val today: LocalDate,
    val groups: List<TaskGroup>,
    /** Open projects: filters, batch moves and board moves. */
    val projects: List<Project> = emptyList(),
    /** Every project by id, closed ones too, for the titles of the project groups. */
    val projectNames: Map<String, Project> = emptyMap(),
    val grouping: TaskGrouping = TaskGrouping.DATE,
    val layout: TaskLayout = TaskLayout.LIST,
    val tags: List<Label> = emptyList(),
    val filter: TaskFilter? = null,
    val view: TaskView = TaskView.ALL,
    val fit: FitFilter = FitFilter(),
    /** Contexts and energy levels some task has: the only ones worth a chip. */
    val contexts: List<WorkContext> = emptyList(),
    val energies: List<Energy> = emptyList(),
    val schedule: ScheduleFilter = ScheduleFilter(),
    /** Which schedule chips have at least one task behind them. */
    val hasOpportunistic: Boolean = false,
    val hasNotStarted: Boolean = false,
    val difficulties: List<Int> = emptyList(),
    val customFieldChoices: List<TaskCustomFieldChoices> = emptyList(),
    val customFieldFilters: CustomFieldFilters = CustomFieldFilters(),
    val customFieldGroupingId: String? = null,
    /** At least one task exists, whatever the view and the filter show. */
    val hasTasks: Boolean = groups.isNotEmpty(),
    val selection: Selection = Selection.NONE,
    /** A batch waiting for the user's confirmation. */
    val preview: BatchPreview? = null,
    val savedViews: List<SavedTaskView> = emptyList(),
    /** The saved view whose setup is on screen, if any. */
    val activeSavedView: SavedTaskView? = null,
    /** Only with the Timeline layout: the window of days and the bars in it. */
    val timeline: TaskTimeline? = null,
) {
    val isEmpty: Boolean get() = groups.isEmpty()

    val visibleTasks: List<Task> get() = groups.flatMap { it.tasks }

    /** Groups the task can be moved to on the board; empty when the grouping is derived (date, duration). */
    fun moveTargetsOf(task: Task): List<GroupKey> = moveTargets(task, grouping, projects.map { it.id })

    val selectedTasks: List<Task> get() = visibleTasks.filter { selection.isSelected(it.id) }
}

data class TaskCustomFieldOption(
    val value: String,
    val label: String,
)

data class TaskCustomFieldChoices(
    val field: CustomField,
    val options: List<TaskCustomFieldOption>,
)

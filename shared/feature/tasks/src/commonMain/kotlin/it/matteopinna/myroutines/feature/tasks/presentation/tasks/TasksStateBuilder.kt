package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.designsystem.component.Selection
import it.matteopinna.myroutines.feature.tasks.domain.BatchPreview
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.DIFFICULTY_RANGE
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.SavedTaskView
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.domain.TimelineWindow
import it.matteopinna.myroutines.feature.tasks.domain.buildTimeline
import it.matteopinna.myroutines.feature.tasks.domain.groupTasksBy
import it.matteopinna.myroutines.feature.tasks.domain.matching
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Selection, pending batch and the device's way of showing the list, combined in one flow. */
internal data class Shown(
    val selection: Selection,
    val preview: BatchPreview?,
    val grouping: TaskGrouping,
    val customFieldGroupingId: String?,
    val layout: TaskLayout,
)

internal data class TasksData(
    val tasks: List<Task>,
    val projects: List<Project>,
    val tags: List<Label>,
)

internal data class CustomData(
    val fields: List<CustomField>,
    val values: Map<String, Map<String, String>>,
    val links: List<LinkChoice>,
)

/** What the user picked: view, filter and fit, plus the saved views and the timeline position. */
internal data class PickedControls(
    val filter: TaskFilter?,
    val view: TaskView,
    val fit: FitFilter,
    val customFieldFilters: CustomFieldFilters,
    val schedule: ScheduleFilter,
)

internal data class Picked(
    val controls: PickedControls,
    val saved: List<SavedTaskView>,
    val timeline: TimelinePosition,
)

/** Null start is "from today"; the screen sets how many days fit. */
internal data class TimelinePosition(
    val start: LocalDate? = null,
    val days: Int = DEFAULT_TIMELINE_DAYS,
)

internal const val DEFAULT_TIMELINE_DAYS = 7

/** The list as the screen shows it: pure, the same inputs and day always give the same state. */
internal fun buildTasksState(
    data: TasksData,
    custom: CustomData,
    chosen: Picked,
    display: Shown,
    today: LocalDate,
): TasksUiState {
    val (tasks, all, tags) = data
    val (controls, saved, position) = chosen
    val (picked, pending, grouping, storedCustomFieldGroupingId, layout) = display
    val (current, shownView, chosenFit, chosenCustomFilters, chosenSchedule) = controls
    val open = all.filter { it.state.isOpen }
    val fields = customFieldState(custom, grouping, storedCustomFieldGroupingId, chosenCustomFilters)
    val valid = current.stillExisting(all, tags)
    val shown = tasks.matching(valid)
    val validFit = chosenFit.validFor(tasks)
    val validSchedule = chosenSchedule.validFor(tasks, today)
    val groups =
        groupTasksBy(
            shown.filter {
                shownView.includes(it) &&
                    validFit.includes(it) &&
                    validSchedule.includes(it, today) &&
                    fields.filters.includes(fields.valuesByTask[it.id].orEmpty())
            },
            today,
            fields.effectiveGrouping,
            all.map { it.id },
            fields.grouping,
        )
    val visible = groups.flatMapTo(mutableSetOf()) { group -> group.tasks.map { it.id } }
    val setup =
        setupOf(
            valid,
            shownView,
            validFit,
            fields.filters,
            fields.effectiveGrouping,
            fields.groupingId,
            layout,
            validSchedule,
        )
    return TasksUiState(
        today = today,
        groups = groups,
        projects = open,
        projectNames = all.associateBy { it.id },
        grouping = fields.effectiveGrouping,
        layout = layout,
        tags = tags,
        filter = valid,
        view = shownView,
        fit = validFit,
        contexts = WorkContext.entries.filter { value -> tasks.any { it.context == value } },
        energies = Energy.entries.filter { value -> tasks.any { it.energy == value } },
        schedule = validSchedule,
        hasOpportunistic = tasks.any { it.opportunistic },
        hasNotStarted = tasks.any { it.hasNotStarted(today) },
        difficulties = DIFFICULTY_RANGE.filter { value -> tasks.any { it.difficulty == value } },
        customFieldChoices = fields.choices,
        customFieldFilters = fields.filters,
        customFieldGroupingId = fields.groupingId,
        hasTasks = tasks.isNotEmpty(),
        // Tasks that left the list (deleted, filtered out) leave the selection too.
        selection = picked.retainOnly(visible),
        preview = pending?.takeIf { p -> p.affected.any { it.id in visible } },
        savedViews = saved,
        activeSavedView = saved.matching(setup),
        timeline =
            if (layout == TaskLayout.TIMELINE) {
                buildTimeline(groups, TimelineWindow(position.start ?: today, position.days), today)
            } else {
                null
            },
    )
}

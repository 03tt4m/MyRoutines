package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.designsystem.component.Selection
import it.matteopinna.myroutines.feature.tasks.domain.BatchPreview
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldGrouping
import it.matteopinna.myroutines.feature.tasks.domain.DIFFICULTY_RANGE
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.domain.ListSetup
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
import kotlinx.coroutines.flow.first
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
    val (fields, storedValues, links) = custom
    val (controls, saved, position) = chosen
    val (picked, pending, grouping, storedCustomFieldGroupingId, layout) = display
    val (current, shownView, chosenFit, chosenCustomFilters, chosenSchedule) = controls
    val open = all.filter { it.state.isOpen }
    val valuesByTask = withCalculatedValues(fields, storedValues)
    val customFieldChoices = taskCustomFieldChoices(fields, valuesByTask, links)
    val customFieldGroupingId =
        storedCustomFieldGroupingId
            ?.takeIf { id -> customFieldChoices.any { it.field.id == id } }
            .takeIf { grouping == TaskGrouping.CUSTOM_FIELD }
    val effectiveGrouping =
        if (grouping == TaskGrouping.CUSTOM_FIELD && customFieldGroupingId == null) {
            TaskGrouping.DATE
        } else {
            grouping
        }
    val customFieldGrouping =
        customFieldGroupingId?.let { fieldId ->
            val choices = customFieldChoices.first { it.field.id == fieldId }
            CustomFieldGrouping(
                fieldId = fieldId,
                valuesByTask =
                    valuesByTask
                        .mapNotNull { (taskId, values) ->
                            values[fieldId]?.let { taskId to it }
                        }.toMap(),
                valueOrder = choices.options.map { it.value },
            )
        }
    val availableCustomValues =
        customFieldChoices.associate { choices ->
            choices.field.id to choices.options.mapTo(mutableSetOf()) { it.value }
        }
    val validCustomFilters = chosenCustomFilters.validFor(availableCustomValues)
    // A filter on something deleted meanwhile shows everything again.
    val valid =
        when (current) {
            is TaskFilter.ByProject -> current.takeIf { f -> all.any { it.id == f.id } }
            is TaskFilter.ByTag -> current.takeIf { f -> tags.any { it.id == f.id } }
            null -> null
        }
    val shown =
        when (valid) {
            is TaskFilter.ByProject -> tasks.filter { it.projectId == valid.id }
            is TaskFilter.ByTag -> tasks.filter { task -> task.tags.any { it.id == valid.id } }
            null -> tasks
        }
    val validFit = chosenFit.validFor(tasks)
    val validSchedule = chosenSchedule.validFor(tasks, today)
    val groups =
        groupTasksBy(
            shown.filter {
                shownView.includes(it) &&
                    validFit.includes(it) &&
                    validSchedule.includes(it, today) &&
                    validCustomFilters.includes(valuesByTask[it.id].orEmpty())
            },
            today,
            effectiveGrouping,
            all.map { it.id },
            customFieldGrouping,
        )
    val visible = groups.flatMapTo(mutableSetOf()) { group -> group.tasks.map { it.id } }
    val setup =
        setupOf(
            valid,
            shownView,
            validFit,
            validCustomFilters,
            effectiveGrouping,
            customFieldGroupingId,
            layout,
            validSchedule,
        )
    return TasksUiState(
        today = today,
        groups = groups,
        projects = open,
        projectNames = all.associateBy { it.id },
        grouping = effectiveGrouping,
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
        customFieldChoices = customFieldChoices,
        customFieldFilters = validCustomFilters,
        customFieldGroupingId = customFieldGroupingId,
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

internal fun setupOf(
    filter: TaskFilter?,
    view: TaskView,
    fit: FitFilter,
    customFieldFilters: CustomFieldFilters,
    grouping: TaskGrouping,
    customFieldGroupingId: String?,
    layout: TaskLayout,
    schedule: ScheduleFilter,
) = ListSetup(
    view = view,
    projectId = (filter as? TaskFilter.ByProject)?.id,
    tagId = (filter as? TaskFilter.ByTag)?.id,
    fit = fit,
    customFieldFilters = customFieldFilters,
    grouping = grouping,
    customFieldGroupingId = customFieldGroupingId.takeIf { grouping == TaskGrouping.CUSTOM_FIELD },
    layout = layout,
    schedule = schedule,
)

private fun withCalculatedValues(
    fields: List<CustomField>,
    values: Map<String, Map<String, String>>,
): Map<String, Map<String, String>> =
    values.mapValues { (_, stored) ->
        val calculated =
            FieldValues
                .calculated(fields, stored)
                .mapNotNull { (fieldId, value) ->
                    value?.let { fieldId to FieldValues.plain(it) }
                }.toMap()
        stored + calculated
    }

private fun taskCustomFieldChoices(
    fields: List<CustomField>,
    values: Map<String, Map<String, String>>,
    links: List<LinkChoice>,
): List<TaskCustomFieldChoices> =
    fields.mapNotNull { field ->
        val present = values.values.mapNotNull { it[field.id] }.toSet()
        if (present.isEmpty()) return@mapNotNull null
        val ordered =
            when (field.kind) {
                FieldKind.SELECT -> {
                    field.options.filter { it in present }
                }

                FieldKind.BOOLEAN -> {
                    listOf(FieldValues.TRUE, FieldValues.FALSE).filter { it in present }
                }

                FieldKind.NUMBER, FieldKind.DURATION, FieldKind.PERCENTAGE, FieldKind.RATING, FieldKind.CALCULATED -> {
                    present.sortedBy { it.toDoubleOrNull() ?: Double.POSITIVE_INFINITY }
                }

                else -> {
                    present.sortedBy(String::lowercase)
                }
            }
        TaskCustomFieldChoices(
            field = field,
            options =
                ordered.map { value ->
                    TaskCustomFieldOption(
                        value = value,
                        label =
                            if (field.kind == FieldKind.LINK) {
                                links.firstOrNull { it.id == value }?.title ?: value
                            } else {
                                value
                            },
                    )
                },
        )
    }

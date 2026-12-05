package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldGrouping
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping

/** The custom-field side of the list: what can be chosen, and the grouping and filters that still make sense. */
internal data class CustomFieldState(
    val valuesByTask: Map<String, Map<String, String>>,
    val choices: List<TaskCustomFieldChoices>,
    val groupingId: String?,
    val effectiveGrouping: TaskGrouping,
    val grouping: CustomFieldGrouping?,
    val filters: CustomFieldFilters,
)

internal fun customFieldState(
    custom: CustomData,
    grouping: TaskGrouping,
    storedGroupingId: String?,
    chosenFilters: CustomFieldFilters,
): CustomFieldState {
    val valuesByTask = withCalculatedValues(custom.fields, custom.values)
    val choices = taskCustomFieldChoices(custom.fields, valuesByTask, custom.links)
    val groupingId =
        storedGroupingId
            ?.takeIf { id -> choices.any { it.field.id == id } }
            .takeIf { grouping == TaskGrouping.CUSTOM_FIELD }
    val effectiveGrouping =
        if (grouping == TaskGrouping.CUSTOM_FIELD && groupingId == null) TaskGrouping.DATE else grouping
    val available = choices.associate { choice -> choice.field.id to choice.options.mapTo(mutableSetOf()) { it.value } }
    return CustomFieldState(
        valuesByTask = valuesByTask,
        choices = choices,
        groupingId = groupingId,
        effectiveGrouping = effectiveGrouping,
        grouping = groupingId?.let { customGrouping(it, choices, valuesByTask) },
        filters = chosenFilters.validFor(available),
    )
}

private fun customGrouping(
    fieldId: String,
    choices: List<TaskCustomFieldChoices>,
    valuesByTask: Map<String, Map<String, String>>,
): CustomFieldGrouping =
    CustomFieldGrouping(
        fieldId = fieldId,
        valuesByTask = valuesByTask.mapNotNull { (taskId, values) -> values[fieldId]?.let { taskId to it } }.toMap(),
        valueOrder = choices.first { it.field.id == fieldId }.options.map { it.value },
    )

/** A filter on something deleted meanwhile shows everything again. */
internal fun TaskFilter?.stillExisting(
    projects: List<Project>,
    tags: List<Label>,
): TaskFilter? =
    when (this) {
        is TaskFilter.ByProject -> takeIf { filter -> projects.any { it.id == filter.id } }
        is TaskFilter.ByTag -> takeIf { filter -> tags.any { it.id == filter.id } }
        null -> null
    }

internal fun List<Task>.matching(filter: TaskFilter?): List<Task> =
    when (filter) {
        is TaskFilter.ByProject -> filter { it.projectId == filter.id }
        is TaskFilter.ByTag -> filter { task -> task.tags.any { it.id == filter.id } }
        null -> this
    }

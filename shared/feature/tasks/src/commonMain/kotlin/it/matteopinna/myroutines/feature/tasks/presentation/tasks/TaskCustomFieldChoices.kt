package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.domain.ListSetup
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import kotlinx.coroutines.flow.map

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

internal fun withCalculatedValues(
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

internal fun taskCustomFieldChoices(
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

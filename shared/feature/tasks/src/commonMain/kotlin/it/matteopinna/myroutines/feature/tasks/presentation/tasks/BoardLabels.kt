package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.DurationBucket
import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskSection
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.batch_no_project
import it.matteopinna.myroutines.feature.tasks.resources.custom_field_group_empty
import it.matteopinna.myroutines.feature.tasks.resources.duration_LONG
import it.matteopinna.myroutines.feature.tasks.resources.duration_NONE
import it.matteopinna.myroutines.feature.tasks.resources.duration_QUICK
import it.matteopinna.myroutines.feature.tasks.resources.duration_SHORT
import it.matteopinna.myroutines.feature.tasks.resources.group_closed
import it.matteopinna.myroutines.feature.tasks.resources.group_priority_none
import it.matteopinna.myroutines.feature.tasks.resources.grouping_CUSTOM_FIELD
import it.matteopinna.myroutines.feature.tasks.resources.grouping_DATE
import it.matteopinna.myroutines.feature.tasks.resources.grouping_DURATION
import it.matteopinna.myroutines.feature.tasks.resources.grouping_PRIORITY
import it.matteopinna.myroutines.feature.tasks.resources.grouping_PROJECT
import it.matteopinna.myroutines.feature.tasks.resources.grouping_STATE
import it.matteopinna.myroutines.feature.tasks.resources.layout_BOARD
import it.matteopinna.myroutines.feature.tasks.resources.layout_LIST
import it.matteopinna.myroutines.feature.tasks.resources.layout_TIMELINE
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import it.matteopinna.myroutines.feature.tasks.presentation.editor.label as stateLabel

/** The title of a group, in the list as a section header and on the board as a column title. */
@Composable
internal fun groupTitle(
    key: GroupKey,
    projects: Map<String, Project>,
    customFieldChoices: List<TaskCustomFieldChoices> = emptyList(),
): String =
    when (key) {
        is GroupKey.Date -> {
            stringResource(key.section.label())
        }

        is GroupKey.ByPriority -> {
            if (key.priority == Priority.NONE) {
                stringResource(Res.string.group_priority_none)
            } else {
                stringResource(key.priority.label())
            }
        }

        is GroupKey.ByProject -> {
            key.projectId?.let { projects[it]?.name } ?: stringResource(Res.string.batch_no_project)
        }

        is GroupKey.ByDuration -> {
            stringResource(key.bucket.label())
        }

        is GroupKey.ByState -> {
            stringResource(key.state.stateLabel())
        }

        is GroupKey.ByCustomField -> {
            key.value?.let { value ->
                customFieldChoices
                    .firstOrNull { it.field.id == key.fieldId }
                    ?.options
                    ?.firstOrNull { it.value == value }
                    ?.label ?: value
            } ?: stringResource(Res.string.custom_field_group_empty)
        }

        GroupKey.Closed -> {
            stringResource(Res.string.group_closed)
        }
    }

/** Overdue stands out in red, as in the list; the other groups keep the quiet header colour. */
@Composable
internal fun groupColor(key: GroupKey): Color =
    if (key == GroupKey.Date(TaskSection.OVERDUE)) {
        AppTheme.semanticColors.negative
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

internal fun DurationBucket.label(): StringResource =
    when (this) {
        DurationBucket.QUICK -> Res.string.duration_QUICK
        DurationBucket.SHORT -> Res.string.duration_SHORT
        DurationBucket.LONG -> Res.string.duration_LONG
        DurationBucket.NONE -> Res.string.duration_NONE
    }

internal fun TaskGrouping.label(): StringResource =
    when (this) {
        TaskGrouping.DATE -> Res.string.grouping_DATE
        TaskGrouping.PRIORITY -> Res.string.grouping_PRIORITY
        TaskGrouping.PROJECT -> Res.string.grouping_PROJECT
        TaskGrouping.DURATION -> Res.string.grouping_DURATION
        TaskGrouping.STATE -> Res.string.grouping_STATE
        TaskGrouping.CUSTOM_FIELD -> Res.string.grouping_CUSTOM_FIELD
    }

internal fun TaskLayout.label(): StringResource =
    when (this) {
        TaskLayout.LIST -> Res.string.layout_LIST
        TaskLayout.BOARD -> Res.string.layout_BOARD
        TaskLayout.TIMELINE -> Res.string.layout_TIMELINE
    }

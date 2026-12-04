package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.label
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.custom_field_filter_all
import it.matteopinna.myroutines.feature.tasks.resources.custom_field_filter_no
import it.matteopinna.myroutines.feature.tasks.resources.custom_field_filter_yes
import it.matteopinna.myroutines.feature.tasks.resources.filter_all
import it.matteopinna.myroutines.feature.tasks.resources.filter_difficulty
import it.matteopinna.myroutines.feature.tasks.resources.filter_not_started
import it.matteopinna.myroutines.feature.tasks.resources.filter_opportunistic
import org.jetbrains.compose.resources.stringResource

// Rows above the task list: view, filters, context and energy, custom fields.

/** Views exclude each other, so they are segmented; the filters below narrow any of them. */
@Composable
internal fun ViewRow(selected: TaskView, onView: (TaskView) -> Unit) {
    val views = TaskView.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().widthIn(max = LayoutWidths.contentMax).padding(top = 8.dp)) {
        views.forEachIndexed { index, view ->
            SegmentedButton(
                selected = view == selected,
                onClick = { onView(view) },
                shape = SegmentedButtonDefaults.itemShape(index, views.size),
                icon = {},
                label = { Text(stringResource(view.label()), maxLines = 1) },
            )
        }
    }
}

/** Project and tag filters, shown only when there is something to filter by. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FilterRow(state: TasksUiState, onFilter: (TaskFilter?) -> Unit) {
    if (state.projects.isEmpty() && state.tags.isEmpty()) return
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        FilterChip(
            selected = state.filter == null,
            onClick = { onFilter(null) },
            label = { Text(stringResource(Res.string.filter_all)) },
        )
        state.projects.forEach { project ->
            val filter = TaskFilter.ByProject(project.id)
            FilterChip(
                selected = state.filter == filter,
                onClick = { onFilter(if (state.filter == filter) null else filter) },
                label = { Text(project.name) },
                leadingIcon = { ColorDot(labelColor(project.color)) },
            )
        }
        state.tags.forEach { tag ->
            val filter = TaskFilter.ByTag(tag.id)
            FilterChip(
                selected = state.filter == filter,
                onClick = { onFilter(if (state.filter == filter) null else filter) },
                label = { Text("#${tag.name}") },
            )
        }
    }
}

/** Context and energy chips (spec §3 Context and Energy views), only for values some task has. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FitRow(state: TasksUiState, onFit: (FitFilter) -> Unit) {
    if (state.contexts.isEmpty() && state.energies.isEmpty()) return
    val fit = state.fit
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        state.contexts.forEach { context ->
            FilterChip(
                selected = fit.context == context,
                onClick = { onFit(fit.copy(context = context.takeIf { fit.context != it })) },
                label = { Text(context.label()) },
            )
        }
        state.energies.forEach { energy ->
            FilterChip(
                selected = fit.energy == energy,
                onClick = { onFit(fit.copy(energy = energy.takeIf { fit.energy != it })) },
                label = { Text(energy.label()) },
            )
        }
    }
}

/** Schedule and effort chips (ADR 0019), only for what some task has. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScheduleRow(state: TasksUiState, onSchedule: (ScheduleFilter) -> Unit) {
    if (!state.hasOpportunistic && !state.hasNotStarted && state.difficulties.isEmpty()) return
    val schedule = state.schedule
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        if (state.hasOpportunistic) {
            FilterChip(
                selected = schedule.opportunisticOnly,
                onClick = { onSchedule(schedule.copy(opportunisticOnly = !schedule.opportunisticOnly)) },
                label = { Text(stringResource(Res.string.filter_opportunistic)) },
            )
        }
        if (state.hasNotStarted) {
            FilterChip(
                selected = schedule.notStartedOnly,
                onClick = { onSchedule(schedule.copy(notStartedOnly = !schedule.notStartedOnly)) },
                label = { Text(stringResource(Res.string.filter_not_started)) },
            )
        }
        state.difficulties.forEach { difficulty ->
            FilterChip(
                selected = schedule.difficulty == difficulty,
                onClick = { onSchedule(schedule.copy(difficulty = difficulty.takeIf { schedule.difficulty != it })) },
                label = { Text(stringResource(Res.string.filter_difficulty, difficulty)) },
            )
        }
    }
}

/** Custom field filters combine with each other and the other list filters. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomFieldFilterRow(
    choices: List<TaskCustomFieldChoices>,
    selected: CustomFieldFilters,
    onFilter: (CustomFieldFilters) -> Unit,
) {
    if (choices.isEmpty()) return
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        choices.forEach { choice ->
            val field = choice.field
            val selectedValue = selected.selected[field.id]
            val selectedOption = choice.options.firstOrNull { it.value == selectedValue }
            var expanded by rememberSaveable(field.id) { mutableStateOf(false) }
            Box {
                FilterChip(
                    selected = selectedOption != null,
                    onClick = { expanded = true },
                    label = {
                        Text(
                            if (selectedOption == null) {
                                field.name
                            } else {
                                "${field.name}: ${filterOptionLabel(field.kind, selectedOption)}"
                            },
                        )
                    },
                )
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.custom_field_filter_all)) },
                        onClick = {
                            expanded = false
                            onFilter(selected.select(field.id, null))
                        },
                    )
                    choice.options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(filterOptionLabel(field.kind, option)) },
                            onClick = {
                                expanded = false
                                onFilter(selected.select(field.id, option.value))
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun filterOptionLabel(
    kind: FieldKind,
    option: TaskCustomFieldOption,
): String =
    when {
        kind == FieldKind.BOOLEAN && option.value == FieldValues.TRUE -> {
            stringResource(Res.string.custom_field_filter_yes)
        }

        kind == FieldKind.BOOLEAN && option.value == FieldValues.FALSE -> {
            stringResource(Res.string.custom_field_filter_no)
        }

        else -> {
            option.label
        }
    }

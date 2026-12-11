package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.component.label
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.resources.Res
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
    SegmentedPills(
        options = views.map { stringResource(it.label()) },
        selected = views.indexOf(selected),
        onSelected = { onView(views[it]) },
        modifier = Modifier.widthIn(max = LayoutWidths.contentMax).fillMaxWidth().padding(top = 8.dp),
    )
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
            shape = MaterialTheme.shapes.small,
            selected = state.filter == null,
            onClick = { onFilter(null) },
            label = { Text(stringResource(Res.string.filter_all)) },
        )
        state.projects.forEach { project ->
            val filter = TaskFilter.ByProject(project.id)
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = state.filter == filter,
                onClick = { onFilter(if (state.filter == filter) null else filter) },
                label = { Text(project.name) },
                leadingIcon = { ColorDot(labelColor(project.color)) },
            )
        }
        state.tags.forEach { tag ->
            val filter = TaskFilter.ByTag(tag.id)
            FilterChip(
                shape = MaterialTheme.shapes.small,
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
                shape = MaterialTheme.shapes.small,
                selected = fit.context == context,
                onClick = { onFit(fit.copy(context = context.takeIf { fit.context != it })) },
                label = { Text(context.label()) },
            )
        }
        state.energies.forEach { energy ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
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
                shape = MaterialTheme.shapes.small,
                selected = schedule.opportunisticOnly,
                onClick = { onSchedule(schedule.copy(opportunisticOnly = !schedule.opportunisticOnly)) },
                label = { Text(stringResource(Res.string.filter_opportunistic)) },
            )
        }
        if (state.hasNotStarted) {
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = schedule.notStartedOnly,
                onClick = { onSchedule(schedule.copy(notStartedOnly = !schedule.notStartedOnly)) },
                label = { Text(stringResource(Res.string.filter_not_started)) },
            )
        }
        state.difficulties.forEach { difficulty ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = schedule.difficulty == difficulty,
                onClick = { onSchedule(schedule.copy(difficulty = difficulty.takeIf { schedule.difficulty != it })) },
                label = { Text(stringResource(Res.string.filter_difficulty, difficulty)) },
            )
        }
    }
}

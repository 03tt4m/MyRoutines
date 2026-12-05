package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.templates.FromTemplateButton
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplateMenu
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.action_select
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new_placeholder
import org.jetbrains.compose.resources.stringResource

/** Callbacks of the header controls: view, filters, display and selection. */
internal class HeaderActions(
    val onView: (TaskView) -> Unit,
    val onFilter: (TaskFilter?) -> Unit,
    val onFit: (FitFilter) -> Unit,
    val onSchedule: (ScheduleFilter) -> Unit,
    val onCustomFieldFilters: (CustomFieldFilters) -> Unit,
    val onGrouping: (TaskGrouping) -> Unit,
    val onCustomFieldGrouping: (String) -> Unit,
    val onLayout: (TaskLayout) -> Unit,
    val onStartSelecting: () -> Unit,
    val templateMenu: TemplateMenu,
)

@Composable
internal fun ListHeader(
    title: String,
    state: TasksUiState?,
    onAdd: (String) -> Unit,
    actions: HeaderActions,
    savedViewActions: SavedViewActions,
) {
    Column {
        PageHeader(title = title) {
            FromTemplateButton(actions.templateMenu)
            // The timeline has no rows to pick, so no selection there.
            val canSelect = state != null && !state.isEmpty && state.layout != TaskLayout.TIMELINE
            if (canSelect && state?.selection?.active != true) {
                TextButton(onClick = actions.onStartSelecting) { Text(stringResource(Res.string.action_select)) }
            }
        }
        CaptureField(
            placeholder = stringResource(Res.string.tasks_new_placeholder),
            actionLabel = stringResource(Res.string.tasks_new),
            onSubmit = onAdd,
            modifier = Modifier.fillMaxWidth().widthIn(max = LayoutWidths.contentMax),
        )
        if (state != null && state.hasTasks) {
            SavedViewsRow(state.savedViews, state.activeSavedView, savedViewActions)
        }
        if (state != null && state.hasTasks) ViewRow(state.view, actions.onView)
        if (state != null) FilterRow(state, actions.onFilter)
        if (state != null) FitRow(state, actions.onFit)
        if (state != null) ScheduleRow(state, actions.onSchedule)
        if (state != null) {
            CustomFieldFilterRow(state.customFieldChoices, state.customFieldFilters, actions.onCustomFieldFilters)
        }
        if (state != null && state.hasTasks) {
            DisplayRow(
                grouping = state.grouping,
                layout = state.layout,
                customFieldChoices = state.customFieldChoices,
                customFieldGroupingId = state.customFieldGroupingId,
                onGrouping = actions.onGrouping,
                onCustomFieldGrouping = actions.onCustomFieldGrouping,
                onLayout = actions.onLayout,
            )
        }
        Spacer(Modifier.height(AppTheme.spacing.cardGap))
    }
}

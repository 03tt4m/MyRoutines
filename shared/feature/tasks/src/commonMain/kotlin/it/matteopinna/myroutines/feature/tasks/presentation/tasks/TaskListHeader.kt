package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.templates.FromTemplateButton
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.action_select
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new_placeholder
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ListHeader(
    title: String,
    state: TasksUiState?,
    onAdd: (String) -> Unit,
    actions: HeaderActions,
    savedViewActions: SavedViewActions,
    query: String = "",
    onQuery: (String) -> Unit = {},
) {
    Column {
        PageHeader(title = title) {
            FromTemplateButton(actions.templateMenu)
            // The timeline has no rows to pick, so no selection there.
            val canSelect = state != null && !state.isEmpty && state.layout != TaskLayout.TIMELINE
            if (canSelect && state?.selection?.active != true) {
                TextButton(onClick = actions.onStartSelecting) { Text(stringResource(Res.string.action_select)) }
            }
            Button(onClick = actions.onNew) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(stringResource(Res.string.tasks_new), Modifier.padding(start = ButtonDefaults.IconSpacing))
            }
        }
        if (state != null) {
            FilterPanel {
                if (state.hasTasks) TaskSearchField(query, onQuery)
                if (state.hasTasks) {
                    SavedViewsRow(state.savedViews, state.activeSavedView, savedViewActions)
                }
                if (state.hasTasks) ViewRow(state.view, actions.onView)
                FilterRow(state, actions.onFilter)
                var open by rememberSaveable { mutableStateOf(state.extraFilterCount() > 0) }
                FiltersToggle(state.extraFilterCount()) { open = !open }
                if (open) {
                    FitRow(state, actions.onFit)
                    ScheduleRow(state, actions.onSchedule)
                    CustomFieldFilterRow(
                        state.customFieldChoices,
                        state.customFieldFilters,
                        actions.onCustomFieldFilters,
                    )
                }
                if (state.hasTasks) {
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
            }
        }
        CaptureField(
            placeholder = stringResource(Res.string.tasks_new_placeholder),
            actionLabel = stringResource(Res.string.tasks_new),
            onSubmit = onAdd,
            modifier = Modifier.fillMaxWidth().widthIn(max = LayoutWidths.contentMax),
        )
        Spacer(Modifier.height(AppTheme.spacing.cardGap))
    }
}

/** Search and filters in one tonal card with a hairline border, as in the mockups. */
@Composable
private fun FilterPanel(content: @Composable () -> Unit) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .widthIn(
                    max = LayoutWidths.contentMax,
                ).padding(bottom = AppTheme.spacing.cardGap),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            Modifier.padding(AppTheme.spacing.cardGap),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            content()
        }
    }
}

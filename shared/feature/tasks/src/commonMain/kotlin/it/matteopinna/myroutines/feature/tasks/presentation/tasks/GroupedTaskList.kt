package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.key
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.SwipeAction
import it.matteopinna.myroutines.designsystem.component.SwipeActionRow
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.designsystem.theme.itemMotion
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.tasks_empty
import it.matteopinna.myroutines.feature.tasks.resources.tasks_view_empty
import org.jetbrains.compose.resources.stringResource

/** The plain list: one section per group, with swipe actions on touch screens. */
@Composable
internal fun GroupedTaskList(
    state: TasksUiState?,
    selectedId: String?,
    header: @Composable () -> Unit,
    actions: TaskListActions,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    val swipeEnabled = AppTheme.platformStyle == PlatformStyle.MOBILE && state?.selection?.active != true
    LazyColumn(
        modifier = modifier,
        contentPadding =
            PaddingValues(
                start = spacing.pageHorizontal,
                end = spacing.pageHorizontal,
                bottom = 96.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
    ) {
        item(key = "header") { header() }
        when {
            state == null -> {
                Unit
            }

            state.isEmpty -> {
                val text = if (state.hasTasks) Res.string.tasks_view_empty else Res.string.tasks_empty
                item(key = "empty") { EmptyState(stringResource(text)) }
            }

            else -> {
                state.groups.forEach { group ->
                    item(key = "section-${group.key}") {
                        SectionHeader(
                            text = groupTitle(group.key, state.projectNames, state.customFieldChoices),
                            color = groupColor(group.key),
                        )
                    }
                    items(group.tasks, key = { it.id }) { task ->
                        SwipeableTaskRow(task, state, selectedId, swipeEnabled, actions, itemMotion())
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeableTaskRow(
    task: Task,
    state: TasksUiState,
    selectedId: String?,
    swipeEnabled: Boolean,
    actions: TaskListActions,
    modifier: Modifier,
) {
    SwipeActionRow(
        modifier = modifier,
        enabled = swipeEnabled,
        start =
            SwipeAction(
                icon = if (task.isCompleted) Icons.Rounded.Refresh else Icons.Rounded.Done,
                color = AppTheme.semanticColors.positive,
                onTrigger = { actions.onSwipeToggle(task) },
            ),
        end = SwipeAction(Icons.Rounded.Delete, AppTheme.semanticColors.negative) { actions.onDelete(task) },
    ) {
        TaskRow(
            task = task,
            today = state.today,
            onToggle = { actions.onToggle(task) },
            onOpen = { actions.onOpen(task) },
            selected = task.id == selectedId,
            selecting = state.selection.active,
            picked = state.selection.isSelected(task.id),
            onPick = { actions.onPick(task) },
            onDelete = { actions.onDelete(task) },
        )
    }
}

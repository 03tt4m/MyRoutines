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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import it.matteopinna.myroutines.feature.tasks.domain.CompletedPeriod
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.tasks_empty
import it.matteopinna.myroutines.feature.tasks.resources.tasks_view_empty
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock

/** The plain list: one section per group, with swipe actions on touch screens. */
@Composable
internal fun GroupedTaskList(
    state: TasksUiState?,
    selectedId: String?,
    header: @Composable () -> Unit,
    actions: TaskListActions,
    modifier: Modifier = Modifier,
    searching: Boolean = false,
) {
    var toggled by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val clock = koinInject<Clock>()
    val now = remember(state) { clock.now() }
    val open =
        CompletedSections(
            toggled.mapTo(mutableSetOf()) { CompletedPeriod.valueOf(it) },
            all = searching || state?.selection?.active == true,
        ) { period -> toggled = if (period.name in toggled) toggled - period.name else toggled + period.name }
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
                    // What is closed but not completed (cancelled, archived) keeps its own section.
                    val rest =
                        if (group.listsCompleted) {
                            group.tasks.filterNot { it.state == TaskState.COMPLETED }
                        } else {
                            group.tasks
                        }
                    if (group.listsCompleted) {
                        completedSections(group, now, open) { task ->
                            SwipeableTaskRow(task, state, selectedId, swipeEnabled, actions, itemMotion())
                        }
                    }
                    if (rest.isNotEmpty()) {
                        item(key = "section-${group.key}") {
                            SectionHeader(
                                text = groupTitle(group.key, state.projectNames, state.customFieldChoices),
                                color = groupColor(group.key),
                            )
                        }
                        items(rest, key = { it.id }) { task ->
                            SwipeableTaskRow(task, state, selectedId, swipeEnabled, actions, itemMotion())
                        }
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

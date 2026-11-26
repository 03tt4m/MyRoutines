package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskSection
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskEditor
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_select_hint
import it.matteopinna.myroutines.feature.tasks.resources.filter_all
import it.matteopinna.myroutines.feature.tasks.resources.section_asap
import it.matteopinna.myroutines.feature.tasks.resources.section_completed
import it.matteopinna.myroutines.feature.tasks.resources.section_no_date
import it.matteopinna.myroutines.feature.tasks.resources.section_overdue
import it.matteopinna.myroutines.feature.tasks.resources.section_today
import it.matteopinna.myroutines.feature.tasks.resources.section_upcoming
import it.matteopinna.myroutines.feature.tasks.resources.tasks_empty
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new_placeholder
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val LIST_DETAIL_FROM = 1000.dp
private val LIST_MAX_WIDTH = 580.dp

/**
 * Wide window: list on the left, editor of the selected task on the right (style guide "elenco e dettaglio").
 * Narrow window or phone: the editor replaces the list, and back returns to it.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TasksScreen(
    title: String,
    modifier: Modifier = Modifier,
    openTaskId: String? = null,
    onOpenTaskHandled: () -> Unit = {},
    onStartTimer: (String) -> Unit = {},
) {
    val viewModel = koinViewModel<TasksViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    // A task opened from elsewhere (Oggi) becomes the selection once.
    LaunchedEffect(openTaskId) {
        if (openTaskId != null) {
            selectedId = openTaskId
            onOpenTaskHandled()
        }
    }
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= LIST_DETAIL_FROM
        val listWidth = minOf(maxWidth * 0.46f, LIST_MAX_WIDTH)
        val list: @Composable (Modifier) -> Unit = { listModifier ->
            TaskList(
                title = title,
                state = state,
                selectedId = selectedId.takeIf { wide },
                onAdd = { viewModel.add(it) },
                onToggle = viewModel::toggleCompleted,
                onOpen = { selectedId = it.id },
                onFilter = viewModel::setFilter,
                modifier = listModifier,
            )
        }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                list(Modifier.width(listWidth).fillMaxHeight())
                Box(Modifier.weight(1f).fillMaxHeight().padding(start = AppTheme.spacing.cardGap)) {
                    val id = selectedId
                    if (id == null) {
                        EmptyState(stringResource(Res.string.editor_select_hint), Modifier.padding(top = 72.dp))
                    } else {
                        TaskEditor(
                            taskId = id,
                            onClose = { selectedId = null },
                            onOpenSubtask = { selectedId = it },
                            onStartTimer = onStartTimer,
                        )
                    }
                }
            }
        } else {
            val id = selectedId
            if (id == null) {
                list(Modifier.fillMaxSize())
            } else {
                BackHandler { selectedId = null }
                TaskEditor(
                    taskId = id,
                    onClose = { selectedId = null },
                    onOpenSubtask = { selectedId = it },
                    onStartTimer = onStartTimer,
                )
            }
        }
    }
}

@Composable
private fun TaskList(
    title: String,
    state: TasksUiState?,
    selectedId: String?,
    onAdd: (String) -> Unit,
    onToggle: (Task) -> Unit,
    onOpen: (Task) -> Unit,
    onFilter: (TaskFilter?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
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
        item(key = "header") {
            Column {
                PageHeader(title = title)
                CaptureField(
                    placeholder = stringResource(Res.string.tasks_new_placeholder),
                    actionLabel = stringResource(Res.string.tasks_new),
                    onSubmit = onAdd,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                )
                if (state != null) FilterRow(state, onFilter)
                Spacer(Modifier.height(spacing.cardGap))
            }
        }
        when {
            state == null -> {
                Unit
            }

            state.isEmpty -> {
                item(key = "empty") { EmptyState(stringResource(Res.string.tasks_empty)) }
            }

            else -> {
                state.sections.forEach { (section, tasks) ->
                    item(key = "section-${section.name}") {
                        SectionHeader(
                            text = stringResource(section.label()),
                            color =
                                if (section == TaskSection.OVERDUE) {
                                    AppTheme.semanticColors.negative
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }
                    items(tasks, key = { it.id }) { task ->
                        TaskRow(
                            task = task,
                            today = state.today,
                            onToggle = { onToggle(task) },
                            onOpen = { onOpen(task) },
                            selected = task.id == selectedId,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

internal fun TaskSection.label(): StringResource =
    when (this) {
        TaskSection.OVERDUE -> Res.string.section_overdue
        TaskSection.TODAY -> Res.string.section_today
        TaskSection.ASAP -> Res.string.section_asap
        TaskSection.UPCOMING -> Res.string.section_upcoming
        TaskSection.NO_DATE -> Res.string.section_no_date
        TaskSection.COMPLETED -> Res.string.section_completed
    }

/** Project and tag filters, shown only when there is something to filter by. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterRow(state: TasksUiState, onFilter: (TaskFilter?) -> Unit) {
    if (state.projects.isEmpty() && state.tags.isEmpty()) return
    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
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

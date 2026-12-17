package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SelectAllShortcut
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplateMenu

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TaskList(
    title: String,
    state: TasksUiState?,
    selectedId: String?,
    templateMenu: TemplateMenu,
    actions: TaskListActions,
    modifier: Modifier = Modifier,
) {
    val selecting = state?.selection?.active == true
    // Esc / back leaves selection mode first, before leaving the page.
    BackHandler(enabled = selecting, onBack = actions.onClearSelection)
    SelectAllShortcut(actions.onSelectAll)
    Box(modifier.listShortcuts(selecting, actions)) {
        TaskListContent(title, state, selectedId, templateMenu, actions, Modifier.fillMaxSize())
        if (state != null && selecting) {
            TaskSelectionBar(
                count = state.selection.count,
                today = state.today,
                projects = state.projects,
                onAction = actions.onBatch,
                onSelectAll = actions.onSelectAll,
                onClose = actions.onClearSelection,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        val preview = state?.preview
        if (state != null && preview != null) {
            BatchPreviewDialog(preview, state.today, state.projects, actions.onConfirmBatch, actions.onDismissBatch)
        }
    }
}

/**
 * Windows shortcuts of the list: Ctrl+A selects all, Delete asks to delete the selection. Ctrl+A is read after
 * the focused control, so a text field keeps selecting its own text.
 */
private fun Modifier.listShortcuts(selecting: Boolean, actions: TaskListActions): Modifier =
    onKeyEvent { event ->
        val used = event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.A
        if (used) actions.onSelectAll()
        used
    }.onPreviewKeyEvent { event ->
        val used = selecting && event.type == KeyEventType.KeyDown && event.key == Key.Delete
        if (used) actions.onBatch(BatchAction.Delete)
        used
    }

/** The header and, under it, the list, board or timeline the user chose. */
@Composable
private fun TaskListContent(
    title: String,
    state: TasksUiState?,
    selectedId: String?,
    templateMenu: TemplateMenu,
    actions: TaskListActions,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(state, query) { state?.matching(query) }
    val header: @Composable () -> Unit = {
        ListHeader(
            title,
            shown,
            actions.onAdd,
            HeaderActions(
                actions.onView,
                actions.onFilter,
                actions.onFit,
                actions.onSchedule,
                actions.onCustomFieldFilters,
                actions.onGrouping,
                actions.onCustomFieldGrouping,
                actions.onLayout,
                actions.onStartSelecting,
                actions.onNew,
                templateMenu,
            ),
            actions.savedViews,
            query,
            { query = it },
        )
    }
    val fullWidthLayout = shown?.takeUnless { it.isEmpty }?.layout
    when {
        shown != null && fullWidthLayout == TaskLayout.TIMELINE -> {
            FullWidthLayout(header, modifier) {
                TaskTimelineView(
                    state = shown,
                    selectedId = selectedId,
                    actions = actions.timeline,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }

        shown != null && fullWidthLayout == TaskLayout.BOARD -> {
            FullWidthLayout(header, modifier) {
                TaskBoard(
                    state = shown,
                    selectedId = selectedId,
                    actions =
                        BoardActions(
                            actions.onToggle,
                            actions.onOpen,
                            actions.onPick,
                            actions.onDelete,
                            actions.onMove,
                        ),
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = 80.dp),
                )
            }
        }

        else -> {
            GroupedTaskList(shown, selectedId, header, actions, modifier, searching = query.isNotBlank())
        }
    }
}

@Composable
private fun FullWidthLayout(
    header: @Composable () -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier) {
        Box(Modifier.padding(horizontal = AppTheme.spacing.pageHorizontal)) { header() }
        content()
    }
}

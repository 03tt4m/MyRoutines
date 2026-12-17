package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.presentation.editor.ConfirmTaskDelete
import it.matteopinna.myroutines.feature.tasks.presentation.templates.RepeatEndDialog
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplateMenu
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.tasks_new
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val BOARD_EDITOR_WIDTH = 480.dp

private val TRAIL_SAVER = listSaver<List<String>, String>(save = { it }, restore = { it })

/**
 * The editor is a page of its own on every window and phone (Stitch mockups): it replaces the list,
 * and back returns to it.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TasksScreen(
    title: String,
    modifier: Modifier = Modifier,
    openTaskId: String? = null,
    onOpenTaskHandled: () -> Unit = {},
    openInForm: Boolean = false,
    onStartTimer: (String) -> Unit = {},
    filterProjectId: String? = null,
    onFilterHandled: () -> Unit = {},
) {
    val viewModel = koinViewModel<TasksViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val templates by viewModel.taskTemplates.collectAsStateWithLifecycle()
    var trail by rememberSaveable(stateSaver = TRAIL_SAVER) { mutableStateOf(emptyList<String>()) }
    val selectedId = trail.lastOrNull()
    // A task made with "Nuova attività" is opened straight in its form; Annulla there removes it again.
    var newId by rememberSaveable { mutableStateOf<String?>(null) }
    var editId by rememberSaveable { mutableStateOf<String?>(null) }
    var writing by remember { mutableStateOf(false) }
    val open: (String?) -> Unit = { trail = listOfNotNull(it) }
    // A task opened from elsewhere (Oggi) becomes the selection once.
    // A project page asked for its tasks: the list opens filtered on it, with the device's board or timeline.
    LaunchedEffect(filterProjectId) {
        if (filterProjectId != null) {
            viewModel.setFilter(TaskFilter.ByProject(filterProjectId))
            onFilterHandled()
        }
    }
    LaunchedEffect(openTaskId) {
        if (openTaskId != null) {
            open(openTaskId)
            editId = openTaskId.takeIf { openInForm }
            onOpenTaskHandled()
        }
    }
    var repeating by remember { mutableStateOf<ItemTemplate?>(null) }
    repeating?.let { template ->
        RepeatEndDialog(viewModel.today, onDismiss = { repeating = null }) { until ->
            repeating = null
            viewModel.addFromTemplate(template, until) { open(it) }
        }
    }
    var deleting by remember { mutableStateOf<Task?>(null) }
    deleting?.let { task -> ConfirmTaskDelete(task.title, { deleting = null }) { viewModel.delete(task) } }
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)
    ParentCompletionDialog(viewModel.actions)
    StateReasonDialog(viewModel.actions)

    BoxWithConstraints(modifier.fillMaxSize()) {
        val newTitle = stringResource(Res.string.tasks_new)
        val list: @Composable (Modifier) -> Unit = { listModifier ->
            TaskList(
                title = title,
                state = state,
                selectedId = selectedId.takeIf { maxWidth >= LayoutWidths.wideFrom },
                templateMenu =
                    TemplateMenu(templates) { template ->
                        if (template.summary.repeats) {
                            repeating = template
                        } else {
                            viewModel.addFromTemplate(template) { open(it) }
                        }
                    },
                actions =
                    taskListActions(
                        viewModel,
                        select = { open(it) },
                        onNew = {
                            viewModel.add(newTitle) { id ->
                                newId = id
                                open(id)
                            }
                        },
                        onDelete = { deleting = it },
                    ),
                modifier = listModifier,
            )
        }
        val editor =
            SelectedTask(trail, { trail = it }, onStartTimer, newId, { newId = null }, { writing = it }, editId) {
                editId = null
            }
        if (selectedId == null && writing) writing = false
        val full = state?.layout?.let { it != TaskLayout.LIST } == true
        val wide = maxWidth >= LayoutWidths.wideFrom
        when {
            wide && full -> FullWidthPanes(list, editor, minOf(maxWidth * 0.4f, BOARD_EDITOR_WIDTH), writing)
            wide -> ListAndDetailPanes(list, editor, minOf(maxWidth * 0.46f, LayoutWidths.listMax), writing)
            else -> SinglePane(list, editor)
        }
    }
}

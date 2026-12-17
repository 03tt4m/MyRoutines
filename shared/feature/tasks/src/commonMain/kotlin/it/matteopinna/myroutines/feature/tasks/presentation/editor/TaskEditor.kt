package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.BypassDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.ParentCompletionDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.StateReasonDialog
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** One task: its page, and the form that "Modifica" opens (saved with "Salva"). */
@Composable
fun TaskEditor(
    taskId: String,
    onClose: () -> Unit,
    onOpenSubtask: (String) -> Unit,
    modifier: Modifier = Modifier,
    onStartTimer: (String) -> Unit = {},
    isNew: Boolean = false,
    onCreated: () -> Unit = {},
    onEditingChange: (Boolean) -> Unit = {},
    /** Opens straight in the form, for a task that still has to be filled in. */
    startInForm: Boolean = false,
    onFormStarted: () -> Unit = {},
) {
    val viewModel = koinViewModel<TaskEditorViewModel>(key = "task-editor-$taskId") { parametersOf(taskId) }
    val task by viewModel.task.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)
    ParentCompletionDialog(viewModel.actions)
    StateReasonDialog(viewModel.actions)

    val ready = task != null
    LaunchedEffect(taskId, isNew, startInForm, ready) {
        if ((isNew || startInForm) && ready) {
            viewModel.startEdit()
            if (startInForm) onFormStarted()
        }
    }
    val editing = draft
    LaunchedEffect(editing != null) { onEditingChange(editing != null) }
    val loaded = task ?: return
    if (editing == null) {
        TaskPage(viewModel, loaded, onClose, onOpenSubtask, onStartTimer, modifier)
    } else {
        TaskFormPage(viewModel, loaded, editing, modifier, isNew, onCreated, onClose)
    }
}

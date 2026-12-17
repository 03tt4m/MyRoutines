package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The messages of the task page of [taskId], also after the page is closed: "Annulla" of a saved series or of a
 * deleted task arrives when the page is already gone.
 */
@Composable
fun TaskMessages(taskId: String?) {
    var last by remember { mutableStateOf(taskId) }
    if (taskId != null) last = taskId
    val id = last ?: return
    ShowMessages(koinViewModel<TaskEditorViewModel>(key = "task-editor-$id") { parametersOf(id) }.messages)
}

/**
 * Deleting [taskId] from a page that is not the task's own, with the same questions. It stays on screen after
 * [taskId] goes back to null, so that the message with "Annulla" can still be shown.
 */
@Composable
fun TaskDeletion(taskId: String?, onDismiss: () -> Unit, onDeleted: () -> Unit) {
    var last by remember { mutableStateOf(taskId) }
    if (taskId != null) last = taskId
    val id = last ?: return
    val viewModel = koinViewModel<TaskEditorViewModel>(key = "task-editor-$id") { parametersOf(id) }
    ShowMessages(viewModel.messages)
    if (taskId == null) return
    val task by viewModel.task.collectAsStateWithLifecycle()
    task?.let { TaskDeleteDialog(viewModel, it, onDismiss, onDeleted) }
}

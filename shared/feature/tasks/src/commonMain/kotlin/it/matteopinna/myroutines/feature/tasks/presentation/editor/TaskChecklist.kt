package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The checklist of one task on its own, for screens outside the task editor such as Focus. */
@Composable
fun TaskChecklist(
    taskId: String,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<TaskEditorViewModel>(key = "task-editor-$taskId") { parametersOf(taskId) }
    val checklist by viewModel.checklist.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    Column(modifier) {
        ChecklistSection(
            items = checklist,
            onAdd = viewModel::addChecklistItem,
            onToggle = viewModel::toggleChecklistItem,
            onMove = viewModel::moveChecklistItem,
            onDelete = viewModel::deleteChecklistItem,
        )
    }
}

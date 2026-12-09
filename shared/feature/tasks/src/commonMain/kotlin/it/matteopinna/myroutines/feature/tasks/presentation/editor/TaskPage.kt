package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.Task

/**
 * The task as it is, to read. Adding, changing or removing anything (fields, checklist, prerequisites,
 * subtasks) is "Modifica"; here the linked things can only be opened. The state is the task's real one.
 */
@Composable
internal fun TaskPage(
    viewModel: TaskEditorViewModel,
    task: Task,
    onClose: () -> Unit,
    onOpenSubtask: (String) -> Unit,
    onStartTimer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val subtasks by viewModel.subtasks.collectAsStateWithLifecycle()
    val spacing = AppTheme.spacing

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
                .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        TaskEditorHeader(viewModel, task, task.title, subtasks.isEmpty(), onClose, onStartTimer)
        Text(task.title, style = MaterialTheme.typography.titleLarge)
        TaskStatusRow(viewModel, task)
        TaskSummary(viewModel, task)
        DoneAtRow(viewModel, task)
        TaskReadSections(viewModel, onOpenSubtask)
        StateHistorySection(history = viewModel.stateHistory.collectAsStateWithLifecycle().value)
    }
}

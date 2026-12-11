package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.templates.DuplicateDialog
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplateNameDialog
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.close
import it.matteopinna.myroutines.feature.tasks.resources.duplicate_task_hint
import it.matteopinna.myroutines.feature.tasks.resources.duplicate_title
import it.matteopinna.myroutines.feature.tasks.resources.editor_delete
import it.matteopinna.myroutines.feature.tasks.resources.editor_start_timer
import it.matteopinna.myroutines.feature.tasks.resources.history_show
import it.matteopinna.myroutines.feature.tasks.resources.label_edit
import it.matteopinna.myroutines.feature.tasks.resources.task_make_independent
import it.matteopinna.myroutines.feature.tasks.resources.task_move_under
import it.matteopinna.myroutines.feature.tasks.resources.task_move_under_hint
import it.matteopinna.myroutines.feature.tasks.resources.template_save
import it.matteopinna.myroutines.feature.tasks.resources.template_save_task_hint
import org.jetbrains.compose.resources.stringResource

/** Back, timer, delete and the menu of the editor, with the dialogs the menu opens. */
@Composable
internal fun TaskEditorHeader(
    viewModel: TaskEditorViewModel,
    task: Task,
    title: String,
    hasNoSubtasks: Boolean,
    onClose: () -> Unit,
    onStartTimer: (String) -> Unit,
) {
    var savingTemplate by rememberSaveable { mutableStateOf(false) }
    var duplicating by rememberSaveable { mutableStateOf(false) }
    var pickingParent by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var showingHistory by rememberSaveable { mutableStateOf(false) }
    if (showingHistory) {
        val history by viewModel.stateHistory.collectAsStateWithLifecycle()
        StateHistoryDialog(history) { showingHistory = false }
    }
    if (deleting) ConfirmTaskDelete(task.title, { deleting = false }) { viewModel.delete(onDeleted = onClose) }
    val parentCandidates by viewModel.parentCandidates.collectAsStateWithLifecycle()
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
        }
        Row(Modifier.weight(1f)) {}
        if (task.state.isOpen) {
            TextButton(onClick = { onStartTimer(viewModel.taskId) }) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Text(stringResource(Res.string.editor_start_timer))
            }
        }
        TextButton(onClick = viewModel::startEdit) {
            Icon(Icons.Rounded.Edit, contentDescription = null)
            Text(stringResource(Res.string.label_edit))
        }
        IconButton(onClick = { deleting = true }) {
            Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.editor_delete))
        }
        MoreMenu(
            stringResource(Res.string.template_save),
            onSelect = { savingTemplate = true },
            extraItems =
                buildList {
                    add(stringResource(Res.string.history_show) to { showingHistory = true })
                    add(
                        stringResource(Res.string.duplicate_title) to {
                            duplicating = true
                        },
                    )
                    if (task.parentId != null) {
                        add(stringResource(Res.string.task_make_independent) to { viewModel.makeIndependent() })
                    }
                    if (task.parentId == null && hasNoSubtasks) {
                        add(stringResource(Res.string.task_move_under) to { pickingParent = true })
                    }
                },
        )
    }
    DuplicateDialog(
        open = duplicating,
        initialName = title,
        hint = stringResource(Res.string.duplicate_task_hint),
        onDismiss = { duplicating = false },
        onDuplicate = { name, date -> task(viewModel.taskId, name, date) },
    )
    if (savingTemplate) {
        TemplateNameDialog(
            title = stringResource(Res.string.template_save),
            hint = stringResource(Res.string.template_save_task_hint),
            initialName = title,
            onDismiss = { savingTemplate = false },
            onConfirm = { name, description ->
                savingTemplate = false
                viewModel.saveAsTemplate(name, description)
            },
        )
    }
    if (pickingParent) {
        ParentPickerDialog(
            candidates = parentCandidates,
            hint = stringResource(Res.string.task_move_under_hint),
            onDismiss = { pickingParent = false },
            onPick = { parent ->
                pickingParent = false
                viewModel.moveUnder(parent.id)
            },
        )
    }
}

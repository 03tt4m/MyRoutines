package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_checklist
import it.matteopinna.myroutines.feature.tasks.resources.editor_checklist_add
import it.matteopinna.myroutines.feature.tasks.resources.editor_move_down
import it.matteopinna.myroutines.feature.tasks.resources.editor_move_up
import it.matteopinna.myroutines.feature.tasks.resources.editor_remove
import it.matteopinna.myroutines.feature.tasks.resources.editor_subtask_add
import it.matteopinna.myroutines.feature.tasks.resources.editor_subtasks
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ChecklistSection(
    items: List<ChecklistItem>,
    onAdd: (String) -> Unit,
    onToggle: (ChecklistItem) -> Unit,
    onMove: (ChecklistItem, Int) -> Unit,
    onDelete: (ChecklistItem) -> Unit,
) {
    SectionHeader(stringResource(Res.string.editor_checklist))
    EditorCard {
        items.forEachIndexed { index, item ->
            val colors = MaterialTheme.colorScheme
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = item.done, onCheckedChange = { onToggle(item) })
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                    color = if (item.done) colors.onSurfaceVariant else colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onMove(item, -1) }, enabled = index > 0) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.editor_move_up))
                }
                IconButton(onClick = { onMove(item, 1) }, enabled = index < items.lastIndex) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(Res.string.editor_move_down),
                    )
                }
                IconButton(onClick = { onDelete(item) }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.editor_remove))
                }
            }
        }
        CaptureField(
            placeholder = stringResource(Res.string.editor_checklist_add),
            actionLabel = stringResource(Res.string.editor_checklist_add),
            onSubmit = onAdd,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun SubtasksSection(
    subtasks: List<Task>,
    today: LocalDate,
    onAdd: (String) -> Unit,
    onToggle: (Task) -> Unit,
    onOpen: (Task) -> Unit,
) {
    SectionHeader(stringResource(Res.string.editor_subtasks))
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
        subtasks.forEach { subtask ->
            TaskRow(task = subtask, today = today, onToggle = { onToggle(subtask) }, onOpen = { onOpen(subtask) })
        }
        CaptureField(
            placeholder = stringResource(Res.string.editor_subtask_add),
            actionLabel = stringResource(Res.string.editor_subtask_add),
            onSubmit = onAdd,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun LabeledRow(label: String, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        content()
    }
}

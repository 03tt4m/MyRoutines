package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.LocalLateTasks
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.action_delete
import it.matteopinna.myroutines.feature.tasks.resources.action_select
import it.matteopinna.myroutines.feature.tasks.resources.complete_task
import it.matteopinna.myroutines.feature.tasks.resources.select_task
import it.matteopinna.myroutines.feature.tasks.resources.task_ends_late
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskRow(
    task: Task,
    today: LocalDate,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    /** Multi-select mode: the checkbox picks the row instead of completing it, and a tap picks too. */
    selecting: Boolean = false,
    picked: Boolean = false,
    onPick: () -> Unit = {},
    /** False where a long press is taken by dragging the row. */
    longPressPicks: Boolean = true,
    /** Extra actions for screen readers, equivalent to the swipes. */
    onDelete: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val pickLabel = stringResource(Res.string.action_select)
    val deleteLabel = stringResource(Res.string.action_delete)
    val ctrlDown = LocalWindowInfo.current.keyboardModifiers.isCtrlPressed
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(if (selected || picked) colors.surfaceContainerHigh else colors.surfaceContainerLow)
                .then(
                    if (selected || picked) {
                        Modifier.border(1.dp, colors.primary, MaterialTheme.shapes.medium)
                    } else {
                        Modifier
                    },
                ).combinedClickable(
                    onClick = { if (selecting || ctrlDown) onPick() else onOpen() },
                    onLongClick = onPick.takeIf { longPressPicks },
                    onLongClickLabel = pickLabel.takeIf { longPressPicks },
                    role = Role.Button,
                ).semantics {
                    customActions = taskRowActions(pickLabel, onPick, deleteLabel, onDelete)
                }.padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val checkLabel =
            stringResource(if (selecting) Res.string.select_task else Res.string.complete_task, task.title)
        Checkbox(
            checked = if (selecting) picked else task.isCompleted,
            onCheckedChange = { if (selecting) onPick() else onToggle() },
            modifier = Modifier.semantics { contentDescription = checkLabel },
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.isCompleted) colors.onSurfaceVariant else colors.onSurface,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            TaskMetaLine(task, today)
            if (endsLate(task, today)) {
                Text(
                    stringResource(Res.string.task_ends_late),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.semanticColors.negative,
                )
            }
        }
        if (!task.isCompleted) PriorityTag(task.priority)
    }
}

/** Open, with a hard deadline it will not meet: found by the Planner, or already gone by. */
@Composable
private fun endsLate(task: Task, today: LocalDate): Boolean {
    if (!task.state.isOpen || !task.hardDeadline) return false
    val passed = task.dueDate?.let { it < today } == true
    return passed || task.id in LocalLateTasks.current
}

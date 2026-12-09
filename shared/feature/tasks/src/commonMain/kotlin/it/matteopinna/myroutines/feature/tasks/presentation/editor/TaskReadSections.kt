package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.DependencyLink
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.deps_needed_by
import it.matteopinna.myroutines.feature.tasks.resources.deps_waits_for
import it.matteopinna.myroutines.feature.tasks.resources.editor_checklist
import it.matteopinna.myroutines.feature.tasks.resources.editor_state
import it.matteopinna.myroutines.feature.tasks.resources.editor_subtasks
import org.jetbrains.compose.resources.stringResource

/**
 * The state the task really has, not one chosen by hand: finished or put aside as stored, waiting on an open
 * prerequisite is blocked, a day and a time make it planned, work under way is in progress.
 */
internal fun Task.realState(blocked: Boolean): TaskState =
    when {
        !state.isOpen || state == TaskState.IN_PROGRESS -> state
        blocked -> TaskState.BLOCKED
        plannedDate != null && plannedMinute != null -> TaskState.PLANNED
        state == TaskState.PLANNED || state == TaskState.BLOCKED -> TaskState.TODO
        else -> state
    }

@Composable
internal fun TaskStatusRow(viewModel: TaskEditorViewModel, task: Task) {
    val links by viewModel.links.collectAsStateWithLifecycle()
    val blocked = links.prerequisites.any { it.state.isOpen }
    EditorCard {
        LabeledRow(stringResource(Res.string.editor_state)) { Text(stringResource(task.realState(blocked).label())) }
    }
}

/** Checklist, prerequisites and subtasks to read: ticking and opening are allowed, adding and removing are not. */
@Composable
internal fun TaskReadSections(viewModel: TaskEditorViewModel, onOpenTask: (String) -> Unit) {
    val checklist by viewModel.checklist.collectAsStateWithLifecycle()
    val subtasks by viewModel.subtasks.collectAsStateWithLifecycle()
    val links by viewModel.links.collectAsStateWithLifecycle()
    if (checklist.isNotEmpty()) {
        SectionHeader(stringResource(Res.string.editor_checklist))
        EditorCard {
            checklist.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(item.done, { viewModel.checklistActions.events.onToggle(item.id, it) })
                    Text(item.title, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
    LinkedTasks(Res.string.deps_waits_for, links.prerequisites, onOpenTask)
    LinkedTasks(Res.string.deps_needed_by, links.dependents, onOpenTask)
    if (subtasks.isNotEmpty()) {
        SectionHeader(stringResource(Res.string.editor_subtasks))
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
            subtasks.forEach { subtask ->
                TaskRow(
                    task = subtask,
                    today = viewModel.today,
                    onToggle = { viewModel.toggleSubtask(subtask) },
                    onOpen = { onOpenTask(subtask.id) },
                )
            }
        }
    }
}

@Composable
private fun LinkedTasks(
    title: org.jetbrains.compose.resources.StringResource,
    links: List<DependencyLink>,
    onOpenTask: (String) -> Unit,
) {
    if (links.isEmpty()) return
    SectionHeader(stringResource(title))
    EditorCard {
        links.forEach { link ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.Button,
                    ) { onOpenTask(link.taskId) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(link.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(stringResource(link.state.label()), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

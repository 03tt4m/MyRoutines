package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.domain.ProjectTaskGrouping
import it.matteopinna.myroutines.feature.projects.domain.projectTaskSections
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.progress_of
import it.matteopinna.myroutines.feature.projects.resources.project_all_open
import it.matteopinna.myroutines.feature.projects.resources.project_group_by
import it.matteopinna.myroutines.feature.projects.resources.project_group_milestone
import it.matteopinna.myroutines.feature.projects.resources.project_group_none
import it.matteopinna.myroutines.feature.projects.resources.project_group_state
import it.matteopinna.myroutines.feature.projects.resources.project_no_milestone
import it.matteopinna.myroutines.feature.projects.resources.project_open_in_tasks
import it.matteopinna.myroutines.feature.projects.resources.project_open_in_tasks_hint
import it.matteopinna.myroutines.feature.projects.resources.project_tasks_closed
import it.matteopinna.myroutines.feature.projects.resources.project_tasks_empty
import it.matteopinna.myroutines.feature.projects.resources.tasks_new
import it.matteopinna.myroutines.feature.projects.resources.tasks_new_placeholder
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.editor.label
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private fun ProjectTaskGrouping.label(): StringResource =
    when (this) {
        ProjectTaskGrouping.MILESTONE -> Res.string.project_group_milestone
        ProjectTaskGrouping.STATE -> Res.string.project_group_state
        ProjectTaskGrouping.NONE -> Res.string.project_group_none
    }

/**
 * The project's tasks, split by milestone, by state or not at all; each milestone section has its own
 * field, so a task added there joins that milestone. Board and timeline open in Attività with this project.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProjectTasksPanel(
    tasks: List<Task>,
    milestones: List<ProjectMilestone>,
    progress: Progress?,
    today: LocalDate,
    onAdd: (title: String, milestoneId: String?) -> Unit,
    onToggle: (Task) -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenInTasks: () -> Unit,
    /** False when the page only shows the project: adding tasks is then "Modifica". */
    canEdit: Boolean = true,
) {
    var grouping by rememberSaveable { mutableStateOf(ProjectTaskGrouping.MILESTONE) }
    if (progress != null && progress.total > 0) {
        Text(
            stringResource(Res.string.progress_of, progress.done, progress.total),
            style = MaterialTheme.typography.bodyMedium,
        )
        LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
    }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        OutlinedButton(onClick = onOpenInTasks) {
            Text(stringResource(Res.string.project_open_in_tasks))
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.padding(start = ButtonDefaults.IconSpacing).size(ButtonDefaults.IconSize),
            )
        }
        Text(
            stringResource(Res.string.project_open_in_tasks_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.project_group_by),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(end = 8.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            ProjectTaskGrouping.entries.forEach { option ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = grouping == option,
                    onClick = { grouping = option },
                    label = { Text(stringResource(option.label())) },
                )
            }
        }
    }
    if (canEdit) {
        CaptureField(
            placeholder = stringResource(Res.string.tasks_new_placeholder),
            actionLabel = stringResource(Res.string.tasks_new),
            onSubmit = { onAdd(it, null) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    val sections = projectTaskSections(tasks, milestones, grouping)
    if (sections.isEmpty()) EmptyState(stringResource(Res.string.project_tasks_empty))
    sections.forEach { section ->
        val title =
            when {
                section.milestone != null -> section.milestone.title
                section.state != null -> stringResource(section.state.label())
                grouping == ProjectTaskGrouping.MILESTONE -> stringResource(Res.string.project_no_milestone)
                else -> stringResource(Res.string.project_all_open)
            }
        SectionHeader(title)
        section.tasks.forEach { task ->
            TaskRow(task = task, today = today, onToggle = { onToggle(task) }, onOpen = { onOpenTask(task.id) })
        }
        section.milestone?.takeIf { canEdit }?.let { milestone ->
            CaptureField(
                placeholder = stringResource(Res.string.tasks_new_placeholder),
                actionLabel = stringResource(Res.string.tasks_new),
                onSubmit = { onAdd(it, milestone.id) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    val closed = tasks.filterNot { it.state.isOpen }
    if (closed.isNotEmpty()) {
        SectionHeader(stringResource(Res.string.project_tasks_closed))
        closed.forEach { task ->
            TaskRow(task = task, today = today, onToggle = { onToggle(task) }, onOpen = { onOpenTask(task.id) })
        }
    }
}

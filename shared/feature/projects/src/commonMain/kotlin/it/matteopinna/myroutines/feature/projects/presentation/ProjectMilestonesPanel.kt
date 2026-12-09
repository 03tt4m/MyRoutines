package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.LocalSubPage
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.cancel
import it.matteopinna.myroutines.feature.projects.resources.delete
import it.matteopinna.myroutines.feature.projects.resources.milestone_add
import it.matteopinna.myroutines.feature.projects.resources.milestone_delete
import it.matteopinna.myroutines.feature.projects.resources.milestone_delete_text
import it.matteopinna.myroutines.feature.projects.resources.milestone_edit
import it.matteopinna.myroutines.feature.projects.resources.milestone_mark_reached
import it.matteopinna.myroutines.feature.projects.resources.milestone_new_placeholder
import it.matteopinna.myroutines.feature.projects.resources.milestone_no_tasks
import it.matteopinna.myroutines.feature.projects.resources.milestone_reached_count
import it.matteopinna.myroutines.feature.projects.resources.milestone_reopen
import it.matteopinna.myroutines.feature.projects.resources.milestone_status_late
import it.matteopinna.myroutines.feature.projects.resources.milestone_status_open
import it.matteopinna.myroutines.feature.projects.resources.milestone_status_reached
import it.matteopinna.myroutines.feature.projects.resources.milestone_status_ready
import it.matteopinna.myroutines.feature.projects.resources.milestones_empty
import it.matteopinna.myroutines.feature.projects.resources.progress_of
import it.matteopinna.myroutines.feature.tasks.domain.MilestoneStatus
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.presentation.common.CaptureField
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun MilestoneStatus.label(): StringResource =
    when (this) {
        MilestoneStatus.OPEN -> Res.string.milestone_status_open
        MilestoneStatus.READY -> Res.string.milestone_status_ready
        MilestoneStatus.LATE -> Res.string.milestone_status_late
        MilestoneStatus.REACHED -> Res.string.milestone_status_reached
    }

@Composable
internal fun MilestoneStatus.color(): Color =
    when (this) {
        MilestoneStatus.LATE -> MaterialTheme.colorScheme.error
        MilestoneStatus.READY, MilestoneStatus.REACHED -> MaterialTheme.colorScheme.primary
        MilestoneStatus.OPEN -> MaterialTheme.colorScheme.onSurfaceVariant
    }

/** Callbacks of the milestones view. */
internal class MilestoneActions(
    val onAdd: (String) -> Unit,
    val onSave: (ProjectMilestone) -> Unit,
    val onReached: (ProjectMilestone, Boolean) -> Unit,
    val onDelete: (ProjectMilestone) -> Unit,
)

/** Milestones in order: the open ones by date first, the reached ones after. */
@Composable
internal fun ProjectMilestonesPanel(
    milestones: List<ProjectMilestone>,
    today: LocalDate,
    actions: MilestoneActions,
    canEdit: Boolean = true,
) {
    val subPage = LocalSubPage.current
    var deleting by remember { mutableStateOf<ProjectMilestone?>(null) }
    if (milestones.isNotEmpty()) {
        Text(
            stringResource(Res.string.milestone_reached_count, milestones.count { it.isReached }, milestones.size),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    if (canEdit) {
        CaptureField(
            placeholder = stringResource(Res.string.milestone_new_placeholder),
            actionLabel = stringResource(Res.string.milestone_add),
            onSubmit = actions.onAdd,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (milestones.isEmpty()) EmptyState(stringResource(Res.string.milestones_empty))
    milestones.forEach { milestone ->
        MilestoneCard(
            milestone,
            today,
            onReached = { actions.onReached(milestone, it) },
            onEdit = {
                subPage?.open {
                    MilestonePage(milestone, today, onCancel = subPage.close) {
                        actions.onSave(it)
                        subPage.close()
                    }
                }
            },
            onDelete = { deleting = milestone },
            canEdit = canEdit,
        )
    }
    deleting?.let { milestone ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(Res.string.milestone_delete)) },
            text = { Text(stringResource(Res.string.milestone_delete_text)) },
            confirmButton = {
                TextButton(onClick = {
                    actions.onDelete(milestone)
                    deleting = null
                }) { Text(stringResource(Res.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}

@Composable
private fun MilestoneCard(
    milestone: ProjectMilestone,
    today: LocalDate,
    onReached: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    canEdit: Boolean,
) {
    val status = milestone.status(today)
    EditorCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            IconButton(onClick = { onReached(!milestone.isReached) }) {
                Icon(
                    if (milestone.isReached) Icons.Rounded.CheckCircle else ProjectIcons.Flag,
                    contentDescription =
                        stringResource(
                            if (milestone.isReached) Res.string.milestone_reopen else Res.string.milestone_mark_reached,
                        ),
                    tint = status.color(),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(milestone.title, style = MaterialTheme.typography.titleMedium)
                val meta =
                    listOfNotNull(
                        stringResource(status.label()),
                        milestone.dueDate?.let { shortDateLabel(it, today) },
                    ).joinToString(" · ")
                Text(meta, style = MaterialTheme.typography.bodySmall, color = status.color())
            }
            if (canEdit) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.milestone_edit))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.milestone_delete))
                }
            }
        }
        val progress = milestone.progress
        if (progress.total > 0) {
            Text(
                stringResource(Res.string.progress_of, progress.done, progress.total),
                style = MaterialTheme.typography.bodyMedium,
            )
            LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
        } else {
            Text(
                stringResource(Res.string.milestone_no_tasks),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (milestone.notes.isNotBlank()) Text(milestone.notes, style = MaterialTheme.typography.bodyMedium)
    }
}

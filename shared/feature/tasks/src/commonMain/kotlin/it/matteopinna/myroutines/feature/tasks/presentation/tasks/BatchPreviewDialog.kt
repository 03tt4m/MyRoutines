package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.BatchAction
import it.matteopinna.myroutines.feature.tasks.domain.BatchPreview
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.action_delete
import it.matteopinna.myroutines.feature.tasks.resources.batch_apply
import it.matteopinna.myroutines.feature.tasks.resources.batch_more_tasks
import it.matteopinna.myroutines.feature.tasks.resources.batch_nothing
import it.matteopinna.myroutines.feature.tasks.resources.batch_unchanged
import it.matteopinna.myroutines.feature.tasks.resources.batch_undo_hint
import it.matteopinna.myroutines.feature.tasks.resources.cancel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_LINES = 6

/** Shows which tasks a batch will change before anything is written. Writing happens only on confirm. */
@Composable
internal fun BatchPreviewDialog(
    preview: BatchPreview,
    today: LocalDate,
    projects: List<Project>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val destructive = preview.action == BatchAction.Delete
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(preview.action.title(preview.affected.size, today, projects)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap)) {
                if (preview.isNoOp) {
                    Text(stringResource(Res.string.batch_nothing))
                } else {
                    preview.affected.take(PREVIEW_LINES).forEach { task ->
                        Text(
                            "• ${task.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier,
                        )
                    }
                    val hidden = preview.affected.size - PREVIEW_LINES
                    if (hidden > 0) {
                        Text(
                            stringResource(Res.string.batch_more_tasks, hidden),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (preview.unchanged.isNotEmpty()) {
                    Text(
                        stringResource(Res.string.batch_unchanged, preview.unchanged.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!preview.isNoOp) {
                    Text(
                        stringResource(Res.string.batch_undo_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !preview.isNoOp) {
                Text(stringResource(if (destructive) Res.string.action_delete else Res.string.batch_apply))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

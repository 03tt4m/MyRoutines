package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.cancel
import it.matteopinna.myroutines.feature.projects.resources.milestone_due
import it.matteopinna.myroutines.feature.projects.resources.milestone_edit
import it.matteopinna.myroutines.feature.projects.resources.milestone_notes
import it.matteopinna.myroutines.feature.projects.resources.milestone_title
import it.matteopinna.myroutines.feature.projects.resources.save
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.presentation.editor.DateRow
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MilestoneDialog(
    milestone: ProjectMilestone,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (ProjectMilestone) -> Unit,
) {
    var draft by remember(milestone.id) { mutableStateOf(milestone) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(ProjectIcons.Flag, contentDescription = null) },
        title = { Text(stringResource(Res.string.milestone_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { draft = draft.copy(title = it) },
                    label = { Text(stringResource(Res.string.milestone_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DateRow(stringResource(Res.string.milestone_due), draft.dueDate, today) {
                    draft = draft.copy(dueDate = it)
                }
                OutlinedTextField(
                    value = draft.notes,
                    onValueChange = { draft = draft.copy(notes = it) },
                    label = { Text(stringResource(Res.string.milestone_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }, enabled = draft.title.isNotBlank()) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.FormPage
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
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** A milestone as a page of its own: title, date and notes, with Annulla and Salva on top. */
@Composable
internal fun MilestonePage(
    milestone: ProjectMilestone,
    today: LocalDate,
    onCancel: () -> Unit,
    onSave: (ProjectMilestone) -> Unit,
) {
    var draft by remember(milestone.id) { mutableStateOf(milestone) }
    FormPage(
        title = stringResource(Res.string.milestone_edit),
        saveLabel = stringResource(Res.string.save),
        cancelLabel = stringResource(Res.string.cancel),
        canSave = draft.title.isNotBlank(),
        onSave = { onSave(draft) },
        onCancel = onCancel,
    ) {
        EditorCard {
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
        }
    }
}

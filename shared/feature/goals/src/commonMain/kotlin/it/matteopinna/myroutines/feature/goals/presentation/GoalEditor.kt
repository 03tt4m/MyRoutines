package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.CancelButton
import it.matteopinna.myroutines.designsystem.component.EditorScaffold
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.unsavedChangesGuard
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.close
import it.matteopinna.myroutines.feature.goals.resources.editor_notes
import it.matteopinna.myroutines.feature.goals.resources.editor_reason
import it.matteopinna.myroutines.feature.goals.resources.editor_save
import it.matteopinna.myroutines.feature.goals.resources.editor_title
import it.matteopinna.myroutines.feature.goals.resources.goals_edit
import it.matteopinna.myroutines.feature.goals.resources.goals_new
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** New goal (blank id) or the fields of an existing one. Saved with "Salva". */
@Composable
fun GoalEditor(
    goalId: String,
    onClose: () -> Unit,
    onSaved: (String) -> Unit,
    prefill: InboxDraft? = null,
) {
    val viewModel =
        koinViewModel<GoalEditorViewModel>(key = "goal-editor-$goalId-${prefill?.requestId.orEmpty()}") {
            parametersOf(*listOfNotNull(goalId, prefill).toTypedArray())
        }
    val loaded by viewModel.form.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    val dirty by viewModel.dirty.collectAsStateWithLifecycle()
    val leave =
        unsavedChangesGuard(dirty) {
            viewModel.discard()
            onClose()
        }
    val form = loaded ?: return

    EditorScaffold(
        title = stringResource(if (viewModel.isNew) Res.string.goals_new else Res.string.goals_edit),
        backLabel = stringResource(Res.string.close),
        onBack = leave,
        actions = {
            CancelButton(leave)
            Button(onClick = { viewModel.save(onSaved) }) { Text(stringResource(Res.string.editor_save)) }
        },
        primary = {
            SectionCard {
                OutlinedTextField(
                    value = form.title,
                    onValueChange = { title -> viewModel.update { it.copy(title = title) } },
                    label = { Text(stringResource(Res.string.editor_title)) },
                    textStyle = MaterialTheme.typography.titleLarge,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.notes,
                    onValueChange = { notes -> viewModel.update { it.copy(notes = notes) } },
                    label = { Text(stringResource(Res.string.editor_notes)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            KindSection(form, viewModel.isNew, viewModel::update)
            if (form.kind == GoalKind.RULES) {
                RulesEditor(form.rules) { rules -> viewModel.update { it.copy(rules = rules) } }
            } else {
                LevelsSection(form, viewModel::update)
            }
        },
        secondary = {
            DetailsCard(form, viewModel.today, viewModel::update)
            if (form.kind != GoalKind.COMPOUND) {
                val parents by viewModel.parents.collectAsStateWithLifecycle()
                ParentSection(form, parents, viewModel::update)
            }
            if (viewModel.changesPlan) {
                OutlinedTextField(
                    value = form.reason,
                    onValueChange = { reason -> viewModel.update { it.copy(reason = reason) } },
                    label = { Text(stringResource(Res.string.editor_reason)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

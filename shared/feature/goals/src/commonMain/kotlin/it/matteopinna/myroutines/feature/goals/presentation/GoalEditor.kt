package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.CancelButton
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.unsavedChangesGuard
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.close
import it.matteopinna.myroutines.feature.goals.resources.editor_notes
import it.matteopinna.myroutines.feature.goals.resources.editor_reason
import it.matteopinna.myroutines.feature.goals.resources.editor_save
import it.matteopinna.myroutines.feature.goals.resources.editor_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** New goal (blank id) or the fields of an existing one. Saved with "Salva". */
@OptIn(ExperimentalLayoutApi::class)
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
    val spacing = AppTheme.spacing

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = leave) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
            }
            Spacer(Modifier.weight(1f))
            CancelButton(leave)
            Button(onClick = { viewModel.save(onSaved) }) { Text(stringResource(Res.string.editor_save)) }
        }
        OutlinedTextField(
            value = form.title,
            onValueChange = { title -> viewModel.update { it.copy(title = title) } },
            label = { Text(stringResource(Res.string.editor_title)) },
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        KindSection(form, viewModel.isNew, viewModel::update)

        if (form.kind == GoalKind.RULES) {
            RulesEditor(form.rules) { rules -> viewModel.update { it.copy(rules = rules) } }
        } else {
            LevelsSection(form, viewModel::update)
        }
        if (form.kind != GoalKind.COMPOUND) {
            val parents by viewModel.parents.collectAsStateWithLifecycle()
            ParentSection(form, parents, viewModel::update)
        }

        DetailsCard(form, viewModel.today, viewModel::update)
        if (viewModel.changesPlan) {
            OutlinedTextField(
                value = form.reason,
                onValueChange = { reason -> viewModel.update { it.copy(reason = reason) } },
                label = { Text(stringResource(Res.string.editor_reason)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        OutlinedTextField(
            value = form.notes,
            onValueChange = { notes -> viewModel.update { it.copy(notes = notes) } },
            label = { Text(stringResource(Res.string.editor_notes)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(48.dp))
    }
}

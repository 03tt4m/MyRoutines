package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.CancelButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.unsavedChangesGuard
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.presentation.fields.OwnFields
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.close
import it.matteopinna.myroutines.feature.tasks.resources.editor_add_more
import it.matteopinna.myroutines.feature.tasks.resources.editor_less
import it.matteopinna.myroutines.feature.tasks.resources.editor_title
import it.matteopinna.myroutines.feature.tasks.resources.save
import org.jetbrains.compose.resources.stringResource

/** The fields of the task. Nothing is written until "Salva"; leaving with changes asks first. */
@Composable
internal fun TaskFormPage(
    viewModel: TaskEditorViewModel,
    task: Task,
    draft: TaskDraft,
    modifier: Modifier = Modifier,
    isNew: Boolean = false,
    onCreated: () -> Unit = {},
    onClose: () -> Unit = {},
) {
    val places by viewModel.places.collectAsStateWithLifecycle()
    val fields by viewModel.customValues.state.collectAsStateWithLifecycle()
    val dirty by viewModel.dirty.collectAsStateWithLifecycle()
    val leave =
        unsavedChangesGuard(dirty) {
            viewModel.discard()
            // Leaving the first form of a new task: nothing was asked for, so the empty task goes.
            if (isNew) viewModel.discardNew(onClose)
        }
    val asking by viewModel.seriesSave.asking.collectAsStateWithLifecycle()
    // The rule is collected so "Salva" knows whether the task repeats.
    viewModel.rule.collectAsStateWithLifecycle()
    if (asking) SeriesScopeDialog(viewModel.seriesSave::confirm, viewModel.seriesSave::cancel)
    val current = draft.details
    val update: (TaskDetails) -> Unit = viewModel::update
    val spacing = AppTheme.spacing

    Column(
        modifier =
            modifier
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
            Button(onClick = { viewModel.save(onCreated) }, enabled = draft.canSave(task)) {
                Text(stringResource(Res.string.save))
            }
        }
        OutlinedTextField(
            value = current.title,
            onValueChange = { update(current.copy(title = it)) },
            label = { Text(stringResource(Res.string.editor_title)) },
            isError = current.title.isBlank(),
            textStyle = MaterialTheme.typography.titleLarge,
            modifier = Modifier.fillMaxWidth(),
        )
        // The essentials first: when, how long, notes. The rest opens on request (already open when editing).
        SchedulingCard(viewModel, task, current, update)
        NotesSection(current.notes) { update(current.copy(notes = it)) }
        var more by rememberSaveable(viewModel.taskId) { mutableStateOf(!isNew) }
        TextButton(onClick = { more = !more }) {
            Text(stringResource(if (more) Res.string.editor_less else Res.string.editor_add_more))
        }
        if (more) {
            PriorityCard(current, update)
            WorkFitCard(current, update)
            PlaceCard(places, current, update, viewModel.quickCreate::place)
            AdvancedSection(viewModel.taskId, current, viewModel.today, update)
            OrganisationCard(viewModel, draft, update)
            OwnFields(viewModel.customValues, fields, viewModel.today)
            // Putting a task aside is a choice; the rest of its state follows from what it really is.
            EditorCard { StateSelector(task.state, viewModel::setState) }
            TaskLiveSections(viewModel, task)
        }
    }
}

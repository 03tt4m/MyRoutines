package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.delete
import it.matteopinna.myroutines.feature.routines.resources.duplicate
import it.matteopinna.myroutines.feature.routines.resources.editor_notes
import it.matteopinna.myroutines.feature.routines.resources.editor_title
import it.matteopinna.myroutines.feature.routines.resources.save
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Template editor (spec §4). [routineId] blank creates a new routine. */
@Composable
internal fun RoutineEditor(
    routineId: String,
    onClose: () -> Unit,
    onSaved: (String) -> Unit,
    onHistory: (String) -> Unit,
    onDuplicated: (String) -> Unit,
    prefill: InboxDraft? = null,
) {
    val viewModel =
        koinViewModel<RoutineEditorViewModel>(key = "routine-editor-$routineId-${prefill?.requestId.orEmpty()}") {
            parametersOf(*listOfNotNull(routineId, prefill).toTypedArray())
        }
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var confirmDelete by remember { mutableStateOf(false) }
    val routine = draft ?: return
    val spacing = AppTheme.spacing

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        RoutineEditorHeader(
            isNew = viewModel.isNew,
            onClose = onClose,
            onHistory = { onHistory(routineId) },
            onDuplicate = { viewModel.duplicate(onDuplicated) },
            onDelete = { confirmDelete = true },
            onSave = { viewModel.save(onSaved) },
        )
        OutlinedTextField(
            value = routine.title,
            onValueChange = { title -> viewModel.update { it.copy(title = title) } },
            label = { Text(stringResource(Res.string.editor_title)) },
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        RoutineScheduleCard(routine, viewModel.today, viewModel::update)
        val reminders by viewModel.reminders.collectAsStateWithLifecycle()
        RoutineRemindersCard(routine, reminders, viewModel::setReminders)
        RoutineRulesCards(routine, viewModel::update)
        val others by viewModel.others.collectAsStateWithLifecycle()
        EditorCard {
            TriggerSection(
                trigger = routine.trigger,
                others = others,
                onChange = { trigger -> viewModel.update { it.copy(trigger = trigger) } },
            )
        }
        RoutineStepsList(
            steps = routine.steps,
            onChange = viewModel::updateStep,
            onMove = viewModel::moveStep,
            onRemove = viewModel::removeStep,
            onAdd = viewModel::addStep,
        )
        OutlinedTextField(
            value = routine.notes,
            onValueChange = { notes -> viewModel.update { it.copy(notes = notes) } },
            label = { Text(stringResource(Res.string.editor_notes)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(48.dp))
    }

    if (confirmDelete) {
        DeleteRoutineDialog(
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                viewModel.delete(onClose)
            },
        )
    }
}

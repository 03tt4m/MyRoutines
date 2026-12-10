package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.editor_notes
import it.matteopinna.myroutines.feature.routines.resources.editor_title
import org.jetbrains.compose.resources.stringResource

/** Left column of the editor: name, when it happens, the steps and the notes. */
@Composable
internal fun RoutineMainFields(
    routine: Routine,
    viewModel: RoutineEditorViewModel,
) {
    val others by viewModel.others.collectAsStateWithLifecycle()
    EditorCard {
        OutlinedTextField(
            value = routine.title,
            onValueChange = { title -> viewModel.update { it.copy(title = title) } },
            label = { Text(stringResource(Res.string.editor_title)) },
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    RoutineScheduleCard(routine, viewModel.today, viewModel::update)
    RoutineStepsList(
        routine = routine,
        others = others,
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
}

/** Right column: variants, reminders and the rules. */
@Composable
internal fun RoutineSideFields(
    routine: Routine,
    viewModel: RoutineEditorViewModel,
    onDuplicated: (String) -> Unit,
) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val others by viewModel.others.collectAsStateWithLifecycle()
    RoutineVariantsCard(routine, viewModel::update)
    RoutineRemindersCard(routine, reminders, viewModel::setReminders)
    RoutineRulesCards(routine, viewModel::update)
    EditorCard {
        TriggerSection(
            trigger = routine.trigger,
            others = others,
            onChange = { trigger -> viewModel.update { it.copy(trigger = trigger) } },
            asCard = true,
        )
    }
    if (!viewModel.isNew) {
        RoutineLinkCard(
            routine = routine,
            source = others.firstOrNull { it.id == routine.link?.sourceId },
            onUpdate = viewModel::update,
            onCreateCopy = { viewModel.createLinkedCopy(onDuplicated) },
        )
    }
}

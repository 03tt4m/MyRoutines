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
import it.matteopinna.myroutines.feature.routines.resources.editor_title
import org.jetbrains.compose.resources.stringResource

/** Every field of the routine form, as items of the editor column. */
@Composable
internal fun RoutineFormFields(
    routine: Routine,
    viewModel: RoutineEditorViewModel,
    onDuplicated: (String) -> Unit,
) {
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
        routine = routine,
        others = others,
        onChange = viewModel::updateStep,
        onMove = viewModel::moveStep,
        onRemove = viewModel::removeStep,
        onAdd = viewModel::addStep,
    )
    RoutineEditorFooter(routine, others, viewModel, onDuplicated)
}

package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.cancel
import it.matteopinna.myroutines.feature.routines.resources.close
import it.matteopinna.myroutines.feature.routines.resources.delete
import it.matteopinna.myroutines.feature.routines.resources.delete_routine_text
import it.matteopinna.myroutines.feature.routines.resources.delete_routine_title
import it.matteopinna.myroutines.feature.routines.resources.duplicate
import it.matteopinna.myroutines.feature.routines.resources.editor_notes
import it.matteopinna.myroutines.feature.routines.resources.editor_steps
import it.matteopinna.myroutines.feature.routines.resources.editor_steps_hint
import it.matteopinna.myroutines.feature.routines.resources.editor_title
import it.matteopinna.myroutines.feature.routines.resources.history
import it.matteopinna.myroutines.feature.routines.resources.save
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.presentation.RemindersField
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
            }
            Spacer(Modifier.weight(1f))
            if (!viewModel.isNew) {
                TextButton(onClick = { onHistory(routineId) }) { Text(stringResource(Res.string.history)) }
                TextButton(
                    onClick = { viewModel.duplicate(onDuplicated) },
                ) { Text(stringResource(Res.string.duplicate)) }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
                }
            }
            Button(onClick = { viewModel.save(onSaved) }) { Text(stringResource(Res.string.save)) }
        }
        OutlinedTextField(
            value = routine.title,
            onValueChange = { title -> viewModel.update { it.copy(title = title) } },
            label = { Text(stringResource(Res.string.editor_title)) },
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        EditorCard {
            KindSelector(routine.kind) { kind -> viewModel.update { it.copy(kind = kind) } }
            ScheduleSection(
                routine.schedule,
                viewModel.today,
            ) { schedule -> viewModel.update { it.copy(schedule = schedule) } }
            TimeRow(routine.preferredTime) { time -> viewModel.update { it.copy(preferredTime = time) } }
            VariantSelector(routine) { variant -> viewModel.update { it.copy(defaultVariant = variant) } }
        }
        val reminders by viewModel.reminders.collectAsStateWithLifecycle()
        EditorCard {
            RemindersField(
                type = ReminderTargetType.ROUTINE,
                reminders = reminders,
                anchors = if (routine.schedule.isScheduled) listOf(ReminderAnchor.START) else emptyList(),
                timed = { routine.preferredTime != null },
                onChange = viewModel::setReminders,
            )
        }
        EditorCard {
            CompletionSection(routine) { rule, minutes ->
                viewModel.update { it.copy(completion = rule, targetMinutes = minutes) }
            }
        }
        EditorCard {
            StreakSection(routine.streakRules) { rules -> viewModel.update { it.copy(streakRules = rules) } }
        }
        val others by viewModel.others.collectAsStateWithLifecycle()
        EditorCard {
            TriggerSection(
                trigger = routine.trigger,
                others = others,
                onChange = { trigger -> viewModel.update { it.copy(trigger = trigger) } },
            )
        }
        SectionHeader(stringResource(Res.string.editor_steps))
        Text(
            stringResource(Res.string.editor_steps_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        routine.steps.forEachIndexed { index, step ->
            StepEditor(
                step = step,
                canMoveUp = index > 0,
                canMoveDown = index < routine.steps.lastIndex,
                onChange = viewModel::updateStep,
                onMove = { viewModel.moveStep(step, it) },
                onRemove = { viewModel.removeStep(step) },
            )
        }
        NewStepRow(onAdd = viewModel::addStep)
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
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(Res.string.delete_routine_title)) },
            text = { Text(stringResource(Res.string.delete_routine_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(onClose)
                }) { Text(stringResource(Res.string.delete)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                ) { Text(stringResource(Res.string.cancel)) }
            },
        )
    }
}

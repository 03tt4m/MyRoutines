package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.CancelButton
import it.matteopinna.myroutines.designsystem.component.EditButton
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.cancel
import it.matteopinna.myroutines.feature.routines.resources.close
import it.matteopinna.myroutines.feature.routines.resources.delete
import it.matteopinna.myroutines.feature.routines.resources.delete_routine_text
import it.matteopinna.myroutines.feature.routines.resources.delete_routine_title
import it.matteopinna.myroutines.feature.routines.resources.duplicate
import it.matteopinna.myroutines.feature.routines.resources.editor_steps
import it.matteopinna.myroutines.feature.routines.resources.editor_steps_hint
import it.matteopinna.myroutines.feature.routines.resources.history
import it.matteopinna.myroutines.feature.routines.resources.save
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.presentation.RemindersField
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RoutineEditorHeader(
    isNew: Boolean,
    onClose: () -> Unit,
    onHistory: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onEdit: (() -> Unit)?,
    onSave: (() -> Unit)?,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
        }
        Spacer(Modifier.weight(1f))
        if (onEdit != null) EditButton(onEdit)
        if (!isNew && onSave == null) {
            TextButton(onClick = onHistory) { Text(stringResource(Res.string.history)) }
            TextButton(onClick = onDuplicate) { Text(stringResource(Res.string.duplicate)) }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
            }
        }
        if (onSave != null) {
            CancelButton(onClose)
            Button(onClick = onSave) { Text(stringResource(Res.string.save)) }
        }
    }
}

@Composable
internal fun RoutineScheduleCard(
    routine: Routine,
    today: LocalDate,
    onUpdate: ((Routine) -> Routine) -> Unit,
) {
    EditorCard {
        KindSelector(routine.kind) { kind -> onUpdate { it.copy(kind = kind) } }
        ScheduleSection(routine.schedule, today) { schedule -> onUpdate { it.copy(schedule = schedule) } }
        TimeRow(routine.preferredTime) { time -> onUpdate { it.copy(preferredTime = time) } }
        VariantSelector(routine) { variant -> onUpdate { it.copy(defaultVariant = variant) } }
        VariantsSection(routine, onUpdate)
    }
}

@Composable
internal fun RoutineRemindersCard(
    routine: Routine,
    reminders: List<ReminderSpec>,
    onChange: (List<ReminderSpec>) -> Unit,
) {
    EditorCard {
        RemindersField(
            type = ReminderTargetType.ROUTINE,
            reminders = reminders,
            anchors = if (routine.schedule.isScheduled) listOf(ReminderAnchor.START) else emptyList(),
            timed = { routine.preferredTime != null },
            onChange = onChange,
        )
    }
}

/** The completion and streak cards, as two siblings of the editor column. */
@Composable
internal fun RoutineRulesCards(
    routine: Routine,
    onUpdate: ((Routine) -> Routine) -> Unit,
) {
    EditorCard {
        CompletionSection(routine, onUpdate)
    }
    EditorCard {
        StreakSection(routine.streakRules) { rules -> onUpdate { it.copy(streakRules = rules) } }
    }
}

/** Header, hint, one editor per step and the row that adds one, as siblings of the editor column. */
@Composable
internal fun RoutineStepsList(
    routine: Routine,
    others: List<Routine>,
    onChange: (RoutineStep) -> Unit,
    onMove: (RoutineStep, Int) -> Unit,
    onRemove: (RoutineStep) -> Unit,
    onAdd: (String, Boolean) -> Unit,
) {
    val steps = routine.steps
    SectionHeader(stringResource(Res.string.editor_steps))
    Text(
        stringResource(Res.string.editor_steps_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    steps.forEachIndexed { index, step ->
        StepEditor(
            step = step,
            routine = routine,
            others = others,
            canMoveUp = index > 0,
            canMoveDown = index < steps.lastIndex,
            onChange = onChange,
            onMove = { onMove(step, it) },
            onRemove = { onRemove(step) },
        )
    }
    NewStepRow(onAdd = onAdd)
}

@Composable
internal fun DeleteRoutineDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.delete_routine_title)) },
        text = { Text(stringResource(Res.string.delete_routine_text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

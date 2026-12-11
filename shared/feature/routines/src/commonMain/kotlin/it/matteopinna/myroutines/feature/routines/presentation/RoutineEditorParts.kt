package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.EditButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.cancel
import it.matteopinna.myroutines.feature.routines.resources.card_when
import it.matteopinna.myroutines.feature.routines.resources.close
import it.matteopinna.myroutines.feature.routines.resources.delete
import it.matteopinna.myroutines.feature.routines.resources.delete_routine_text
import it.matteopinna.myroutines.feature.routines.resources.delete_routine_title
import it.matteopinna.myroutines.feature.routines.resources.duplicate
import it.matteopinna.myroutines.feature.routines.resources.editor_steps
import it.matteopinna.myroutines.feature.routines.resources.editor_steps_hint
import it.matteopinna.myroutines.feature.routines.resources.history_show
import it.matteopinna.myroutines.feature.routines.resources.routine_more
import it.matteopinna.myroutines.feature.routines.resources.variants_title
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.presentation.RemindersField
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** The bar of the read-only page: new routines open straight in the editor. */
@Composable
internal fun RoutineEditorHeader(
    onClose: () -> Unit,
    onHistory: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
        }
        Spacer(Modifier.weight(1f))
        EditButton(onEdit)
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
        }
        RoutineMoreMenu(onHistory, onDuplicate)
    }
}

@Composable
private fun RoutineMoreMenu(onHistory: () -> Unit, onDuplicate: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.routine_more))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val actions = listOf(Res.string.history_show to onHistory, Res.string.duplicate to onDuplicate)
            actions.forEach { (label, action) ->
                DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = {
                    open = false
                    action()
                })
            }
        }
    }
}

@Composable
internal fun RoutineScheduleCard(
    routine: Routine,
    today: LocalDate,
    onUpdate: ((Routine) -> Routine) -> Unit,
) {
    EditorCard(stringResource(Res.string.card_when)) {
        KindSelector(routine.kind) { kind -> onUpdate { it.copy(kind = kind) } }
        ScheduleSection(routine.schedule, today) { schedule -> onUpdate { it.copy(schedule = schedule) } }
        TimeRow(routine.preferredTime) { time -> onUpdate { it.copy(preferredTime = time) } }
    }
}

@Composable
internal fun RoutineVariantsCard(
    routine: Routine,
    onUpdate: ((Routine) -> Routine) -> Unit,
) {
    EditorCard(stringResource(Res.string.variants_title)) {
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
            asCard = true,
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

/** The steps card: hint, one editor per step and the row that adds one. */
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
    EditorCard(stringResource(Res.string.editor_steps)) {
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

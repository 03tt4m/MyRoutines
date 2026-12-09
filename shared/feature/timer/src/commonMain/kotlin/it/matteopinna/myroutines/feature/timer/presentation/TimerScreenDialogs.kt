package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.cancel
import it.matteopinna.myroutines.feature.timer.resources.conflict_stop_and_start
import it.matteopinna.myroutines.feature.timer.resources.conflict_text
import it.matteopinna.myroutines.feature.timer.resources.conflict_title
import org.jetbrains.compose.resources.stringResource

/** A task asked for the timer while another session runs. */
@Composable
internal fun TimerConflictDialog(
    state: TimerUiState?,
    timerViewModel: TimerViewModel,
) {
    val conflict = state?.conflict
    val active = state?.active
    if (conflict != null && active != null) {
        AlertDialog(
            onDismissRequest = timerViewModel::dismissConflict,
            title = { Text(stringResource(Res.string.conflict_title)) },
            text = { Text(stringResource(Res.string.conflict_text, active.title.ifBlank { conflict.title })) },
            confirmButton = {
                TextButton(onClick = { timerViewModel.stopActiveAndStartConflicting() }) {
                    Text(stringResource(Res.string.conflict_stop_and_start))
                }
            },
            dismissButton = {
                TextButton(onClick = timerViewModel::dismissConflict) { Text(stringResource(Res.string.cancel)) }
            },
        )
    }
}

/** Adding or correcting an entry of the ledger, while one is being edited. */
@Composable
internal fun ActivityEditingDialog(
    currentEditing: Editing?,
    log: ActivityLogUiState?,
    timerViewModel: TimerViewModel,
    logViewModel: ActivityLogViewModel,
    onDone: () -> Unit,
) {
    if (currentEditing != null && log != null) {
        ActivityDialog(
            initial = currentEditing.activity,
            day = log.day,
            isToday = log.day == log.today,
            tasks = log.tasks,
            attributionOptions = log.attributionOptions,
            now = timerViewModel.now(),
            onDismiss = { onDone() },
            onSave = { draft, reason ->
                val existing = currentEditing.activity
                if (existing == null) {
                    logViewModel.add(draft) { onDone() }
                } else {
                    logViewModel.correct(existing.id, draft, reason) { onDone() }
                }
            },
            onDelete =
                currentEditing.activity?.let { existing ->
                    {
                        onDone()
                        logViewModel.delete(existing.id)
                    }
                },
        )
    }
}

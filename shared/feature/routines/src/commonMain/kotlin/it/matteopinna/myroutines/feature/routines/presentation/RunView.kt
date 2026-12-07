package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.abandon
import it.matteopinna.myroutines.feature.routines.resources.finish
import it.matteopinna.myroutines.feature.routines.resources.run_ended
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Runs a routine, guided one step at a time or as a checklist (spec §4 Execution). During the run the
 * variant can change and steps can be added, moved or removed; all of that stays in this run unless
 * "Salva nel modello" writes it back to the template.
 */
@Composable
internal fun RunView(runId: String, onClose: () -> Unit) {
    val viewModel = koinViewModel<RunViewModel>(key = "routine-run-$runId") { parametersOf(runId) }
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    val state = loaded ?: return
    val run = state.run
    var finishing by remember { mutableStateOf(false) }
    var abandoning by remember { mutableStateOf(false) }
    var savingTemplate by remember { mutableStateOf(false) }
    val now = rememberNow(ticking = run.state == RunState.RUNNING, now = viewModel::now)
    val spacing = AppTheme.spacing

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageHorizontal, vertical = spacing.pageTop)
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        RunHeader(state, now, onClose, viewModel::changeVariant)

        if (state.templateChanged) {
            TemplateChangedBanner(onApply = viewModel::applyTemplate, onKeep = viewModel::keepVersion)
        }

        if (run.state.isActive) {
            ActiveRun(
                run = run,
                now = now,
                viewModel = viewModel,
                canSaveTemplate = state.routine != null,
                onFinish = { finishing = true },
                onAbandon = { abandoning = true },
                onSaveTemplate = { savingTemplate = true },
            )
        } else {
            Text(stringResource(Res.string.run_ended), style = MaterialTheme.typography.bodyLarge)
            if (run.notes.isNotBlank()) Text(run.notes, style = MaterialTheme.typography.bodyMedium)
            StepList(run, StepActions.None, enabled = false)
        }
        Spacer(Modifier.height(48.dp))
    }

    if (finishing) {
        FinishDialog(
            run = run,
            routine = state.routine,
            verdict = { run.verdict(state.routine, viewModel.now(), it) },
            onDismiss = { finishing = false },
            onConfirm = { notes, declaration ->
                finishing = false
                viewModel.finish(notes, declaration) { onClose() }
            },
        )
    }
    if (abandoning) {
        AbandonRunDialog(onDismiss = { abandoning = false }) {
            abandoning = false
            viewModel.abandon(onClose)
        }
    }
    if (savingTemplate) {
        SaveTemplateDialog(onDismiss = { savingTemplate = false }) {
            savingTemplate = false
            viewModel.saveToTemplate()
        }
    }
}

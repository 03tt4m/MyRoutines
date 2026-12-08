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
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.abandon
import it.matteopinna.myroutines.feature.routines.resources.finish
import it.matteopinna.myroutines.feature.routines.resources.past_delete
import it.matteopinna.myroutines.feature.routines.resources.past_delete_text
import it.matteopinna.myroutines.feature.routines.resources.past_delete_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Runs a routine, guided one step at a time or as a checklist (spec §4 Execution). The run never changes
 * the routine or which steps it has: steps are done or skipped. A closed run can be corrected.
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
    var deleting by remember { mutableStateOf(false) }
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
                onFinish = { finishing = true },
                onAbandon = { abandoning = true },
            )
        } else {
            PastRun(
                run = run,
                onToggle = { viewModel.correctStep(it, done = it.state != StepState.DONE) },
                onOutcome = viewModel::correctOutcome,
                onDelete = { deleting = true },
            )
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
    if (deleting) {
        ConfirmDialog(
            title = stringResource(Res.string.past_delete_title),
            text = stringResource(Res.string.past_delete_text),
            confirm = stringResource(Res.string.past_delete),
            onDismiss = { deleting = false },
        ) {
            deleting = false
            viewModel.delete(onClose)
        }
    }
}

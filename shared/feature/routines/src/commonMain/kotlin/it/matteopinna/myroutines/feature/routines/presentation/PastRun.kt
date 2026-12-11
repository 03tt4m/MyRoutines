package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.RunStep
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.past_delete
import it.matteopinna.myroutines.feature.routines.resources.past_hint
import org.jetbrains.compose.resources.stringResource

private val OUTCOMES = listOf(RunState.COMPLETED, RunState.PARTIAL, RunState.SKIPPED)

/** The detail of a closed run, correctable: outcome, steps done and deletion. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PastRun(
    run: RoutineRun,
    onToggle: (RunStep) -> Unit,
    onOutcome: (RunState) -> Unit,
    onDelete: () -> Unit,
) {
    Text(stringResource(Res.string.past_hint), style = MaterialTheme.typography.bodyMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        OUTCOMES.forEach { outcome ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = run.state == outcome,
                onClick = { onOutcome(outcome) },
                label = { Text(stringResource(outcome.label())) },
            )
        }
    }
    if (run.notes.isNotBlank()) Text(run.notes, style = MaterialTheme.typography.bodyMedium)
    if (run.steps.isNotEmpty()) StepList(run, StepActions(onToggle), enabled = true)
    TextButton(onClick = onDelete) {
        Text(stringResource(Res.string.past_delete), color = MaterialTheme.colorScheme.error)
    }
}

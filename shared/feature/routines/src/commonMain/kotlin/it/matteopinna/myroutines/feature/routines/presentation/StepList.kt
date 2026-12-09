package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.RoutineRun
import it.matteopinna.myroutines.feature.routines.domain.RunStep
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.skip
import it.matteopinna.myroutines.feature.routines.resources.step_not_needed
import it.matteopinna.myroutines.feature.routines.resources.step_skipped
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.minutes

@Composable
internal fun StepList(
    run: RoutineRun,
    actions: StepActions,
    enabled: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainerLow)
            .padding(vertical = 8.dp),
    ) {
        run.steps.forEach { step ->
            if (step.isPhase) {
                Text(
                    step.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                )
                return@forEach
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = step.state == StepState.DONE, enabled = enabled, role = Role.Checkbox) {
                        actions.onToggle(step)
                    }.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = step.state == StepState.DONE,
                    onCheckedChange = null,
                    enabled = enabled,
                    modifier = Modifier.padding(12.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        step.title,
                        style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (step.state != StepState.PENDING) TextDecoration.LineThrough else null,
                        color = if (step.state != StepState.PENDING) colors.onSurfaceVariant else colors.onSurface,
                    )
                    val details = stepDetails(step)
                    if (details.isNotEmpty()) {
                        Text(
                            details.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                val onSkip = actions.onSkip
                if (enabled && onSkip != null && step.state == StepState.PENDING) {
                    TextButton(onClick = { onSkip(step) }) { Text(stringResource(Res.string.skip)) }
                }
            }
        }
    }
}

/** Requirement, minutes and why the step was left out. */
@Composable
private fun stepDetails(step: RunStep): List<String> =
    buildList {
        if (step.requirement != Requirement.MANDATORY) add(stringResource(step.requirement.label()))
        step.minutes?.let { add(minutesText(it)) }
        if (step.state == StepState.SKIPPED) {
            add(stringResource(if (step.notNeeded) Res.string.step_not_needed else Res.string.step_skipped))
        }
    }

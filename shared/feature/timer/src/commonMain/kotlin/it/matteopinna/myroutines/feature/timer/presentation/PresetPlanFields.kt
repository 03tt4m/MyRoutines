package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.IntervalPlan
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.preset_plan_first_work
import it.matteopinna.myroutines.feature.timer.resources.preset_plan_rest
import it.matteopinna.myroutines.feature.timer.resources.preset_plan_rounds
import it.matteopinna.myroutines.feature.timer.resources.preset_plan_step
import it.matteopinna.myroutines.feature.timer.resources.preset_plan_too_long
import it.matteopinna.myroutines.feature.timer.resources.preset_plan_total
import it.matteopinna.myroutines.feature.timer.resources.preset_work
import it.matteopinna.myroutines.feature.timer.resources.scheme_intervals
import it.matteopinna.myroutines.feature.timer.resources.scheme_progressive
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val DEFAULT_STEP_SECONDS = 30
private const val FINE_UNDER = 60
private const val MEDIUM_UNDER = 300
private const val FINE_STEP = 5
private const val MEDIUM_STEP = 15
private const val COARSE_STEP = 60

/** The size of a tap grows with the value: seconds for short stretches, whole minutes for long ones. */
internal fun stepAt(seconds: Int): Int =
    when {
        seconds < FINE_UNDER -> FINE_STEP
        seconds < MEDIUM_UNDER -> MEDIUM_STEP
        else -> COARSE_STEP
    }

/** The next value on the grid above or below [value], kept inside [min]..[max]. */
internal fun nextSeconds(value: Int, up: Boolean, min: Int, max: Int): Int {
    val moved =
        if (up) {
            val step = stepAt(value)
            (value / step + 1) * step
        } else {
            val step = stepAt(value - 1)
            (value - 1) / step * step
        }
    return moved.coerceIn(min, max)
}

/** Work, rest and rounds of an interval or progressive preset, changed with taps (no keyboard needed). */
@Composable
internal fun PlanFields(plan: IntervalPlan, onChange: (IntervalPlan) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
        val schemes = listOf(false to Res.string.scheme_intervals, true to Res.string.scheme_progressive)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            schemes.forEachIndexed { index, (progressive, label) ->
                SegmentedButton(
                    selected = plan.isProgressive == progressive,
                    onClick = {
                        onChange(plan.copy(stepSeconds = if (progressive) DEFAULT_STEP_SECONDS else 0))
                    },
                    shape = SegmentedButtonDefaults.itemShape(index, schemes.size),
                ) { Text(stringResource(label), maxLines = 1) }
            }
        }
        val work = if (plan.isProgressive) Res.string.preset_plan_first_work else Res.string.preset_work
        SecondsStepper(work, plan.workSeconds, IntervalPlan.MIN_WORK, IntervalPlan.MAX_WORK) {
            onChange(plan.copy(workSeconds = it))
        }
        if (plan.isProgressive) {
            SecondsStepper(Res.string.preset_plan_step, plan.stepSeconds, FINE_STEP, IntervalPlan.MAX_STEP) {
                onChange(plan.copy(stepSeconds = it))
            }
        }
        SecondsStepper(Res.string.preset_plan_rest, plan.restSeconds, 0, IntervalPlan.MAX_REST) {
            onChange(plan.copy(restSeconds = it))
        }
        Stepper(Res.string.preset_plan_rounds, plan.rounds, step = 1, max = IntervalPlan.MAX_ROUNDS, unit = false) {
            onChange(plan.copy(rounds = it))
        }
        val valid = plan.validate() == null
        Text(
            if (valid) {
                stringResource(Res.string.preset_plan_total, shortDurationText(plan.total))
            } else {
                stringResource(Res.string.preset_plan_too_long)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (valid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun SecondsStepper(
    label: StringResource,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
) {
    val title = stringResource(label)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilledTonalIconButton(
            onClick = { onChange(nextSeconds(value, up = false, min = min, max = max)) },
            modifier = Modifier.semantics { contentDescription = "$title −" },
        ) { Text("−", style = MaterialTheme.typography.titleMedium) }
        Text(
            shortDurationText(value),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        FilledTonalIconButton(
            onClick = { onChange(nextSeconds(value, up = true, min = min, max = max)) },
            modifier = Modifier.semantics { contentDescription = "$title +" },
        ) { Icon(Icons.Rounded.Add, contentDescription = null) }
    }
}

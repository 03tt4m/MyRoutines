package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.asFixedEstimate
import it.matteopinna.myroutines.feature.tasks.domain.asRangeEstimate
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_fixed
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_max
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_min
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_range
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_range_error
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_range_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_title
import org.jetbrains.compose.resources.stringResource

/** A single estimate or a minimum and maximum; the flag of [onChange] asks to wait before saving. */
@Composable
internal fun EstimateBlock(
    taskId: String,
    details: TaskDetails,
    suggestedMinutes: Int?,
    onChange: (TaskDetails, Boolean) -> Unit,
) {
    // Remembered so that an emptied range stays a range while the user types.
    var rangeChosen by rememberSaveable(taskId) { mutableStateOf(false) }
    val hasRange = details.estimateMinMinutes != null || details.estimateMaxMinutes != null
    val range = details.estimateMinutes == null && (hasRange || rangeChosen)
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.editor_estimate_title), style = MaterialTheme.typography.bodyLarge)
        EstimateModeSelector(range) { wantsRange ->
            rangeChosen = wantsRange
            if (range != wantsRange) {
                onChange(if (wantsRange) details.asRangeEstimate() else details.asFixedEstimate(), false)
            }
        }
        if (range) {
            RangeEstimate(details) { changed ->
                rangeChosen = true
                onChange(changed, true)
            }
        } else {
            FixedEstimate(details, suggestedMinutes, onChange)
        }
    }
}

@Composable
private fun EstimateModeSelector(
    range: Boolean,
    onSelected: (range: Boolean) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = !range,
            onClick = { onSelected(false) },
            shape = SegmentedButtonDefaults.itemShape(0, 2),
            label = { Text(stringResource(Res.string.editor_estimate_fixed)) },
        )
        SegmentedButton(
            selected = range,
            onClick = { onSelected(true) },
            shape = SegmentedButtonDefaults.itemShape(1, 2),
            label = { Text(stringResource(Res.string.editor_estimate_range)) },
        )
    }
}

/** Minimum and maximum, then the error or the hint, as siblings of the block column. */
@Composable
private fun RangeEstimate(
    details: TaskDetails,
    onChange: (TaskDetails) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        MinutesField(
            label = stringResource(Res.string.editor_estimate_min),
            minutes = details.estimateMinMinutes,
            onMinutes = { onChange(details.copy(estimateMinMinutes = it?.takeIf { value -> value > 0 })) },
            modifier = Modifier.weight(1f),
        )
        MinutesField(
            label = stringResource(Res.string.editor_estimate_max),
            minutes = details.estimateMaxMinutes,
            onMinutes = { onChange(details.copy(estimateMaxMinutes = it?.takeIf { value -> value > 0 })) },
            isError = details.hasInvertedEstimate,
            modifier = Modifier.weight(1f),
        )
    }
    if (details.hasInvertedEstimate) {
        ErrorText(stringResource(Res.string.editor_estimate_range_error))
    } else {
        HintText(stringResource(Res.string.editor_estimate_range_hint))
    }
}

@Composable
private fun FixedEstimate(
    details: TaskDetails,
    suggestedMinutes: Int?,
    onChange: (TaskDetails, Boolean) -> Unit,
) {
    val fixed = { minutes: Int? ->
        details.copy(estimateMinutes = minutes, estimateMinMinutes = null, estimateMaxMinutes = null)
    }
    MinutesField(
        label = stringResource(Res.string.editor_estimate),
        minutes = details.estimateMinutes,
        onMinutes = { onChange(fixed(it), true) },
        modifier = Modifier.fillMaxWidth(),
    )
    suggestedMinutes?.takeIf { it != details.estimateMinutes }?.let { minutes ->
        SuggestedEstimate(minutes, onUse = { onChange(fixed(minutes), false) })
    }
}

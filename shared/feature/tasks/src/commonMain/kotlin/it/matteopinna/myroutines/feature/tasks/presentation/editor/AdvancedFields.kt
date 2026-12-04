package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.DIFFICULTY_RANGE
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.asFixedEstimate
import it.matteopinna.myroutines.feature.tasks.domain.asRangeEstimate
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_advanced
import it.matteopinna.myroutines.feature.tasks.resources.editor_difficulty
import it.matteopinna.myroutines.feature.tasks.resources.editor_difficulty_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_fixed
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_max
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_min
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_range
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_range_error
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_range_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_estimate_title
import it.matteopinna.myroutines.feature.tasks.resources.editor_opportunistic
import it.matteopinna.myroutines.feature.tasks.resources.editor_opportunistic_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_preferred_date
import it.matteopinna.myroutines.feature.tasks.resources.editor_start_after_due
import it.matteopinna.myroutines.feature.tasks.resources.editor_start_date
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val ESTIMATE_DIGITS = 4

/**
 * The one "Stima" block (ADR 0019): a fixed value or a range, never both. [onChange] gets the new fields
 * and whether the user is still typing them.
 */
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
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !range,
                onClick = {
                    rangeChosen = false
                    if (range) onChange(details.asFixedEstimate(), false)
                },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                label = { Text(stringResource(Res.string.editor_estimate_fixed)) },
            )
            SegmentedButton(
                selected = range,
                onClick = {
                    rangeChosen = true
                    if (!range) onChange(details.asRangeEstimate(), false)
                },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                label = { Text(stringResource(Res.string.editor_estimate_range)) },
            )
        }
        if (range) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                MinutesField(
                    label = stringResource(Res.string.editor_estimate_min),
                    minutes = details.estimateMinMinutes,
                    onMinutes = {
                        rangeChosen = true
                        onChange(details.copy(estimateMinMinutes = it?.takeIf { value -> value > 0 }), true)
                    },
                    modifier = Modifier.weight(1f),
                )
                MinutesField(
                    label = stringResource(Res.string.editor_estimate_max),
                    minutes = details.estimateMaxMinutes,
                    onMinutes = {
                        rangeChosen = true
                        onChange(details.copy(estimateMaxMinutes = it?.takeIf { value -> value > 0 }), true)
                    },
                    isError = details.hasInvertedEstimate,
                    modifier = Modifier.weight(1f),
                )
            }
            if (details.hasInvertedEstimate) {
                ErrorText(stringResource(Res.string.editor_estimate_range_error))
            } else {
                HintText(stringResource(Res.string.editor_estimate_range_hint))
            }
        } else {
            MinutesField(
                label = stringResource(Res.string.editor_estimate),
                minutes = details.estimateMinutes,
                onMinutes = {
                    onChange(
                        details.copy(estimateMinutes = it, estimateMinMinutes = null, estimateMaxMinutes = null),
                        true,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            suggestedMinutes?.takeIf { it != details.estimateMinutes }?.let { minutes ->
                SuggestedEstimate(
                    minutes,
                    onUse = {
                        onChange(
                            details.copy(
                                estimateMinutes = minutes,
                                estimateMinMinutes = null,
                                estimateMaxMinutes = null,
                            ),
                            false,
                        )
                    },
                )
            }
        }
    }
}

/** Fields used less often, closed until asked for; an error in them opens the card. */
@Composable
internal fun AdvancedSection(
    taskId: String,
    details: TaskDetails,
    today: LocalDate,
    onChange: (TaskDetails) -> Unit,
) {
    var opened by rememberSaveable(taskId) { mutableStateOf(false) }
    val open = opened || details.startsAfterDue
    EditorCard {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { opened = !open },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.editor_advanced),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Icon(
                if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
            )
        }
        if (open) {
            DateRow(
                label = stringResource(Res.string.editor_start_date),
                date = details.startDate,
                today = today,
                onDateChange = { onChange(details.copy(startDate = it)) },
            )
            if (details.startsAfterDue) StartAfterDueText()
            DateRow(
                label = stringResource(Res.string.editor_preferred_date),
                date = details.preferredDate,
                today = today,
                onDateChange = { onChange(details.copy(preferredDate = it)) },
            )
            SwitchRow(
                title = stringResource(Res.string.editor_opportunistic),
                hint = stringResource(Res.string.editor_opportunistic_hint),
                checked = details.opportunistic,
                onCheckedChange = { onChange(details.copy(opportunistic = it)) },
            )
            DifficultySelector(details.difficulty, onSelected = { onChange(details.copy(difficulty = it)) })
        }
    }
}

@Composable
internal fun StartAfterDueText() = ErrorText(stringResource(Res.string.editor_start_after_due))

/** 1 to 5; a second tap on the chosen value removes it. */
@Composable
private fun DifficultySelector(difficulty: Int?, onSelected: (Int?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.editor_difficulty), style = MaterialTheme.typography.bodyLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val values = DIFFICULTY_RANGE.toList()
            values.forEachIndexed { index, value ->
                SegmentedButton(
                    selected = value == difficulty,
                    onClick = { onSelected(value.takeIf { it != difficulty }) },
                    shape = SegmentedButtonDefaults.itemShape(index, values.size),
                    icon = {},
                    label = { Text(value.toString()) },
                )
            }
        }
        HintText(stringResource(Res.string.editor_difficulty_hint))
    }
}

@Composable
private fun MinutesField(
    label: String,
    minutes: Int?,
    onMinutes: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    OutlinedTextField(
        value = minutes?.toString().orEmpty(),
        onValueChange = { text -> onMinutes(text.filter(Char::isDigit).take(ESTIMATE_DIGITS).toIntOrNull()) },
        label = { Text(label) },
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
private fun HintText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ErrorText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

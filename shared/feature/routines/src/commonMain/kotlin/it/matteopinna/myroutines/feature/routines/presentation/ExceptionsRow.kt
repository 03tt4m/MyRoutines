package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.DatePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.StreakRules
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.completion_target
import it.matteopinna.myroutines.feature.routines.resources.completion_title
import it.matteopinna.myroutines.feature.routines.resources.schedule_add_exception
import it.matteopinna.myroutines.feature.routines.resources.schedule_exceptions
import it.matteopinna.myroutines.feature.routines.resources.schedule_exceptions_hint
import it.matteopinna.myroutines.feature.routines.resources.schedule_remove_exception
import it.matteopinna.myroutines.feature.routines.resources.streak_grace
import it.matteopinna.myroutines.feature.routines.resources.streak_grace_hint
import it.matteopinna.myroutines.feature.routines.resources.streak_title
import it.matteopinna.myroutines.feature.routines.resources.streak_weekly
import it.matteopinna.myroutines.feature.routines.resources.streak_weekly_none
import it.matteopinna.myroutines.feature.routines.resources.streak_weekly_value
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val DEFAULT_TARGET = 15

private const val TARGET_STEP = 5

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExceptionsRow(schedule: RoutineSchedule, today: LocalDate, onChange: (RoutineSchedule) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    FieldLabel(stringResource(Res.string.schedule_exceptions))
    Text(
        stringResource(Res.string.schedule_exceptions_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        schedule.excluded.sorted().forEach { date ->
            val label = shortDateLabel(date, today)
            InputChip(
                selected = false,
                onClick = { onChange(schedule.copy(excluded = schedule.excluded - date)) },
                label = { Text(label) },
                trailingIcon = {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.schedule_remove_exception, label),
                    )
                },
            )
        }
        TextButton(onClick = { picking = true }) { Text(stringResource(Res.string.schedule_add_exception)) }
    }
    if (picking) {
        DatePickDialog(today, onDismiss = { picking = false }) {
            picking = false
            onChange(schedule.copy(excluded = schedule.excluded + it))
        }
    }
}

/** Spec §4 Completion criteria. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompletionSection(routine: Routine, onChange: (CompletionRule, Int?) -> Unit) {
    FieldLabel(stringResource(Res.string.completion_title))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        CompletionRule.entries.forEach { rule ->
            FilterChip(
                selected = routine.completion == rule,
                onClick = {
                    val minutes =
                        if (rule.needsMinutes) {
                            routine.targetMinutes ?: routine.minutesFor(routine.defaultVariant) ?: DEFAULT_TARGET
                        } else {
                            routine.targetMinutes
                        }
                    onChange(rule, minutes)
                },
                label = { Text(stringResource(rule.label())) },
            )
        }
    }
    if (routine.completion.needsMinutes) {
        val minutes = routine.targetMinutes ?: DEFAULT_TARGET
        Stepper(
            text = stringResource(Res.string.completion_target, minutesText(minutes)),
            value = minutes,
            range = 1..Routine.MAX_TARGET_MINUTES,
            step = TARGET_STEP,
            onChange = { onChange(routine.completion, it) },
        )
    }
}

/** Spec §4 Frequency/streaks: tolerated misses and a weekly target. */
@Composable
internal fun StreakSection(rules: StreakRules, onChange: (StreakRules) -> Unit) {
    FieldLabel(stringResource(Res.string.streak_title))
    Stepper(
        text = stringResource(Res.string.streak_grace) + ": " + rules.grace,
        value = rules.grace,
        range = 0..StreakRules.MAX_GRACE,
        onChange = { onChange(rules.copy(grace = it)) },
    )
    Text(
        stringResource(Res.string.streak_grace_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val weekly = rules.weeklyTarget ?: 0
    val weeklyText =
        if (weekly == 0) {
            stringResource(Res.string.streak_weekly_none)
        } else {
            stringResource(Res.string.streak_weekly_value, weekly)
        }
    Stepper(
        text = stringResource(Res.string.streak_weekly) + ": " + weeklyText,
        value = weekly,
        range = 0..StreakRules.MAX_WEEKLY,
        onChange = { onChange(rules.copy(weeklyTarget = it.takeIf { value -> value > 0 })) },
    )
}

/** Mandatory, recommended or optional (spec §4 Mandatory steps). */
@Composable
internal fun RequirementChips(requirement: Requirement, onChange: (Requirement) -> Unit) {
    Requirement.entries.forEach { entry ->
        FilterChip(
            selected = requirement == entry,
            onClick = { onChange(entry) },
            label = { Text(stringResource(entry.label())) },
        )
    }
}

/** A value moved with minus and plus, shown as [text]. */
@Composable
internal fun Stepper(
    text: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
    step: Int = 1,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        TextButton(onClick = { onChange((value - step).coerceIn(range)) }, enabled = value > range.first) {
            Text("−")
        }
        TextButton(onClick = { onChange((value + step).coerceIn(range)) }, enabled = value < range.last) {
            Text("+")
        }
    }
}

@Composable
internal fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

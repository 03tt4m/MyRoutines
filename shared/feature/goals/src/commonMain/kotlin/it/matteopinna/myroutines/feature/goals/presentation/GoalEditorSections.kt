package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.editor_compound_hint
import it.matteopinna.myroutines.feature.goals.resources.editor_compound_target
import it.matteopinna.myroutines.feature.goals.resources.editor_days
import it.matteopinna.myroutines.feature.goals.resources.editor_hours
import it.matteopinna.myroutines.feature.goals.resources.editor_kind
import it.matteopinna.myroutines.feature.goals.resources.editor_kind_locked
import it.matteopinna.myroutines.feature.goals.resources.editor_levels
import it.matteopinna.myroutines.feature.goals.resources.editor_levels_hint
import it.matteopinna.myroutines.feature.goals.resources.editor_outcome_hint
import it.matteopinna.myroutines.feature.goals.resources.editor_percent
import it.matteopinna.myroutines.feature.goals.resources.editor_period
import it.matteopinna.myroutines.feature.goals.resources.editor_start_value
import it.matteopinna.myroutines.feature.goals.resources.editor_unit
import it.matteopinna.myroutines.feature.goals.resources.kind_completion_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_compound_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_consistency_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_frequency_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_outcome_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_quantity_hint
import it.matteopinna.myroutines.feature.goals.resources.kind_time_hint
import it.matteopinna.myroutines.feature.goals.resources.level_ideal
import it.matteopinna.myroutines.feature.goals.resources.level_minimum
import it.matteopinna.myroutines.feature.goals.resources.level_target
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private fun GoalKind.hint(): StringResource =
    when (this) {
        GoalKind.TIME -> Res.string.kind_time_hint
        GoalKind.FREQUENCY -> Res.string.kind_frequency_hint
        GoalKind.QUANTITY -> Res.string.kind_quantity_hint
        GoalKind.COMPLETION -> Res.string.kind_completion_hint
        GoalKind.CONSISTENCY -> Res.string.kind_consistency_hint
        GoalKind.OUTCOME -> Res.string.kind_outcome_hint
        GoalKind.COMPOUND -> Res.string.kind_compound_hint
    }

/** Kind, period and unit; the first two are fixed once the goal exists. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KindSection(
    form: GoalForm,
    isNew: Boolean,
    onChange: ((GoalForm) -> GoalForm) -> Unit,
) {
    SectionHeader(stringResource(Res.string.editor_kind))
    if (isNew) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            GoalKind.entries.forEach { kind ->
                FilterChip(
                    selected = form.kind == kind,
                    onClick = {
                        onChange {
                            it.copy(
                                kind = kind,
                                period = if (kind.hasPeriod) it.period else GoalPeriod.NONE,
                            )
                        }
                    },
                    label = { Text(stringResource(kind.label())) },
                )
            }
        }
    }
    Hint(stringResource(form.kind.hint()))
    if (form.kind.hasPeriod) {
        SectionHeader(stringResource(Res.string.editor_period))
        if (isNew) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                GoalPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = form.period == period,
                        onClick = { onChange { it.copy(period = period) } },
                        label = { Text(stringResource(period.label())) },
                    )
                }
            }
        } else {
            Text(stringResource(form.period.label()), style = MaterialTheme.typography.bodyLarge)
        }
    }
    if (!isNew) Hint(stringResource(Res.string.editor_kind_locked))
    if (form.kind == GoalKind.QUANTITY || form.kind == GoalKind.OUTCOME) {
        OutlinedTextField(
            value = form.unit,
            onValueChange = { unit -> onChange { it.copy(unit = unit) } },
            label = { Text(stringResource(Res.string.editor_unit)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The values the goal aims at, as its kind needs them. */
@Composable
internal fun LevelsSection(
    form: GoalForm,
    onChange: ((GoalForm) -> GoalForm) -> Unit,
) {
    SectionHeader(stringResource(Res.string.editor_levels))
    val suffix =
        when (form.kind) {
            GoalKind.TIME -> stringResource(Res.string.editor_hours)
            GoalKind.FREQUENCY, GoalKind.CONSISTENCY -> stringResource(Res.string.editor_days)
            GoalKind.QUANTITY, GoalKind.OUTCOME -> form.unit
            GoalKind.COMPLETION -> stringResource(Res.string.editor_percent)
            GoalKind.COMPOUND -> ""
        }
    when (form.kind) {
        GoalKind.OUTCOME -> {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                LevelField(
                    stringResource(Res.string.editor_start_value),
                    form.startValue,
                    suffix,
                    Modifier.weight(1f),
                ) { text ->
                    onChange { it.copy(startValue = text) }
                }
                LevelField(
                    stringResource(Res.string.level_target),
                    form.target,
                    suffix,
                    Modifier.weight(1f),
                ) { text ->
                    onChange { it.copy(target = text) }
                }
            }
            Hint(stringResource(Res.string.editor_outcome_hint))
        }

        GoalKind.COMPOUND -> {
            LevelField(
                stringResource(Res.string.editor_compound_target),
                form.target,
                suffix,
                Modifier.fillMaxWidth(),
            ) { text ->
                onChange { it.copy(target = text) }
            }
            Hint(stringResource(Res.string.editor_compound_hint))
        }

        else -> {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                LevelField(
                    stringResource(Res.string.level_minimum),
                    form.minimum,
                    suffix,
                    Modifier.weight(1f),
                ) { text ->
                    onChange { it.copy(minimum = text) }
                }
                LevelField(
                    stringResource(Res.string.level_target),
                    form.target,
                    suffix,
                    Modifier.weight(1f),
                ) { text ->
                    onChange { it.copy(target = text) }
                }
                LevelField(
                    stringResource(Res.string.level_ideal),
                    form.ideal,
                    suffix,
                    Modifier.weight(1f),
                ) { text ->
                    onChange { it.copy(ideal = text) }
                }
            }
            Hint(stringResource(Res.string.editor_levels_hint))
        }
    }
}

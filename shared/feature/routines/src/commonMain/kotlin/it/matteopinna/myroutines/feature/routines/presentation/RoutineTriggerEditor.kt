package it.matteopinna.myroutines.feature.routines.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.routine.RoutineTriggerProfiles
import it.matteopinna.myroutines.core.routine.TriggerMode
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.designsystem.component.CardTitle
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.trigger_add
import it.matteopinna.myroutines.feature.routines.resources.trigger_add_condition
import it.matteopinna.myroutines.feature.routines.resources.trigger_mode
import it.matteopinna.myroutines.feature.routines.resources.trigger_none
import it.matteopinna.myroutines.feature.routines.resources.trigger_remove_condition
import it.matteopinna.myroutines.feature.routines.resources.trigger_title
import it.matteopinna.myroutines.feature.routines.resources.trigger_type_profile
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Editor of a routine trigger (spec §4 Scheduling/triggers, ADR 0011): a mode (ALL/ANY) and a list of
 * conditions. The template stores the trigger; the Planner reads it to decide when the routine is due.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TriggerSection(
    trigger: RoutineTrigger,
    others: List<Routine>,
    onChange: (RoutineTrigger) -> Unit,
    title: StringResource = Res.string.trigger_title,
    emptyText: StringResource = Res.string.trigger_none,
    /** True when the section is a card of its own, with the title the other cards have. */
    asCard: Boolean = false,
) {
    if (asCard) CardTitle(stringResource(title)) else FieldLabel(stringResource(title))
    if (trigger.isEmpty) {
        Text(
            stringResource(emptyText),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = { onChange(RoutineTrigger(conditions = listOf(defaultCondition(others)))) }) {
            Text(stringResource(Res.string.trigger_add))
        }
        return
    }

    FieldLabel(stringResource(Res.string.trigger_mode))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        TriggerMode.entries.forEach { mode ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = mode == trigger.mode,
                onClick = { onChange(trigger.copy(mode = mode)) },
                label = { Text(stringResource(mode.label())) },
            )
        }
    }

    trigger.conditions.forEachIndexed { index, condition ->
        ConditionRow(
            condition = condition,
            others = others,
            onChange = { updated ->
                onChange(trigger.copy(conditions = trigger.conditions.toMutableList().apply { set(index, updated) }))
            },
            onRemove = {
                onChange(trigger.copy(conditions = trigger.conditions.filterIndexed { i, _ -> i != index }))
            },
        )
    }

    OutlinedButton(onClick = { onChange(trigger.copy(conditions = trigger.conditions + defaultCondition(others))) }) {
        Text(stringResource(Res.string.trigger_add_condition))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionRow(
    condition: RuleCondition,
    others: List<Routine>,
    onChange: (RuleCondition) -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
                modifier = Modifier.weight(1f),
            ) {
                // The day has no type any more: it shows only on triggers already written with it.
                ConditionType.entries.filter { it != ConditionType.PROFILE || it == condition.type() }.forEach { type ->
                    FilterChip(
                        shape = MaterialTheme.shapes.small,
                        selected = type == condition.type(),
                        onClick = { onChange(type.default(others)) },
                        label = { Text(stringResource(type.label())) },
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.trigger_remove_condition))
            }
        }
        when (condition) {
            is RuleCondition.ProfileIs -> {
                ProfileChips(condition.profiles) { onChange(condition.copy(profiles = it)) }
            }

            is RuleCondition.EnergyIs -> {
                EnergyChips(condition.energy) { onChange(condition.copy(energy = it)) }
            }

            is RuleCondition.Completed -> {
                RoutinePicker(condition.entityId, others) { onChange(condition.copy(entityId = it)) }
            }

            is RuleCondition.AfterTime -> {
                TimeButton(condition.time) { onChange(condition.copy(time = it)) }
            }

            is RuleCondition.PlaceIs -> {
                PlaceChips(condition.places) { onChange(condition.copy(places = it)) }
            }

            is RuleCondition.CalendarEventOn -> {
                DateButton(condition.day) { onChange(condition.copy(day = it)) }
            }

            // Task-only conditions are never part of a routine trigger (RoutineTrigger.isSupported).
            is RuleCondition.StateIs, is RuleCondition.FieldIs, is RuleCondition.IsClosed -> {
                Unit
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileChips(selected: Set<String>, onToggle: (Set<String>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        RoutineTriggerProfiles.ALL.forEach { name ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = name in selected,
                onClick = { onToggle(if (name in selected) selected - name else selected + name) },
                label = { Text(stringResource(name.profileLabel() ?: Res.string.trigger_type_profile)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EnergyChips(selected: Energy, onSelect: (Energy) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Energy.entries.forEach { energy ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = energy == selected,
                onClick = { onSelect(energy) },
                label = { Text(stringResource(energy.label())) },
            )
        }
    }
}

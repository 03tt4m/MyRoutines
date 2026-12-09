package it.matteopinna.myroutines.automation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.automation.resources.Res
import it.matteopinna.myroutines.automation.resources.automation_add_condition
import it.matteopinna.myroutines.automation.resources.automation_remove
import it.matteopinna.myroutines.automation.resources.cond_energy
import it.matteopinna.myroutines.automation.resources.cond_profile
import it.matteopinna.myroutines.automation.resources.cond_time
import it.matteopinna.myroutines.automation.resources.energy_high
import it.matteopinna.myroutines.automation.resources.energy_low
import it.matteopinna.myroutines.automation.resources.energy_medium
import it.matteopinna.myroutines.automation.resources.mode_all
import it.matteopinna.myroutines.automation.resources.mode_any
import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.routine.RoutineTriggerProfiles
import it.matteopinna.myroutines.core.routine.TriggerMode
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val PROFILE_NAMES: Map<String, String>
    get() {
        val language = AppLanguage.current()
        return mapOf(
            "NORMAL" to language.pick("Normale", "Normal", "Normal"),
            "STUDY" to language.pick("Studio", "Study", "Estudio"),
            "WORKOUT" to language.pick("Allenamento", "Workout", "Entrenamiento"),
            "FREE" to language.pick("Libera", "Day off", "Libre"),
            "RECOVERY" to language.pick("Recupero", "Recovery", "Recuperación"),
            "LOW_TIME" to language.pick("Poco tempo", "Short on time", "Poco tiempo"),
            "TRAVEL" to language.pick("In viaggio", "Travelling", "De viaje"),
        )
    }

private fun Energy.label(): StringResource =
    when (this) {
        Energy.LOW -> Res.string.energy_low
        Energy.MEDIUM -> Res.string.energy_medium
        Energy.HIGH -> Res.string.energy_high
    }

/** The conditions of a rule: tutte vere or almeno una, over the type of day, the energy and the time. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConditionFields(conditions: RoutineTrigger, onChange: (RoutineTrigger) -> Unit) {
    if (conditions.conditions.size > 1) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            TriggerMode.entries.forEach { mode ->
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = mode == conditions.mode,
                    onClick = { onChange(conditions.copy(mode = mode)) },
                    label = {
                        Text(
                            stringResource(
                                if (mode ==
                                    TriggerMode.ALL
                                ) {
                                    Res.string.mode_all
                                } else {
                                    Res.string.mode_any
                                },
                            ),
                        )
                    },
                )
            }
        }
    }
    conditions.conditions.forEachIndexed { index, condition ->
        ConditionRow(
            condition = condition,
            onChange = {
                onChange(
                    conditions.copy(conditions = conditions.conditions.toMutableList().apply { set(index, it) }),
                )
            },
            onRemove = {
                onChange(
                    conditions.copy(
                        conditions =
                            conditions.conditions.filterIndexed {
                                i,
                                _,
                                ->
                                i != index
                            },
                    ),
                )
            },
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        OutlinedButton(onClick = {
            onChange(
                conditions.copy(
                    conditions =
                        conditions.conditions + RuleCondition.ProfileIs(setOf("STUDY")),
                ),
            )
        }) {
            Text(stringResource(Res.string.automation_add_condition))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionRow(condition: RuleCondition, onChange: (RuleCondition) -> Unit, onRemove: () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = condition is RuleCondition.ProfileIs,
            onClick = { onChange(RuleCondition.ProfileIs(setOf("STUDY"))) },
            label = { Text(stringResource(Res.string.cond_profile)) },
        )
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = condition is RuleCondition.EnergyIs,
            onClick = { onChange(RuleCondition.EnergyIs(Energy.LOW)) },
            label = { Text(stringResource(Res.string.cond_energy)) },
        )
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = condition is RuleCondition.AfterTime,
            onClick = { onChange(RuleCondition.AfterTime(LocalTime(DEFAULT_HOUR, 0))) },
            label = { Text(stringResource(Res.string.cond_time)) },
        )
        TextButton(onClick = onRemove) { Text(stringResource(Res.string.automation_remove)) }
    }
    when (condition) {
        is RuleCondition.ProfileIs -> {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                RoutineTriggerProfiles.ALL.forEach { name ->
                    FilterChip(
                        shape = MaterialTheme.shapes.small,
                        selected = name in condition.profiles,
                        onClick = {
                            val next =
                                if (name in
                                    condition.profiles
                                ) {
                                    condition.profiles - name
                                } else {
                                    condition.profiles + name
                                }
                            onChange(condition.copy(profiles = next))
                        },
                        label = { Text(PROFILE_NAMES[name] ?: name) },
                    )
                }
            }
        }

        is RuleCondition.EnergyIs -> {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Energy.entries.forEach { energy ->
                    FilterChip(
                        shape = MaterialTheme.shapes.small,
                        selected = energy == condition.energy,
                        onClick = { onChange(condition.copy(energy = energy)) },
                        label = { Text(stringResource(energy.label())) },
                    )
                }
            }
        }

        is RuleCondition.AfterTime -> {
            AfterTimeButton(condition) { onChange(it) }
        }

        else -> {
            Unit
        }
    }
}

@Composable
private fun AfterTimeButton(condition: RuleCondition.AfterTime, onChange: (RuleCondition) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    TextButton(onClick = { picking = true }) { Text(condition.time.toString()) }
    if (picking) {
        TimePickDialog(
            title = "",
            initial = condition.time,
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onChange(condition.copy(time = it))
            },
        )
    }
}

private const val DEFAULT_HOUR = 9

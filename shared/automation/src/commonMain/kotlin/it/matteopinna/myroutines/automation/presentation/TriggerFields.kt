package it.matteopinna.myroutines.automation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.automation.domain.AutomationTrigger
import it.matteopinna.myroutines.automation.domain.TriggerType
import it.matteopinna.myroutines.automation.resources.Res
import it.matteopinna.myroutines.automation.resources.automation_any_routine
import it.matteopinna.myroutines.automation.resources.automation_any_task
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/** The event that starts the rule, and its time, days or routine. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TriggerFields(
    trigger: AutomationTrigger,
    viewModel: AutomationViewModel,
    onChange: (AutomationTrigger) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        TriggerType.entries.forEach { type ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = type == trigger.type,
                onClick = {
                    val minute = trigger.minute ?: AutomationRule.DEFAULT_MINUTE
                    // A routine or a template picked for another trigger means nothing here.
                    val target = if (type == trigger.type) trigger.targetId else ""
                    onChange(trigger.copy(type = type, minute = minute, targetId = target))
                },
                label = { Text(stringResource(type.label())) },
            )
        }
    }
    when (trigger.type) {
        TriggerType.AT_TIME -> TimeAndDays(trigger, onChange)
        TriggerType.ROUTINE_COMPLETED -> RoutineChoice(trigger, viewModel, onChange)
        TriggerType.TASK_COMPLETED -> TemplateChoice(trigger, viewModel, onChange)
        TriggerType.TIMER_FINISHED -> Unit
        TriggerType.EVENT_STARTED -> EventWord(trigger, onChange)
        TriggerType.PLACE_SELECTED -> PlaceChoice(trigger, onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeAndDays(trigger: AutomationTrigger, onChange: (AutomationTrigger) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    val minute = trigger.minute ?: AutomationRule.DEFAULT_MINUTE
    TextButton(onClick = { picking = true }) { Text(clockText(minute)) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        DayOfWeek.entries.forEach { day ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = day in trigger.days,
                onClick = {
                    onChange(
                        trigger.copy(
                            days =
                                if (day in
                                    trigger.days
                                ) {
                                    trigger.days - day
                                } else {
                                    trigger.days + day
                                },
                        ),
                    )
                },
                label = { Text(stringResource(day.label())) },
            )
        }
    }
    if (picking) {
        TimePickDialog(
            title = "",
            initial = LocalTime(minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR),
            onDismiss = { picking = false },
            onConfirm = {
                picking = false
                onChange(trigger.copy(minute = it.hour * MINUTES_PER_HOUR + it.minute))
            },
        )
    }
}

private const val MINUTES_PER_HOUR = 60

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineChoice(
    trigger: AutomationTrigger,
    viewModel: AutomationViewModel,
    onChange: (AutomationTrigger) -> Unit,
) {
    val routines by remember { viewModel.choices(AutomationActionType.START_ROUTINE) }.collectAsState(emptyList())
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = trigger.targetId.isEmpty(),
            onClick = { onChange(trigger.copy(targetId = "")) },
            label = { Text(stringResource(Res.string.automation_any_routine)) },
        )
        routines.forEach { routine ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = trigger.targetId == routine.id,
                onClick = { onChange(trigger.copy(targetId = routine.id)) },
                label = { Text(routine.title) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TemplateChoice(
    trigger: AutomationTrigger,
    viewModel: AutomationViewModel,
    onChange: (AutomationTrigger) -> Unit,
) {
    val templates by remember { viewModel.templates() }.collectAsState(emptyList())
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = trigger.targetId.isEmpty(),
            onClick = { onChange(trigger.copy(targetId = "")) },
            label = { Text(stringResource(Res.string.automation_any_task)) },
        )
        templates.forEach { template ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = trigger.targetId == template.id,
                onClick = { onChange(trigger.copy(targetId = template.id)) },
                label = { Text(template.title) },
            )
        }
    }
}

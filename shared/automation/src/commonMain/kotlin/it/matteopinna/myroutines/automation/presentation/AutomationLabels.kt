package it.matteopinna.myroutines.automation.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.automation.domain.RunStatus
import it.matteopinna.myroutines.automation.domain.TriggerType
import it.matteopinna.myroutines.automation.resources.Res
import it.matteopinna.myroutines.automation.resources.action_create_task
import it.matteopinna.myroutines.automation.resources.action_notify
import it.matteopinna.myroutines.automation.resources.action_plan_task
import it.matteopinna.myroutines.automation.resources.action_set_profile
import it.matteopinna.myroutines.automation.resources.action_start_routine
import it.matteopinna.myroutines.automation.resources.automation_at
import it.matteopinna.myroutines.automation.resources.automation_summary
import it.matteopinna.myroutines.automation.resources.day_fri
import it.matteopinna.myroutines.automation.resources.day_mon
import it.matteopinna.myroutines.automation.resources.day_sat
import it.matteopinna.myroutines.automation.resources.day_sun
import it.matteopinna.myroutines.automation.resources.day_thu
import it.matteopinna.myroutines.automation.resources.day_tue
import it.matteopinna.myroutines.automation.resources.day_wed
import it.matteopinna.myroutines.automation.resources.status_done
import it.matteopinna.myroutines.automation.resources.status_failed
import it.matteopinna.myroutines.automation.resources.status_ignored
import it.matteopinna.myroutines.automation.resources.status_pending
import it.matteopinna.myroutines.automation.resources.status_skipped
import it.matteopinna.myroutines.automation.resources.trigger_at_time
import it.matteopinna.myroutines.automation.resources.trigger_event
import it.matteopinna.myroutines.automation.resources.trigger_place
import it.matteopinna.myroutines.automation.resources.trigger_routine
import it.matteopinna.myroutines.automation.resources.trigger_task
import it.matteopinna.myroutines.automation.resources.trigger_timer
import it.matteopinna.myroutines.core.automation.AutomationActionType
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun TriggerType.label(): StringResource =
    when (this) {
        TriggerType.AT_TIME -> Res.string.trigger_at_time
        TriggerType.TASK_COMPLETED -> Res.string.trigger_task
        TriggerType.ROUTINE_COMPLETED -> Res.string.trigger_routine
        TriggerType.TIMER_FINISHED -> Res.string.trigger_timer
        TriggerType.EVENT_STARTED -> Res.string.trigger_event
        TriggerType.PLACE_SELECTED -> Res.string.trigger_place
    }

internal fun AutomationActionType.label(): StringResource =
    when (this) {
        AutomationActionType.NOTIFY -> Res.string.action_notify
        AutomationActionType.CREATE_TASK -> Res.string.action_create_task
        AutomationActionType.PLAN_TASK -> Res.string.action_plan_task
        AutomationActionType.START_ROUTINE -> Res.string.action_start_routine
        AutomationActionType.SET_PROFILE -> Res.string.action_set_profile
    }

internal fun RunStatus.label(): StringResource =
    when (this) {
        RunStatus.DONE -> Res.string.status_done
        RunStatus.PENDING -> Res.string.status_pending
        RunStatus.IGNORED -> Res.string.status_ignored
        RunStatus.SKIPPED -> Res.string.status_skipped
        RunStatus.FAILED -> Res.string.status_failed
    }

internal fun DayOfWeek.label(): StringResource =
    when (this) {
        DayOfWeek.MONDAY -> Res.string.day_mon
        DayOfWeek.TUESDAY -> Res.string.day_tue
        DayOfWeek.WEDNESDAY -> Res.string.day_wed
        DayOfWeek.THURSDAY -> Res.string.day_thu
        DayOfWeek.FRIDAY -> Res.string.day_fri
        DayOfWeek.SATURDAY -> Res.string.day_sat
        DayOfWeek.SUNDAY -> Res.string.day_sun
    }

internal fun clockText(minute: Int): String = "%02d:%02d".format(minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR)

private const val MINUTES_PER_HOUR = 60

/** One line about a rule: what starts it and how many things it does. */
@Composable
internal fun AutomationRule.summary(): String {
    val start =
        if (trigger.type == TriggerType.AT_TIME) {
            stringResource(Res.string.automation_at, clockText(trigger.minute ?: 0))
        } else {
            stringResource(trigger.type.label())
        }
    return stringResource(Res.string.automation_summary, start, actions.size)
}

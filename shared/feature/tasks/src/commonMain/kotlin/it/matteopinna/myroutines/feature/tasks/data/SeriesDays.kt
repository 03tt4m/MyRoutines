package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleEvaluator
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import it.matteopinna.myroutines.database.Task as TaskRow

/** Whether the series wants an occurrence on [day]. */
internal fun RecurrenceRule.conditionHolds(
    day: LocalDate,
    clock: Clock,
    zones: ZoneProvider,
    signals: RuleContextProvider,
): Boolean {
    val wanted = condition ?: return true
    val context =
        RuleContext(
            now = clock.now().toLocalDateTime(zones.current()).time,
            today = day,
            places = signals.places(),
            calendarDays = signals.calendarDays(),
        )
    return RuleEvaluator.isSatisfied(wanted, context)
}

/** The occurrence day goes where the series keeps it: the planned day, otherwise the deadline. */
internal fun TaskRow.keepsPlannedDay(): Boolean = (original_due_date ?: due_date) == null && planned_date != null

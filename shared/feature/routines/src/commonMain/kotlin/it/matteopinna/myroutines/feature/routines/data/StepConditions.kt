package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.RunState
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Whether a conditional step is needed right now, from the signals of the day (ADR 0022). */
internal class StepConditions(
    private val database: MyRoutinesDatabase,
    private val signals: RuleContextProvider,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    fun isNeeded(step: RoutineStep): Boolean =
        step.isPhase || step.requirement != Requirement.CONDITIONAL || step.condition.matches(today())

    private fun today(): RuleContext {
        val now = clock.now().toLocalDateTime(zones.current())
        val day = now.date.toString()
        val completed =
            database.routineRunQueries
                .selectDays(from = day, to = day)
                .executeAsList()
                .filter { it.state == RunState.COMPLETED.name || it.state == RunState.PARTIAL.name }
                .mapTo(mutableSetOf()) { it.routine_id }
        return RuleContext(
            now = now.time,
            today = now.date,
            profile = signals.profile(),
            energy = signals.energy(),
            places = signals.places(),
            calendarDays = signals.calendarDays(),
            completed = completed,
        )
    }
}

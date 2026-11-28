package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.routine.RoutineTriggerContext
import it.matteopinna.myroutines.core.work.Energy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Builds the [RoutineTriggerContext] the Planner evaluates routine triggers against (ADR 0011/0012).
 * Extracted from `PlannerViewModel` so the signal-to-context mapping is a pure, testable unit (SRP).
 */
object PlannerContextFactory {
    fun build(
        now: LocalTime,
        today: LocalDate,
        profile: String?,
        energy: Energy?,
        places: Set<String>,
        calendarDays: Set<LocalDate>,
    ): RoutineTriggerContext =
        RoutineTriggerContext(
            now = now,
            today = today,
            profile = profile,
            energy = energy,
            places = places,
            calendarDays = calendarDays,
        )
}

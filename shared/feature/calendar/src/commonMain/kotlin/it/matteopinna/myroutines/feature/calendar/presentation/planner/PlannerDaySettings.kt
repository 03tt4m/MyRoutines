package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayHours
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.DaySituation
import it.matteopinna.myroutines.feature.calendar.domain.planner.Rest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** Hours, rest, situation and availability, saved for the day on screen. */
internal class PlannerDaySettings(
    private val source: PlannerSource,
    private val scope: CoroutineScope,
    private val day: () -> LocalDate,
) {
    fun setHours(hours: DayHours) {
        if (!hours.isValid()) return
        val current = day()
        scope.launch { source.setDayHours(current, hours) }
    }

    fun setRest(rest: Rest, days: BlockedScope) {
        val current = day()
        scope.launch { source.setRest(current, rest, days) }
    }

    fun setSituation(situation: DaySituation) {
        val current = day()
        scope.launch { source.setSituation(current, situation) }
    }

    fun saveAvailability(profile: DayProfile, availability: Availability) {
        if (!availability.isValid()) return
        scope.launch { source.setAvailability(profile, availability) }
    }
}

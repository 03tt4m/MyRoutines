package it.matteopinna.myroutines.feature.calendar.domain

import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayHours
import it.matteopinna.myroutines.feature.calendar.domain.planner.Rest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

/** When to plan each day and when the user rests. Device settings, like the availability. */
interface PlannerHoursSource {
    /** The hours chosen for [day]; null until the user answers. */
    fun observeDayHours(day: LocalDate): Flow<DayHours?> = flowOf(null)

    /** The hours chosen last, proposed for the days still without their own. */
    fun observeLastHours(): Flow<DayHours?> = flowOf(null)

    suspend fun setDayHours(day: LocalDate, hours: DayHours) = Unit

    /** The rest of [day]: its own, else the one of its weekday, else the usual one. */
    fun observeRest(day: LocalDate): Flow<Rest?> = flowOf(null)

    suspend fun setRest(day: LocalDate, rest: Rest, scope: BlockedScope) = Unit
}

/** The availability of [day]: its own hours, else the ones chosen last, else the stored ones. */
@OptIn(ExperimentalCoroutinesApi::class)
fun PlannerSource.observeAvailabilityOn(day: LocalDate): Flow<Availability> =
    observeProfile(day).flatMapLatest { profile ->
        combine(observeAvailability(profile), observeDayHours(day), observeLastHours()) { stored, own, last ->
            val hours = own ?: last
            if (hours == null) stored else stored.copy(start = hours.start, end = hours.end)
        }
    }

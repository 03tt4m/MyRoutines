package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.calendar.domain.PlannerHoursSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayHours
import it.matteopinna.myroutines.feature.calendar.domain.planner.Rest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private const val REST_KEY = "planner.rest"
private const val LAST_HOURS_KEY = "planner.hours.last"

/** Shown and kept free until the user says otherwise. */
private val USUAL_REST = Rest(bed = LocalTime(23, 0), wake = LocalTime(7, 0))

internal class SettingsPlannerHours(
    private val settings: KeyValueStore,
) : PlannerHoursSource {
    override fun observeDayHours(day: LocalDate): Flow<DayHours?> =
        settings.observe(dayHoursKey(day)).map(DayHours::decode)

    override fun observeLastHours(): Flow<DayHours?> = settings.observe(LAST_HOURS_KEY).map(DayHours::decode)

    override suspend fun setDayHours(day: LocalDate, hours: DayHours) {
        settings.put(dayHoursKey(day), hours.encode())
        settings.put(LAST_HOURS_KEY, hours.encode())
    }

    override fun observeRest(): Flow<Rest?> = settings.observe(REST_KEY).map { Rest.decode(it) ?: USUAL_REST }

    override suspend fun setRest(rest: Rest) = settings.put(REST_KEY, rest.encode())

    private fun dayHoursKey(day: LocalDate) = "planner.hours.$day"
}

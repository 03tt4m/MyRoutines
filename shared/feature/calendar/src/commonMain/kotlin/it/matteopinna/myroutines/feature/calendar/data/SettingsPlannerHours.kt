package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.calendar.domain.PlannerHoursSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayHours
import it.matteopinna.myroutines.feature.calendar.domain.planner.Rest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DayOfWeek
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

    override fun observeRest(day: LocalDate): Flow<Rest?> =
        combine(
            settings.observe(restKey(day.toString())),
            settings.observe(restKey(day.dayOfWeek.name)),
            settings.observe(REST_KEY),
        ) { own, weekday, every -> Rest.decode(own ?: weekday ?: every) ?: USUAL_REST }

    override suspend fun setRest(day: LocalDate, rest: Rest, scope: BlockedScope) {
        val keys =
            when (scope) {
                BlockedScope.THIS_DAY -> listOf(restKey(day.toString()))
                BlockedScope.THIS_WEEKDAY -> listOf(restKey(day.dayOfWeek.name))
                BlockedScope.EVERY_DAY -> DayOfWeek.entries.map { restKey(it.name) } + REST_KEY
            }
        keys.forEach { settings.put(it, rest.encode()) }
        // A wider choice also replaces what this day had of its own.
        if (scope != BlockedScope.THIS_DAY) settings.put(restKey(day.toString()), rest.encode())
    }

    private fun restKey(of: String) = "$REST_KEY.$of"

    private fun dayHoursKey(day: LocalDate) = "planner.hours.$day"
}

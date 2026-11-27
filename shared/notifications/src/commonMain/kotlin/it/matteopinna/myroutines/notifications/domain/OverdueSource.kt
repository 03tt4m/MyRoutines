package it.matteopinna.myroutines.notifications.domain

import kotlinx.datetime.LocalDate

/**
 * Implemented by the tasks feature: the titles of open tasks whose deadline is before [today], for the
 * daily summary of late tasks (spec §3 Overdue). The engine asks at delivery time, so the list is fresh.
 */
fun interface OverdueSource {
    suspend fun overdueTitles(today: LocalDate): List<String>
}

package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

/** The order the user gave to the priorities of a day. */
interface PlannerOrder {
    /** Empty leaves the order to the score. */
    fun observeOrder(day: LocalDate): Flow<List<String>> = flowOf(emptyList())

    suspend fun setOrder(day: LocalDate, ids: List<String>) {}
}

package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TravelLegsTest {
    private val gym = TravelStop(9 * 60, "gym")
    private val office = TravelStop(14 * 60, "office")

    @Test
    fun theTripEndsWhenTheCommitmentStartsAndHasAMargin() {
        val legs = travelLegs("home", listOf(office, gym), emptySet()) { _, _ -> 30 }

        assertEquals(listOf("home" to "gym", "gym" to "office"), legs.map { it.fromId to it.toId })
        assertEquals(9 * 60 - 36, legs.first().departMinute)
    }

    @Test
    fun theMarginIsAtLeastFiveMinutes() {
        assertEquals(15, withMargin(10))
        assertEquals(72, withMargin(60))
    }

    @Test
    fun nothingIsProposedForTheSamePlaceOrATripAlreadyThere() {
        assertEquals(emptyList(), travelLegs("gym", listOf(gym), emptySet()) { _, _ -> 30 })
        assertEquals(emptyList(), travelLegs("home", listOf(gym), setOf(9 * 60)) { _, _ -> 30 })
    }

    @Test
    fun anUnknownTimeIsReportedWithoutADeparture() {
        val leg = travelLegs("home", listOf(gym), emptySet()) { _, _ -> null }.single()

        assertNull(leg.departMinute)
    }
}

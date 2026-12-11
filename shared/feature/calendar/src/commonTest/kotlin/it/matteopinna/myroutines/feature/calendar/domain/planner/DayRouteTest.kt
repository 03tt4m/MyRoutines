package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class DayRouteTest {
    private val window = Availability(LocalTime(9, 0), LocalTime(13, 0), capacityPercent = 100, bufferMinutes = 0)

    /** Twenty minutes between any two places, twenty-five with the margin. */
    private fun route(stops: List<RouteStop> = emptyList()) = DayRoute("home", stops) { _, _ -> 20 }

    private fun task(id: String, placeId: String?) =
        Candidate(id, id, 0, asap = false, null, false, plannedDate = null, 60, PlanTier.TARGET, inProgress = false)
            .copy(placeId = placeId)

    private fun starts(route: DayRoute, busy: List<IntRange>, from: Int, vararg tasks: Candidate) =
        DayPlanner
            .plan(window, from, busy, tasks.map { Scored(it, emptyList()) }, route = route)
            .blocks
            .associate { it.scored.candidate.id to it.startMinute }

    @Test
    fun theFirstTripLeavesFromNowOn() {
        assertEquals(mapOf("a" to 565), starts(route(), emptyList(), 540, task("a", "gym")))
    }

    @Test
    fun twoPlacesInARowLeaveTheTimeOfTheTrip() {
        val starts = starts(route(), emptyList(), 0, task("a", "gym"), task("b", "office"))
        assertEquals(mapOf("a" to 540, "b" to 625), starts)
    }

    @Test
    fun aTaskWithoutPlaceStaysOffTheTripToTheNextCommitment() {
        // The commitment at 11:00 is elsewhere: 10:35-11:00 is spent getting there.
        val stops = listOf(RouteStop(660, 720, "gym"))
        val starts = starts(route(stops), listOf(660..720), 0, task("a", null), task("b", null))
        assertEquals(mapOf("a" to 540, "b" to 720), starts)
    }

    @Test
    fun aTaskElsewhereMustLeaveInTimeForTheNextCommitment() {
        // Home at 10:15: from the office the trip back would not fit before it.
        val stops = listOf(RouteStop(615, 660, "home"))
        val starts = starts(route(stops), listOf(615..660), 0, task("a", "office"))
        assertEquals(mapOf("a" to 685), starts)
    }

    @Test
    fun withoutKnownTimesNothingChanges() {
        val starts = starts(DayRoute("home"), emptyList(), 0, task("a", "gym"), task("b", "office"))
        assertEquals(mapOf("a" to 540, "b" to 600), starts)
    }
}

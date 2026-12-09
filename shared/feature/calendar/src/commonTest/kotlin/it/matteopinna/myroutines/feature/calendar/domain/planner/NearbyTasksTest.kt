package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests the new nearbyTasks function: tasks worth doing near where the user will be. */
class NearbyTasksTest {
    private fun task(id: String, place: String?) =
        Candidate(
            id,
            id,
            priority = 0,
            asap = false,
            dueDate = null,
            hardDeadline = false,
            plannedDate = null,
            estimateMinutes = 30,
            tier = PlanTier.TARGET,
            inProgress = false,
            placeId = place,
        )

    private val times = mapOf(("ancona" to "port") to 10, ("ancona" to "mall") to 18, ("ancona" to "far") to 45)
    private val fromHome = mapOf("port" to 90, "mall" to 12, "far" to 100)

    private fun near(vararg tasks: Candidate) =
        nearbyTasks(tasks.toList(), "ancona", "home") { from, to ->
            if (from == "home") fromHome[to] else times[from to to]
        }

    @Test
    fun theSamePlaceAndCloserPlacesWithinTheRadiusComeNearestFirst() {
        val found = near(task("a", "port"), task("b", "ancona"), task("c", null))

        assertEquals(listOf("b", "a"), found.map { it.candidate.id })
        assertEquals(listOf(0, 10), found.map { it.minutes })
    }

    @Test
    fun placesBeyondTheRadiusOrCloserToHomeAreLeftOut() {
        val found = near(task("far", "far"), task("mall", "mall"), task("home", "home"))

        // far is 45 minutes away; mall is 18 away but only 12 from home, so going home is nearer.
        assertEquals(emptyList(), found.map { it.candidate.id })
    }
}

package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.work.TimeLeft
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CandidateAvailabilityTest {
    private val task =
        Candidate(
            id = "t",
            title = "Tesi",
            priority = 0,
            asap = false,
            dueDate = null,
            hardDeadline = false,
            plannedDate = null,
            estimateMinutes = 120,
            tier = PlanTier.TARGET,
            inProgress = false,
        )

    @Test
    fun theLaterOfStartAndNotBeforeHoldsTheTaskBack() {
        val held = task.copy(startDate = LocalDate(2026, 12, 1), earliestDate = LocalDate(2026, 12, 10))

        assertFalse(held.hasStartedBy(LocalDate(2026, 12, 9)))
        assertTrue(held.hasStartedBy(LocalDate(2026, 12, 10)))
    }

    @Test
    fun theBlockLastsWhatIsLeft() {
        assertEquals(120, task.plannedLength)
        assertEquals(50, task.copy(timeLeft = TimeLeft(trackedMinutes = 70)).plannedLength)
    }
}

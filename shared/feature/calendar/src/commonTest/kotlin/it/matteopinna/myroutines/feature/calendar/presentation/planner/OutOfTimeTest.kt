package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.feature.calendar.domain.HardDeadline
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class OutOfTimeTest {
    private val today = LocalDate(2026, 12, 10)
    private val now = LocalDateTime(2026, 12, 10, 10, 0)

    private fun task(id: String, dueMinute: Int, hard: Boolean = true) =
        Candidate(id, id, 0, asap = false, today, hard, plannedDate = null, 60, PlanTier.TARGET, inProgress = false)
            .copy(dueMinute = dueMinute)

    @Test
    fun whatNoLongerFitsBeforeTheHardDeadlineIsOutOfTime() {
        val candidates = listOf(task("tight", 630), task("fine", 720), task("flexible", 630, hard = false))
        val scheduled = listOf(ScheduledTask("fixed", "fixed", today, 840, 60, HardDeadline(today, 870)))

        assertEquals(setOf("tight", "fixed"), outOfTime(candidates, scheduled, now))
    }
}

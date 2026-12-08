package it.matteopinna.myroutines.feature.goals.presentation

import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GoalFormChecksTest {
    private val form = GoalForm("Leggere", GoalKind.TIME, GoalPeriod.DAY, LocalDate(2026, 12, 8))

    @Test
    fun timeLevelsAreClockOrHours() {
        assertEquals(30.0, form.copy(target = "0:30").levels()?.target)
        assertEquals(90.0, form.copy(target = "1,5").levels()?.target)
        assertEquals("1:05", formatClock(65.0))
        assertNull(parseClock("0:75"))
    }

    @Test
    fun theProblemShowsWhileTyping() {
        assertNull(form.levelsProblem())
        assertEquals(LevelsProblem.UNREADABLE, form.copy(target = "0:").levelsProblem())
        assertEquals(LevelsProblem.MINIMUM, form.copy(minimum = "1:00", target = "0:30").levelsProblem())
        assertEquals(LevelsProblem.IDEAL, form.copy(target = "1", ideal = "0:30").levelsProblem())
    }
}

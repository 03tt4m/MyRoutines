package it.matteopinna.myroutines.feature.calendar.domain.planner

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlannerAutomationTest {
    @Test
    fun theOldMorningSwitchBecomesAssisted() {
        assertEquals(PlannerAutomation.ASSISTED, PlannerAutomation.of(null, proposeEveryMorning = true))
        assertEquals(PlannerAutomation.MANUAL, PlannerAutomation.of("rotto", proposeEveryMorning = false))
        assertEquals(PlannerAutomation.AUTOMATIC, PlannerAutomation.of("AUTOMATIC", proposeEveryMorning = false))
    }

    @Test
    fun onlyTheAutomaticLevelsWriteAndNeverOverExistingBlocks() {
        assertTrue(PlannerAutomation.SEMI_AUTOMATIC.appliesByItself(fits = true, untouched = true))
        assertFalse(PlannerAutomation.SEMI_AUTOMATIC.appliesByItself(fits = false, untouched = true))
        assertTrue(PlannerAutomation.AUTOMATIC.appliesByItself(fits = false, untouched = true))
        assertFalse(PlannerAutomation.AUTOMATIC.appliesByItself(fits = true, untouched = false))
        assertFalse(PlannerAutomation.ASSISTED.appliesByItself(fits = true, untouched = true))
    }
}

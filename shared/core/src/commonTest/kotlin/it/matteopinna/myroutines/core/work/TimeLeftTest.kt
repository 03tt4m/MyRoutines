package it.matteopinna.myroutines.core.work

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimeLeftTest {
    @Test
    fun withNothingTrackedTheEstimateIsWhatIsLeft() {
        assertEquals(90, TimeLeft().remaining(90))
        assertEquals(5, TimeLeft().planned(5))
        assertNull(TimeLeft().remaining(null))
        assertNull(TimeLeft().planned(null))
    }

    @Test
    fun ledgerTimeComesOffTheEstimateAndNeverGoesBelowZero() {
        assertEquals(60, TimeLeft(trackedMinutes = 30).remaining(90))
        assertEquals(0, TimeLeft(trackedMinutes = 200).remaining(90))
        assertEquals(MIN_PLANNED_LEFT_MINUTES, TimeLeft(trackedMinutes = 200).planned(90))
        assertNull(TimeLeft(trackedMinutes = 30).remaining(null))
    }

    @Test
    fun aWrittenValueOnlyLosesTheTimeTrackedAfterIt() {
        val written = TimeLeft(trackedMinutes = 50, writtenMinutes = 120, writtenAtTracked = 50)

        assertEquals(120, written.remaining(60))
        assertEquals(100, written.copy(trackedMinutes = 70).remaining(60))
        // A session deleted afterwards does not add time.
        assertEquals(120, written.copy(trackedMinutes = 10).remaining(null))
        assertEquals(MIN_PLANNED_LEFT_MINUTES, written.copy(trackedMinutes = 500).planned(60))
    }

    @Test
    fun zeroWrittenByHandStillGetsAShortBlock() {
        assertEquals(0, TimeLeft(writtenMinutes = 0).remaining(60))
        assertEquals(MIN_PLANNED_LEFT_MINUTES, TimeLeft(writtenMinutes = 0).planned(60))
    }
}

package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

/** A routine that stops repeating keeps its past days on Google: the series ends, it is not deleted. */
class RoutineCopyHistoryTest : GoogleCopierFixture() {
    @Test
    fun routineThatStoppedRepeatingEndsItsGoogleSeriesTheDayBeforeTheChange() =
        runTest {
            val calendarId = "calendar-owner@example.com"
            val id = "0193a1b2-0000-7000-8000-000000000009"
            calendar(calendarId)
            // Mondays and Wednesdays until 2026-12-10, then no days (only when started by hand).
            routine(id, days = 0, history = "2026-12-10|5|WEEK|1|")
            enable(calendarId)
            settings.put(CopySettings.ROUTINES, "1")
            copier.run()

            val rule = rules(calendarId, id).single()
            assertTrue(rule.startsWith("RRULE:FREQ=WEEKLY;BYDAY=MO,WE;UNTIL=20261209"), rule)
        }
}

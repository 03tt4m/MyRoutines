package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val CALENDAR = "calendar-owner@example.com"
private const val TRIPS = "trips@example.com"

class GoogleCopierTripTest : GoogleCopierFixture() {
    @Test
    fun aTripGoesToItsOwnCalendarAndColourEvenWithBlocksOff() =
        runTest {
            calendar(CALENDAR)
            calendar(TRIPS)
            event(kind = "TRAVEL")
            enable(CALENDAR)
            settings.put(CopySettings.TRAVEL_CALENDAR, TRIPS)
            settings.put(CopySettings.TRAVEL_COLOR, "7")

            copier.run()

            val copy = google.events.getValue(TRIPS to googleId)
            assertEquals("7", copy.getValue("colorId").jsonPrimitive.content)
        }

    @Test
    fun withoutAChoiceATripGoesWhereTheRestGoes() =
        runTest {
            calendar(CALENDAR)
            event(kind = "TRAVEL")
            enable(CALENDAR)

            copier.run()

            assertTrue((CALENDAR to googleId) in google.events)
        }
}

package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

/** Changing the start, in the editor or by dragging the whole block, keeps how long the event lasts. */
class EventLengthTest {
    private val event =
        CalendarEvent(
            id = "e",
            title = "Studio",
            startDate = LocalDate(2026, 12, 10),
            startTime = LocalTime(9, 0),
            endTime = LocalTime(10, 30),
            timeZone = TimeZone.of("Europe/Rome"),
        )

    @Test
    fun aNewStartInTheEditorCarriesTheEnd() {
        val moved = event.withStart(LocalDate(2026, 12, 12), LocalTime(23, 0))

        assertEquals(LocalDate(2026, 12, 13), moved.endDate)
        assertEquals(LocalTime(0, 30), moved.endTime)
    }

    @Test
    fun aNewStartOnTheDayOfTheClockChangeKeepsTheLength() {
        val spring = event.withStart(LocalDate(2027, 3, 28), LocalTime(1, 30))

        assertEquals(LocalTime(4, 0), spring.endTime)
    }

    @Test
    fun draggingTheWholeBlockKeepsTheLength() {
        val dragged = event.movedBy(days = 1, minutes = -45)

        assertEquals(LocalDate(2026, 12, 11), dragged.startDate)
        assertEquals(LocalTime(8, 15), dragged.startTime)
        assertEquals(LocalDate(2026, 12, 11), dragged.endDate)
        assertEquals(LocalTime(9, 45), dragged.endTime)
    }
}

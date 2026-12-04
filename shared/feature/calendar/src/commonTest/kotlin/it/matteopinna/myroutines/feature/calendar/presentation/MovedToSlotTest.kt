package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.TimeSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class MovedToSlotTest {
    private val rome = TimeZone.of("Europe/Rome")
    private val newYork = TimeZone.of("America/New_York")

    private fun event(zone: TimeZone) =
        CalendarEvent(
            id = "e",
            title = "Chiamata",
            startDate = LocalDate(2026, 11, 10),
            startTime = LocalTime(9, 0),
            endTime = LocalTime(10, 0),
            timeZone = zone,
        )

    private fun slot(
        day: LocalDate,
        from: Int,
        to: Int,
    ) = TimeSlot(LocalDateTime(day, LocalTime(from, 0)), LocalDateTime(day, LocalTime(to, 0)))

    @Test
    fun theSlotIsReadInTheZoneOfTheUserAndKeptInTheZoneOfTheEvent() {
        val moved = event(newYork).movedTo(slot(LocalDate(2026, 11, 11), 3, 4), rome)

        // Three in the morning in Rome is nine in the evening of the day before in New York.
        assertEquals(LocalDate(2026, 11, 10), moved.startDate)
        assertEquals(LocalTime(21, 0), moved.startTime)
        assertEquals(LocalTime(22, 0), moved.endTime)
        assertEquals(newYork, moved.timeZone)
    }

    @Test
    fun theWeeksWhenOnlyOneZoneHasSummerTimeShiftByAnHourLess() {
        // On 15 March 2026 New York is already on summer time and Rome is not: five hours apart, not six.
        val moved = event(newYork).movedTo(slot(LocalDate(2026, 3, 15), 15, 16), rome)

        assertEquals(LocalTime(10, 0), moved.startTime)
    }
}

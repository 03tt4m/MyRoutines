package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val ROME = TimeZone.of("Europe/Rome")

class CommitmentConversionTest {
    @Test
    fun theTaskKeepsTheInstantAndLengthOfTheCommitment() {
        val london = TimeZone.of("Europe/London")
        val task = commitment(LocalTime(23, 30), LocalTime(0, 15), zone = london).asTask("t", "?", ROME)!!

        assertEquals("2026-11-29", task.plannedDate)
        assertEquals(30, task.plannedMinute)
        assertEquals(45, task.durationMinutes)
    }

    @Test
    fun aDayWithTheClockChangeCountsRealMinutes() {
        // 2026-10-25 in Rome: between 02:00 and 03:00 the clock goes back.
        val day = LocalDate(2026, 10, 25)
        val task = commitment(LocalTime(1, 30), LocalTime(3, 30), day, day).asTask("t", "?", ROME)!!

        assertEquals(180, task.durationMinutes)
    }

    @Test
    fun allDayCommitmentsStayCommitments() {
        assertNull(commitment(null, null).asTask("t", "?", ROME))
    }

    @Test
    fun aCommitmentWithGuestsBecomesATaskThatRemembersTheyAgreed() {
        val copy = commitment(LocalTime(9, 0), LocalTime(10, 0), guests = 2).asTask("t", "?", ROME)?.originCopy

        assertEquals(true, copy?.guestsConfirmed)
        assertEquals(
            false,
            commitment(LocalTime(9, 0), LocalTime(10, 0)).asTask("t", "?", ROME)?.originCopy?.guestsConfirmed,
        )
    }

    private fun commitment(
        start: LocalTime?,
        end: LocalTime?,
        startDay: LocalDate = LocalDate(2026, 11, 28),
        endDay: LocalDate = LocalDate(2026, 11, 29),
        zone: TimeZone = ROME,
        guests: Int = 0,
    ) = GoogleEvent(
        id = "e",
        calendar = GoogleCalendarRef("cal", "Mio", 0),
        event =
            CalendarEvent(
                id = "e",
                title = "Dentista",
                startDate = startDay,
                startTime = start,
                endDate = endDay,
                endTime = end,
                timeZone = zone,
            ),
        editable = true,
        guests = guests,
        occurrence = false,
        link = null,
        masked = false,
        projectReference = ProjectCalendarEventReference.google("g", "e"),
    )
}

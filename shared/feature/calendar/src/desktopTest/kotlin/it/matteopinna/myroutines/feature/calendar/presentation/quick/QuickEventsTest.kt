package it.matteopinna.myroutines.feature.calendar.presentation.quick

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class QuickEventsTest {
    private val day = LocalDate(2026, 12, 10)
    private val event =
        CalendarEvent(
            id = "e",
            title = "Studio",
            startDate = day,
            startTime = LocalTime(9, 0),
            endTime = LocalTime(10, 0),
            timeZone = TimeZone.UTC,
            location = "Biblioteca",
        )

    @Test
    fun theCardChangesDayTimeLengthAndColourOnly() {
        val draft = event.toDraft(null).copy(day = LocalDate(2026, 12, 12), minute = 23 * 60, minutes = 90, color = 3)

        val changed = event.changedTo(draft)

        assertEquals(LocalDate(2026, 12, 12), changed.startDate)
        assertEquals(LocalTime(23, 0), changed.startTime)
        assertEquals(LocalDate(2026, 12, 13), changed.endDate)
        assertEquals(LocalTime(0, 30), changed.endTime)
        assertEquals(3, changed.color)
        assertEquals("Biblioteca", changed.location)
    }

    @Test
    fun anAllDayEventOnlyMovesByDays() {
        val allDay = event.copy(startTime = null, endTime = null, endDate = LocalDate(2026, 12, 11))

        val changed = allDay.changedTo(allDay.toDraft(null).copy(day = LocalDate(2026, 12, 20)))

        assertEquals(LocalDate(2026, 12, 20), changed.startDate)
        assertEquals(LocalDate(2026, 12, 21), changed.endDate)
        assertEquals(null, changed.startTime)
    }

    @Test
    fun aNewBlockKeepsItsKindAndLength() {
        val draft = QuickDraft(QuickType.BLOCK, " Spesa ", day, minute = 18 * 60, minutes = 45)

        val created = draft.toEvent(TimeZone.UTC)

        assertEquals("Spesa", created.title)
        assertEquals(EventKind.BLOCK, created.kind)
        assertEquals(LocalTime(18, 45), created.endTime)
    }

    @Test
    fun aTapProposesAnHourAndADragKeepsItsLength() {
        val start = LocalDateTime(day, LocalTime(9, 0))

        assertEquals(60, newTarget(start, null).minutes)
        assertEquals(90, newTarget(start, LocalDateTime(day, LocalTime(10, 30))).minutes)
    }
}

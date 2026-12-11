package it.matteopinna.myroutines.feature.calendar.presentation.quick

import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.DefaultCalendar
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.GoogleCalendarRef
import it.matteopinna.myroutines.feature.calendar.domain.TaskKindChoice
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
    fun theCardChangesWhatItShowsAndNothingElse() {
        val draft = event.toDraft(null).copy(day = LocalDate(2026, 12, 12), minute = 23 * 60, minutes = 90, color = 3)

        val changed = event.changedTo(draft)

        assertEquals(LocalDate(2026, 12, 12), changed.startDate)
        assertEquals(LocalTime(23, 0), changed.startTime)
        assertEquals(LocalDate(2026, 12, 13), changed.endDate)
        assertEquals(LocalTime(0, 30), changed.endTime)
        assertEquals(3, changed.color)
        assertEquals("Biblioteca", changed.location)
        assertEquals("Studio", changed.title)
    }

    @Test
    fun theNameAndThePlaceCanBeRewritten() {
        val changed = event.changedTo(event.toDraft(null).copy(title = " Ripasso ", place = "Casa"))

        assertEquals("Ripasso", changed.title)
        assertEquals("Casa", changed.location)
        assertEquals("", event.changedTo(event.toDraft(null).copy(place = "")).location)
    }

    @Test
    fun anEndBeforeTheStartIsTheDayAfterAndWholeDaysStay() {
        assertEquals(90, lengthTo(start = 9 * 60, end = 10 * 60 + 30, before = 60))
        assertEquals(120, lengthTo(start = 23 * 60, end = 60, before = 60))
        assertEquals(0, lengthTo(start = 600, end = 600, before = 60))
        assertEquals(24 * 60 + 60, lengthTo(start = 600, end = 660, before = 25 * 60))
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
    fun aLengthTypedOnTheCardCanBeShorterThanAQuarter() {
        val changed = event.changedTo(event.toDraft(null).copy(minutes = 5))

        assertEquals(LocalTime(9, 5), changed.endTime)
    }

    @Test
    fun theCardNeedsANameAndALengthWhenItHasOne() {
        val draft = event.toDraft(null)

        assertTrue(draft.canSave())
        assertFalse(draft.copy(minutes = 0).canSave())
        assertFalse(draft.copy(title = " ").canSave())
        assertTrue(draft.copy(type = QuickType.TASK, minutes = 0).canSave())
    }

    @Test
    fun movingOnTheGridKeepsWhatWasChosenOnTheCard() {
        val held = event.toDraft(null).copy(color = 7, kind = TaskKindChoice.QUICK)
        val read = event.toDraft(null).copy(minute = 600, minutes = 30, kind = TaskKindChoice.TIMED)

        val followed = held.timedLike(read, withKind = true)

        assertEquals(listOf(600, 30, 7), listOf(followed.minute, followed.minutes, followed.color))
        assertEquals(TaskKindChoice.TIMED, followed.kind)
        assertEquals(TaskKindChoice.QUICK, held.timedLike(read, withKind = false).kind)
    }

    @Test
    fun newEventsGoWhereTheSettingsSayWhileTheAppMayWriteThere() {
        val main = GoogleCalendarRef("main", "Io", 0, primary = true)
        val work = GoogleCalendarRef("work", "Lavoro", 0)
        val calendars = listOf(main, work)

        assertEquals("main", DefaultCalendar.fromStorage(null).calendarId(calendars))
        assertEquals("work", DefaultCalendar.fromStorage("work").calendarId(calendars))
        assertEquals("main", DefaultCalendar.fromStorage("gone").calendarId(calendars))
        assertEquals(null, DefaultCalendar.fromStorage(DefaultCalendar.Local.toStorage()).calendarId(calendars))
        assertEquals(null, DefaultCalendar.Primary.calendarId(emptyList()))
    }

    @Test
    fun aTapProposesAnHourAndADragKeepsItsLength() {
        val start = LocalDateTime(day, LocalTime(9, 0))

        assertEquals(60, newTarget(start, null).minutes)
        assertEquals(90, newTarget(start, LocalDateTime(day, LocalTime(10, 30))).minutes)
    }
}

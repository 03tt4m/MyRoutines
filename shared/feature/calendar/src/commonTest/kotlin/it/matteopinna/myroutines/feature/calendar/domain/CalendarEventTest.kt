package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalendarEventTest {
    private val rome = TimeZone.of("Europe/Rome")

    private fun event(
        start: LocalDate,
        recurrence: Recurrence = Recurrence.NONE,
        excluded: Set<LocalDate> = emptySet(),
        end: LocalDate = start,
    ) = CalendarEvent(
        id = "e",
        title = "Lezione",
        startDate = start,
        startTime = LocalTime(9, 0),
        endDate = end,
        endTime = LocalTime(10, 0),
        timeZone = rome,
        recurrence = recurrence,
        excludedDates = excluded,
    )

    @Test
    fun singleEventAppearsOnlyInItsDays() {
        val e = event(LocalDate(2026, 11, 26))
        assertEquals(
            listOf(LocalDate(2026, 11, 26)),
            e.occurrenceStarts(LocalDate(2026, 11, 23), LocalDate(2026, 11, 29)),
        )
        assertEquals(emptyList(), e.occurrenceStarts(LocalDate(2026, 11, 27), LocalDate(2026, 11, 29)))
    }

    @Test
    fun multiDayEventTouchesTheRangeFromBefore() {
        val e = event(LocalDate(2026, 11, 25), end = LocalDate(2026, 11, 28))
        assertEquals(
            listOf(LocalDate(2026, 11, 25)),
            e.occurrenceStarts(LocalDate(2026, 11, 27), LocalDate(2026, 11, 27)),
        )
    }

    @Test
    fun dailyEveryTwoDaysSkipsExclusionsAndStopsAtUntil() {
        val e =
            event(
                LocalDate(2026, 11, 1),
                Recurrence(Frequency.DAILY, interval = 2, until = LocalDate(2026, 11, 9)),
                excluded = setOf(LocalDate(2026, 11, 5)),
            )
        assertEquals(
            listOf(LocalDate(2026, 11, 3), LocalDate(2026, 11, 7), LocalDate(2026, 11, 9)),
            e.occurrenceStarts(LocalDate(2026, 11, 2), LocalDate(2026, 11, 30)),
        )
    }

    @Test
    fun weeklyOnChosenDaysEveryOtherWeek() {
        // Monday 2 November 2026.
        val e =
            event(
                LocalDate(2026, 11, 2),
                Recurrence(Frequency.WEEKLY, interval = 2, days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)),
            )
        assertEquals(
            listOf(LocalDate(2026, 11, 16), LocalDate(2026, 11, 19), LocalDate(2026, 11, 30)),
            e.occurrenceStarts(LocalDate(2026, 11, 9), LocalDate(2026, 11, 30)),
        )
    }

    @Test
    fun weeklySeriesStartingMidweekDoesNotGoBackInTime() {
        // Thursday 5 November 2026, repeating on Mondays and Thursdays.
        val e =
            event(
                LocalDate(2026, 11, 5),
                Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)),
            )
        assertEquals(
            listOf(LocalDate(2026, 11, 5), LocalDate(2026, 11, 9)),
            e.occurrenceStarts(LocalDate(2026, 11, 2), LocalDate(2026, 11, 9)),
        )
    }

    @Test
    fun movingASeriesShiftsItsWeeklyDaysUntilAndOccurrenceLength() {
        val original =
            event(
                LocalDate(2026, 11, 30),
                Recurrence(
                    Frequency.WEEKLY,
                    days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                    until = LocalDate(2026, 12, 31),
                ),
                end = LocalDate(2026, 12, 1),
            )

        val moved = original.withSeriesStart(LocalDate(2026, 12, 2), original.startTime)

        assertEquals(LocalDate(2026, 12, 2), moved.startDate)
        assertEquals(LocalDate(2026, 12, 3), moved.endDate)
        assertEquals(setOf(DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY), moved.recurrence.days)
        assertEquals(LocalDate(2027, 1, 2), moved.recurrence.until)
    }

    @Test
    fun monthlyOnThe31stSkipsShortMonths() {
        val e = event(LocalDate(2026, 1, 31), Recurrence(Frequency.MONTHLY))
        assertEquals(
            listOf(LocalDate(2026, 1, 31), LocalDate(2026, 3, 31), LocalDate(2026, 5, 31)),
            e.occurrenceStarts(LocalDate(2026, 1, 1), LocalDate(2026, 6, 15)),
        )
    }

    @Test
    fun yearlyOnLeapDayOnlyInLeapYears() {
        val e = event(LocalDate(2024, 2, 29), Recurrence(Frequency.YEARLY))
        assertEquals(
            listOf(LocalDate(2024, 2, 29), LocalDate(2028, 2, 29)),
            e.occurrenceStarts(LocalDate(2024, 1, 1), LocalDate(2028, 12, 31)),
        )
    }

    @Test
    fun seriesKeepsWallClockTimeAcrossDaylightSaving() {
        // Rome moves to winter time on 25 October 2026.
        val e = event(LocalDate(2026, 10, 19), Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.MONDAY)))
        val items = e.toItems(LocalDate(2026, 10, 19), LocalDate(2026, 10, 26), rome)
        assertEquals(
            listOf(LocalDateTime(2026, 10, 19, 9, 0), LocalDateTime(2026, 10, 26, 9, 0)),
            items.map { it.start },
        )
    }

    @Test
    fun timedItemIsShownInTheDeviceZone() {
        val e = event(LocalDate(2026, 11, 26))
        val item = e.toItems(LocalDate(2026, 11, 26), LocalDate(2026, 11, 26), TimeZone.of("Europe/London")).single()
        assertEquals(LocalDateTime(2026, 11, 26, 8, 0), item.start)
    }

    @Test
    fun allDayEventKeepsItsDayInEveryZone() {
        val e = event(LocalDate(2026, 11, 26)).copy(startTime = null, endTime = null)
        val item = e.toItems(LocalDate(2026, 11, 26), LocalDate(2026, 11, 26), TimeZone.of("America/New_York")).single()
        assertTrue(item.allDay)
        assertEquals(LocalDate(2026, 11, 26), item.start.date)
    }

    @Test
    fun validationCatchesTheCommonMistakes() {
        val ok = event(LocalDate(2026, 11, 26))
        assertNull(ok.validate())
        assertEquals("title", ok.copy(title = " ").validate()?.field)
        assertEquals("end", ok.copy(endTime = LocalTime(8, 0)).validate()?.field)
        assertEquals("days", ok.copy(recurrence = Recurrence(Frequency.WEEKLY)).validate()?.field)
        assertEquals(
            "until",
            ok.copy(recurrence = Recurrence(Frequency.DAILY, until = LocalDate(2026, 11, 1))).validate()?.field,
        )
        assertNotNull(ok.copy(recurrence = Recurrence(Frequency.DAILY, interval = 0)).validate())
    }

    @Test
    fun overlappingItemsShareTheWidth() {
        val day = LocalDate(2026, 11, 26)

        fun item(key: String, from: Int, to: Int) =
            CalendarItem(
                key = key,
                ref = ItemRef.Activity(key),
                type = ItemType.EVENT,
                title = key,
                start = LocalDateTime(day, LocalTime(from, 0)),
                end = LocalDateTime(day, LocalTime(to, 0)),
                allDay = false,
            )
        val columns = layoutColumns(listOf(item("a", 9, 11), item("b", 10, 12), item("c", 13, 14)), day)
        assertEquals(0 to 2, columns["a"])
        assertEquals(1 to 2, columns["b"])
        assertEquals(0 to 1, columns["c"])
    }
}

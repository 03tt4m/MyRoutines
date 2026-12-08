package it.matteopinna.myroutines.core.routine

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoutineScheduleTest {
    // 2026-11-23 is a Monday.
    private val monday = LocalDate(2026, 11, 23)

    private fun day(offset: Int) = monday.plus(DatePeriod(days = offset))

    @Test
    fun weekdaysEveryWeekIgnoreTheAnchor() {
        val schedule = RoutineSchedule(days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        assertTrue(schedule.isPlannedOn(day(0)))
        assertFalse(schedule.isPlannedOn(day(1)))
        assertTrue(schedule.isPlannedOn(day(4)))
        assertTrue(schedule.isPlannedOn(day(-3)))
    }

    @Test
    fun everyOtherWeekCountsFromTheAnchorWeek() {
        // Anchored on a Wednesday: the whole week of the anchor is week zero.
        val schedule = RoutineSchedule(days = setOf(DayOfWeek.MONDAY), interval = 2, anchor = day(2))
        assertTrue(schedule.isPlannedOn(day(0)))
        assertFalse(schedule.isPlannedOn(day(7)))
        assertTrue(schedule.isPlannedOn(day(14)))
        assertTrue(schedule.isPlannedOn(day(-14)))
        assertFalse(schedule.isPlannedOn(day(-7)))
    }

    @Test
    fun everyNDaysFromTheAnchor() {
        val schedule = RoutineSchedule(unit = RepeatUnit.DAY, interval = 3, anchor = day(1))
        assertTrue(schedule.isPlannedOn(day(1)))
        assertFalse(schedule.isPlannedOn(day(2)))
        assertTrue(schedule.isPlannedOn(day(4)))
        assertTrue(schedule.isPlannedOn(day(-2)))
        assertTrue(schedule.isScheduled)
    }

    @Test
    fun excludedDatesAndHandStartedRoutinesAreNeverPlanned() {
        val daily = RoutineSchedule(days = DayOfWeek.entries.toSet(), excluded = setOf(day(2)))
        assertFalse(daily.isPlannedOn(day(2)))
        assertTrue(daily.isPlannedOn(day(3)))
        val byHand = RoutineSchedule()
        assertFalse(byHand.isScheduled)
        assertFalse(byHand.isPlannedOn(day(0)))
    }

    @Test
    fun roundTripsThroughStorage() {
        val schedule =
            RoutineSchedule(
                days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SUNDAY),
                interval = 2,
                anchor = day(0),
                excluded = setOf(day(8), day(1)),
            )
        val stored =
            RoutineSchedule.fromStorage(
                schedule.storedDays().toLong(),
                schedule.unit.name,
                schedule.interval.toLong(),
                schedule.anchor.toString(),
                schedule.storedExcluded(),
            )
        assertEquals(schedule, stored)
        assertEquals("2026-11-24,2026-12-01", schedule.storedExcluded())
    }

    @Test
    fun olderRowsAndOlderAppsStayReadable() {
        // A day schedule stores every weekday, so an app before step 4b shows it daily.
        assertEquals(127, RoutineSchedule(unit = RepeatUnit.DAY, interval = 2, anchor = day(0)).storedDays())
        // Rows written before step 4b: no unit, interval or anchor.
        val old = RoutineSchedule.fromStorage(5, null, null, null, null)
        assertEquals(RoutineSchedule(days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)), old)
        assertEquals(
            RoutineSchedule.MAX_DAYS,
            RoutineSchedule(unit = RepeatUnit.DAY, interval = 999).normalized().interval,
        )
    }

    @Test
    fun aChangeOfFrequencyLeavesTheDaysGoneByAsTheyWere() {
        val today = LocalDate(2026, 12, 8)
        val daily = RoutineSchedule(unit = RepeatUnit.DAY, anchor = LocalDate(2026, 12, 1))
        val every3 = RoutineSchedule(unit = RepeatUnit.DAY, interval = 3)
        val options = every3.firstDayOptions(today)
        assertEquals(listOf(today, LocalDate(2026, 12, 9), LocalDate(2026, 12, 10)), options)

        val changed = every3.replacing(daily, today, options.last())
        assertTrue(changed.isPlannedOn(LocalDate(2026, 12, 7)))
        assertFalse(changed.isPlannedOn(today))
        assertTrue(changed.isPlannedOn(LocalDate(2026, 12, 10)))
        assertFalse(changed.isPlannedOn(LocalDate(2026, 12, 11)))
        assertTrue(changed.isPlannedOn(LocalDate(2026, 12, 13)))

        val stored = RoutineSchedule.fromStorage(127, "DAY", 3, "2026-12-10", "", changed.storedPast())
        assertEquals(changed.past, stored.past)
    }
}

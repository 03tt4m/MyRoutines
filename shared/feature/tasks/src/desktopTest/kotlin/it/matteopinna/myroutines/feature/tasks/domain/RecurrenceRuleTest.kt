package it.matteopinna.myroutines.feature.tasks.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecurrenceRuleTest {
    private val monday = LocalDate(2026, 11, 23)

    @Test
    fun everyThreeDaysStaysAlignedToTheStart() {
        val rule = RecurrenceRule(RepeatFrequency.DAILY, interval = 3)
        assertEquals(LocalDate(2026, 11, 26), rule.nextAfter(monday, monday))
        // Asked from a day off the grid, it still lands on the grid.
        assertEquals(LocalDate(2026, 11, 29), rule.nextAfter(LocalDate(2026, 11, 27), monday))
    }

    @Test
    fun selectedWeekdaysEveryOtherWeek() {
        val rule =
            RecurrenceRule(RepeatFrequency.WEEKLY, interval = 2, days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY))
        val first = rule.nextAfter(monday, monday)
        assertEquals(LocalDate(2026, 11, 26), first)
        // The week after is skipped.
        assertEquals(LocalDate(2026, 12, 7), rule.nextAfter(first!!, monday))
    }

    @Test
    fun weeklyWithoutDaysUsesTheStartWeekday() {
        val rule = RecurrenceRule(RepeatFrequency.WEEKLY)
        assertEquals(LocalDate(2026, 11, 30), rule.nextAfter(monday, monday))
    }

    @Test
    fun monthlyOnThe31stUsesTheLastDayOfShortMonths() {
        val start = LocalDate(2026, 1, 31)
        val rule = RecurrenceRule(RepeatFrequency.MONTHLY)
        val february = rule.nextAfter(start, start)
        assertEquals(LocalDate(2026, 2, 28), february)
        // The day of the start comes back in longer months.
        assertEquals(LocalDate(2026, 3, 31), rule.nextAfter(february!!, start))
    }

    @Test
    fun yearlyOnLeapDay() {
        val start = LocalDate(2028, 2, 29)
        val rule = RecurrenceRule(RepeatFrequency.YEARLY)
        assertEquals(LocalDate(2029, 2, 28), rule.nextAfter(start, start))
        assertEquals(LocalDate(2032, 2, 29), rule.nextAfter(LocalDate(2031, 2, 28), start))
    }

    @Test
    fun untilEndsTheSeries() {
        val rule = RecurrenceRule(RepeatFrequency.DAILY, until = LocalDate(2026, 11, 24))
        assertNotNull(rule.nextAfter(monday, monday))
        assertNull(rule.nextAfter(LocalDate(2026, 11, 24), monday))
    }

    @Test
    fun afterCompletionCountsFromTheClosingDay() {
        val rule = RecurrenceRule(RepeatFrequency.WEEKLY, interval = 2, anchor = RepeatAnchor.COMPLETION)
        assertEquals(LocalDate(2026, 12, 10), rule.nextFromCompletion(LocalDate(2026, 11, 26)))
        assertEquals(
            LocalDate(2026, 2, 28),
            RecurrenceRule(RepeatFrequency.MONTHLY).nextFromCompletion(LocalDate(2026, 1, 31)),
        )
    }

    @Test
    fun invalidRulesAreRejected() {
        assertNotNull(RecurrenceRule(interval = 0).validate(monday))
        assertNotNull(RecurrenceRule(until = LocalDate(2026, 1, 1)).validate(monday))
        assertNull(RecurrenceRule().validate(monday))
    }

    @Test
    fun weekdayMaskRoundTrips() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)
        assertEquals(65L, days.toMask())
        assertEquals(days, daysFromMask(65L))
    }

    @Test
    fun monthlyOnTheSameWeekdayOfTheSameWeek() {
        // 12 November 2026 is the second Thursday.
        val start = LocalDate(2026, 11, 12)
        val rule = RecurrenceRule(RepeatFrequency.MONTHLY, monthlyBy = MonthlyBy.WEEKDAY)
        assertEquals(LocalDate(2026, 12, 10), rule.nextAfter(start, start))
        assertEquals(LocalDate(2027, 1, 14), rule.nextAfter(LocalDate(2026, 12, 10), start))
    }

    @Test
    fun monthlyOnTheLastWeekday() {
        // 27 November 2026 is the last Friday; January 2027 has five Fridays.
        val start = LocalDate(2026, 11, 27)
        val rule = RecurrenceRule(RepeatFrequency.MONTHLY, interval = 2, monthlyBy = MonthlyBy.LAST_WEEKDAY)
        assertEquals(LocalDate(2027, 1, 29), rule.nextAfter(start, start))
        assertTrue(RecurrenceRule.isLastWeekOfMonth(start))
        assertEquals(4, RecurrenceRule.weekOfMonth(start))
    }

    @Test
    fun aMissingFifthWeekdayFallsOnTheLastOne() {
        // 29 January 2026 is the fifth Thursday; February has four.
        val start = LocalDate(2026, 1, 29)
        val rule = RecurrenceRule(RepeatFrequency.MONTHLY, monthlyBy = MonthlyBy.WEEKDAY)
        assertEquals(LocalDate(2026, 2, 26), rule.nextAfter(start, start))
    }

    @Test
    fun cyclesAreDetected() {
        val edges = listOf("b" to "a", "c" to "b")
        // a would depend on c, which already depends on a through b.
        assertTrue(DependencyGraph.wouldCreateCycle(edges, task = "a", prerequisite = "c"))
        assertTrue(DependencyGraph.wouldCreateCycle(edges, task = "a", prerequisite = "a"))
        assertEquals(false, DependencyGraph.wouldCreateCycle(edges, task = "c", prerequisite = "a"))
    }
}

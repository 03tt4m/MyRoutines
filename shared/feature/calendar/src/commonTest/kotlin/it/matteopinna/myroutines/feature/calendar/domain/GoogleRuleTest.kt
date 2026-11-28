package it.matteopinna.myroutines.feature.calendar.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GoogleRuleTest {
    private val rome = TimeZone.of("Europe/Rome")
    private val tuesday = LocalDate(2026, 12, 1)

    private fun parse(rule: String?) = GoogleRule.parse(rule, tuesday, rome)

    @Test
    fun readsWhatTheEditorCanShow() {
        assertEquals(
            Recurrence(Frequency.WEEKLY, 2, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY), LocalDate(2027, 1, 31)),
            parse("RRULE:FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,TU;UNTIL=20270131T225959Z;WKST=MO"),
        )
        assertEquals(Recurrence(Frequency.DAILY), parse("RRULE:FREQ=DAILY"))
        // A weekly rule with no day repeats on the day of the series.
        assertEquals(Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.TUESDAY)), parse("RRULE:FREQ=WEEKLY"))
        assertEquals(
            Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.TUESDAY), count = 10),
            parse("RRULE:FREQ=WEEKLY;COUNT=10"),
        )
        assertEquals(Recurrence(Frequency.MONTHLY), parse("RRULE:FREQ=MONTHLY;BYMONTHDAY=1"))
        assertEquals(
            Recurrence(Frequency.MONTHLY, days = setOf(DayOfWeek.TUESDAY), weekdayOrdinal = 1),
            parse("RRULE:FREQ=MONTHLY;BYDAY=1TU"),
        )
        assertEquals(
            Recurrence(
                Frequency.MONTHLY,
                days =
                    setOf(
                        DayOfWeek.MONDAY,
                        DayOfWeek.TUESDAY,
                        DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY,
                        DayOfWeek.FRIDAY,
                    ),
                bySetPosition = -1,
            ),
            GoogleRule.parse(
                "RRULE:FREQ=MONTHLY;BYSETPOS=-1;BYDAY=MO,TU,WE,TH,FR",
                LocalDate(2026, 12, 31),
                rome,
            ),
        )
        assertEquals(
            Recurrence(Frequency.YEARLY, until = LocalDate(2030, 12, 1)),
            parse("RRULE:FREQ=YEARLY;BYMONTH=12;UNTIL=20301201"),
        )
    }

    @Test
    fun rejectsRulesTheEditorCannotRepresent() {
        assertNull(parse(null))
        assertNull(parse(""))
        assertNull(parse("RRULE:FREQ=WEEKLY;COUNT=0"))
        assertNull(parse("RRULE:FREQ=WEEKLY;COUNT=10001"))
        assertNull(parse("RRULE:FREQ=WEEKLY;COUNT=5;UNTIL=20270101"))
        assertNull(parse("RRULE:FREQ=MONTHLY;BYMONTHDAY=15"))
        assertNull(parse("RRULE:FREQ=DAILY;BYDAY=MO"))
        assertNull(parse("RRULE:FREQ=HOURLY"))
        assertNull(parse("RRULE:FREQ=DAILY\nRRULE:FREQ=WEEKLY"))
    }

    @Test
    fun writesRulesGoogleReadsBack() {
        val weekly = Recurrence(Frequency.WEEKLY, 3, setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY), LocalDate(2027, 6, 30))
        // Summer time in Rome: the last second of the day is 21:59:59 UTC.
        val timed = GoogleRule.format(weekly, allDay = false, zone = rome)
        assertEquals("RRULE:FREQ=WEEKLY;INTERVAL=3;BYDAY=MO,FR;UNTIL=20270630T215959Z", timed)
        assertEquals(weekly, parse(timed))
        val counted = Recurrence(Frequency.WEEKLY, days = setOf(DayOfWeek.TUESDAY), count = 10)
        val countedRule = GoogleRule.format(counted, allDay = false, zone = rome)
        assertEquals("RRULE:FREQ=WEEKLY;BYDAY=TU;COUNT=10", countedRule)
        assertEquals(counted, parse(countedRule))
        val allDay = GoogleRule.format(Recurrence(Frequency.YEARLY, until = LocalDate(2030, 1, 1)), true, rome)
        assertEquals("RRULE:FREQ=YEARLY;UNTIL=20300101", allDay)
    }
}

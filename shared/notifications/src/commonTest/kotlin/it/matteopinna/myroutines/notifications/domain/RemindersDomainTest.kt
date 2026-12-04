package it.matteopinna.myroutines.notifications.domain

import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RemindersDomainTest {
    private val zone = TimeZone.of("Europe/Rome")
    private val day = LocalDate(2026, 11, 27) // a Friday

    private fun at(date: LocalDate, hour: Int, minute: Int = 0) = LocalDateTime(date, LocalTime(hour, minute))

    @Test
    fun timedAnchorsCountBackInMinutes() {
        val occurrence = AnchorOccurrence("e1", ReminderAnchor.START, day, LocalTime(14, 30), zone, "Dentista")
        val spec = ReminderSpec(ReminderAnchor.START, offsetMinutes = 15)
        assertEquals(at(day, 14, 15).toInstant(zone), spec.dueAt(occurrence, defaultMinute = 540))
    }

    @Test
    fun anchorsWithoutTimeUseTheReminderTimeOrTheDefault() {
        val deadline = AnchorOccurrence("t1", ReminderAnchor.DUE, day, null, zone, "Bolletta")
        val dayBefore = ReminderSpec(ReminderAnchor.DUE, offsetMinutes = MINUTES_PER_DAY, atMinute = 18 * 60)
        assertEquals(at(LocalDate(2026, 11, 26), 18).toInstant(zone), dayBefore.dueAt(deadline, defaultMinute = 540))
        val sameDay = ReminderSpec(ReminderAnchor.DUE, offsetMinutes = 0)
        assertEquals(at(day, 9).toInstant(zone), sameDay.dueAt(deadline, defaultMinute = 540))
    }

    @Test
    fun scheduleMatchesEachReminderWithItsOwnAnchorOnly() {
        val reminders =
            listOf(
                Reminder("r1", ReminderTarget(ReminderTargetType.TASK, "t1"), ReminderSpec(ReminderAnchor.DUE, 0)),
                Reminder("r2", ReminderTarget(ReminderTargetType.TASK, "t1"), ReminderSpec(ReminderAnchor.PLANNED, 0)),
                Reminder("r3", ReminderTarget(ReminderTargetType.EVENT, "t1"), ReminderSpec(ReminderAnchor.START, 0)),
            )
        val occurrences =
            mapOf(
                ReminderTargetType.TASK to
                    listOf(AnchorOccurrence("t1", ReminderAnchor.DUE, day, null, zone, "Bolletta")),
            )
        val due = schedule(reminders, occurrences, defaultMinute = 540)
        assertEquals(listOf("r1"), due.map { it.reminder.id })
        assertEquals("r1@${at(day, 9).toInstant(zone).toEpochMilliseconds()}", due.single().key)
    }

    @Test
    fun quietHoursAcrossMidnightBelongToTheDayTheyStart() {
        val fridayNight = QuietPeriod("q", startMinute = 23 * 60, endMinute = 7 * 60, days = setOf(DayOfWeek.FRIDAY))
        assertTrue(fridayNight.covers(at(day, 23, 30)))
        assertTrue(fridayNight.covers(at(LocalDate(2026, 11, 28), 6, 59)))
        assertFalse(fridayNight.covers(at(LocalDate(2026, 11, 28), 7, 0)))
        assertFalse(fridayNight.covers(at(day, 6, 0))) // Thursday night is not covered
        assertFalse(fridayNight.copy(enabled = false).covers(at(day, 23, 30)))
    }

    @Test
    fun quietHoursWithinTheDayAndWholeDays() {
        val lunch = QuietPeriod("q", startMinute = 13 * 60, endMinute = 14 * 60)
        assertTrue(lunch.covers(at(day, 13, 0)))
        assertFalse(lunch.covers(at(day, 14, 0)))
        val sunday = QuietPeriod("q", startMinute = 0, endMinute = 0, days = setOf(DayOfWeek.SUNDAY))
        assertTrue(sunday.covers(at(LocalDate(2026, 11, 29), 12, 0)))
        assertFalse(sunday.covers(at(day, 12, 0)))
    }

    @Test
    fun labelsSpeakItalian() {
        assertEquals("10 minuti prima", ReminderLabels.describe(ReminderSpec(ReminderAnchor.START, 10), true, 540))
        assertEquals("1 ora e 30 minuti", ReminderLabels.duration(90))
        assertEquals("All'inizio", ReminderLabels.describe(ReminderSpec(ReminderAnchor.START, 0), true, 540))
        assertEquals(
            "Il giorno prima alle 9:00",
            ReminderLabels.describe(ReminderSpec(ReminderAnchor.DUE, MINUTES_PER_DAY), false, 540),
        )
        assertEquals(
            "3 giorni prima alle 18:30",
            ReminderLabels.describe(ReminderSpec(ReminderAnchor.DUE, 3 * MINUTES_PER_DAY, 18 * 60 + 30), false, 540),
        )
    }

    @Test
    fun fittingToAnAnchorWithoutTimeRoundsToWholeDays() {
        val spec = ReminderSpec(ReminderAnchor.START, offsetMinutes = MINUTES_PER_DAY + 30, atMinute = null)
        assertEquals(MINUTES_PER_DAY, spec.fitTo(timed = false).offsetMinutes)
        assertEquals(null, ReminderSpec(ReminderAnchor.START, 0, 600).fitTo(timed = true).atMinute)
    }
}

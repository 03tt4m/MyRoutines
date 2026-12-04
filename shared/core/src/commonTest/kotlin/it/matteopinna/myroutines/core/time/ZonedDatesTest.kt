package it.matteopinna.myroutines.core.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class ZonedDatesTest {
    private val rome = TimeZone.of("Europe/Rome")

    private fun clockAt(instant: String) =
        object : Clock {
            override fun now(): Instant = Instant.parse(instant)
        }

    @Test
    fun theDayChangesAtTheMidnightOfTheZone() {
        assertEquals(LocalDate(2026, 11, 10), clockAt("2026-11-10T22:59:59Z").today(rome))
        assertEquals(LocalDate(2026, 11, 11), clockAt("2026-11-10T23:00:00Z").today(rome))
        assertEquals(LocalDate(2026, 11, 10), clockAt("2026-11-10T23:00:00Z").today(TimeZone.UTC))
    }

    @Test
    fun summerTimeMovesMidnightByOneHour() {
        assertEquals(LocalDate(2026, 3, 28), Instant.parse("2026-03-28T22:59:59Z").localDate(rome))
        assertEquals(LocalDate(2026, 3, 29), Instant.parse("2026-03-28T23:00:00Z").localDate(rome))
        assertEquals(LocalDate(2026, 3, 30), Instant.parse("2026-03-29T22:00:00Z").localDate(rome))
        assertEquals(LocalDate(2026, 10, 25), Instant.parse("2026-10-25T22:59:59Z").localDate(rome))
        assertEquals(LocalDate(2026, 10, 26), Instant.parse("2026-10-25T23:00:00Z").localDate(rome))
    }
}

package it.matteopinna.myroutines.feature.tasks.data

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TaskMaintenanceTimingTest {
    private val rome = TimeZone.of("Europe/Rome")

    private fun wait(now: String) = untilNextRun(Instant.parse(now), rome)

    @Test
    fun waitsForTheNextLocalMidnight() {
        assertEquals(12.hours + 1.minutes, wait("2026-11-10T11:00:00Z"))
        assertEquals(2.minutes, wait("2026-11-10T22:59:00Z"))
        assertEquals(24.hours + 1.minutes, wait("2026-11-10T23:00:00Z"))
    }

    @Test
    fun theDayTheClocksGoForwardLasts23Hours() {
        // Midnight of 29 March 2026 in Rome.
        assertEquals(23.hours + 1.minutes, wait("2026-03-28T23:00:00Z"))
    }

    @Test
    fun theDayTheClocksGoBackLasts25Hours() {
        // Midnight of 25 October 2026 in Rome.
        assertEquals(25.hours + 1.minutes, wait("2026-10-24T22:00:00Z"))
    }

    @Test
    fun theSameInstantIsAnotherDayInAnotherZone() {
        val now = Instant.parse("2026-11-10T23:30:00Z")

        assertEquals(30.minutes + 1.minutes, untilNextRun(now, TimeZone.UTC))
        assertEquals(23.hours + 30.minutes + 1.minutes, untilNextRun(now, rome))
    }
}

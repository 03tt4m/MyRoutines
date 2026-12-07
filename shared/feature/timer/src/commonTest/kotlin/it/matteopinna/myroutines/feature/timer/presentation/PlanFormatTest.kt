package it.matteopinna.myroutines.feature.timer.presentation

import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class PlanFormatTest {
    @Test
    fun `short durations keep the seconds under an hour`() {
        assertEquals("0 s", shortDurationText(0))
        assertEquals("0 s", shortDurationText(-3))
        assertEquals("45 s", shortDurationText(45))
        assertEquals("1 min", shortDurationText(60))
        assertEquals("1 min 30 s", shortDurationText(90))
        assertEquals("59 min 59 s", shortDurationText(3599))
        assertEquals("1 h", shortDurationText(3600))
        assertEquals("1 h 5 min", shortDurationText(3900))
        assertEquals("3 min 40 s", shortDurationText(220.seconds))
    }

    @Test
    fun `a tap moves to the next value on the grid and stays inside the limits`() {
        assertEquals(45, nextSeconds(40, up = true, min = 5, max = 7200))
        assertEquals(35, nextSeconds(40, up = false, min = 5, max = 7200))
        assertEquals(75, nextSeconds(60, up = true, min = 5, max = 7200))
        assertEquals(55, nextSeconds(60, up = false, min = 5, max = 7200))
        assertEquals(360, nextSeconds(300, up = true, min = 5, max = 7200))
        assertEquals(300, nextSeconds(360, up = false, min = 5, max = 7200))
        assertEquals(5, nextSeconds(5, up = false, min = 5, max = 7200))
        assertEquals(0, nextSeconds(5, up = false, min = 0, max = 3600))
        assertEquals(7200, nextSeconds(7200, up = true, min = 5, max = 7200))
    }

    @Test
    fun `going up and down returns to the start on the grid`() {
        listOf(5, 55, 60, 75, 300, 360).forEach { start ->
            val up = nextSeconds(start, up = true, min = 5, max = 7200)
            assertEquals(start, nextSeconds(up, up = false, min = 5, max = 7200), "from $start via $up")
        }
    }

    @Test
    fun `an unknown or missing sound profile is the standard one`() {
        assertEquals(SoundProfile.STANDARD, SoundProfile.fromStorage(null))
        assertEquals(SoundProfile.STANDARD, SoundProfile.fromStorage("ALTRO"))
        assertEquals(SoundProfile.SILENT, SoundProfile.fromStorage("SILENT"))
        SoundProfile.entries.forEach { assertEquals(it, SoundProfile.fromStorage(it.name)) }
    }
}

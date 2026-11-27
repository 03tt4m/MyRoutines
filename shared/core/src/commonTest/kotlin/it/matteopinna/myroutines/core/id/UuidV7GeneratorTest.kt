package it.matteopinna.myroutines.core.id

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class UuidV7GeneratorTest {
    private class FixedClock(
        var millis: Long,
    ) : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
    }

    private val format = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-7[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")

    @Test
    fun hasVersionAndVariantBits() {
        val id = UuidV7Generator(FixedClock(1_764_000_000_000), Random(1)).newId()
        assertTrue(format.matches(id), id)
    }

    @Test
    fun encodesTimestampInFirst48Bits() {
        val id = UuidV7Generator(FixedClock(0x0123_4567_89AB), Random(1)).newId()
        assertEquals("01234567-89ab", id.substring(0, 13))
    }

    @Test
    fun sortsByCreationTime() {
        val clock = FixedClock(1_000)
        val generator = UuidV7Generator(clock, Random(7))
        val first = generator.newId()
        clock.millis = 2_000
        val second = generator.newId()
        assertTrue(first < second)
        assertNotEquals(first, second)
    }

    @Test
    fun derivedIdsAreTheSameForTheSameInputsAndStillVersion7() {
        val first = UuidV7Generator.derived(0x0123_4567_89AB, "session|next")
        assertEquals(first, UuidV7Generator.derived(0x0123_4567_89AB, "session|next"))
        assertNotEquals(first, UuidV7Generator.derived(0x0123_4567_89AB, "other|next"))
        assertTrue(format.matches(first), first)
        assertEquals("01234567-89ab", first.substring(0, 13))
    }
}

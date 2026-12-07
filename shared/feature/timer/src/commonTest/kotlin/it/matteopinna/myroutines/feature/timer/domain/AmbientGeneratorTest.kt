package it.matteopinna.myroutines.feature.timer.domain

import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AmbientGeneratorTest {
    private fun loudness(sound: AmbientSound, volume: Int): Int {
        val samples = ShortArray(44_100)
        AmbientGenerator(AmbientChoice(sound, volume), Random(1)).fill(samples)
        return samples.maxOf { abs(it.toInt()) }
    }

    @Test
    fun everySoundIsAudibleAndFollowsTheVolume() {
        AmbientSound.entries.filter { it != AmbientSound.OFF }.forEach { sound ->
            assertTrue(loudness(sound, 100) > 1_000, sound.name)
            assertTrue(loudness(sound, 10) < loudness(sound, 100), sound.name)
        }
    }

    @Test
    fun nothingPlaysWithoutARunningTimer() {
        assertNull(ambientFor(null, AmbientChoice(AmbientSound.RAIN)))
    }
}

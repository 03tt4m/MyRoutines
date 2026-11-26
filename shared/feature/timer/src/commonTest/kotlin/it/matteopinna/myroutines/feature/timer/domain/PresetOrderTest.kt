package it.matteopinna.myroutines.feature.timer.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class PresetOrderTest {
    private val presets = TimerPreset.BUILT_IN

    @Test
    fun `last used preset moves first and the rest keep their order`() {
        val result = presets.lastUsedFirst(presets[2].id, limit = 3)
        assertEquals(listOf(presets[2], presets[0], presets[1]), result)
    }

    @Test
    fun `unknown or missing last id keeps the original order`() {
        assertEquals(presets.take(2), presets.lastUsedFirst(null, limit = 2))
        assertEquals(presets.take(2), presets.lastUsedFirst("nope", limit = 2))
    }

    @Test
    fun `limit zero or negative gives nothing`() {
        assertEquals(emptyList(), presets.lastUsedFirst(presets[0].id, limit = 0))
        assertEquals(emptyList(), presets.lastUsedFirst(presets[0].id, limit = -1))
    }
}

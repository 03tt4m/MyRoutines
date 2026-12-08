package it.matteopinna.myroutines.feature.calendar.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GridAutoScrollTest {
    @Test
    fun theGridScrollsOnlyNearItsEdges() {
        assertTrue(edgeStep(y = 110f, top = 100f, bottom = 900f, edge = 50f) < 0f)
        assertTrue(edgeStep(y = 20f, top = 100f, bottom = 900f, edge = 50f) < 0f)
        assertTrue(edgeStep(y = 880f, top = 100f, bottom = 900f, edge = 50f) > 0f)
        assertEquals(0f, edgeStep(y = 500f, top = 100f, bottom = 900f, edge = 50f))
        assertEquals(0f, edgeStep(y = 150f, top = 100f, bottom = 900f, edge = 50f))
    }
}

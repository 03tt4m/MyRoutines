package it.matteopinna.myroutines.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SelectionTest {
    @Test
    fun togglingPicksAndUnpicks() {
        val picked = Selection.NONE.toggle("a").toggle("b")
        assertEquals(setOf("a", "b"), picked.ids)
        assertTrue(picked.active)
        assertEquals(setOf("b"), picked.toggle("a").ids)
    }

    @Test
    fun unpickingTheLastItemEndsTheMode() {
        val last = Selection.NONE.toggle("a").toggle("a")
        assertFalse(last.active)
        assertEquals(0, last.count)
    }

    @Test
    fun enterKeepsModeOnWithNothingPicked() {
        val entered = Selection.NONE.enter()
        assertTrue(entered.active)
        assertEquals(0, entered.count)
    }

    @Test
    fun selectAllOfNothingStaysOff() {
        assertFalse(Selection.NONE.selectAll(emptyList()).active)
        assertEquals(setOf("a", "b"), Selection.NONE.selectAll(listOf("a", "b", "a")).ids)
    }

    @Test
    fun retainDropsVanishedIdsAndEndsTheModeWhenNoneLeft() {
        val picked = Selection.NONE.selectAll(listOf("a", "b"))
        assertEquals(setOf("a"), picked.retainOnly(setOf("a", "c")).ids)
        assertFalse(picked.retainOnly(setOf("z")).active)
        assertTrue(picked.retainOnly(setOf("a", "b")) === picked)
    }
}

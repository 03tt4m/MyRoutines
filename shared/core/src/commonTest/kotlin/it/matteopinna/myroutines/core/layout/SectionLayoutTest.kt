package it.matteopinna.myroutines.core.layout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SectionLayoutTest {
    private enum class Block { A, B, C, D }

    private val default = SectionLayout(Block.entries)

    @Test
    fun movesStayInsideTheListAndHiddenBlocksDropFromVisible() {
        val layout = default.moved(Block.C, -1).moved(Block.A, -1).toggled(Block.B)
        assertEquals(listOf(Block.A, Block.C, Block.B, Block.D), layout.order)
        assertEquals(listOf(Block.A, Block.C, Block.D), layout.visible)
        assertSame(layout, layout.moved(Block.D, 1))
        assertEquals(default.order, layout.moved(Block.B, -1).order)
    }

    @Test
    fun encodedLayoutReadsBackAndIgnoresUnknownNames() {
        val layout = default.moved(Block.D, -3).toggled(Block.A).toggled(Block.C)
        assertEquals(layout, SectionLayout.decode(Block.entries, layout.encodeOrder(), layout.encodeHidden()))
        assertEquals(default, SectionLayout.decode(Block.entries, null, ""))

        val old = SectionLayout.decode(Block.entries, "C, OLD,A", "OLD,B")
        assertEquals(listOf(Block.C, Block.A, Block.B, Block.D), old.order)
        assertEquals(setOf(Block.B), old.hidden)
    }

    @Test
    fun presetMatchNeedsTheDefaultOrder() {
        val hidden = setOf(Block.B)
        assertTrue(default.toggled(Block.B).matches(Block.entries, hidden))
        assertFalse(default.toggled(Block.B).moved(Block.A, 1).matches(Block.entries, hidden))
    }
}

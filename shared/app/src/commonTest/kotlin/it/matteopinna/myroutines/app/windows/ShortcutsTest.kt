package it.matteopinna.myroutines.app.windows

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShortcutsTest {
    @Test
    fun defaultsMatchTheSpecAndDoNotClash() {
        val formatted = ShortcutAction.entries.associateWith { it.default.format() }
        assertEquals("Ctrl+Alt+Space", formatted[ShortcutAction.CAPTURE])
        assertEquals("Ctrl+Alt+T", formatted[ShortcutAction.TIMER])
        assertEquals("Ctrl+Alt+F", formatted[ShortcutAction.FOCUS])
        assertEquals("Ctrl+Alt+D", formatted[ShortcutAction.TODAY])
        assertEquals("Ctrl+Alt+P", formatted[ShortcutAction.PLANNER])
        assertEquals("Ctrl+Alt+K", formatted[ShortcutAction.PALETTE])
        assertEquals(formatted.size, formatted.values.toSet().size)
        assertTrue(ShortcutAction.entries.all { it.default.isValid })
    }

    @Test
    fun formatAndParseRoundTrip() {
        val chord = KeyChord(ctrl = true, shift = true, win = true, key = "F5")
        assertEquals("Ctrl+Shift+Win+F5", chord.format())
        assertEquals(chord, KeyChord.parse(chord.format()))
    }

    @Test
    fun parseRejectsMalformedText() {
        assertNull(KeyChord.parse("Space"))
        assertNull(KeyChord.parse("Ctrl+Hyper+A"))
        assertNull(KeyChord.parse("Ctrl+Ctrl+A"))
        assertNull(KeyChord.parse("Ctrl+F13"))
        assertNull(KeyChord.parse("Shift+A"))
    }

    @Test
    fun aChordNeedsCtrlAltOrWin() {
        assertFalse(KeyChord(shift = true, key = "A").isValid)
        assertFalse(KeyChord(key = "A").isValid)
        assertTrue(KeyChord(win = true, key = "A").isValid)
    }

    @Test
    fun assignRejectsDuplicatesWithTheOwner() {
        val change = ShortcutBindings().assign(ShortcutAction.TODAY, ShortcutAction.TIMER.default)
        assertEquals(ShortcutChange.Duplicate(ShortcutAction.TIMER), change)
    }

    @Test
    fun assignRejectsInvalidChords() {
        assertEquals(ShortcutChange.Invalid, ShortcutBindings().assign(ShortcutAction.TODAY, KeyChord(key = "Q")))
    }

    @Test
    fun assigningTheDefaultAgainDropsTheOverride() {
        val custom = KeyChord(ctrl = true, alt = true, key = "Y")
        val applied = assertIs<ShortcutChange.Applied>(ShortcutBindings().assign(ShortcutAction.TODAY, custom))
        assertTrue(applied.bindings.isCustom(ShortcutAction.TODAY))
        val back =
            assertIs<ShortcutChange.Applied>(
                applied.bindings.assign(ShortcutAction.TODAY, ShortcutAction.TODAY.default),
            )
        assertFalse(back.bindings.isCustom(ShortcutAction.TODAY))
    }

    @Test
    fun aChordFreedByAnActionCanBeTaken() {
        val moved =
            assertIs<ShortcutChange.Applied>(
                ShortcutBindings().assign(ShortcutAction.TIMER, KeyChord(ctrl = true, alt = true, key = "Y")),
            )
        assertIs<ShortcutChange.Applied>(moved.bindings.assign(ShortcutAction.TODAY, ShortcutAction.TIMER.default))
    }

    @Test
    fun encodeDecodeKeepsOnlyValidOverrides() {
        val custom = KeyChord(alt = true, key = "F9")
        val applied = assertIs<ShortcutChange.Applied>(ShortcutBindings().assign(ShortcutAction.PLANNER, custom))
        assertEquals(custom, ShortcutBindings.decode(applied.bindings.encode()).chordFor(ShortcutAction.PLANNER))

        val decoded = ShortcutBindings.decode("PLANNER=garbage;NOPE=Ctrl+A;TODAY=Ctrl+Alt+T;;CAPTURE=Win+Q")
        assertEquals(ShortcutAction.PLANNER.default, decoded.chordFor(ShortcutAction.PLANNER))
        assertEquals(ShortcutAction.TODAY.default, decoded.chordFor(ShortcutAction.TODAY)) // clashes with TIMER
        assertEquals(KeyChord(win = true, key = "Q"), decoded.chordFor(ShortcutAction.CAPTURE))
    }
}

package it.matteopinna.myroutines.app.windows

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WindowsKeysTest {
    @Test
    fun virtualKeysFollowWin32() {
        assertEquals(0x20, KeyChord(ctrl = true, key = "Space").windowsVirtualKey())
        assertEquals(0x41, KeyChord(ctrl = true, key = "A").windowsVirtualKey())
        assertEquals(0x5A, KeyChord(ctrl = true, key = "Z").windowsVirtualKey())
        assertEquals(0x30, KeyChord(ctrl = true, key = "0").windowsVirtualKey())
        assertEquals(0x70, KeyChord(ctrl = true, key = "F1").windowsVirtualKey())
        assertEquals(0x7B, KeyChord(ctrl = true, key = "F12").windowsVirtualKey())
        assertNull(KeyChord(ctrl = true, key = "F13").windowsVirtualKey())
    }

    @Test
    fun modifiersAlwaysIncludeNoRepeat() {
        assertEquals(0x4000 or 0x2 or 0x1, KeyChord(ctrl = true, alt = true, key = "T").windowsModifiers())
        assertEquals(0x4000 or 0x8 or 0x4, KeyChord(win = true, shift = true, key = "T").windowsModifiers())
    }

    @Test
    fun startupEntryDependsOnMode() {
        val exe = "C:\\Users\\m\\AppData\\Local\\MyRoutines\\MyRoutines.exe"
        assertNull(startupRegistryValue(exe, StartupMode.OFF))
        assertEquals("\"$exe\"", startupRegistryValue(exe, StartupMode.FULL))
        assertEquals("\"$exe\" --tray", startupRegistryValue(exe, StartupMode.TRAY))
    }

    @Test
    fun trayFlagIsRecognised() {
        assertEquals(true, LaunchOptions.startsInTray(arrayOf("--tray")))
        assertEquals(false, LaunchOptions.startsInTray(emptyArray()))
    }
}

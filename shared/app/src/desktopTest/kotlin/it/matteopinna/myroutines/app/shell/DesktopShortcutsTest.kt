@file:OptIn(InternalComposeUiApi::class)

package it.matteopinna.myroutines.app.shell

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.app.windows.WindowKeys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopShortcutsTest {
    private val opened = mutableListOf<Destination>()
    private var undone = 0
    private var canUndo = true

    private fun press(key: Key, ctrl: Boolean = true, alt: Boolean = false, type: KeyEventType = KeyEventType.KeyDown) =
        desktopShortcut(
            event = KeyEvent(key = key, type = type, isCtrlPressed = ctrl, isAltPressed = alt),
            destinations = listOf(Destination.TODAY, Destination.INBOX),
            onCapture = {},
            onSearch = {},
            onShortcuts = {},
            onNavigate = { opened += it },
            onUndo = {
                if (canUndo) undone++
                canUndo
            },
        )

    @Test
    fun ctrlDigitOpensTheSectionAtThatPosition() {
        assertTrue(press(Key.Two))
        assertFalse(press(Key.Nine))
        assertEquals(listOf(Destination.INBOX), opened)
    }

    @Test
    fun ctrlZIsUsedOnlyWhenThereIsSomethingToUndo() {
        assertTrue(press(Key.Z))
        canUndo = false
        assertFalse(press(Key.Z))
        assertEquals(1, undone)
    }

    @Test
    fun ctrlAStaysWithTheTextFieldAndAltGrOrPlainKeysAreNotShortcuts() {
        assertFalse(press(Key.A))
        assertFalse(press(Key.Two, alt = true))
        assertFalse(press(Key.Two, ctrl = false))
        assertFalse(press(Key.Two, type = KeyEventType.KeyUp))
        assertTrue(opened.isEmpty())
    }

    @Test
    fun theWindowIgnoresKeysUntilTheShellListens() {
        val keys = WindowKeys()
        val event = KeyEvent(key = Key.K, type = KeyEventType.KeyDown, isCtrlPressed = true)
        assertFalse(keys.handle(event))

        keys.handler = { true }
        assertTrue(keys.handle(event))
    }
}

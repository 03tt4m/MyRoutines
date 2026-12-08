package it.matteopinna.myroutines.app.shell

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import it.matteopinna.myroutines.app.navigation.Destination

private val DIGIT_KEYS =
    listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)

private fun Key.sectionIndex(): Int? = DIGIT_KEYS.indexOf(this).takeIf { it >= 0 }

/**
 * The keyboard shortcuts of the Windows window (style guide): Ctrl+N capture, Ctrl+K search, Ctrl+Z undo of the
 * action offered by the snackbar, Ctrl+/ list, Ctrl+1..9 sections. Returns true when the key was used.
 */
internal fun desktopShortcut(
    event: KeyEvent,
    destinations: List<Destination>,
    onCapture: () -> Unit,
    onSearch: () -> Unit,
    onShortcuts: () -> Unit,
    onNavigate: (Destination) -> Unit,
    onUndo: () -> Boolean,
): Boolean {
    // AltGr arrives as Ctrl+Alt and types characters (AltGr+5 is the euro sign): it is never a shortcut.
    if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed || event.isAltPressed) return false
    return when {
        event.key == Key.N -> {
            onCapture()
            true
        }

        event.key == Key.K -> {
            onSearch()
            true
        }

        event.key == Key.Z -> {
            onUndo()
        }

        event.key == Key.Slash -> {
            onShortcuts()
            true
        }

        event.key.sectionIndex() != null -> {
            val target = destinations.getOrNull(event.key.sectionIndex() ?: -1)
            if (target != null) {
                onNavigate(target)
                true
            } else {
                false
            }
        }

        else -> {
            false
        }
    }
}

/** Ctrl+A, read only after the focused control: see [it.matteopinna.myroutines.app.windows.WindowKeys]. */
internal fun isSelectAll(event: KeyEvent): Boolean =
    event.type == KeyEventType.KeyDown && event.isCtrlPressed && !event.isAltPressed && event.key == Key.A

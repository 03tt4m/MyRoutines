package it.matteopinna.myroutines.app.windows

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.input.key.KeyEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** What the Windows host gives the shared UI: commands to run and the state of each global shortcut. */
interface WindowsIntegration {
    /** Actions the main window must perform (navigation, palette, capture dialog, Focus). */
    val commands: Flow<ShortcutAction>

    val shortcutStates: StateFlow<Map<ShortcutAction, ShortcutState>>

    /**
     * "Sync now" of the toolbar: asks the sync engine for a pass and reports how it went, so the button can
     * show the outcome without opening Settings. Null on Android (there the section has its own button).
     */
    val sync: SyncQuickAction? get() = null

    /** Keys typed in the main window, whatever has the focus. */
    val keys: WindowKeys

    /** Releases (true) or registers again (false) the global shortcuts while a new one is recorded. */
    fun setShortcutsPaused(paused: Boolean) = Unit
}

/**
 * The window shortcuts: the shared shell says what they do, the host feeds every key of the window.
 * A key handler inside the page only saw keys while something there had the focus.
 */
class WindowKeys {
    var handler: ((KeyEvent) -> Boolean)? = null

    fun handle(event: KeyEvent): Boolean = handler?.invoke(event) == true

    /** Keys the focused control did not use: shortcuts a text field must be able to keep. */
    var unusedHandler: ((KeyEvent) -> Boolean)? = null

    fun handleUnused(event: KeyEvent): Boolean = unusedHandler?.invoke(event) == true
}

/** Quick sync of the Windows toolbar: a request and the state to show. */
interface SyncQuickAction {
    val status: StateFlow<SyncQuickStatus>

    fun request()
}

/** What the quick sync button shows: idle, a pass running, or the outcome of the last one. */
enum class SyncQuickStatus {
    IDLE,
    RUNNING,
    DONE,
    OFFLINE,
    QUOTA,
    SIGNED_OUT,
    SERVER,
    LOCAL,
}

/** Null everywhere except on Windows, so Android never shows the Windows settings. */
val LocalWindowsIntegration = compositionLocalOf<WindowsIntegration?> { null }

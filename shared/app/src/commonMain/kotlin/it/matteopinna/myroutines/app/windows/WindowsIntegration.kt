package it.matteopinna.myroutines.app.windows

import androidx.compose.runtime.compositionLocalOf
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

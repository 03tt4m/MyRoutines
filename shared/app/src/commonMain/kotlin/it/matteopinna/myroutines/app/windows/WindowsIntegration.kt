package it.matteopinna.myroutines.app.windows

import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** What the Windows host gives the shared UI: commands to run and the state of each global shortcut. */
interface WindowsIntegration {
    /** Actions the main window must perform (navigation, palette, capture dialog, Focus). */
    val commands: Flow<ShortcutAction>

    val shortcutStates: StateFlow<Map<ShortcutAction, ShortcutState>>
}

/** Null everywhere except on Windows, so Android never shows the Windows settings. */
val LocalWindowsIntegration = compositionLocalOf<WindowsIntegration?> { null }

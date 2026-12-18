package it.matteopinna.myroutines.desktop

import it.matteopinna.myroutines.app.windows.HotkeyManager
import it.matteopinna.myroutines.app.windows.QuickSyncAction
import it.matteopinna.myroutines.app.windows.ShortcutAction
import it.matteopinna.myroutines.app.windows.ShortcutState
import it.matteopinna.myroutines.app.windows.SyncQuickAction
import it.matteopinna.myroutines.app.windows.UnsupportedHotkeyBackend
import it.matteopinna.myroutines.app.windows.WindowKeys
import it.matteopinna.myroutines.app.windows.WindowsIntegration
import it.matteopinna.myroutines.app.windows.WindowsSettingsRepository
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import org.koin.core.Koin

private const val COMMAND_BUFFER = 8

/** The global shortcuts and what the app window listens to. */
internal class DesktopShortcuts(
    val hotkeys: HotkeyManager,
    val commands: MutableSharedFlow<ShortcutAction>,
    val integration: WindowsIntegration,
)

internal fun startShortcuts(
    koin: Koin,
    windowsSettings: WindowsSettingsRepository,
): DesktopShortcuts {
    // Global shortcuts: the manager keeps Windows registrations equal to the settings. Without the native
    // layer (or off Windows) the app works the same, minus the shortcuts.
    val hotkeys =
        HotkeyManager(
            backend = Win32HotkeyBackend.createOrNull() ?: UnsupportedHotkeyBackend,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
    hotkeys.start(windowsSettings.observe().map { it.shortcuts })
    val shortcutCommands = MutableSharedFlow<ShortcutAction>(extraBufferCapacity = COMMAND_BUFFER)
    // Toolbar "sync now": the button in the sidebar asks for a pass and shows how it ended.
    val quickSync =
        QuickSyncAction(
            coordinator = koin.get<SyncCoordinator>(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
    quickSync.start()
    val integration =
        object : WindowsIntegration {
            override val commands: Flow<ShortcutAction> = shortcutCommands
            override val shortcutStates: StateFlow<Map<ShortcutAction, ShortcutState>> = hotkeys.states
            override val sync: SyncQuickAction = quickSync
            override val keys = WindowKeys()

            override fun setShortcutsPaused(paused: Boolean) = hotkeys.setPaused(paused)
        }
    return DesktopShortcuts(hotkeys, shortcutCommands, integration)
}

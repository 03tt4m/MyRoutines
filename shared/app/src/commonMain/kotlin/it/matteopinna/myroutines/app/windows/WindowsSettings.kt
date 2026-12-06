package it.matteopinna.myroutines.app.windows

import it.matteopinna.myroutines.app.settings.SettingKeys
import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** What the app does when Windows starts. */
enum class StartupMode {
    /** Not started with the system. */
    OFF,

    /** Starts hidden, only the tray icon. */
    TRAY,

    /** Starts with the window open. */
    FULL,
}

/** What the window's close button does. */
enum class CloseBehavior {
    /** Hides the window; the app (and a running timer) stays in the tray. */
    TRAY,
    EXIT,
}

data class WindowsSettings(
    val shortcuts: ShortcutBindings = ShortcutBindings(),
    val startup: StartupMode = StartupMode.OFF,
    val closeBehavior: CloseBehavior = CloseBehavior.TRAY,
    /** Capture and timer shortcuts open a small floating window instead of the main one. */
    val miniWindow: Boolean = true,
    val trayItems: Set<TrayMenuItem> = TrayMenuItem.entries.toSet(),
)

/** Windows-only preferences; they describe this PC, so they never leave the device. */
class WindowsSettingsRepository(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<WindowsSettings> =
        combine(
            store.observe(SettingKeys.windowsShortcuts.key),
            store.observe(SettingKeys.windowsStartup.key),
            store.observe(SettingKeys.windowsClose.key),
            store.observe(SettingKeys.windowsMiniWindow.key),
            store.observe(SettingKeys.windowsTrayItems.key),
        ) { shortcuts, startup, close, mini, tray ->
            WindowsSettings(
                shortcuts = ShortcutBindings.decode(shortcuts),
                startup = StartupMode.entries.firstOrNull { it.name == startup } ?: StartupMode.OFF,
                closeBehavior = CloseBehavior.entries.firstOrNull { it.name == close } ?: CloseBehavior.TRAY,
                miniWindow = mini?.toBooleanStrictOrNull() ?: true,
                trayItems = TrayMenuItem.decode(tray),
            )
        }

    /** Stores the new chord unless it is invalid or already used by another action. */
    suspend fun setShortcut(current: ShortcutBindings, action: ShortcutAction, chord: KeyChord): ShortcutChange {
        val change = current.assign(action, chord)
        if (change is ShortcutChange.Applied) {
            store.put(SettingKeys.windowsShortcuts.key, change.bindings.encode())
        }
        return change
    }

    suspend fun resetShortcuts() = store.put(SettingKeys.windowsShortcuts.key, "")

    suspend fun setStartup(mode: StartupMode) = store.put(SettingKeys.windowsStartup.key, mode.name)

    suspend fun setCloseBehavior(behavior: CloseBehavior) = store.put(SettingKeys.windowsClose.key, behavior.name)

    suspend fun setMiniWindow(enabled: Boolean) = store.put(SettingKeys.windowsMiniWindow.key, enabled.toString())

    suspend fun setTrayItems(items: Set<TrayMenuItem>) =
        store.put(SettingKeys.windowsTrayItems.key, TrayMenuItem.encode(items))

    suspend fun reset() {
        val defaults = WindowsSettings()
        resetShortcuts()
        setStartup(defaults.startup)
        setCloseBehavior(defaults.closeBehavior)
        setMiniWindow(defaults.miniWindow)
        setTrayItems(defaults.trayItems)
    }
}

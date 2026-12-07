package it.matteopinna.myroutines.app.windows

/** What the tray menu asks of the app. */
class TrayCommands(
    val shortcut: (ShortcutAction) -> Unit,
    val openMini: (MiniMode) -> Unit,
)

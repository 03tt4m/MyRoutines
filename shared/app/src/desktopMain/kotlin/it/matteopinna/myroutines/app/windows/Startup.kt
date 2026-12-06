package it.matteopinna.myroutines.app.windows

/** Value of the Windows "Run" registry entry for [mode]; null means the entry must not exist. */
fun startupRegistryValue(executable: String, mode: StartupMode): String? =
    when (mode) {
        StartupMode.OFF -> null
        StartupMode.TRAY -> "\"$executable\" ${LaunchOptions.TRAY_FLAG}"
        StartupMode.FULL -> "\"$executable\""
    }

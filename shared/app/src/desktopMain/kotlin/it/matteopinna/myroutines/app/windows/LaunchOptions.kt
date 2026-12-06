package it.matteopinna.myroutines.app.windows

/** Command line switches of the desktop app. */
object LaunchOptions {
    /** Set by the startup entry in "Solo nel tray": the app starts without opening the window. */
    const val TRAY_FLAG = "--tray"

    fun startsInTray(args: Array<String>): Boolean = TRAY_FLAG in args
}

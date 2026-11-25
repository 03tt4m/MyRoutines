package it.matteopinna.myroutines.desktop

import java.io.File

internal object DesktopPaths {
    private const val APP_FOLDER = "MyRoutines"

    /**
     * %APPDATA%\MyRoutines on Windows, so data survives reinstalls and upgrades.
     * `-Dmyroutines.dataDir=...` overrides it, which keeps development data apart from real data.
     */
    fun dataDirectory(): File {
        val override = System.getProperty("myroutines.dataDir")
        val base =
            override?.let(::File)
                ?: System.getenv("APPDATA")?.let { File(it, APP_FOLDER) }
                ?: File(System.getProperty("user.home"), ".local/share/$APP_FOLDER")
        return base.apply { mkdirs() }
    }
}

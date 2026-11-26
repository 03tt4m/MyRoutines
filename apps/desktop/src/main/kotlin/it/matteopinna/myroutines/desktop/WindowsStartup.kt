package it.matteopinna.myroutines.desktop

import it.matteopinna.myroutines.app.windows.StartupMode
import it.matteopinna.myroutines.app.windows.startupRegistryValue

private const val RUN_KEY = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run"
private const val VALUE_NAME = "MyRoutines"

/**
 * "Start with Windows" through the per-user Run key (no admin rights). Only the installed app
 * (launched by its jpackage executable) registers itself: a development run must not.
 */
object WindowsStartup {
    private val executable: String? =
        System
            .getProperty(
                "jpackage.app-path",
            )?.takeIf { System.getProperty("os.name").orEmpty().startsWith("Windows") }

    fun apply(mode: StartupMode) {
        val exe = executable ?: return
        val value = startupRegistryValue(exe, mode)
        val command =
            if (value == null) {
                listOf("reg", "delete", RUN_KEY, "/v", VALUE_NAME, "/f")
            } else {
                listOf("reg", "add", RUN_KEY, "/v", VALUE_NAME, "/t", "REG_SZ", "/d", value, "/f")
            }
        // Best effort: a missing value on delete is not an error worth reporting.
        runCatching {
            ProcessBuilder(
                command,
            ).redirectErrorStream(true).start().also { it.inputStream.readBytes() }.waitFor()
        }
    }
}

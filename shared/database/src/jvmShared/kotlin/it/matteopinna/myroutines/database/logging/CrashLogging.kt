package it.matteopinna.myroutines.database.logging

import it.matteopinna.myroutines.core.logging.Logger

/**
 * Writes an unexpected crash to the local log before the platform handles it, so the user can export it
 * from Settings > Diagnostics (spec §21 "severe error: recovery/saved state/ID/diagnostics").
 */
object CrashLogging {
    fun install(logger: Logger) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { logger.error("Crash", "Uncaught in ${thread.name}", error) }
            previous?.uncaughtException(thread, error)
        }
    }
}

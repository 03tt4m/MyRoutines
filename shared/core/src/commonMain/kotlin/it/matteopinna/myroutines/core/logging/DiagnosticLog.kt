package it.matteopinna.myroutines.core.logging

/**
 * The recent local log, read only when the user exports a diagnostics file on purpose (spec §1, §12, §21:
 * diagnostics are local and voluntarily exported, never sent anywhere by the app).
 */
interface DiagnosticLog {
    /** The latest log lines, oldest first. */
    fun recentText(): String
}

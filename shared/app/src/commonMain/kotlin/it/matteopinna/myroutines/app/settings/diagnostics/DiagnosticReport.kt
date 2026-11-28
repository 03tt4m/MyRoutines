package it.matteopinna.myroutines.app.settings.diagnostics

import kotlin.time.Instant

/**
 * The text file the user exports from Settings > Diagnostics (spec §1, §12, §21): what is needed to
 * understand a problem, and nothing the user did not choose to share. No data of tasks, events or notes
 * goes in it, only versions and the local log.
 */
internal object DiagnosticReport {
    fun build(
        versionName: String,
        schemaVersion: Long,
        timeZone: String,
        createdAt: Instant,
        log: String,
    ): String =
        buildString {
            appendLine("MyRoutines - diagnostica")
            appendLine("Creato: $createdAt")
            appendLine("Versione app: $versionName")
            appendLine("Versione database: $schemaVersion")
            appendLine("Fuso orario: $timeZone")
            appendLine()
            appendLine("Registro locale:")
            append(log.ifBlank { "(vuoto)\n" })
        }

    fun fileName(createdAt: Instant): String =
        "myroutines-diagnostica-" + createdAt.toString().take(DATE_LENGTH) + ".txt"

    private const val DATE_LENGTH = 10
}

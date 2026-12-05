package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.core.ledger.EntryDetails
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** Why a row of an imported file is left out. */
enum class ImportProblem { UNREADABLE, NO_TITLE, BAD_TIME, END_NOT_AFTER_START, BAD_DURATION, BAD_OUTCOME, BAD_DETAILS }

data class RejectedRow(
    val line: Int,
    val reason: ImportProblem,
)

private const val MANUAL = "MANUAL"
private const val COMPLETED = "COMPLETED"
private val outcomes = setOf(COMPLETED, "PARTIAL", "INTERRUPTED", "ABANDONED")

internal sealed interface ParsedRow {
    data class Good(
        val entry: LedgerEntry,
    ) : ParsedRow

    data class Bad(
        val row: RejectedRow,
    ) : ParsedRow
}

/** Checks one row and fills what it leaves out. */
@Suppress("ReturnCount") // One rejection per column that cannot be read.
internal fun parseRow(source: SourceRow): ParsedRow {
    fun bad(reason: ImportProblem) = ParsedRow.Bad(RejectedRow(source.line, reason))
    val fields = source.fields ?: return bad(ImportProblem.UNREADABLE)

    fun text(name: String) = fields[name]?.trim()?.ifEmpty { null }
    val title = text("title") ?: return bad(ImportProblem.NO_TITLE)
    val start = text("started_at")?.let(::instant) ?: return bad(ImportProblem.BAD_TIME)
    val end = text("ended_at")?.let(::instant) ?: return bad(ImportProblem.BAD_TIME)
    if (end <= start) return bad(ImportProblem.END_NOT_AFTER_START)
    val (duration, pause) =
        times(end - start, text("duration_ms"), text("pause_ms"))
            ?: return bad(ImportProblem.BAD_DURATION)
    val outcome = text("outcome")?.uppercase() ?: COMPLETED
    if (outcome !in outcomes) return bad(ImportProblem.BAD_OUTCOME)
    val details = details(::text) ?: return bad(ImportProblem.BAD_DETAILS)
    return ParsedRow.Good(
        LedgerEntry(
            source = MANUAL,
            title = title,
            startedAt = start,
            endedAt = end,
            duration = duration,
            pause = pause,
            outcome = outcome,
            notes = fields["notes"].orEmpty(),
            details = details,
        ),
    )
}

/** Instants are kept to the millisecond, like the ledger. */
private fun instant(text: String): Instant? =
    runCatching { Instant.fromEpochMilliseconds(Instant.parse(text).toEpochMilliseconds()) }.getOrNull()

/** Duration and pause, which must fit in [span]; a missing duration is what the pause leaves of it. */
private fun times(span: Duration, durationText: String?, pauseText: String?): Pair<Duration, Duration>? {
    val pause = pauseText?.let { it.toLongOrNull()?.milliseconds ?: return null } ?: Duration.ZERO
    val duration = durationText?.let { it.toLongOrNull()?.milliseconds ?: return null } ?: (span - pause)
    val fits = !pause.isNegative() && duration.isPositive() && duration <= span && pause <= span
    return if (fits) duration to pause else null
}

private fun details(text: (String) -> String?): EntryDetails? {
    var unreadable = false

    fun <T : Any> number(name: String, read: (String) -> T?): T? =
        text(name)?.let { value -> read(value).also { if (it == null) unreadable = true } }
    val details =
        EntryDetails(
            quantity = number("quantity") { it.replace(',', '.').toDoubleOrNull() },
            quantityUnit = text("quantity_unit"),
            quality = number("quality") { it.toIntOrNull() },
            energy = number("energy") { it.toIntOrNull() },
        )
    return details.takeIf { !unreadable && it.isValid }
}

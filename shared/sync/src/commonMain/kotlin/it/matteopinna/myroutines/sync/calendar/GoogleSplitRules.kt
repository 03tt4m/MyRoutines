package it.matteopinna.myroutines.sync.calendar

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonObject
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val UNTIL = "UNTIL"
private const val COUNT = "COUNT"

/** The recurrence of the part before the cut: the rules end just before it, later extra dates go away. */
internal fun List<String>.endingBefore(cut: SeriesCut): List<String> =
    mapNotNull { line ->
        when {
            line.isRule() -> line.withoutParts(COUNT, UNTIL) + ";$UNTIL=" + cut.lastBefore()
            line.isDateList() -> line.mapValues(cut.zone) { value, at -> value.takeIf { at < cut.at } }
            else -> line
        }
    }

/** True when every rule already ends before the cut: the old series was trimmed by an earlier pass. */
internal fun List<String>.endBefore(cut: SeriesCut): Boolean {
    val rules = filter { it.isRule() }
    return rules.isNotEmpty() &&
        rules.all { rule ->
            val until = rule.part(UNTIL)?.recurrenceInstant(cut.zone)
            until != null && until < cut.at
        }
}

/**
 * The recurrence of the part from the cut on: [wantedRule] replaces the rules; a number of occurrences left as it
 * was loses the [occurrencesBefore] the cut; extra and excluded dates from the cut on follow [move].
 */
internal fun List<String>.startingAt(
    cut: SeriesCut,
    move: SeriesMove,
    wantedRule: String?,
    occurrencesBefore: Int,
): List<String> {
    val total = firstNotNullOfOrNull { if (it.isRule()) it.part(COUNT) else null }
    val kept = filter { it.isRule() }
    // A fixed day of the month or month of the year would pull a moved series back to the old day.
    val rules =
        wantedRule?.lines()
            ?: if (move.days == 0) kept else kept.map { it.withoutParts("BYMONTHDAY", "BYMONTH") }
    val counted =
        rules.map { rule ->
            if (total == null || rule.part(COUNT) != total) return@map rule
            rule.withoutParts(COUNT) + ";$COUNT=" + (total.toInt() - occurrencesBefore).coerceAtLeast(1)
        }
    val dates =
        filter { it.isDateList() }.mapNotNull { line ->
            line.mapValues(cut.zone) { value, at -> if (at < cut.at) null else value.movedBy(move, cut.zone) }
        }
    return (dates + counted).distinct()
}

/** How many occurrences of a counted rule come before the cut: instances, plus excluded, minus extra dates. */
internal fun occurrencesBefore(lines: List<String>, instances: List<JsonObject>, cut: SeriesCut): Int {
    val listed = instances.count { (it.momentAt("originalStartTime") ?: cut.at) < cut.at }

    fun dates(name: String) =
        lines
            .filter { it.startsWith(name, ignoreCase = true) }
            .sumOf { it.values().count { value -> (value.recurrenceInstant(it.zoneOr(cut.zone)) ?: cut.at) < cut.at } }
    return listed + dates("EXDATE") - dates("RDATE")
}

/** Deleted occurrences from the cut on, as excluded dates. */
internal fun List<JsonObject>.cancelledFrom(cut: SeriesCut): List<String> =
    filter { it.isCancelled() }
        .mapNotNull { it.momentAt("originalStartTime") }
        .filter { it >= cut.at }
        .map { if (cut.allDay) "EXDATE;VALUE=DATE:" + it.compactDate() else "EXDATE:" + it.compactUtc() }

private fun SeriesCut.lastBefore(): String =
    if (allDay) {
        at
            .toLocalDateTime(TimeZone.UTC)
            .date
            .minus(1, DateTimeUnit.DAY)
            .toString()
            .replace("-", "")
    } else {
        (at - 1.seconds).compactUtc()
    }

private fun Instant.compactDate(): String = toLocalDateTime(TimeZone.UTC).date.toString().replace("-", "")

private fun String.parts(): List<String> = substringAfter(':').split(';').filter { it.isNotBlank() }

private fun String.part(name: String): String? =
    parts().firstOrNull { it.substringBefore('=').equals(name, ignoreCase = true) }?.substringAfter('=')

private fun String.withoutParts(vararg names: String): String =
    substringBefore(':') + ":" +
        parts()
            .filterNot { part -> names.any { part.substringBefore('=').equals(it, ignoreCase = true) } }
            .joinToString(";")

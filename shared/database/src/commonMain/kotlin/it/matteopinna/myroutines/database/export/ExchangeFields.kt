package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.database.Activity_entry
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.time.Instant

enum class ExchangeFormat { CSV, JSON }

/** The names of the exchange file (ADR 0020), in the order they are written. */
internal val exchangeColumns =
    listOf(
        "started_at",
        "ended_at",
        "title",
        "duration_ms",
        "pause_ms",
        "outcome",
        "notes",
        "quantity",
        "quantity_unit",
        "quality",
        "energy",
    )

/** One row as read: field name to text. [fields] is null when the row cannot be read at all. */
internal data class SourceRow(
    val line: Int,
    val fields: Map<String, String>?,
)

private val formulaStarters = setOf('=', '+', '-', '@', '\t', '\r')
private val textColumns = setOf("title", "notes", "quantity_unit")

/** The header of a CSV file, lowercase; empty for JSON or an unreadable file. */
internal fun csvColumns(text: String, format: ExchangeFormat): List<String> =
    if (format == ExchangeFormat.CSV) {
        readDelimited(text)
            ?.firstOrNull()
            ?.cells
            ?.map { it.trim().lowercase() }
            .orEmpty()
    } else {
        emptyList()
    }

/** Which column feeds each field: the one chosen, else the one with the field's own name or a common one. */
internal fun columnMapping(columns: List<String>, chosen: Map<String, String>): Map<String, String> =
    exchangeColumns
        .mapNotNull { field ->
            val column =
                chosen[field]?.takeIf { it in columns }
                    ?: field.takeIf { it in columns }
                    ?: aliases[field]?.firstOrNull { it in columns }
            column?.let { field to it }
        }.toMap()

private val aliases =
    mapOf(
        "title" to listOf("titolo", "attività", "name", "description"),
        "started_at" to listOf("inizio", "start"),
        "ended_at" to listOf("fine", "end"),
        "notes" to listOf("note"),
    )

internal fun SourceRow.mapped(mapping: Map<String, String>): SourceRow =
    copy(fields = fields?.let { row -> mapping.mapValues { (_, column) -> row[column].orEmpty() } })

/** Null when the file as a whole cannot be read. For JSON, a row's line is its position in the list. */
internal fun readRows(text: String, format: ExchangeFormat): List<SourceRow>? =
    when (format) {
        ExchangeFormat.CSV -> readCsvRows(text)
        ExchangeFormat.JSON -> readJsonRows(text)
    }

private fun readCsvRows(text: String): List<SourceRow>? {
    val records = readDelimited(text) ?: return null
    val header = records.firstOrNull()?.cells?.map { it.trim().lowercase() } ?: return emptyList()
    return records.drop(1).map { record ->
        val fields = header.zip(record.cells).toMap()
        // The apostrophe that guards a formula comes off whatever the column is called.
        SourceRow(record.line, fields.mapValues { (_, value) -> plain(value) })
    }
}

private fun readJsonRows(text: String): List<SourceRow>? {
    val list = runCatching { Json.parseToJsonElement(text) }.getOrNull() as? JsonArray ?: return null
    return list.mapIndexed { index, element ->
        val fields =
            (element as? JsonObject)?.entries?.associate { (name, value) ->
                name to (value as? JsonPrimitive)?.contentOrNull.orEmpty()
            }
        SourceRow(index + 1, fields)
    }
}

private fun Activity_entry.exchangeValues(): List<Any?> =
    listOf(
        Instant.fromEpochMilliseconds(started_at).toString(),
        Instant.fromEpochMilliseconds(ended_at).toString(),
        title,
        duration_ms,
        pause_ms,
        outcome,
        notes,
        quantity,
        quantity_unit,
        quality,
        energy,
    )

internal fun writeCsv(entries: List<Activity_entry>): String {
    val rows =
        entries.map { entry ->
            entry.exchangeValues().joinToString(",") { value ->
                quoted(if (value is String) guarded(value) else value?.toString().orEmpty())
            }
        }
    return (listOf(exchangeColumns.joinToString(",")) + rows).joinToString("\r\n", postfix = "\r\n")
}

internal fun writeJson(entries: List<Activity_entry>): String =
    JsonArray(
        entries.map { entry ->
            JsonObject(
                exchangeColumns.zip(entry.exchangeValues()).associate { (name, value) ->
                    name to
                        when (value) {
                            null -> JsonNull
                            is Number -> JsonPrimitive(value)
                            else -> JsonPrimitive(value.toString())
                        }
                },
            )
        },
    ).toString()

/** A text starting like a formula would run in a spreadsheet: a leading apostrophe stops that. */
private fun guarded(text: String): String = if (text.firstOrNull() in formulaStarters) "'$text" else text

private fun plain(text: String): String =
    if (text.startsWith('\'') && text.getOrNull(1) in formulaStarters) text.drop(1) else text

private fun quoted(text: String): String =
    if (text.any { it in ",;\"\n\r" }) {
        "\"" + text.replace("\"", "\"\"") + "\""
    } else {
        text
    }

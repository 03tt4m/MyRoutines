package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.database.backup.TableData
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Instant

/** Rows of a table that were not deleted. */
internal fun liveRows(table: TableData): List<List<JsonPrimitive>> {
    val deletedAt = table.columns.indexOf("deleted_at")
    return if (deletedAt < 0) table.rows else table.rows.filter { it[deletedAt] is JsonNull }
}

/** The lines of a document a person can read: names first, without ids and bookkeeping columns. */
internal fun readableLines(table: TableData, heading: String, zone: TimeZone): List<PdfLine> {
    val titleColumn = listOf("title", "name", "raw_text", "text").firstOrNull { it in table.columns }
    val details =
        table.columns.filter { column ->
            column != titleColumn && column !in HIDDEN && !column.endsWith("_id")
        }
    return buildList {
        add(PdfLine(heading, title = true))
        liveRows(table).forEach { values ->
            val row = table.columns.zip(values).toMap()
            titleColumn?.let { add(PdfLine("- " + row.getValue(it).content)) }
            val rest =
                details.mapNotNull { column ->
                    val text = readableValue(column, row.getValue(column), zone)
                    text?.let { "${column.replace('_', ' ')}: $it" }
                }
            if (rest.isNotEmpty()) add(PdfLine("   " + rest.joinToString(", ")))
        }
        add(PdfLine(""))
    }
}

private val HIDDEN = setOf("id", "version", "position", "created_at", "updated_at", "deleted_at", "color")

/** Empty values are left out; instants are written as local date and time. */
private fun readableValue(column: String, value: JsonPrimitive, zone: TimeZone): String? {
    if (value is JsonNull || value.content.isEmpty()) return null
    val instant = value.longOrNull?.takeIf { column.endsWith("_at") } ?: return value.content
    val local = Instant.fromEpochMilliseconds(instant).toLocalDateTime(zone)
    return "${local.date} ${local.time.toString().take(TIME_LENGTH)}"
}

private const val TIME_LENGTH = 5

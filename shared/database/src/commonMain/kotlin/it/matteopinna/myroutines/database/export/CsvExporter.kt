package it.matteopinna.myroutines.database.export

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.backup.SqliteTables
import it.matteopinna.myroutines.database.backup.TableData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Clock

data class ExportableTable(
    val name: String,
    val rows: Long,
)

class ExportFile(
    val name: String,
    val bytes: ByteArray,
    val mimeType: String,
)

/**
 * Selective CSV export. Tables are discovered from the live schema, so tables added later are offered
 * without changes here. Files open directly in Italian Excel: UTF-8 with BOM, `;` separator.
 */
class CsvExporter internal constructor(
    driver: SqlDriver,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
) {
    private val tables = SqliteTables(driver)

    suspend fun available(): List<ExportableTable> =
        withContext(dispatchers.io) {
            tables.dataTables().map { ExportableTable(it, liveRows(tables.read(it)).size.toLong()) }
        }

    /** One table gives a CSV; several give a ZIP with one CSV each. Deleted rows are left out. */
    suspend fun export(selected: Set<String>): Outcome<ExportFile> =
        withContext(dispatchers.io) {
            try {
                val chosen = tables.dataTables().filter { it in selected }
                if (chosen.isEmpty()) {
                    return@withContext Outcome.Failure(
                        AppError.Validation("tables", "No table selected", AppError.Validation.Reason.INVALID),
                    )
                }
                val csvs = chosen.associateWith { toCsv(tables.read(it)) }
                val stamp = clock.now().toEpochMilliseconds()
                if (csvs.size == 1) {
                    val (name, bytes) = csvs.entries.single()
                    Outcome.Success(ExportFile("myroutines-$name-$stamp.csv", bytes, "text/csv"))
                } else {
                    val zip = ZipWriter.build(csvs.mapKeys { "${it.key}.csv" })
                    Outcome.Success(ExportFile("myroutines-export-$stamp.zip", zip, "application/zip"))
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                Outcome.Failure(AppError.Storage(error.message ?: "Export failed", error))
            }
        }

    internal companion object {
        private const val SEPARATOR = ';'
        val BOM: String = 0xFEFF.toChar().toString()

        fun toCsv(table: TableData): ByteArray {
            val builder = StringBuilder(BOM)
            builder.append(table.columns.joinToString(SEPARATOR.toString()) { escape(it) }).append("\r\n")
            liveRows(table).forEach { row ->
                builder.append(row.joinToString(SEPARATOR.toString()) { cell(it) }).append("\r\n")
            }
            return builder.toString().encodeToByteArray()
        }

        private fun liveRows(table: TableData): List<List<JsonPrimitive>> {
            val deletedAt = table.columns.indexOf("deleted_at")
            return if (deletedAt < 0) table.rows else table.rows.filter { it[deletedAt] is JsonNull }
        }

        private fun cell(value: JsonPrimitive): String =
            when {
                value is JsonNull -> ""
                value.isString -> escape(neutralizeFormula(value.content))
                else -> value.content
            }

        /** A text starting with = + - @ would run as a formula in Excel: a leading apostrophe stops that. */
        private fun neutralizeFormula(text: String): String =
            if (text.firstOrNull() in FORMULA_STARTERS) "'$text" else text

        private val FORMULA_STARTERS = setOf('=', '+', '-', '@', '\t', '\r')

        private fun escape(text: String): String =
            if (text.any { it in charArrayOf(SEPARATOR, '"', '\n', '\r') }) {
                "\"" + text.replace("\"", "\"\"") + "\""
            } else {
                text
            }
    }
}

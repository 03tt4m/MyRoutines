package it.matteopinna.myroutines.database.export

import app.cash.sqldelight.db.SqlDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.backup.SqliteTables
import it.matteopinna.myroutines.database.backup.TableData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Clock

private const val EVENTS = "calendar_event"

/** The file formats of a selective export. [ICS] is the calendar only, whatever the selection. */
enum class ExportFormat(
    val extension: String,
    val mimeType: String,
) {
    CSV("csv", "text/csv"),
    EXCEL("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PDF("pdf", "application/pdf"),
    ICS("ics", "text/calendar"),
}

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
 * Selective export to CSV, Excel, PDF or iCalendar. Tables are discovered from the live schema, so tables added later are offered
 * without changes here. Files open directly in Italian Excel: UTF-8 with BOM, `;` separator.
 */
class CsvExporter internal constructor(
    driver: SqlDriver,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    private val tables = SqliteTables(driver)

    suspend fun available(): List<ExportableTable> =
        withContext(dispatchers.io) {
            tables.dataTables().map { ExportableTable(it, liveRows(tables.read(it)).size.toLong()) }
        }

    /**
     * CSV: one file, or a ZIP with one file per table. Excel: one sheet per table. PDF: a readable list with the
     * headings given by [label]. Deleted rows are always left out.
     */
    suspend fun export(
        selected: Set<String>,
        format: ExportFormat = ExportFormat.CSV,
        label: (String) -> String = { it },
    ): Outcome<ExportFile> =
        withContext(dispatchers.io) {
            try {
                val wanted = if (format == ExportFormat.ICS) setOf(EVENTS) else selected
                val chosen = tables.dataTables().filter { it in wanted }.map(tables::read)
                if (chosen.isEmpty()) {
                    return@withContext Outcome.Failure(
                        AppError.Validation("tables", "No table selected", AppError.Validation.Reason.INVALID),
                    )
                }
                Outcome.Success(file(chosen, format, label))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                Outcome.Failure(AppError.Storage(error.message ?: "Export failed", error))
            }
        }

    private fun file(chosen: List<TableData>, format: ExportFormat, label: (String) -> String): ExportFile {
        val now = clock.now()
        val stamp = now.toEpochMilliseconds()
        val single = chosen.singleOrNull()
        if (format == ExportFormat.CSV && single == null) {
            val zip = ZipWriter.build(chosen.associate { "${it.name}.csv" to toCsv(it) })
            return ExportFile("myroutines-export-$stamp.zip", zip, "application/zip")
        }
        val bytes =
            when (format) {
                ExportFormat.CSV -> {
                    toCsv(chosen.single())
                }

                ExportFormat.EXCEL -> {
                    XlsxWriter.build(chosen)
                }

                ExportFormat.PDF -> {
                    PdfWriter.build(chosen.flatMap { readableLines(it, label(it.name), zones.current()) })
                }

                ExportFormat.ICS -> {
                    IcsWriter.build(chosen.single(), now)
                }
            }
        val name = if (format == ExportFormat.CSV) single!!.name else "export"
        return ExportFile("myroutines-$name-$stamp.${format.extension}", bytes, format.mimeType)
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

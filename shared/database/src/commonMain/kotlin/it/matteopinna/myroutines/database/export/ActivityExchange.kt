package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.database.write
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/** What an import would do, shown before anything is written. */
data class ImportPreview(
    val toCreate: List<LedgerEntry>,
    val duplicates: Int,
    val rejected: List<RejectedRow>,
    /** The columns of a CSV file and which one feeds each field, for the user to change. */
    val columns: List<String> = emptyList(),
    val mapping: Map<String, String> = emptyMap(),
)

/** Export and import of the Activity Ledger as CSV or JSON (ADR 0020). */
class ActivityExchange internal constructor(
    private val database: MyRoutinesDatabase,
    private val ledger: ActivityLedger,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
) {
    private val entries get() = database.activityEntryQueries

    suspend fun export(format: ExchangeFormat): ExportFile =
        withContext(dispatchers.io) {
            val rows = entries.selectLive().executeAsList()
            val stamp = clock.now().toEpochMilliseconds()
            when (format) {
                ExchangeFormat.CSV -> {
                    val text = CsvExporter.BOM + writeCsv(rows)
                    ExportFile("myroutines-registro-$stamp.csv", text.encodeToByteArray(), "text/csv")
                }

                ExchangeFormat.JSON -> {
                    ExportFile(
                        "myroutines-registro-$stamp.json",
                        writeJson(rows).encodeToByteArray(),
                        "application/json",
                    )
                }
            }
        }

    /** Reads a file, CSV or JSON by its content. Null when it is not readable text of either kind. */
    suspend fun preview(bytes: ByteArray, chosen: Map<String, String> = emptyMap()): ImportPreview? =
        withContext(dispatchers.io) {
            val text =
                runCatching { bytes.decodeToString(throwOnInvalidSequence = true) }
                    .getOrNull()
                    ?.removePrefix(CsvExporter.BOM) ?: return@withContext null
            val format = if (text.trimStart().startsWith('[')) ExchangeFormat.JSON else ExchangeFormat.CSV
            val rows = readRows(text, format) ?: return@withContext null
            val columns = csvColumns(text, format)
            val mapping = columnMapping(columns, chosen)
            val parsed = rows.map { parseRow(if (columns.isEmpty()) it else it.mapped(mapping)) }
            val good = parsed.filterIsInstance<ParsedRow.Good>().map { it.entry }
            val fresh = withoutDuplicates(good)
            val rejected = parsed.filterIsInstance<ParsedRow.Bad>().map { it.row }
            ImportPreview(fresh, good.size - fresh.size, rejected, columns, mapping)
        }

    /** Writes the entries of [preview] that are still new; returns their ids, to undo the import. */
    suspend fun apply(preview: ImportPreview): Outcome<List<String>> =
        database.write(dispatchers) { withoutDuplicates(preview.toCreate).map(ledger::insert) }

    suspend fun undo(ids: List<String>): Outcome<Unit> =
        database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            ids.forEach { id ->
                if (entries.selectById(id).executeAsOneOrNull()?.deleted_at != null) return@forEach
                entries.setDeleted(deletedAt = now, updatedAt = now, id = id)
                ledger.record(id)
            }
        }

    /** The same start, end and title is the same entry, in the ledger or earlier in the list. */
    private fun withoutDuplicates(list: List<LedgerEntry>): List<LedgerEntry> {
        val seen =
            entries
                .selectKeys()
                .executeAsList()
                .map { Triple(it.started_at, it.ended_at, it.title) }
                .toMutableSet()
        return list.filter {
            seen.add(Triple(it.startedAt.toEpochMilliseconds(), it.endedAt.toEpochMilliseconds(), it.title.trim()))
        }
    }
}

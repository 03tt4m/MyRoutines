package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.database.backup.TableData
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import kotlin.test.Test
import kotlin.test.assertEquals

class CsvExporterTest {
    @Test
    fun escapesSeparatorsQuotesAndNewlinesAndLeavesOutDeletedRows() {
        val table =
            TableData(
                name = "inbox_item",
                columns = listOf("id", "raw_text", "deleted_at"),
                rows =
                    listOf(
                        listOf(JsonPrimitive("a"), JsonPrimitive("latte; \"intero\"\nfresco"), JsonNull),
                        listOf(JsonPrimitive("b"), JsonPrimitive("cancellata"), JsonPrimitive(5L)),
                        listOf(JsonPrimitive("c"), JsonPrimitive("=SOMMA(A1)"), JsonNull),
                    ),
            )

        val csv = CsvExporter.toCsv(table).decodeToString()

        assertEquals(
            CsvExporter.BOM + "id;raw_text;deleted_at\r\n" +
                "a;\"latte; \"\"intero\"\"\nfresco\";\r\n" +
                "c;'=SOMMA(A1);\r\n",
            csv,
        )
    }

    @Test
    fun zipHasOneReadableEntryPerFile() {
        val zip =
            ZipWriter.build(
                mapOf("a.csv" to "uno".encodeToByteArray(), "b.csv" to "due, tre".encodeToByteArray()),
            )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(zip)).use { input ->
            generateSequence { input.nextEntry }.forEach { entries[it.name] = input.readBytes().decodeToString() }
        }

        assertEquals(mapOf("a.csv" to "uno", "b.csv" to "due, tre"), entries)
    }
}

package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.ledger.EntryDetails
import it.matteopinna.myroutines.database.ledger.LedgerAttributionFixture
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ActivityExchangeTest : LedgerAttributionFixture() {
    private val exchange = ActivityExchange(database, ledger, dispatchers, clock)

    private fun live() = database.activityEntryQueries.selectLive().executeAsList()

    private suspend fun preview(text: String) = assertNotNull(exchange.preview(text.encodeToByteArray()))

    private fun clear() = live().forEach { database.activityEntryQueries.setDeleted(9, 9, it.id) }

    @Test
    fun whatIsExportedComesBackTheSame() =
        runTest {
            val id = entry(90_000, title = "=Somma, con \"virgolette\"")
            database.activityEntryQueries.annotate("PARTIAL", "riga uno\nriga due; fine", 5, id)
            ledger.writeDetails(id, EntryDetails(12.5, "pagine", 4, 2))
            val before = live().single()

            ExchangeFormat.entries.forEach { format ->
                val file = exchange.export(format).bytes
                assertEquals(1, assertNotNull(exchange.preview(file)).duplicates, format.name)
                clear()
                val read = assertNotNull(exchange.preview(file))
                assertIs<Outcome.Success<List<String>>>(exchange.apply(read))
                val after = live().single()
                assertEquals(before.title, after.title, format.name)
                assertEquals(before.notes, after.notes, format.name)
                assertEquals(before.outcome, after.outcome)
                assertEquals(before.duration_ms, after.duration_ms)
                assertEquals(12.5, after.quantity)
                assertEquals("pagine", after.quantity_unit)
                assertEquals(4L, after.quality)
            }
        }

    @Test
    fun importingTwiceCreatesNothingTheSecondTime() =
        runTest {
            val text =
                "title;started_at;ended_at\n" +
                    "Corsa;2026-12-01T08:00:00Z;2026-12-01T08:30:00Z\n" +
                    "Corsa;2026-12-01T08:00:00Z;2026-12-01T08:30:00Z\n"

            val first = preview(CsvExporter.BOM + text)
            assertEquals(1, first.toCreate.size)
            assertEquals(1, first.duplicates)
            exchange.apply(first)
            // Applying the same preview again adds nothing.
            exchange.apply(first)

            assertEquals(1, live().size)
            assertEquals(1_800_000, live().single().duration_ms)
            assertEquals(0, preview(text).toCreate.size)
        }

    @Test
    fun badRowsAreListedAndTheGoodOnesKept() =
        runTest {
            val header = "started_at,ended_at,title,duration_ms,outcome,quality"
            val start = "2026-12-01T08:00:00Z"
            val end = "2026-12-01T09:00:00Z"
            val read =
                preview(
                    listOf(
                        header,
                        "$start,$end,,,,",
                        "ieri,$end,a,,,",
                        "$end,$start,b,,,",
                        "$start,$end,c,7200000,,",
                        "$start,$end,d,,FORSE,",
                        "$start,$end,e,,,9",
                        "$start,$end,buona,,,",
                    ).joinToString("\n"),
                )

            assertEquals(listOf("buona"), read.toCreate.map { it.title })
            assertEquals(
                listOf(
                    ImportProblem.NO_TITLE,
                    ImportProblem.BAD_TIME,
                    ImportProblem.END_NOT_AFTER_START,
                    ImportProblem.BAD_DURATION,
                    ImportProblem.BAD_OUTCOME,
                    ImportProblem.BAD_DETAILS,
                ),
                read.rejected.map { it.reason },
            )
            assertEquals(2, read.rejected.first().line)
        }

    @Test
    fun unreadableFilesAreRefused() =
        runTest {
            assertNull(exchange.preview("title\n\"aperta".encodeToByteArray()))
            assertNull(exchange.preview("[{".encodeToByteArray()))
            assertNull(exchange.preview(byteArrayOf(0xC3.toByte(), 0x28)))
            assertEquals(0, preview("").toCreate.size)
            assertEquals(ImportProblem.UNREADABLE, preview("[1]").rejected.single().reason)
        }

    @Test
    fun anImportCanBeUndone() =
        runTest {
            val read =
                preview("""[{"title":"a","started_at":"2026-12-01T08:00:00Z","ended_at":"2026-12-01T09:00:00Z"}]""")
            val ids = assertIs<Outcome.Success<List<String>>>(exchange.apply(read)).value

            exchange.undo(ids)
            exchange.undo(ids)

            assertEquals(0, live().size)
        }
}

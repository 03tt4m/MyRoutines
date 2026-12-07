package it.matteopinna.myroutines.database.export

import it.matteopinna.myroutines.database.backup.TableData
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class ExportWritersTest {
    private fun events(vararg values: Pair<String, Any?>) =
        TableData(
            "calendar_event",
            values.map { it.first },
            listOf(
                values.map { (_, value) ->
                    when (value) {
                        null -> JsonNull
                        is Number -> JsonPrimitive(value)
                        else -> JsonPrimitive(value.toString())
                    }
                },
            ),
        )

    @Test
    fun everyPartOfTheExcelFileIsValidXml() {
        val table = events("title" to "=1+1 <a> & \"b\"\u0001 perché", "n" to 3, "empty" to null)
        val zip = ZipInputStream(ByteArrayInputStream(XlsxWriter.build(listOf(table))))
        var parts = 0
        while (zip.nextEntry != null) {
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(zip.readBytes()))
            parts++
        }
        assertEquals(5, parts)
    }

    @Test
    fun longTableNamesGiveDifferentSheetNames() {
        val long = "a".repeat(40)
        val names = XlsxWriter.sheetNames(listOf(long, long + "b"))
        assertEquals(2, names.toSet().size)
        assertTrue(names.all { it.length <= 31 })
    }

    @Test
    fun pdfIndexPointsAtItsObjectsAndSpansPages() {
        val pdf = PdfWriter.build(List(200) { PdfLine("Riga (con) parentesi \\ e perché ñ €") }).decodeToString()
        assertTrue(pdf.startsWith("%PDF-1.4"))
        assertTrue("/Count 4" in pdf)
        val xref = pdf.substringAfter("startxref\n").substringBefore('\n').toInt()
        assertTrue(pdf.substring(xref).startsWith("xref"))
        assertTrue("\\351" in pdf)
        assertTrue(PdfWriter.build(emptyList()).decodeToString().contains("/Count 1"))
    }

    @Test
    fun weeklyEventAcrossMidnightBecomesAnIcsSeries() {
        val table =
            events(
                "id" to "e1",
                "title" to "Turno; notte, " + "x".repeat(100),
                "notes" to "riga1\nriga2",
                "location" to "",
                "start_date" to "2026-03-28",
                "start_minute" to 1380,
                "end_date" to "2026-03-29",
                "end_minute" to 60,
                "time_zone" to "Europe/Rome",
                "recurrence" to "WEEKLY",
                "repeat_interval" to 2,
                "repeat_days" to 32,
                "repeat_until" to "2026-05-01",
                "excluded_dates" to "2026-04-11",
                "deleted_at" to null,
            )
        val ics = IcsWriter.build(table, Instant.parse("2026-12-07T10:00:00Z")).decodeToString()
        assertTrue("DTSTART;TZID=Europe/Rome:20260328T230000\r\n" in ics)
        assertTrue("DTEND;TZID=Europe/Rome:20260329T010000\r\n" in ics)
        assertTrue("RRULE:FREQ=WEEKLY;INTERVAL=2;BYDAY=SA;UNTIL=20260501T215959Z;WKST=MO" in ics)
        assertTrue("EXDATE;TZID=Europe/Rome:20260411T230000" in ics)
        assertTrue("DESCRIPTION:riga1\\nriga2" in ics)
        assertTrue(ics.split("\r\n").all { it.encodeToByteArray().size <= 75 })
    }

    @Test
    fun allDayEventEndsTheDayAfter() {
        val table =
            events(
                "id" to "e2",
                "title" to "Ferie",
                "start_date" to "2026-12-31",
                "start_minute" to null,
                "end_date" to "2026-12-31",
            )
        val ics = IcsWriter.build(table, Instant.parse("2026-12-07T10:00:00Z")).decodeToString()
        assertTrue("DTEND;VALUE=DATE:20270101" in ics)
    }
}

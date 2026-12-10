package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.calendar.CalendarLabel
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class GoogleLabelSyncTest : GoogleCalendarSyncFixture() {
    private val labelled =
        Json
            .parseToJsonElement(
                """{"summary":"Matteo","labelProperties":{"eventLabels":""" +
                    """[{"id":"l1","name":"Scadenze","backgroundColor":"#d50000"}]}}""",
            ).jsonObject

    @Test
    fun aPassDownloadsTheLabelsAndTheLabelOfEachEvent() =
        runTest {
            google.labels.resource = labelled
            google.put(
                "a",
                timed("Bollo", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z") +
                    ("eventLabelId" to JsonPrimitive("l1")),
            )

            sync.run()

            val label =
                database.googleLabelQueries
                    .selectOfCalendar(primaryId())
                    .executeAsList()
                    .single()
            assertEquals("Scadenze", label.name)
            assertEquals(0xFFD50000.toInt(), label.color.toInt())
            assertEquals("l1", eventByTitle("Bollo")?.label_id)
        }

    @Test
    fun savingLabelsKeepsTheRestOfTheCalendar() =
        runTest {
            sync.run()
            google.labels.resource = labelled
            val calendar = queries.selectCalendars().executeAsList().first { it.is_primary == 1L }

            GoogleLabelSync(database, GoogleCalendarApi(google.client, tokens))
                .save(calendar, listOf(CalendarLabel("", "Sport", 0xFF0B8043.toInt())))

            val sent = google.labels.resource
            assertEquals("Matteo", sent["summary"]?.jsonPrimitive?.content)
            assertEquals(
                """{"eventLabels":[{"name":"Sport","backgroundColor":"#0b8043"}]}""",
                sent["labelProperties"].toString(),
            )
        }
}

package it.matteopinna.myroutines.sync.calendar

import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

class EventZoneFallbackTest {
    private val timed =
        LocalEventFields(
            title = "Dentista",
            notes = "",
            location = "",
            startAt = 0,
            endAt = 3_600_000,
            startDate = null,
            endDate = null,
            timeZone = null,
        )

    private fun LocalEventFields.sentZone(userZone: String): String? =
        toGoogleBody { TimeZone.of(userZone) }["start"]
            ?.jsonObject
            ?.get("timeZone")
            ?.jsonPrimitive
            ?.content

    @Test
    fun aTimedEventWithoutAZoneIsSentInTheZoneOfTheUser() {
        assertEquals("Europe/Rome", timed.sentZone("Europe/Rome"))
        assertEquals("America/New_York", timed.sentZone("America/New_York"))
    }

    @Test
    fun theZoneOfTheEventWins() {
        assertEquals("Asia/Tokyo", timed.copy(timeZone = "Asia/Tokyo").sentZone("Europe/Rome"))
    }
}

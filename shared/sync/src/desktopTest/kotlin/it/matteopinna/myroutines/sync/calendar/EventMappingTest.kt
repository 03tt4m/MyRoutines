package it.matteopinna.myroutines.sync.calendar

import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EventMappingTest {
    @Test
    fun allDayEventKeepsItsDatesAndFreeTime() {
        val event =
            buildJsonObject {
                put("id", "x")
                put("summary", "Ferie")
                put("transparency", "transparent")
                put("start", buildJsonObject { put("date", "2026-12-24") })
                put("end", buildJsonObject { put("date", "2026-12-27") })
            }.toRemoteEvent()!!

        assertEquals("2026-12-24", event.startDate)
        assertEquals("2026-12-27", event.endDate)
        assertFalse(event.busy)
        assertEquals(dayStartUtc("2026-12-24"), event.startAt)
    }

    @Test
    fun invitationCountsOtherPeopleAndIsNotEditable() {
        val event =
            buildJsonObject {
                put("id", "x")
                put("start", buildJsonObject { put("dateTime", "2026-12-01T09:00:00Z") })
                put("end", buildJsonObject { put("dateTime", "2026-12-01T10:00:00Z") })
                put("organizer", buildJsonObject { put("email", "boss@example.com") })
                put(
                    "attendees",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("email", "me@example.com")
                                put("self", true)
                            },
                        )
                        add(buildJsonObject { put("email", "boss@example.com") })
                        add(
                            buildJsonObject {
                                put("email", "room@example.com")
                                put("resource", true)
                            },
                        )
                    },
                )
            }.toRemoteEvent()!!

        assertEquals(1, event.guests)
        assertFalse(event.canEdit)
        assertTrue(event.busy)
    }

    @Test
    fun workingLocationIsTreatedAsGone() {
        val event =
            buildJsonObject {
                put("id", "x")
                put("eventType", "workingLocation")
                put("start", buildJsonObject { put("date", "2026-12-01") })
            }.toRemoteEvent()!!

        assertTrue(event.cancelled)
    }
}

package it.matteopinna.myroutines.sync.calendar

import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GoogleCopierTest : GoogleCopierFixture() {
    @Test
    fun routinesRepeatingEveryNWeeksOrDaysAreCopiedWithTheirRule() =
        runTest {
            calendar("calendar-owner@example.com")
            routine("0193a1b2-0000-7000-8000-000000000001", days = 1 or 4)
            routine("0193a1b2-0000-7000-8000-000000000002", days = 2, interval = 2, anchor = "2026-11-25")
            routine(
                "0193a1b2-0000-7000-8000-000000000003",
                days = 127,
                unit = "DAY",
                interval = 3,
                anchor = "2026-12-01",
                excluded = "2026-12-04",
            )
            enable("calendar-owner@example.com")
            settings.put(CopySettings.ROUTINES, "1")
            copier.run()

            val calendarId = "calendar-owner@example.com"
            assertEquals(
                "RRULE:FREQ=WEEKLY;BYDAY=MO,WE;WKST=MO",
                rules(calendarId, "0193a1b2-0000-7000-8000-000000000001").single(),
            )
            // Every other Tuesday from the week of Wednesday 25 November: the first is Tuesday 24.
            val biweekly =
                google.events.getValue(calendarId to EventCopies.googleId("0193a1b2-0000-7000-8000-000000000002"))
            assertTrue(
                biweekly["start"]!!
                    .jsonObject["dateTime"]!!
                    .jsonPrimitive.content
                    .startsWith("2026-11-24T07:00"),
            )
            assertEquals(
                "RRULE:FREQ=WEEKLY;INTERVAL=2;BYDAY=TU;WKST=MO",
                rules(calendarId, "0193a1b2-0000-7000-8000-000000000002").single(),
            )
            val daily = rules(calendarId, "0193a1b2-0000-7000-8000-000000000003")
            assertEquals("RRULE:FREQ=DAILY;INTERVAL=3;WKST=MO", daily.first())
            assertTrue(daily[1].startsWith("EXDATE;TZID=") && daily[1].endsWith(":20261204T070000"))
        }

    @Test
    fun copiesOnceAndSkipsWhatDidNotChange() =
        runTest {
            calendar("calendar-owner@example.com")
            event()
            enable("calendar-owner@example.com")

            assertEquals(1, copier.run().copied)
            val sent = google.events.getValue("calendar-owner@example.com" to googleId)
            assertEquals("Lezione", sent["summary"]!!.jsonPrimitive.content)
            assertEquals("2026-11-30T09:00:00", sent["start"]!!.jsonObject["dateTime"]!!.jsonPrimitive.content)
            val rules = sent["recurrence"]!!.jsonArray.map { it.jsonPrimitive.content }
            assertEquals(
                listOf(
                    "RRULE:FREQ=WEEKLY;BYDAY=MO,WE;UNTIL=20261231T225959Z;WKST=MO",
                    "EXDATE;TZID=Europe/Rome:20261207T090000",
                ),
                rules,
            )

            val calls = google.calls
            assertEquals(0, copier.run().copied)
            assertEquals(calls, google.calls)
            assertEquals(
                "calendar-owner@example.com",
                database.googleCopyQueries
                    .selectCopy(eventId)
                    .executeAsOne()
                    .calendar_id,
            )
        }

    @Test
    fun aSecondDeviceCopyingTheSameEventReplacesItInsteadOfDuplicating() =
        runTest {
            calendar("calendar-owner@example.com")
            event()
            enable("calendar-owner@example.com")
            copier.run()
            // The link has not arrived yet on the other device: it inserts again, gets 409 and replaces.
            database.googleCopyQueries.markCopyDeleted(clock.millis, eventId)
            database.calendarEventQueries.update(
                title = "Lezione spostata",
                notes = "",
                location = "Aula 3",
                kind = "EVENT",
                startDate = "2026-11-30",
                startMinute = 540,
                endDate = "2026-11-30",
                endMinute = 600,
                timeZone = "Europe/Rome",
                color = 0,
                taskId = null,
                recurrence = "WEEKLY",
                repeatInterval = 1,
                repeatDays = 5,
                repeatUntil = "2026-12-31",
                excludedDates = "2026-12-07",
                origin = "USER",
                goalId = null,
                presence = "PRESENT",
                updatedAt = 1,
                id = eventId,
            )

            assertEquals(1, copier.run().copied)
            assertEquals(1, google.events.size)
            assertEquals(
                "Lezione spostata",
                google.events
                    .getValue("calendar-owner@example.com" to googleId)["summary"]!!
                    .jsonPrimitive.content,
            )
        }

    @Test
    fun deletedEventsAndRemovedCopiesLeaveGoogle() =
        runTest {
            calendar("calendar-owner@example.com")
            event()
            event(id = "0193a1b2-c3d4-7e5f-8a9b-000000000001", title = "Margine", kind = "BUFFER")
            enable("calendar-owner@example.com")
            copier.run()
            assertEquals(1, google.events.size)

            database.calendarEventQueries.setDeleted(clock.millis, clock.millis, eventId)
            assertEquals(1, copier.run().removed)
            assertTrue(google.events.isEmpty())
            assertEquals(0L, database.googleCopyQueries.countLiveCopies().executeAsOne())
        }

    @Test
    fun removingCopiesEmptiesGoogleAndEndsTheCleanup() =
        runTest {
            calendar("calendar-owner@example.com")
            event()
            enable("calendar-owner@example.com")
            copier.run()

            settings.put(CopySettings.CALENDAR, "")
            settings.put(CopySettings.CLEANUP, "1")
            copier.run()

            assertTrue(google.events.isEmpty())
            assertEquals("", settings.values.value[CopySettings.CLEANUP])
        }

    @Test
    fun onlyTheElectedDeviceCopiesButEveryDeviceAnnouncesItself() =
        runTest {
            calendar("calendar-owner@example.com")
            event()
            enable("calendar-owner@example.com")
            // Another device, first in the order and alive: it copies, this one waits.
            database.googleCopyQueries.upsertDevice("primary", "PC", "Windows 11", 1, clock.millis)
            settings.put(CopySettings.ORDER, "primary")

            assertEquals(0, copier.run().copied)
            assertTrue(google.events.isEmpty())
            val me = database.googleCopyQueries.selectDevice(outbox.deviceId()).executeAsOne()
            assertEquals(1L, me.ready)

            // The primary is silent for longer than the timeout: this device takes over.
            clock.millis += 25 * 60 * 60 * 1000L
            assertEquals(1, copier.run().copied)
        }
}

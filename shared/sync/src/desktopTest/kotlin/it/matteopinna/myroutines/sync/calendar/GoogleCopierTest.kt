package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.config.DeviceDescription
import it.matteopinna.myroutines.sync.engine.TestClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class MemoryStore : KeyValueStore {
    val values = MutableStateFlow(emptyMap<String, String>())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
}

/** Google events by (calendar, id); a second insert with the same id answers 409, as Google does. */
private class CopyGoogle {
    val events = mutableMapOf<Pair<String, String>, JsonObject>()
    var calls = 0

    val client =
        HttpClient(
            MockEngine { request ->
                calls++
                val parts = request.url.encodedPath.split('/')
                val calendar = parts[parts.indexOf("calendars") + 1]
                val body = request.body.toByteArray().decodeToString()
                val status =
                    when (request.method) {
                        HttpMethod.Post -> {
                            val event = Json.parseToJsonElement(body).jsonObject
                            val key = calendar to event["id"]!!.jsonPrimitive.content
                            if (key in events) {
                                409
                            } else {
                                events[key] = event
                                200
                            }
                        }

                        HttpMethod.Put -> {
                            events[calendar to parts.last()] = Json.parseToJsonElement(body).jsonObject
                            200
                        }

                        HttpMethod.Delete -> {
                            if (events.remove(calendar to parts.last()) == null) 404 else 204
                        }

                        else -> {
                            400
                        }
                    }
                respond("{}", HttpStatusCode.fromValue(status), headersOf(HttpHeaders.ContentType, "application/json"))
            },
        ) { expectSuccess = false }
}

class GoogleCopierTest {
    private val clock = TestClock(millis = 1_795_000_000_000)
    private val database =
        MyRoutinesDatabase(
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema),
        )
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val google = CopyGoogle()
    private val settings = MemoryStore()
    private val tokens =
        object : CalendarTokens {
            override val available = true

            override suspend fun accessToken() = "token"

            override suspend fun invalidate(token: String) = Unit

            override suspend fun revoke() = Unit
        }
    private val copier =
        GoogleCopier(
            database,
            GoogleCalendarApi(google.client, tokens),
            outbox,
            settings,
            DeviceDescription("Pixel", "Android 16"),
            clock,
            SystemZoneProvider,
        )
    private val eventId = "0193a1b2-c3d4-7e5f-8a9b-0c1d2e3f4a5b"
    private val googleId = "mr0193a1b2c3d47e5f8a9b0c1d2e3f4a5b"

    private fun calendar(googleId: String, role: String = "owner") =
        database.googleCalendarQueries.insertCalendar("c-$googleId", googleId, googleId, 0, role, 0, 1, 0, 0, 0)

    private fun event(
        id: String = eventId,
        title: String = "Lezione",
        kind: String = "EVENT",
        taskId: String? = null,
    ) =
        database.calendarEventQueries.insert(
            id,
            title,
            "",
            "Aula 3",
            kind,
            "2026-11-30",
            540,
            "2026-11-30",
            600,
            "Europe/Rome",
            0,
            taskId,
            "WEEKLY",
            1,
            1 or 4,
            "2026-12-31",
            "2026-12-07",
            0,
            0,
            "USER",
            null,
            "PRESENT",
        )

    private suspend fun enable(calendarId: String) = settings.put(CopySettings.CALENDAR, calendarId)

    private fun routine(
        id: String,
        days: Long,
        unit: String = "WEEK",
        interval: Long = 1,
        anchor: String? = null,
        excluded: String = "",
    ) {
        database.routineQueries.insert(
            id,
            "Mattina",
            "MORNING",
            "",
            days,
            7 * 60L,
            "STANDARD",
            0,
            0,
            0,
            unit,
            interval,
            anchor,
            excluded,
            "STEPS",
            null,
            null,
            0,
            "ALL",
            "",
        )
        database.routineStepQueries.insert("s-$id", id, "Doccia", 0, "MANDATORY", 15, 7, 0, 0, 0)
    }

    private fun rules(calendarId: String, id: String) =
        google.events
            .getValue(calendarId to EventCopies.googleId(id))["recurrence"]!!
            .jsonArray
            .map { it.jsonPrimitive.content }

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

    @Test
    fun aReadOnlyDestinationMakesTheDeviceNotReady() =
        runTest {
            calendar("shared@group.calendar.google.com", role = "reader")
            event()
            enable("shared@group.calendar.google.com")

            assertEquals(0, copier.run().copied)
            assertEquals(
                0L,
                database.googleCopyQueries
                    .selectDevice(outbox.deviceId())
                    .executeAsOne()
                    .ready,
            )
        }

    @Test
    fun projectRulesOverrideCategoryRulesAndExcludedCopiesAreRemoved() =
        runTest {
            calendar("calendar-owner@example.com")
            val taskCategory = "task-category"
            val projectCategory = "project-category"
            val projectId = "project-id"
            val taskId = "task-id"
            database.labelQueries.insertCategory(
                taskCategory,
                "Studio",
                0,
                0,
                clock.millis,
                clock.millis + 1,
            )
            database.labelQueries.insertCategory(
                projectCategory,
                "Università",
                1,
                1,
                clock.millis,
                clock.millis + 2,
            )
            assertEquals(clock.millis + 2, database.googleCopyQueries.lastCopyableChange().executeAsOne())
            database.projectQueries.insert(
                projectId,
                "Esame",
                "",
                "",
                "ACTIVE",
                0,
                null,
                null,
                projectCategory,
                0,
                0,
                clock.millis,
                clock.millis + 3,
            )
            assertEquals(clock.millis + 3, database.googleCopyQueries.lastCopyableChange().executeAsOne())
            database.taskQueries.insert(
                taskId,
                null,
                "Preparare esame",
                "",
                "TODO",
                0,
                0,
                null,
                0,
                null,
                null,
                0,
                null,
                clock.millis,
                clock.millis + 4,
                null,
                taskCategory,
                "TARGET",
                null,
                null,
            )
            assertEquals(clock.millis + 4, database.googleCopyQueries.lastCopyableChange().executeAsOne())
            event(taskId = taskId)
            database.projectLinkQueries.insert(
                "project-link",
                projectId,
                "CALENDAR_EVENT",
                "Lezione",
                null,
                "v1|internal|$eventId",
                0,
                clock.millis,
                clock.millis + 5,
            )
            assertEquals(clock.millis + 5, database.googleCopyQueries.lastCopyableChange().executeAsOne())
            enable("calendar-owner@example.com")
            settings.put(
                CopySettings.RULES,
                CopyRulePreferences(
                    categories = mapOf(taskCategory to false, projectCategory to false),
                ).encode(),
            )

            assertEquals(0, copier.run().copied)

            settings.put(
                CopySettings.RULES,
                CopyRulePreferences(
                    categories = mapOf(taskCategory to false, projectCategory to false),
                    projects = mapOf(projectId to true),
                ).encode(),
            )
            assertEquals(1, copier.run().copied)

            settings.put(
                CopySettings.RULES,
                CopyRulePreferences(
                    categories = mapOf(taskCategory to false, projectCategory to false),
                    projects = mapOf(projectId to false),
                ).encode(),
            )
            assertEquals(1, copier.run().removed)
            assertTrue(google.events.isEmpty())
        }
}

class EventCopiesTest {
    private val source =
        CopySource(
            id = "0193a1b2-c3d4-7e5f-8a9b-0c1d2e3f4a5b",
            title = "Corsa",
            notes = "",
            location = "",
            kind = "EVENT",
            startDate = "2026-11-29",
            startMinute = null,
            endDate = "2026-11-29",
            endMinute = null,
            timeZone = "Europe/Rome",
            recurrence = "WEEKLY",
            interval = 2,
            days = 1 or 16,
            until = null,
            excludedDates = "",
        )

    @Test
    fun weeklySeriesStartsOnAChosenDayAndAllDayEndsTheNextDay() {
        // 29 November 2026 is a Sunday, not among Monday and Friday: Google would count it, so the copy starts Monday.
        val copy = EventCopies.copyOf(source, "calendar-owner@example.com", includeBlocks = false)!!
        assertEquals(
            "2026-11-30",
            copy.body["start"]!!
                .jsonObject["date"]!!
                .jsonPrimitive.content,
        )
        assertEquals(
            "2026-12-01",
            copy.body["end"]!!
                .jsonObject["date"]!!
                .jsonPrimitive.content,
        )
        assertEquals(
            "RRULE:FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,FR;WKST=MO",
            copy.body["recurrence"]!!
                .jsonArray
                .single()
                .jsonPrimitive.content,
        )
    }

    @Test
    fun onlyEventsAndChosenBlocksAreCopied() {
        assertNull(EventCopies.copyOf(source.copy(kind = "BUFFER"), "c", includeBlocks = true))
        assertNull(EventCopies.copyOf(source.copy(kind = "BLOCK"), "c", includeBlocks = false))
        assertTrue(EventCopies.copyOf(source.copy(kind = "BLOCK"), "c", includeBlocks = true) != null)
    }

    @Test
    fun copiesAreRecognisedWithTheirOccurrences() {
        val id = EventCopies.googleId(source.id)
        assertTrue(EventCopies.isCopy(id))
        assertTrue(EventCopies.isCopy("${id}_20261130"))
        assertTrue(!EventCopies.isCopy("abc123def456ghi789jkl012mn"))
    }

    @Test
    fun theHashChangesWithTheContentAndTheCalendar() {
        val a = EventCopies.copyOf(source, "c1", false)!!.hash
        assertEquals(a, EventCopies.copyOf(source, "c1", false)!!.hash)
        assertTrue(a != EventCopies.copyOf(source, "c2", false)!!.hash)
        assertTrue(a != EventCopies.copyOf(source.copy(title = "Nuoto"), "c1", false)!!.hash)
    }

    @Test
    fun copyRulesUseProjectThenCategoryThenGlobalFallback() {
        val classified = source.copy(projectIds = setOf("project"), categoryIds = setOf("task", "project-category"))
        val categoryRules = mapOf("task" to true, "project-category" to false)

        assertTrue(CopyRulePreferences().shouldCopy(classified))
        assertTrue(
            CopyRulePreferences(
                categories = categoryRules,
                projects = mapOf("project" to true),
            ).shouldCopy(classified),
        )
        assertFalse(CopyRulePreferences(categories = categoryRules).shouldCopy(classified))
        assertFalse(
            CopyRulePreferences(projects = mapOf("included-project" to true, "excluded-project" to false))
                .shouldCopy(classified.copy(projectIds = setOf("included-project", "excluded-project"))),
        )
        assertFalse(
            CopyRulePreferences(
                categories = mapOf("task" to true),
                projects = mapOf("project" to false),
            ).shouldCopy(classified),
        )
        assertFalse(CopyRulePreferences().shouldCopy(classified.copy(projectIds = emptySet()), fallback = false))
        assertEquals(
            categoryRules,
            CopyRulePreferences.decode(CopyRulePreferences(categories = categoryRules).encode()).categories,
        )
    }
}

class CopyElectionTest {
    private fun device(id: String, ready: Boolean = true, seenAt: Long = 1_000, createdAt: Long = 0) =
        CopyDevice(id, ready, seenAt, createdAt)

    @Test
    fun primaryFirstThenTheSparesInOrder() {
        val devices = listOf(device("a"), device("b"), device("c", createdAt = 5), device("d", createdAt = 1))
        assertEquals("b", CopyElection.copier(listOf("b", "a"), devices, 1_000, 100))
        assertEquals(
            "a",
            CopyElection.copier(
                listOf("b", "a"),
                devices.map {
                    if (it.id ==
                        "b"
                    ) {
                        it.copy(seenAt = 0)
                    } else {
                        it
                    }
                },
                1_000,
                100,
            ),
        )
        assertEquals("d", CopyElection.copier(emptyList(), devices.filter { it.id in setOf("c", "d") }, 1_000, 100))
        assertNull(CopyElection.copier(listOf("a"), listOf(device("a", ready = false)), 1_000, 100))
    }
}

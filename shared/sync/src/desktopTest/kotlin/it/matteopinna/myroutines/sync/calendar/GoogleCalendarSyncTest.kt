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
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.engine.TestClock
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Google Calendar in memory: every change gets a sequence number, sync tokens are "t<seq>". */
private class FakeGoogle {
    private var seq = 0
    private val events = linkedMapOf<String, Pair<Int, JsonObject>>()
    var expireTokens = false
    val calendars =
        mutableListOf(
            calendar("calendar-owner@example.com", "Matteo", "owner", primary = true, selected = true),
            calendar("it.italian#holiday", "Festività", "reader", primary = false, selected = false),
        )

    /** Moves received, as (event id, destination calendar). */
    val moves = mutableListOf<Pair<String, String>>()
    var refuseMoves = false

    /** The token lacks the calendar scopes: the user unticked them on Google's consent page. */
    var missingScope = false

    fun addCalendar(id: String, title: String, role: String) {
        calendars += calendar(id, title, role, primary = false, selected = false)
    }

    fun put(id: String, fields: Map<String, JsonElement>): JsonObject {
        seq++
        val event =
            JsonObject(
                fields +
                    mapOf(
                        "id" to JsonPrimitive(id),
                        "etag" to JsonPrimitive("\"e$seq\""),
                        "status" to JsonPrimitive("confirmed"),
                    ),
            )
        events[id] = seq to event
        return event
    }

    fun cancel(id: String) {
        seq++
        events[id] = seq to JsonObject(mapOf("id" to JsonPrimitive(id), "status" to JsonPrimitive("cancelled")))
    }

    fun forget(id: String) {
        events.remove(id)
    }

    fun event(id: String): JsonObject? = events[id]?.second

    val client =
        HttpClient(
            MockEngine { request ->
                val path = request.url.encodedPath
                val body = request.body.toByteArray().decodeToString()
                val (status, text) =
                    when {
                        missingScope -> {
                            403 to
                                """{"error":{"code":403,"message":"Insufficient authentication scopes.",""" +
                                """"status":"PERMISSION_DENIED",""" +
                                """"details":[{"reason":"ACCESS_TOKEN_SCOPE_INSUFFICIENT"}]}}"""
                        }

                        path.endsWith("/users/me/calendarList") -> {
                            200 to buildJsonObject { put("items", JsonArray(calendars)) }.toString()
                        }

                        request.method == HttpMethod.Get && path.endsWith("/events") -> {
                            list(request.url.parameters["syncToken"])
                        }

                        request.method == HttpMethod.Post && path.endsWith("/move") -> {
                            val id = path.removeSuffix("/move").substringAfterLast('/')
                            val current = events[id]?.second
                            when {
                                refuseMoves -> {
                                    403 to "{}"
                                }

                                current == null -> {
                                    404 to "{}"
                                }

                                else -> {
                                    moves += id to request.url.parameters["destination"].orEmpty()
                                    200 to put(id, current).toString()
                                }
                            }
                        }

                        request.method == HttpMethod.Post -> {
                            val fields = Json.parseToJsonElement(body).jsonObject
                            200 to put("g${seq + 1}", fields).toString()
                        }

                        request.method == HttpMethod.Patch -> {
                            val id = path.substringAfterLast('/')
                            val current = events[id]?.second
                            when {
                                current == null || current["status"]?.jsonPrimitive?.content == "cancelled" -> {
                                    404 to
                                        "{}"
                                }

                                request.headers[HttpHeaders.IfMatch] != current["etag"]?.jsonPrimitive?.content -> {
                                    412 to
                                        "{}"
                                }

                                else -> {
                                    200 to put(id, current + Json.parseToJsonElement(body).jsonObject).toString()
                                }
                            }
                        }

                        request.method == HttpMethod.Delete -> {
                            cancel(path.substringAfterLast('/'))
                            204 to ""
                        }

                        request.method == HttpMethod.Get -> {
                            val found = event(path.substringAfterLast('/'))
                            if (found == null) 404 to "{}" else 200 to found.toString()
                        }

                        else -> {
                            400 to "{}"
                        }
                    }
                respond(text, HttpStatusCode.fromValue(status), headersOf(HttpHeaders.ContentType, "application/json"))
            },
        ) { expectSuccess = false }

    private fun list(token: String?): Pair<Int, String> {
        if (token != null && expireTokens) return 410 to "{}"
        val since = token?.removePrefix("t")?.toInt() ?: 0
        val items = events.values.filter { (at, _) -> at > since }.map { it.second }
        return 200 to
            buildJsonObject {
                put("items", JsonArray(items))
                put("nextSyncToken", "t$seq")
            }.toString()
    }

    private fun calendar(id: String, title: String, role: String, primary: Boolean, selected: Boolean) =
        buildJsonObject {
            put("id", id)
            put("summary", title)
            put("accessRole", role)
            put("backgroundColor", "#4285f4")
            put("primary", primary)
            put("selected", selected)
        }
}

private fun timed(
    title: String,
    start: String,
    end: String,
    timeZone: String? = null,
): Map<String, JsonElement> =
    mapOf(
        "summary" to JsonPrimitive(title),
        "start" to
            buildJsonObject {
                put("dateTime", start)
                timeZone?.let { put("timeZone", it) }
            },
        "end" to
            buildJsonObject {
                put("dateTime", end)
                timeZone?.let { put("timeZone", it) }
            },
        "organizer" to buildJsonObject { put("self", true) },
    )

class GoogleCalendarSyncTest {
    private val google = FakeGoogle()
    private val clock = TestClock(millis = 1_795_000_000_000) // November 2026
    private var nextId = 0
    private val database =
        MyRoutinesDatabase(
            JdbcSqliteDriver(
                JdbcSqliteDriver.IN_MEMORY,
                Properties().apply { put("foreign_keys", "true") },
                MyRoutinesDatabase.Schema,
            ),
        )
    private val ids =
        object : IdGenerator {
            override fun newId() = "local-${++nextId}"
        }
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val importSync = GoogleEventImportSync(database, outbox, clock, SystemZoneProvider)
    private val tokens =
        object : CalendarTokens {
            override val available = true

            override suspend fun accessToken() = "token"

            override suspend fun invalidate(token: String) = Unit

            override suspend fun revoke() = Unit
        }
    private val sync =
        GoogleCalendarSync(
            database,
            GoogleCalendarApi(google.client, tokens),
            ids,
            clock,
            SystemZoneProvider,
            importSync = importSync,
        )
    private val queries = database.googleCalendarQueries

    private fun primaryId() =
        queries
            .selectCalendars()
            .executeAsList()
            .first { it.is_primary == 1L }
            .id

    /** The user lets the app write to the primary calendar (off by default). */
    private fun allowWriting() = queries.setCalendarOptions(1, 1, 1, "FULL", clock.millis, primaryId())

    private fun eventByTitle(title: String) =
        queries.selectAllEventsForTest().executeAsList().firstOrNull { it.title == title }

    private fun trackInternalCopy(googleId: String, title: String = "Dentista") {
        val eventId = "internal-$googleId"
        database.calendarEventQueries.insert(
            id = eventId,
            title = title,
            notes = "",
            location = "",
            kind = "EVENT",
            start_date = "2026-11-28",
            start_minute = 600,
            end_date = "2026-11-28",
            end_minute = 660,
            time_zone = "Europe/Rome",
            color = 0,
            task_id = null,
            recurrence = "NONE",
            repeat_interval = 1,
            repeat_days = 0,
            repeat_until = null,
            excluded_dates = "",
            created_at = clock.millis,
            updated_at = clock.millis,
            origin = "USER",
            goal_id = null,
            presence = "PRESENT",
        )
        queries.insertGoogleEventImport(
            id = "import-$googleId",
            calendar_event_id = eventId,
            google_calendar_id = "calendar-owner@example.com",
            google_event_id = googleId,
            source_title = title,
            source_notes = "",
            source_location = "",
            source_start_date = "2026-11-28",
            source_start_minute = 600,
            source_end_date = "2026-11-28",
            source_end_minute = 660,
            source_time_zone = "Europe/Rome",
            created_at = clock.millis,
            updated_at = clock.millis,
        )
    }

    @Test
    fun aTokenWithoutTheCalendarScopesAsksToConnectAgain() =
        runTest {
            google.missingScope = true

            assertFailsWith<CloudException.SignedOut> { sync.run() }
        }

    @Test
    fun firstPassListsCalendarsAndDownloadsTheSelectedOnes() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))

            val report = sync.run()

            val calendars = queries.selectCalendars().executeAsList()
            assertEquals(2, calendars.size)
            val primary = calendars.first { it.is_primary == 1L }
            assertEquals(1L, primary.selected)
            assertEquals(0L, primary.writable)
            val holidays = calendars.first { it.is_primary == 0L }
            assertEquals(0L, holidays.selected)
            assertEquals(0L, holidays.writable)
            assertNotNull(primary.sync_token)
            assertEquals(1, report.downloaded)
            val event = assertNotNull(eventByTitle("Dentista"))
            assertEquals(1_795_856_400_000, event.start_at)
            assertEquals("a", event.google_id)
        }

    @Test
    fun incrementalPassAppliesChangesAndDeletions() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            google.put("b", timed("Palestra", "2026-11-29T18:00:00Z", "2026-11-29T19:00:00Z"))
            sync.run()

            google.put("a", timed("Dentista (spostato)", "2026-11-28T15:00:00Z", "2026-11-28T16:00:00Z"))
            google.cancel("b")
            sync.run()

            assertNotNull(eventByTitle("Dentista (spostato)"))
            assertNull(eventByTitle("Palestra"))
        }

    @Test
    fun changedGoogleOccurrenceUpdatesUntouchedImportAndQueuesItsInternalEvent() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))
            sync.run()
            trackInternalCopy("a")

            google.put("a", timed("Dentista spostato", "2026-11-28T15:00:00+01:00", "2026-11-28T16:00:00+01:00"))
            sync.run()

            val event = database.calendarEventQueries.selectById("internal-a").executeAsOne()
            assertEquals("Dentista spostato", event.title)
            assertEquals(900L, event.start_minute)
            assertEquals(960L, event.end_minute)
            assertEquals(1L, database.syncOutboxQueries.countPending().executeAsOne())
            val imported = queries.selectGoogleEventImportByEvent("internal-a").executeAsOne()
            assertEquals("Dentista spostato", imported.source_title)
            assertNull(imported.conflict_title)
        }

    @Test
    fun changedGoogleTimeZonePreservesItsWallClockTime() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))
            sync.run()
            trackInternalCopy("a")
            google.put(
                "a",
                timed(
                    "Dentista",
                    "2026-11-28T15:00:00-05:00",
                    "2026-11-28T16:00:00-05:00",
                    "America/New_York",
                ),
            )

            sync.run()

            val event = database.calendarEventQueries.selectById("internal-a").executeAsOne()
            assertEquals("America/New_York", event.time_zone)
            assertEquals(900L, event.start_minute)
            assertEquals(960L, event.end_minute)
        }

    @Test
    fun pushConflictStillRefreshesImportedCopyWhenGoogleCacheAlreadyHasTheNewVersion() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))
            sync.run()
            trackInternalCopy("a")
            allowWriting()
            val cached = assertNotNull(eventByTitle("Dentista"))
            queries.updateLocal(
                "Titolo locale in coda",
                cached.notes,
                cached.location,
                cached.start_at,
                cached.end_at,
                cached.start_date,
                cached.end_date,
                cached.time_zone,
                "UPDATE",
                clock.millis + 1,
                cached.id,
            )
            google.put(
                "a",
                timed("Dentista aggiornato su Google", "2026-11-28T15:00:00+01:00", "2026-11-28T16:00:00+01:00"),
            )

            sync.run()

            val event = database.calendarEventQueries.selectById("internal-a").executeAsOne()
            assertEquals("Dentista aggiornato su Google", event.title)
            assertEquals(900L, event.start_minute)
            assertEquals(960L, event.end_minute)
            assertEquals(
                "Dentista aggiornato su Google",
                queries.selectGoogleEventImportByEvent("internal-a").executeAsOne().source_title,
            )
        }

    @Test
    fun concurrentLocalAndGoogleEditsAreShownAsConflictAndCanTakeGoogleVersion() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))
            sync.run()
            trackInternalCopy("a")
            database.calendarEventQueries.updateFromGoogleImport(
                title = "Dentista modificato in app",
                notes = "",
                location = "",
                start_date = "2026-11-28",
                start_minute = 600,
                end_date = "2026-11-28",
                end_minute = 660,
                time_zone = "Europe/Rome",
                updated_at = clock.millis + 1,
                id = "internal-a",
            )

            google.put(
                "a",
                timed(
                    "Dentista aggiornato su Google",
                    "2026-11-28T15:00:00+01:00",
                    "2026-11-28T16:00:00+01:00",
                ),
            )
            sync.run()

            assertEquals(
                "Dentista modificato in app",
                database.calendarEventQueries
                    .selectById("internal-a")
                    .executeAsOne()
                    .title,
            )
            assertEquals(
                "Dentista aggiornato su Google",
                queries.selectGoogleEventImportByEvent("internal-a").executeAsOne().conflict_title,
            )
            assertEquals(1, queries.selectGoogleEventImportConflicts().executeAsList().size)

            importSync.useGoogleVersion("internal-a")

            val event = database.calendarEventQueries.selectById("internal-a").executeAsOne()
            assertEquals("Dentista aggiornato su Google", event.title)
            assertEquals(900L, event.start_minute)
            assertNull(queries.selectGoogleEventImportByEvent("internal-a").executeAsOne().conflict_title)
            assertEquals(1L, database.syncOutboxQueries.countPending().executeAsOne())
        }

    @Test
    fun keepingLocalConflictOrDeletingGoogleSourceDetachesWithoutDeletingInternalEvent() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00+01:00", "2026-11-28T11:00:00+01:00"))
            sync.run()
            trackInternalCopy("a")
            database.calendarEventQueries.updateFromGoogleImport(
                title = "Titolo locale",
                notes = "",
                location = "",
                start_date = "2026-11-28",
                start_minute = 600,
                end_date = "2026-11-28",
                end_minute = 660,
                time_zone = "Europe/Rome",
                updated_at = clock.millis + 1,
                id = "internal-a",
            )
            google.put("a", timed("Titolo Google", "2026-11-28T15:00:00+01:00", "2026-11-28T16:00:00+01:00"))
            sync.run()

            importSync.keepAppVersion("internal-a")

            assertNull(queries.selectGoogleEventImportByEvent("internal-a").executeAsOneOrNull())
            assertEquals(
                "Titolo locale",
                database.calendarEventQueries
                    .selectById("internal-a")
                    .executeAsOne()
                    .title,
            )

            google.put("b", timed("Palestra", "2026-11-29T18:00:00+01:00", "2026-11-29T19:00:00+01:00"))
            sync.run()
            trackInternalCopy("b", "Palestra")
            google.cancel("b")
            sync.run()

            assertNull(queries.selectGoogleEventImportByEvent("internal-b").executeAsOneOrNull())
            assertEquals(
                "Palestra",
                database.calendarEventQueries
                    .selectById("internal-b")
                    .executeAsOne()
                    .title,
            )
        }

    @Test
    fun expiredTokenDownloadsAgainAndDropsWhatIsGone() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            google.put("b", timed("Palestra", "2026-11-29T18:00:00Z", "2026-11-29T19:00:00Z"))
            sync.run()

            google.forget("b")
            google.expireTokens = true
            sync.run()

            assertNotNull(eventByTitle("Dentista"))
            assertNull(eventByTitle("Palestra"))
        }

    @Test
    fun localCreateGoesToGoogleAndGetsLinked() =
        runTest {
            sync.run()
            allowWriting()
            queries.insertEvent(
                "new",
                primaryId(),
                null,
                null,
                "Riunione",
                "",
                "",
                1_795_900_000_000,
                1_795_903_600_000,
                null,
                null,
                "Europe/Rome",
                1,
                null,
                0,
                1,
                null,
                "CREATE",
                clock.millis,
                clock.millis,
            )

            val report = sync.run()

            assertEquals(1, report.uploaded)
            val row = assertNotNull(eventByTitle("Riunione"))
            assertNull(row.pending)
            val googleId = assertNotNull(row.google_id)
            val sent = assertNotNull(google.event(googleId))
            assertEquals("Europe/Rome", sent["start"]!!.jsonObject["timeZone"]!!.jsonPrimitive.content)
            assertEquals(1, queries.selectAllEventsForTest().executeAsList().size)
        }

    @Test
    fun editAgainstANewerGoogleVersionIsSetAside() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            allowWriting()
            val row = assertNotNull(eventByTitle("Dentista"))
            google.put("a", timed("Dentista alle 12", "2026-11-28T12:00:00Z", "2026-11-28T13:00:00Z"))
            queries.updateLocal(
                "Dentista con Anna",
                "",
                "",
                row.start_at,
                row.end_at,
                null,
                null,
                null,
                "UPDATE",
                clock.millis + 1,
                row.id,
            )

            val report = sync.run()

            assertEquals(1, report.conflicts)
            val after = assertNotNull(queries.selectGoogleEvent(row.id).executeAsOneOrNull())
            assertEquals("Dentista alle 12", after.title)
            assertNull(after.pending)
            val saved = Json.parseToJsonElement(assertNotNull(after.conflict)).jsonObject
            assertEquals("Dentista con Anna", saved["title"]!!.jsonPrimitive.content)
            assertEquals(ConflictReason.EDITED_ON_GOOGLE.name, saved["reason"]!!.jsonPrimitive.content)
        }

    private fun calendarId(googleId: String) =
        queries
            .selectCalendars()
            .executeAsList()
            .first { it.google_id == googleId }
            .id

    @Test
    fun movedEventIsMovedOnGoogleThenForgetsWhereItWas() =
        runTest {
            google.addCalendar("work@group", "Lavoro", "writer")
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            allowWriting()
            val work = calendarId("work@group")
            queries.setCalendarOptions(0, 1, 1, "FULL", clock.millis, work)
            val row = assertNotNull(eventByTitle("Dentista"))

            queries.moveLocal(work, clock.millis + 1, row.id)
            val waiting = assertNotNull(queries.selectGoogleEvent(row.id).executeAsOneOrNull())
            assertEquals(work, waiting.calendar_id)
            assertEquals(primaryId(), waiting.moved_from_calendar_id)

            val report = sync.run()

            assertEquals(listOf("a" to "work@group"), google.moves)
            assertEquals(1, report.uploaded)
            val after = assertNotNull(queries.selectGoogleEvent(row.id).executeAsOneOrNull())
            assertEquals(work, after.calendar_id)
            assertNull(after.moved_from_calendar_id)
            assertNull(after.pending)
        }

    @Test
    fun movingBackBeforeTheSyncCancelsTheMove() =
        runTest {
            google.addCalendar("work@group", "Lavoro", "writer")
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            val row = assertNotNull(eventByTitle("Dentista"))
            val work = calendarId("work@group")

            queries.moveLocal(work, clock.millis + 1, row.id)
            queries.moveLocal(primaryId(), clock.millis + 2, row.id)

            val after = assertNotNull(queries.selectGoogleEvent(row.id).executeAsOneOrNull())
            assertEquals(primaryId(), after.calendar_id)
            assertNull(after.moved_from_calendar_id)
        }

    @Test
    fun refusedMoveGoesBackAndIsSetAside() =
        runTest {
            google.addCalendar("work@group", "Lavoro", "writer")
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            allowWriting()
            val work = calendarId("work@group")
            queries.setCalendarOptions(0, 1, 1, "FULL", clock.millis, work)
            val row = assertNotNull(eventByTitle("Dentista"))
            queries.moveLocal(work, clock.millis + 1, row.id)
            google.refuseMoves = true

            val report = sync.run()

            assertEquals(1, report.conflicts)
            val after = assertNotNull(queries.selectGoogleEvent(row.id).executeAsOneOrNull())
            assertEquals(primaryId(), after.calendar_id)
            assertNull(after.moved_from_calendar_id)
            assertNotNull(after.conflict)
        }

    @Test
    fun seriesChangeGoesToTheSeriesAndShowsOnTheOtherOccurrences() =
        runTest {
            google.put("m", timed("Corso", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            val occurrence = { day: String ->
                timed("Corso", "2026-11-${day}T10:00:00Z", "2026-11-${day}T11:00:00Z") +
                    mapOf("recurringEventId" to JsonPrimitive("m"))
            }
            google.put("m_1", occurrence("28"))
            google.put("m_2", occurrence("29"))
            sync.run()
            allowWriting()
            val first = queries.selectAllEventsForTest().executeAsList().first { it.google_id == "m_1" }

            queries.updateSeriesLocal(
                "Corso di inglese",
                "Aula 3",
                "",
                first.id,
                clock.millis + 1,
                first.calendar_id,
                "m",
            )
            val other = queries.selectAllEventsForTest().executeAsList().first { it.google_id == "m_2" }
            assertEquals("Corso di inglese", other.title)
            assertNull(other.pending)

            val report = sync.run()

            assertEquals(1, report.uploaded)
            assertEquals("Corso di inglese", google.event("m")!!["summary"]!!.jsonPrimitive.content)
            assertEquals("Corso", google.event("m_1")!!["summary"]!!.jsonPrimitive.content)
            val after = assertNotNull(queries.selectGoogleEvent(first.id).executeAsOneOrNull())
            assertNull(after.pending)
        }

    @Test
    fun seriesTimesMoveTheWholeSeriesOnItsOwnDays() =
        runTest {
            google.put("m", timed("Corso", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            val occurrence = { day: String ->
                timed("Corso", "2026-11-${day}T10:00:00Z", "2026-11-${day}T11:00:00Z") +
                    mapOf("recurringEventId" to JsonPrimitive("m"))
            }
            google.put("m_1", occurrence("28"))
            google.put("m_2", occurrence("29"))
            sync.run()
            allowWriting()
            val rows = queries.selectAllEventsForTest().executeAsList()
            val hour = 3_600_000L

            // The occurrence of the 29th moves to 11:30-13:00 for the whole series.
            val second = rows.first { it.google_id == "m_2" }
            queries.updateSeriesLocal("Corso", "", "", second.id, clock.millis + 1, second.calendar_id, "m")
            queries.setSeriesOccurrenceFields(
                second.start_at + hour + hour / 2,
                second.start_at + 3 * hour,
                null,
                null,
                second.time_zone,
                second.id,
            )
            val report = sync.run()

            assertEquals(1, report.uploaded)
            val master = google.event("m")!!
            // Same first day, new time of day and length.
            assertEquals(
                "2026-11-28T11:30:00Z",
                (master["start"] as JsonObject)["dateTime"]!!.jsonPrimitive.content,
            )
            assertEquals("2026-11-28T13:00:00Z", (master["end"] as JsonObject)["dateTime"]!!.jsonPrimitive.content)
        }

    @Test
    fun movingAnOccurrenceDateMovesTheWholeSeriesAndItsWeeklyRule() =
        runTest {
            val excluded = "EXDATE;TZID=Europe/Rome:20261031T090000"
            val excludedUtc = "EXDATE:20261024T070000Z"
            google.put(
                "m",
                timed("Corso", "2026-10-24T07:00:00Z", "2026-10-24T08:00:00Z", "Europe/Rome") +
                    mapOf(
                        "recurrence" to
                            JsonArray(
                                listOf(
                                    JsonPrimitive("RRULE:FREQ=WEEKLY;BYDAY=SA"),
                                    JsonPrimitive(excluded),
                                    JsonPrimitive(excludedUtc),
                                ),
                            ),
                    ),
            )
            google.put(
                "m_1",
                timed("Corso", "2026-10-24T07:00:00Z", "2026-10-24T08:00:00Z") +
                    mapOf("recurringEventId" to JsonPrimitive("m")),
            )
            google.put(
                "m_2",
                timed("Corso", "2026-10-31T08:00:00Z", "2026-10-31T09:00:00Z") +
                    mapOf("recurringEventId" to JsonPrimitive("m")),
            )
            sync.run()
            allowWriting()
            sync.run()
            val second = occurrenceOf("m_2")
            val day = 24 * 60 * 60 * 1_000L
            queries.updateSeriesLocal("Corso", "", "", second.id, clock.millis + 1, second.calendar_id, "m")
            queries.setSeriesOccurrenceFields(
                second.start_at + day,
                second.end_at + day,
                null,
                null,
                second.time_zone,
                second.id,
            )
            queries.setPendingRule("RRULE:FREQ=WEEKLY;BYDAY=SU", second.id)

            val report = sync.run()

            assertEquals(1, report.uploaded)
            val master = assertNotNull(google.event("m"))
            assertEquals("2026-10-25T08:00:00Z", (master["start"] as JsonObject)["dateTime"]!!.jsonPrimitive.content)
            assertEquals("2026-10-25T09:00:00Z", (master["end"] as JsonObject)["dateTime"]!!.jsonPrimitive.content)
            assertEquals(
                listOf(
                    "EXDATE;TZID=Europe/Rome:20261101T090000",
                    "EXDATE:20261025T080000Z",
                    "RRULE:FREQ=WEEKLY;BYDAY=SU",
                ),
                (master["recurrence"] as JsonArray).map { it.jsonPrimitive.content },
            )
        }

    @Test
    fun movingAnAllDaySeriesKeepsItsDuration() =
        runTest {
            fun allDay(date: String, recurring: String? = null) =
                buildJsonObject {
                    put("summary", "Ferie")
                    put("start", buildJsonObject { put("date", date) })
                    put(
                        "end",
                        buildJsonObject { put("date", LocalDate.parse(date).plus(2, DateTimeUnit.DAY).toString()) },
                    )
                    recurring?.let { put("recurringEventId", it) }
                }
            val dailyRule = JsonArray(listOf(JsonPrimitive("RRULE:FREQ=DAILY")))
            google.put(
                "m",
                allDay("2026-11-28") + mapOf("recurrence" to dailyRule),
            )
            google.put("m_1", allDay("2026-11-28", "m"))
            google.put("m_2", allDay("2026-11-29", "m"))
            sync.run()
            allowWriting()
            sync.run()
            val second = occurrenceOf("m_2")
            val shift = 2 * 24 * 60 * 60 * 1_000L
            queries.updateSeriesLocal("Ferie", "", "", second.id, clock.millis + 1, second.calendar_id, "m")
            queries.setSeriesOccurrenceFields(
                second.start_at + shift,
                second.end_at + shift,
                "2026-12-01",
                "2026-12-03",
                null,
                second.id,
            )

            val report = sync.run()

            assertEquals(1, report.uploaded)
            val master = assertNotNull(google.event("m"))
            assertEquals("2026-11-30", (master["start"] as JsonObject)["date"]!!.jsonPrimitive.content)
            assertEquals("2026-12-02", (master["end"] as JsonObject)["date"]!!.jsonPrimitive.content)
        }

    private fun occurrenceOf(googleId: String) =
        queries.selectAllEventsForTest().executeAsList().first { it.google_id == googleId }

    @Test
    fun seriesRuleIsReadForWritableCalendarsAndANewRuleKeepsTheDaysTakenOut() =
        runTest {
            val excluded = "EXDATE;TZID=Europe/Rome:20261205T110000"
            google.put(
                "m",
                timed("Corso", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z") +
                    mapOf(
                        "recurrence" to
                            JsonArray(listOf(JsonPrimitive("RRULE:FREQ=WEEKLY;BYDAY=SA"), JsonPrimitive(excluded))),
                    ),
            )
            google.put(
                "m_1",
                timed("Corso", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z") +
                    mapOf("recurringEventId" to JsonPrimitive("m")),
            )
            sync.run()
            // Read only once the app may write to the calendar.
            assertNull(occurrenceOf("m_1").series_rule)
            allowWriting()
            sync.run()
            val occurrence = occurrenceOf("m_1")
            assertEquals("RRULE:FREQ=WEEKLY;BYDAY=SA", occurrence.series_rule)

            queries.updateSeriesLocal("Corso", "", "", occurrence.id, clock.millis + 1, occurrence.calendar_id, "m")
            queries.setPendingRule("RRULE:FREQ=WEEKLY;BYDAY=SA,SU", occurrence.id)
            val report = sync.run()

            assertEquals(1, report.uploaded)
            val recurrence = (google.event("m")!!["recurrence"] as JsonArray).map { it.jsonPrimitive.content }
            assertEquals(listOf(excluded, "RRULE:FREQ=WEEKLY;BYDAY=SA,SU"), recurrence)
            val after = occurrenceOf("m_1")
            assertNull(after.pending)
            assertNull(after.pending_rule)
            // The full download after the change reads the new rule back.
            assertEquals("RRULE:FREQ=WEEKLY;BYDAY=SA,SU", after.series_rule)
        }

    @Test
    fun localDeleteIsSentAndTheRowGoes() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            allowWriting()
            val row = assertNotNull(eventByTitle("Dentista"))
            queries.setPending("DELETE", clock.millis, row.id)

            sync.run()

            assertNull(eventByTitle("Dentista"))
            assertEquals("cancelled", google.event("a")!!["status"]!!.jsonPrimitive.content)
        }

    @Test
    fun readOnlyCalendarKeepsItsChangesWaiting() =
        runTest {
            google.put("a", timed("Dentista", "2026-11-28T10:00:00Z", "2026-11-28T11:00:00Z"))
            sync.run()
            val calendar = queries.selectCalendars().executeAsList().first { it.is_primary == 1L }
            queries.setCalendarOptions(1, 0, 1, "FULL", clock.millis, calendar.id)
            val row = assertNotNull(eventByTitle("Dentista"))
            queries.setPending("DELETE", clock.millis, row.id)

            sync.run()

            assertEquals("confirmed", google.event("a")!!["status"]!!.jsonPrimitive.content)
            assertEquals("DELETE", queries.selectGoogleEvent(row.id).executeAsOne().pending)
        }
}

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

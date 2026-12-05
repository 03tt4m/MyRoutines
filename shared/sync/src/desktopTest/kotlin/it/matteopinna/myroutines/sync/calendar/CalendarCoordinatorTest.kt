package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.logging.LogLevel
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.engine.FakeTokens
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.TestClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import java.io.IOException
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The background pass of step 22i: [CalendarCoordinator.syncOnce] without [CalendarCoordinator.start]. */
class CalendarCoordinatorTest {
    private val clock = TestClock(millis = 1_795_000_000_000)
    private val settings = Settings()
    private var calls = 0
    private var offline = false
    private val database =
        MyRoutinesDatabase(
            JdbcSqliteDriver(
                JdbcSqliteDriver.IN_MEMORY,
                Properties().apply { put("foreign_keys", "true") },
                MyRoutinesDatabase.Schema,
            ),
        )
    private val ids = IdGenerator { "local-$calls" }
    private val importSync =
        GoogleEventImportSync(database, DeviceIdentityFactory.outbox(database, ids, clock), clock, SystemZoneProvider)
    private val client =
        HttpClient(
            MockEngine { request ->
                calls++
                if (offline) throw IOException("no network")
                val body =
                    if (request.url.encodedPath.endsWith("/calendarList")) {
                        """{"items":[{"id":"me@example.com","summary":"Io","accessRole":"owner",""" +
                            """"backgroundColor":"#4285f4","primary":true,"selected":true}]}"""
                    } else {
                        """{"items":[],"nextSyncToken":"t1"}"""
                    }
                respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            },
        ) { expectSuccess = false }
    private val tokens =
        object : CalendarTokens {
            override val available = true

            override suspend fun accessToken() = "token"

            override suspend fun invalidate(token: String) = Unit

            override suspend fun revoke() = Unit
        }

    private fun TestScope.coordinator() =
        CalendarCoordinator(
            GoogleCalendarSync(
                database,
                GoogleCalendarApi(client, tokens),
                ids,
                clock,
                SystemZoneProvider,
                importSync = importSync,
            ),
            tokens,
            settings,
            database,
            backgroundScope,
            clock,
            object : Logger {
                override fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) = Unit
            },
            auth = FakeTokens(),
            deviceId = { "phone" },
        )

    @Test
    fun withoutCalendarConnectedTheBackgroundPassDoesNothing() =
        runTest {
            assertNull(coordinator().syncOnce())
            assertEquals(0, calls)
        }

    @Test
    fun theBackgroundPassReadsTheAccountAndSyncsWithoutStart() =
        runTest {
            settings.put("google_calendar.account", "me@example.com")
            val coordinator = coordinator()

            assertNull(coordinator.syncOnce())

            assertEquals("me@example.com", coordinator.status.value.email)
            assertEquals(clock.millis, coordinator.status.value.lastSuccessAt)
            assertEquals(
                1,
                database.googleCalendarQueries
                    .selectCalendars()
                    .executeAsList()
                    .size,
            )
        }

    @Test
    fun aPassThatJustEndedWellIsNotRepeated() =
        runTest {
            settings.put("google_calendar.account", "me@example.com")
            val coordinator = coordinator()
            coordinator.syncOnce()
            val afterFirst = calls

            clock.millis += 30_000
            coordinator.syncOnce()
            assertEquals(afterFirst, calls)

            clock.millis += 60_000
            coordinator.syncOnce()
            assertEquals(afterFirst * 2, calls)
        }

    @Test
    fun withoutNetworkTheJobIsToldToRetry() =
        runTest {
            settings.put("google_calendar.account", "me@example.com")
            offline = true

            assertEquals(SyncProblem.OFFLINE, coordinator().syncOnce())
        }

    private class Settings : KeyValueStore {
        private val values = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = values.map { it[key] }

        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
    }
}

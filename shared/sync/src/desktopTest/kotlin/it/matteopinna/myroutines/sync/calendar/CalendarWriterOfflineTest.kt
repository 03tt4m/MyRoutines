package it.matteopinna.myroutines.sync.calendar

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.logging.LogLevel
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.engine.FakeCloud
import it.matteopinna.myroutines.sync.engine.FakeTokens
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.engine.SyncTestDevice
import it.matteopinna.myroutines.sync.engine.TestClock
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.CloudStore
import it.matteopinna.myroutines.sync.remote.GoogleWriterGate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Offline, claiming the Google writer fails before the pass starts. That failure ended the request loop on a
 * thread with no handler and closed the app (diagnostics of 2026-12-15): it must become a retry instead.
 */
class CalendarWriterOfflineTest {
    private val clock = TestClock(millis = 1_795_000_000_000)
    private val device = SyncTestDevice("phone", FakeCloud(), clock)
    private val settings = Settings().apply { values.value = mapOf("google_calendar.account" to "me@example.com") }
    private val offlineCloud =
        object : CloudStore by FakeCloud() {
            override suspend fun acquireGoogleWriter(
                uid: String,
                token: String,
                service: String,
                deviceId: String,
                now: Long,
                expiresAt: Long,
            ): Boolean = throw CloudException.Offline(IOException("no network"))
        }
    private val tokens =
        object : CalendarTokens {
            override val available = true

            override suspend fun accessToken() = "token"

            override suspend fun invalidate(token: String) = Unit

            override suspend fun revoke() = Unit
        }

    private fun TestScope.coordinator(): CalendarCoordinator {
        val database = device.database
        val ids = IdGenerator { "local" }
        val client = HttpClient(MockEngine { respond("{}") }) { expectSuccess = false }
        val importSync =
            GoogleEventImportSync(
                database,
                DeviceIdentityFactory.outbox(database, ids, clock),
                clock,
                SystemZoneProvider,
            )
        val gate =
            GoogleWriterGate(
                SyncConfig("project", "key", "web", "", ""),
                FakeTokens(),
                offlineCloud,
                device.rows,
                { "phone" },
                clock,
            )
        return CalendarCoordinator(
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
            writerGate = gate,
        )
    }

    @Test
    fun anOfflineClaimIsReportedNotThrown() =
        runTest {
            assertEquals(SyncProblem.OFFLINE, coordinator().syncImmediately())
        }

    @Test
    fun theRequestLoopSurvivesAnOfflineClaim() =
        runTest {
            val coordinator = coordinator()
            coordinator.start()
            // Background work runs only while virtual time moves.
            advanceTimeBy(1_000)
            runCurrent()

            assertEquals(SyncProblem.OFFLINE, coordinator.status.value.problem)
        }

    private class Settings : KeyValueStore {
        val values = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = values.map { it[key] }

        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
    }
}

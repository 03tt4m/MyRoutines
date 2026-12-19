package it.matteopinna.myroutines.sync.engine

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import it.matteopinna.myroutines.core.logging.LogLevel
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.sync.auth.FirebaseAuth
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.auth.StoredSession
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.remote.CloudDevice
import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** ADR 0026: a revoked session is turned away by the cloud, and the device ends it. */
class SyncDeviceRevocationTest {
    private val cloud = FakeCloud()
    private val clock = TestClock()
    private val phone = SyncTestDevice("phone", cloud, clock, FakeTokens(session = PHONE_SESSION))
    private val pc = SyncTestDevice("pc", cloud, clock, FakeTokens(session = PC_SESSION))

    @Test
    fun aDeviceRegistersTheSessionItRunsOn() =
        runTest {
            phone.engine.run()
            pc.engine.run()

            assertEquals(PHONE_SESSION, cloud.devices.getValue(phone.rows.deviceId()).session)
            assertEquals(PC_SESSION, cloud.devices.getValue(pc.rows.deviceId()).session)
        }

    @Test
    fun aTokenWithoutTheClaimRegistersNoSession() =
        runTest {
            val unknown = SyncTestDevice("old", cloud, clock, FakeTokens())
            unknown.engine.run()

            assertNull(cloud.devices.getValue(unknown.rows.deviceId()).session)
        }

    @Test
    fun revokingBlocksThatSessionAndKeepsTheOthers() =
        runTest {
            phone.createProject("p1", "Tesi")
            phone.engine.run()
            pc.engine.run()
            val target = pc.engine.devices().single { it.id == phone.rows.deviceId() }

            assertTrue(pc.engine.revokeDevice(target))

            assertEquals(setOf(PHONE_SESSION), cloud.revoked)
            assertEquals(setOf(pc.rows.deviceId()), cloud.devices.keys)
            assertFailsWith<CloudException.AccessDenied> { phone.engine.run() }
            assertFailsWith<CloudException.AccessDenied> { phone.engine.devices() }
            assertEquals("Tesi", pc.projectName("p1"))
            pc.engine.run()
        }

    @Test
    fun revokingTwiceChangesNothingMore() =
        runTest {
            phone.engine.run()
            pc.engine.run()
            val target = pc.engine.devices().single { it.id == phone.rows.deviceId() }

            assertTrue(pc.engine.revokeDevice(target))
            assertTrue(pc.engine.revokeDevice(target))

            assertEquals(setOf(PHONE_SESSION), cloud.revoked)
        }

    @Test
    fun anEntryWithoutSessionIsOnlyRemovedFromTheList() =
        runTest {
            cloud.registerDevice("user-1", "token", CloudDevice("old-phone", "Vecchio", "Android", 1))

            val blocked = pc.engine.revokeDevice(CloudDevice("old-phone", "Vecchio", "Android", 1))

            assertFalse(blocked)
            assertTrue(cloud.revoked.isEmpty())
            assertFalse("old-phone" in cloud.devices)
        }

    @Test
    fun aRevokedDeviceCannotRegisterAgain() =
        runTest {
            phone.engine.run()
            pc.engine.run()
            pc.engine.revokeDevice(pc.engine.devices().single { it.id == phone.rows.deviceId() })
            clock.millis += SIX_HOURS

            assertFailsWith<CloudException.AccessDenied> { phone.engine.run() }

            assertFalse(phone.rows.deviceId() in cloud.devices)
        }

    @Test
    fun aRevokedDeviceEndsItsSessionAndKeepsItsData() =
        runTest {
            phone.createProject("p1", "Tesi")
            phone.engine.run()
            cloud.revoked += PHONE_SESSION
            val store = MemoryStore(StoredSession("user-1", "m@example.com", "refresh"))
            val auth = FirebaseAuth(HttpClient(MockEngine { respondOk() }), config, store, clock)
            val coordinator = coordinator(this, auth)
            var googleForgotten = 0
            coordinator.forgetGoogle = { googleForgotten++ }

            assertEquals(SyncProblem.SIGNED_OUT, coordinator.syncOnce())
            // Its Google access goes too: Calendar, Tasks and Drive (E-A11-1).
            assertEquals(1, googleForgotten)

            assertNull(store.load())
            assertNull(auth.account.value)
            assertNull(coordinator.status.value.account)
            assertEquals(SyncProblem.SIGNED_OUT, coordinator.status.value.problem)
            assertEquals("Tesi", phone.projectName("p1"))
            assertNull(coordinator.syncOnce())
        }

    private val config = SyncConfig("project", "key", "web", "", "")

    private fun coordinator(scope: TestScope, auth: FirebaseAuth) =
        SyncCoordinator(phone.engine, auth, phone.rows, config, scope.backgroundScope, clock, SilentLogger)

    private class MemoryStore(
        private var session: StoredSession?,
    ) : SessionStore {
        override fun load() = session

        override fun save(session: StoredSession) {
            this.session = session
        }

        override fun clear() {
            session = null
        }
    }

    private object SilentLogger : Logger {
        override fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) = Unit
    }

    private companion object {
        const val PHONE_SESSION = 1_765_000_100L
        const val PC_SESSION = 1_765_000_200L
        const val SIX_HOURS = 6 * 60 * 60 * 1000L
    }
}

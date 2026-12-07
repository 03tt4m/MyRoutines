package it.matteopinna.myroutines.sync.engine

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import it.matteopinna.myroutines.core.logging.LogLevel
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.database.sync.SyncRow
import it.matteopinna.myroutines.sync.auth.FirebaseAuth
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.auth.StoredSession
import it.matteopinna.myroutines.sync.config.SyncConfig
import it.matteopinna.myroutines.sync.remote.CloudCursor
import it.matteopinna.myroutines.sync.remote.CloudDevice
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.CloudPage
import it.matteopinna.myroutines.sync.remote.CloudStore
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SyncCoordinatorTest {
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

    private class BrokenCloud(
        private val error: CloudException,
    ) : CloudStore {
        override suspend fun push(uid: String, token: String, deviceId: String, schema: Long, rows: List<SyncRow>) =
            throw error

        override suspend fun pull(uid: String, token: String, after: CloudCursor?, limit: Int): CloudPage = throw error

        override suspend fun delete(uid: String, token: String, rows: List<SyncRow>) = throw error

        override suspend fun registerDevice(uid: String, token: String, device: CloudDevice) = throw error

        override suspend fun devices(uid: String, token: String): List<CloudDevice> = throw error

        override suspend fun removeDevice(uid: String, token: String, deviceId: String) = throw error

        override suspend fun revokeDevice(uid: String, token: String, device: CloudDevice, session: Long, at: Long) =
            throw error
    }

    private object SilentLogger : Logger {
        override fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) = Unit
    }

    private val config = SyncConfig("project", "key", "web", "", "")
    private val clock = TestClock()

    private fun coordinator(scope: TestScope, cloud: CloudStore, signedIn: Boolean = true): SyncCoordinator {
        val device = SyncTestDevice("phone", cloud, clock)
        val auth =
            FirebaseAuth(
                HttpClient(MockEngine { respondOk() }),
                config,
                MemoryStore(if (signedIn) StoredSession("user-1", "m@example.com", "refresh") else null),
                clock,
            )
        val engine = SyncEngine(device.rows, FakeTokens(), cloud, device.deviceDescription, device.dispatchers, clock)
        return SyncCoordinator(engine, auth, device.rows, config, scope.backgroundScope, clock, SilentLogger)
    }

    @Test
    fun aBackgroundPassWithNothingWrongReportsNoProblem() =
        runTest {
            assertNull(coordinator(this, FakeCloud()).syncOnce())
        }

    @Test
    fun withoutAccountABackgroundPassDoesNothing() =
        runTest {
            assertNull(coordinator(this, BrokenCloud(CloudException.SignedOut("x")), signedIn = false).syncOnce())
        }

    @Test
    fun cloudFailuresAreReportedSoTheJobCanRetryOrStop() =
        runTest {
            val offline = coordinator(this, BrokenCloud(CloudException.Offline(RuntimeException("offline"))))
            assertEquals(SyncProblem.OFFLINE, offline.syncOnce())
            assertEquals(SyncProblem.SERVER, coordinator(this, BrokenCloud(CloudException.Server(500, "x"))).syncOnce())
            assertEquals(
                SyncProblem.SIGNED_OUT,
                coordinator(this, BrokenCloud(CloudException.SignedOut("x"))).syncOnce(),
            )
        }

    @Test
    fun afterQuotaIsExhaustedABackgroundPassStaysQuiet() =
        runTest {
            val coordinator = coordinator(this, BrokenCloud(CloudException.QuotaExceeded()))
            assertEquals(SyncProblem.QUOTA, coordinator.syncOnce())
            assertEquals(SyncProblem.QUOTA, coordinator.syncOnce())
        }

    @Test
    fun signingOutRemovesThisDeviceFromTheDirectory() =
        runTest {
            val cloud = FakeCloud()
            cloud.registerDevice("user-1", "token", CloudDevice("phone-1", "phone", "Test", 1))
            val coordinator = coordinator(this, cloud)

            assertTrue(coordinator.signOut())

            assertTrue(cloud.devices.isEmpty())
            assertNull(coordinator.status.value.account)
        }

    @Test
    fun signingOutStillCompletesWhenTheDeviceCannotBeRemoved() =
        runTest {
            val coordinator = coordinator(this, BrokenCloud(CloudException.Offline(RuntimeException("offline"))))

            assertFalse(coordinator.signOut())

            assertNull(coordinator.status.value.account)
        }

    @Test
    fun aSignedInDeviceCanRemoveAnotherDirectoryEntry() =
        runTest {
            val cloud = FakeCloud()
            cloud.registerDevice("user-1", "token", CloudDevice("old-device", "Old PC", "Windows", 1))
            val coordinator = coordinator(this, cloud)

            coordinator.removeDevice("old-device")

            assertTrue(cloud.devices.isEmpty())
        }
}

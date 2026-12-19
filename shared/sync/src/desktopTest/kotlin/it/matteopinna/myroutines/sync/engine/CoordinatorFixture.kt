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
import it.matteopinna.myroutines.sync.remote.CloudStore
import kotlinx.coroutines.CoroutineScope

private class FixedSession(
    private val session: StoredSession?,
) : SessionStore {
    override fun load() = session

    override fun save(session: StoredSession) = Unit

    override fun clear() = Unit
}

private object QuietLogger : Logger {
    override fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) = Unit
}

/** A coordinator over [device], signed in unless [signedIn] is false; [configured] false means no Firebase. */
fun testCoordinator(
    device: SyncTestDevice,
    cloud: CloudStore,
    scope: CoroutineScope,
    signedIn: Boolean = true,
    configured: Boolean = true,
): SyncCoordinator {
    val config = if (configured) SyncConfig("project", "key", "web", "", "") else SyncConfig("", "", "", "", "")
    val session = if (signedIn) StoredSession("user-1", "m@example.com", "refresh") else null
    val auth = FirebaseAuth(HttpClient(MockEngine { respondOk() }), config, FixedSession(session), device.clock)
    return SyncCoordinator(device.engine, auth, device.rows, config, scope, device.clock, QuietLogger)
}

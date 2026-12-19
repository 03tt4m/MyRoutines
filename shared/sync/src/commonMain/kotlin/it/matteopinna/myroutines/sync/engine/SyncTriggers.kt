package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.database.sync.SyncRows
import it.matteopinna.myroutines.sync.auth.Account
import it.matteopinna.myroutines.sync.auth.FirebaseAuth
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.RealtimeSyncSignal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private const val CHANGE_DEBOUNCE_MS = 1_000L
private const val PERIOD_MS = 10 * 60 * 1000L

/** What asks for a sync on its own: local changes, the passing of time and the signal of another device. */
@OptIn(FlowPreview::class)
internal fun CoroutineScope.launchSyncTriggers(
    rows: SyncRows,
    auth: FirebaseAuth,
    realtime: RealtimeSyncSignal,
    request: (Boolean) -> Unit,
    onAccount: (Account?) -> Unit,
) {
    launch {
        rows
            .observePendingCount()
            .filter { it > 0 }
            .debounce(CHANGE_DEBOUNCE_MS)
            .collect { request(false) }
    }
    launch {
        while (true) {
            request(false)
            delay(PERIOD_MS)
        }
    }
    launch {
        auth.account.collectLatest { account ->
            onAccount(account)
            if (account != null && realtime.enabled) {
                realtime.observe(account.uid).collect { sender ->
                    if (sender != rows.deviceId()) request(false)
                }
            }
        }
    }
}

/** A stored session is verified at once, so an expired one is reported on opening, not at the first sync. */
internal fun CoroutineScope.verifyStoredSession(
    auth: FirebaseAuth,
    onExpired: () -> Unit,
) {
    if (auth.account.value == null) return
    launch {
        runCatching { auth.idToken() }.onFailure { error ->
            if (error is CloudException.SignedOut) {
                auth.signOut()
                onExpired()
            }
        }
    }
}

/** Tells the other devices that new data is in the cloud; a failed signal only delays them until their own pass. */
@Suppress("TooGenericExceptionCaught")
internal suspend fun RealtimeSyncSignal.publishQuietly(uid: String, deviceId: String, logger: Logger) {
    try {
        publish(uid, deviceId)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        logger.warn("Sync", "Realtime sync signal failed: ${error.message}")
    }
}

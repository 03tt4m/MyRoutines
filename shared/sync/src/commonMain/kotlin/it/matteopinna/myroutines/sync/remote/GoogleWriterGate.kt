package it.matteopinna.myroutines.sync.remote

import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.database.sync.SyncRows
import it.matteopinna.myroutines.sync.auth.SessionTokens
import it.matteopinna.myroutines.sync.config.SyncConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock

internal class WriterLeaseLost : CancellationException("Google writer lease was acquired by another device")

internal class WriterLeaseLostFailure(
    cause: WriterLeaseLost,
) : Exception(cause.message, cause)

/** Local save is immediate; this gate lets Google run only after the pending app rows reach the cloud. */
internal class GoogleWriterGate(
    private val config: SyncConfig,
    private val auth: SessionTokens,
    private val cloud: CloudStore,
    private val rows: SyncRows,
    private val deviceId: () -> String,
    private val clock: Clock,
) {
    val shared: Boolean get() = config.isComplete && auth.account.value != null

    sealed interface Claim {
        data object LocalOnly : Claim

        data class Distributed(
            val uid: String,
            val service: String,
            val deviceId: String,
        ) : Claim
    }

    sealed interface Attempt {
        data class Ready(
            val claim: Claim,
        ) : Attempt

        data object Excluded : Attempt

        data object Waiting : Attempt
    }

    /** Null means wait: either internal sync is pending or another device owns this service. */
    suspend fun acquire(service: String): Claim? {
        val account = auth.account.value
        if (!config.isComplete || account == null) return Claim.LocalOnly
        if (rows.pendingCount() > 0) return null
        val id = deviceId()
        val now = clock.now().toEpochMilliseconds()
        val acquired = cloud.acquireGoogleWriter(account.uid, auth.idToken(), service, id, now, now + LEASE_MS)
        return if (acquired) Claim.Distributed(account.uid, service, id) else null
    }

    suspend fun attempt(service: String, excluded: Boolean): Attempt {
        if (excluded) return Attempt.Excluded
        val claim = acquire(service) ?: return Attempt.Waiting
        return Attempt.Ready(claim)
    }

    suspend fun release(claim: Claim?) {
        if (claim !is Claim.Distributed) return
        cloud.releaseGoogleWriter(claim.uid, auth.idToken(), claim.service, claim.deviceId)
    }

    suspend fun renew(claim: Claim.Distributed): Boolean {
        val now = clock.now().toEpochMilliseconds()
        return cloud.acquireGoogleWriter(
            claim.uid,
            auth.idToken(),
            claim.service,
            claim.deviceId,
            now,
            now + LEASE_MS,
        )
    }

    @Suppress("TooGenericExceptionCaught")
    suspend fun <T> whileOwned(claim: Claim.Distributed, logger: Logger, block: suspend () -> T): T =
        coroutineScope {
            val work = async { block() }
            var renewedAt = clock.now().toEpochMilliseconds()
            val renewal =
                launch {
                    while (isActive) {
                        delay(LEASE_RENEWAL_MS)
                        try {
                            if (!renew(claim)) {
                                work.cancel(WriterLeaseLost())
                                return@launch
                            }
                            renewedAt = clock.now().toEpochMilliseconds()
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            logger.warn(TAG, "Google writer lease renewal failed: ${error.message}")
                            // Past this point another device may already hold the lease: stop writing, retry later.
                            if (clock.now().toEpochMilliseconds() - renewedAt >= LEASE_SAFE_MS) {
                                work.cancel(WriterLeaseLost())
                                return@launch
                            }
                        }
                    }
                }
            try {
                work.await()
            } catch (error: WriterLeaseLost) {
                throw WriterLeaseLostFailure(error)
            } finally {
                renewal.cancelAndJoin()
            }
        }

    @Suppress("TooGenericExceptionCaught")
    suspend fun finish(claim: Claim?, releaseClaim: Boolean, logger: Logger) {
        withContext(NonCancellable) {
            if (releaseClaim) {
                try {
                    release(claim)
                } catch (error: Exception) {
                    logger.warn(TAG, "Google writer lease release failed: ${error.message}")
                }
            }
        }
    }

    companion object {
        private const val LEASE_MS = 2 * 60 * 1000L
        private const val LEASE_RENEWAL_MS = 30_000L
        private const val LEASE_SAFE_MS = LEASE_MS - LEASE_RENEWAL_MS
        private const val TAG = "GoogleWriter"
        const val CALENDAR = "calendar"
        const val TASKS = "tasks"
    }
}

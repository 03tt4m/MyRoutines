package it.matteopinna.myroutines.sync.remote

import it.matteopinna.myroutines.core.logging.Logger
import kotlinx.coroutines.CancellationException

/**
 * Runs a Google pass under its writer lease (ADR 0059). With the lease shared through the cloud, the cloud comes
 * first: the rows the previous writer published (its links to Google) are read before writing, so this device
 * does not act on old links (E-A2-1, E-A2-3). The resulting links are published before the lease is released,
 * also when the Google pass stops half way, so the next writer does not send the same items again (E-A3-1).
 */
internal class GoogleWriterExecution(
    private val gate: GoogleWriterGate?,
    private val logger: Logger,
    private val syncCloud: suspend () -> Unit,
) {
    @Suppress("TooGenericExceptionCaught")
    suspend fun <T> run(
        claim: GoogleWriterGate.Claim,
        onPublishFailure: () -> Unit,
        operation: suspend (distributedWriter: Boolean) -> T,
    ): T {
        if (claim !is GoogleWriterGate.Claim.Distributed) return operation(false)
        return requireNotNull(gate).whileOwned(claim, logger) {
            syncCloud()
            val result =
                try {
                    operation(true)
                } catch (error: Exception) {
                    afterFailure(error, onPublishFailure)
                    throw error
                }
            publish(onPublishFailure)
            result
        }
    }

    /** The Google error is the one to report: a publish that fails after it only keeps the lease. */
    @Suppress("TooGenericExceptionCaught")
    private suspend fun afterFailure(error: Exception, onPublishFailure: () -> Unit) {
        // Cancelled, nothing can be published now: the lease is left to expire instead of being released.
        if (error is CancellationException) return onPublishFailure()
        try {
            publish(onPublishFailure)
        } catch (publishError: Exception) {
            if (publishError is CancellationException) throw publishError
            logger.warn(TAG, "Publish after a failed pass failed: ${publishError.message}")
        }
    }

    /** A publish that fails keeps the lease until it expires: released, another writer could repeat the work. */
    @Suppress("TooGenericExceptionCaught")
    private suspend fun publish(onPublishFailure: () -> Unit) {
        try {
            syncCloud()
        } catch (error: Throwable) {
            onPublishFailure()
            throw error
        }
    }

    private companion object {
        const val TAG = "GoogleWriter"
    }
}

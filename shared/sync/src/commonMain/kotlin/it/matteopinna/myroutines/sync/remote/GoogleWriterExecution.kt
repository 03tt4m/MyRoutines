package it.matteopinna.myroutines.sync.remote

import it.matteopinna.myroutines.core.logging.Logger
import kotlinx.coroutines.CancellationException

/** Runs a Google pass under its writer lease and publishes the resulting links before releasing the lease. */
internal class GoogleWriterExecution(
    private val gate: GoogleWriterGate?,
    private val logger: Logger,
    private val publishAfterGoogle: suspend () -> Unit,
) {
    @Suppress("TooGenericExceptionCaught")
    suspend fun <T> run(
        claim: GoogleWriterGate.Claim,
        onPublishFailure: () -> Unit,
        operation: suspend (distributedWriter: Boolean) -> T,
    ): T {
        suspend fun runAndPublish(): T {
            val distributed = claim is GoogleWriterGate.Claim.Distributed
            val result = operation(distributed)
            if (!distributed) return result
            try {
                publishAfterGoogle()
            } catch (error: CancellationException) {
                onPublishFailure()
                throw error
            } catch (error: Exception) {
                onPublishFailure()
                throw error
            }
            return result
        }
        return if (claim is GoogleWriterGate.Claim.Distributed) {
            requireNotNull(gate).whileOwned(claim, logger) { runAndPublish() }
        } else {
            runAndPublish()
        }
    }
}

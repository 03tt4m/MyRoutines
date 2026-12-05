package it.matteopinna.myroutines.database

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext

/** Runs [block] in one transaction off the main thread; storage failures become typed errors. */
suspend fun <T> MyRoutinesDatabase.write(dispatchers: AppDispatchers, block: () -> T): Outcome<T> =
    withContext(dispatchers.io) {
        try {
            Outcome.Success(transactionWithResult { block() })
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (
            @Suppress("TooGenericExceptionCaught") error: Exception,
        ) {
            Outcome.Failure(AppError.Storage(error.message ?: "Database write failed", error))
        }
    }

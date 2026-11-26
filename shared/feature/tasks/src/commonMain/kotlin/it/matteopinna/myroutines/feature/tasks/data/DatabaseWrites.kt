package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext

/** Runs [block] in one transaction off the main thread; storage failures become typed errors. */
internal suspend fun <T> MyRoutinesDatabase.write(dispatchers: AppDispatchers, block: () -> T): Outcome<T> =
    withContext(dispatchers.io) {
        try {
            Outcome.Success(transactionWithResult { block() })
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Outcome.Failure(AppError.Storage(error.message ?: "Database write failed", error))
        }
    }

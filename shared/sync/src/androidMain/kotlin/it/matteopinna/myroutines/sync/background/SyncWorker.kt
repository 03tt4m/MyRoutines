package it.matteopinna.myroutines.sync.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.engine.SyncProblem
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/** One sync pass while the app is closed. Network and server errors ask WorkManager for a later retry. */
class SyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {
    override suspend fun doWork(): Result =
        when (get<SyncCoordinator>().syncOnce()) {
            SyncProblem.OFFLINE, SyncProblem.SERVER -> {
                Result.retry()
            }

            // Quota and sign-out wait for the user or the daily reset; a local error would repeat itself.
            null, SyncProblem.QUOTA, SyncProblem.SIGNED_OUT, SyncProblem.LOCAL, SyncProblem.CLOUD_RESET -> {
                Result
                    .success()
            }
        }
}

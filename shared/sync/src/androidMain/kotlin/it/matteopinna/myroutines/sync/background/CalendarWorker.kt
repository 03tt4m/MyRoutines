package it.matteopinna.myroutines.sync.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.engine.SyncProblem
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/** One Google Calendar pass while the app is closed (step 22i). Network and Google errors retry later. */
class CalendarWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {
    override suspend fun doWork(): Result =
        when (get<CalendarCoordinator>().syncOnce()) {
            SyncProblem.OFFLINE, SyncProblem.SERVER -> {
                Result.retry()
            }

            // Consent to give again waits for the user; quota and local errors would repeat themselves.
            null, SyncProblem.QUOTA, SyncProblem.SIGNED_OUT, SyncProblem.LOCAL, SyncProblem.CLOUD_RESET -> {
                Result
                    .success()
            }
        }
}

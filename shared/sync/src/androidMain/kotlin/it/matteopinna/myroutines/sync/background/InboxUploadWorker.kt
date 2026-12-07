package it.matteopinna.myroutines.sync.background

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import it.matteopinna.myroutines.sync.drive.InboxUploads
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import java.util.concurrent.TimeUnit

private const val WORK = "inbox-uploads"
private const val BACKOFF_MINUTES = 10L

/** Sends the files shared to the Inbox when there is network, also with the app closed (ADR 0029). */
class InboxUploadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {
    override suspend fun doWork(): Result =
        if (get<InboxUploads>().uploadPending()) Result.success() else Result.retry()

    companion object {
        fun schedule(context: Context) {
            val request =
                OneTimeWorkRequestBuilder<InboxUploadWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
                    .build()
            // Appended: a file shared while a run is going must still get its own turn.
            WorkManager.getInstance(context).enqueueUniqueWork(WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }
    }
}

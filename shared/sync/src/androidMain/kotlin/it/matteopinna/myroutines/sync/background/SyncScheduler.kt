package it.matteopinna.myroutines.sync.background

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.sync.SyncRows
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.presentation.SyncKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Keeps the cloud aligned while the app is closed (ADR 0007), through WorkManager, which survives process
 * death and reboots. Nothing is scheduled without an account. Runs only with network and no low battery.
 *
 * - Periodic: every [PERIOD_MINUTES] minutes, to receive what other devices changed. About 50 minimal
 *   reads a day, against the 50,000 of the free Firebase plan.
 * - On change: local changes waiting in the queue (for example from widgets with the app closed) schedule
 *   one pass as soon as the network is there, and the request is dropped if the app sends them first.
 *
 * With the device preference "sync.wifi_only" the jobs wait for an unmetered network (Wi-Fi); the choice
 * is re-applied and the jobs rescheduled whenever it changes.
 */
class SyncScheduler(
    context: Context,
    private val coordinator: SyncCoordinator,
    private val rows: SyncRows,
    private val settings: KeyValueStore,
) {
    private val work = WorkManager.getInstance(context)
    private var constraints = buildConstraints(wifiOnly = false)

    fun follow(scope: CoroutineScope) {
        val signedIn = coordinator.status.map { it.account != null }.distinctUntilChanged()
        scope.launch {
            signedIn.collect { if (it) schedulePeriodic() else cancelAll() }
        }
        scope.launch {
            combine(signedIn, rows.observePendingCount().map { it > 0 }) { account, pending -> account && pending }
                .distinctUntilChanged()
                .collect { if (it) scheduleNow() else work.cancelUniqueWork(NOW) }
        }
        // The "Wi-Fi only" preference is device-local: re-apply it and reschedule the background jobs.
        scope.launch {
            settings
                .observe(SyncKeys.WIFI_ONLY)
                .map { it == "true" }
                .distinctUntilChanged()
                .collect { wifiOnly ->
                    constraints = buildConstraints(wifiOnly)
                    if (coordinator.status.value.account != null) {
                        schedulePeriodic()
                        scheduleNow(networkChanged = true)
                    }
                }
        }
    }

    private fun schedulePeriodic() {
        val request =
            PeriodicWorkRequestBuilder<SyncWorker>(PERIOD_MINUTES, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
                .build()
        work.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private fun scheduleNow(networkChanged: Boolean = false) {
        val request =
            OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .setInitialDelay(NOW_DELAY_SECONDS, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
                .build()
        val policy =
            when (pendingJob(networkChanged)) {
                PendingJob.KEEP -> ExistingWorkPolicy.KEEP
                PendingJob.REPLACE -> ExistingWorkPolicy.REPLACE
            }
        work.enqueueUniqueWork(NOW, policy, request)
    }

    private fun cancelAll() {
        work.cancelUniqueWork(PERIODIC)
        work.cancelUniqueWork(NOW)
    }

    private companion object {
        const val PERIODIC = "sync-periodic"
        const val NOW = "sync-now"
        const val PERIOD_MINUTES = 30L
        const val BACKOFF_MINUTES = 10L
        const val NOW_DELAY_SECONDS = 20L

        fun buildConstraints(wifiOnly: Boolean): Constraints =
            Constraints
                .Builder()
                .setRequiredNetworkType(
                    when (backgroundNetwork(wifiOnly)) {
                        BackgroundNetwork.UNMETERED -> NetworkType.UNMETERED
                        BackgroundNetwork.ANY -> NetworkType.CONNECTED
                    },
                ).setRequiresBatteryNotLow(true)
                .build()
    }
}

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
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.presentation.SyncKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Keeps Google Calendar fresh while the app is closed (step 22i, ADR 0008), through WorkManager like the
 * cloud sync. Only with Calendar connected on this device, with network and no low battery.
 *
 * - Periodic: every [PERIOD_MINUTES] minutes, so Oggi, Planner and the widgets show what changed on Google.
 *   An incremental pass costs a few calls per selected calendar, far below the free Calendar API quota.
 * - On change: changes to Google events not yet sent (for example when the app is closed right after an edit)
 *   schedule one pass as soon as the network is there, dropped if the app sends them first.
 *
 * With the device preference "sync.wifi_only" the jobs wait for an unmetered network (Wi-Fi); the choice
 * is re-applied and the jobs rescheduled whenever it changes.
 */
class CalendarScheduler(
    context: Context,
    private val coordinator: CalendarCoordinator,
    private val database: MyRoutinesDatabase,
    private val settings: KeyValueStore,
) {
    private val work = WorkManager.getInstance(context)
    private var constraints = buildConstraints(wifiOnly = false)

    fun follow(scope: CoroutineScope) {
        val connected = coordinator.status.map { it.email != null }.distinctUntilChanged()
        scope.launch {
            connected.collect { if (it) schedulePeriodic() else cancelAll() }
        }
        val pending =
            database.googleCalendarQueries
                .countPending()
                .asFlow()
                .mapToOne(Dispatchers.Default)
                .map { it > 0 }
        scope.launch {
            combine(connected, pending) { account, waiting -> account && waiting }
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
                    if (coordinator.status.value.email != null) {
                        schedulePeriodic()
                        scheduleNow(networkChanged = true)
                    }
                }
        }
    }

    private fun schedulePeriodic() {
        val request =
            PeriodicWorkRequestBuilder<CalendarWorker>(PERIOD_MINUTES, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
                .build()
        work.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private fun scheduleNow(networkChanged: Boolean = false) {
        val request =
            OneTimeWorkRequestBuilder<CalendarWorker>()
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
        const val PERIODIC = "calendar-periodic"
        const val NOW = "calendar-now"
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

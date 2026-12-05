package it.matteopinna.myroutines.sync.background

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.sync.presentation.SyncKeys
import it.matteopinna.myroutines.sync.tasks.TasksCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private const val WORK = "tasks-periodic"
private const val PERIOD_MINUTES = 30L
private const val BACKOFF_MINUTES = 10L

/**
 * Keeps Google Tasks aligned while the app is closed (ADR 0016): one periodic job, only with Google Tasks
 * connected on this device, with network and no low battery, on Wi-Fi only when the user asks. While the app
 * runs, changes are sent by the coordinator itself.
 */
class TasksScheduler(
    context: Context,
    private val coordinator: TasksCoordinator,
    private val settings: KeyValueStore,
) {
    private val work = WorkManager.getInstance(context)

    fun follow(scope: CoroutineScope) {
        val connected = coordinator.status.map { it.connected }.distinctUntilChanged()
        val wifiOnly = settings.observe(SyncKeys.WIFI_ONLY).map { it == "true" }.distinctUntilChanged()
        scope.launch {
            combine(connected, wifiOnly) { on, wifi -> on to wifi }
                .collect { (on, wifi) -> if (on) schedule(wifi) else work.cancelUniqueWork(WORK) }
        }
    }

    private fun schedule(wifiOnly: Boolean) {
        val network =
            when (backgroundNetwork(wifiOnly)) {
                BackgroundNetwork.UNMETERED -> NetworkType.UNMETERED
                BackgroundNetwork.ANY -> NetworkType.CONNECTED
            }
        val request =
            PeriodicWorkRequestBuilder<TasksWorker>(PERIOD_MINUTES, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints
                        .Builder()
                        .setRequiredNetworkType(network)
                        .setRequiresBatteryNotLow(true)
                        .build(),
                ).setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
                .build()
        // UPDATE replaces the constraints of the job already queued.
        work.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

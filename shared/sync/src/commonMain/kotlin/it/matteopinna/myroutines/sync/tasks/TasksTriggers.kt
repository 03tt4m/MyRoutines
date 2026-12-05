package it.matteopinna.myroutines.sync.tasks

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private const val CHANGE_DEBOUNCE_MS = 3_000L
private const val PERIOD_MS = 10 * 60 * 1000L

/** What asks for a Google Tasks pass on its own: changes to tasks and choices, a new syncing device, time. */
@OptIn(FlowPreview::class)
internal fun CoroutineScope.launchTasksTriggers(
    database: MyRoutinesDatabase,
    settings: TasksSettings,
    request: () -> Unit,
) {
    launch {
        database.googleTasksQueries
            .lastChange()
            .asFlow()
            .mapToOne(Dispatchers.Default)
            .distinctUntilChanged()
            .drop(1)
            .debounce(CHANGE_DEBOUNCE_MS)
            .collect { request() }
    }
    launch { settings.deviceChanges.drop(1).collect { request() } }
    launch {
        while (true) {
            request()
            delay(PERIOD_MS)
        }
    }
}

package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.sync.auth.SessionTokens
import it.matteopinna.myroutines.sync.remote.RealtimeSyncSignal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private const val CHANGE_DEBOUNCE_MS = 1_000L
private const val PERIOD_MS = 10 * 60 * 1000L

/** What asks for a Google Calendar pass on its own: another device, local changes and the passing of time. */
@OptIn(FlowPreview::class)
internal fun CoroutineScope.launchCalendarTriggers(
    database: MyRoutinesDatabase,
    auth: SessionTokens,
    realtime: RealtimeSyncSignal,
    deviceId: () -> String,
    request: () -> Unit,
) {
    // When another device changes the calendar, this one catches up at once.
    launch {
        auth.account.collectLatest { account ->
            if (account != null && realtime.enabled) {
                realtime.observe(account.uid).collect { sender -> if (sender != deviceId()) request() }
            }
        }
    }
    launch {
        database.googleCalendarQueries
            .countPending()
            .asFlow()
            .mapToOne(Dispatchers.Default)
            .filter { it > 0 }
            .debounce(CHANGE_DEBOUNCE_MS)
            .collect { request() }
    }
    // Copies of internal events and scheduled routines: the copier decides whether there is anything to do.
    launch {
        database.googleCopyQueries
            .lastCopyableChange()
            .asFlow()
            .mapToOne(Dispatchers.Default)
            .drop(1)
            .debounce(CHANGE_DEBOUNCE_MS)
            .collect { request() }
    }
    launch {
        while (true) {
            request()
            delay(PERIOD_MS)
        }
    }
}

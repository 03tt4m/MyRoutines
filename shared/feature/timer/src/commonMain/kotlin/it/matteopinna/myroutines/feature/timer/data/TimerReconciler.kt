package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.sync.SyncReconciler

/**
 * After a download, rebuilds every timer session it touched from its commands (ADR 0009): a session row,
 * a command or a ledger entry from another device may each arrive before or without the others.
 */
internal class TimerReconciler(
    private val database: MyRoutinesDatabase,
    private val timer: SqlTimerRepository,
) : SyncReconciler {
    override fun afterApply(changed: Map<String, Set<String>>) {
        val sessions = mutableSetOf<String>()
        changed[TimerPayloads.TIMER_SESSION]?.let { sessions += it }
        changed[TimerPayloads.TIMER_EVENT]?.forEach { id ->
            database.timerEventQueries
                .selectById(id)
                .executeAsOneOrNull()
                ?.let { sessions += it.session_id }
        }
        changed[ACTIVITY_ENTRY]?.forEach { id ->
            database.activityEntryQueries
                .selectById(id)
                .executeAsOneOrNull()
                ?.session_id
                ?.let { sessions += it }
        }
        sessions.forEach(timer::reconcile)
    }

    private companion object {
        const val ACTIVITY_ENTRY = "activity_entry"
    }
}

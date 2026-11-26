package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivitySource

/** Ledger entries from timers and manual input. Call it inside a transaction. */
internal class LedgerWriter(
    private val ledger: ActivityLedger,
) {
    fun insert(draft: ActivityDraft, source: ActivitySource, sessionId: String?, interruptions: Int = 0): String =
        ledger.insert(
            LedgerEntry(
                source = source.name,
                title = draft.title,
                startedAt = draft.startedAt,
                endedAt = draft.endedAt,
                duration = draft.duration,
                pause = draft.pause,
                outcome = draft.outcome.name,
                notes = draft.notes,
                taskId = draft.taskId,
                sessionId = sessionId,
                interruptions = interruptions,
            ),
        )

    fun recordActivity(id: String) = ledger.record(id)
}

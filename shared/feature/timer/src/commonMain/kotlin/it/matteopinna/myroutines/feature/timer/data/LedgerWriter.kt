package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.database.ledger.LedgerEntry
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.ActivitySource
import kotlin.time.Duration
import kotlin.time.Instant

/** Ledger entries from timers and manual input. Call it inside a transaction. */
internal class LedgerWriter(
    private val ledger: ActivityLedger,
) {
    /** [id], [deviceId] and [createdAt] fix the row for timer sessions, so two devices write the same one (ADR 0009). */
    fun insert(
        draft: ActivityDraft,
        source: ActivitySource,
        sessionId: String?,
        interruptions: Int = 0,
        id: String? = null,
        deviceId: String? = null,
        createdAt: Instant? = null,
    ): String {
        val entryId =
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
                    details = draft.details,
                    id = id,
                    deviceId = deviceId,
                    createdAt = createdAt,
                ),
            )
        if (draft.attributions.isNotEmpty()) ledger.setAttributions(entryId, draft.attributions)
        return entryId
    }

    /** The optional details and what the entry counts for, when the user corrects it. */
    fun rewriteExtras(id: String, draft: ActivityDraft) {
        ledger.writeDetails(id, draft.details)
        ledger.setAttributions(id, draft.attributions)
    }

    fun refresh(id: String, endedAt: Instant, duration: Duration, pause: Duration, outcome: ActivityOutcome): Boolean =
        ledger.refresh(id, endedAt, duration, pause, outcome.name)

    fun recordActivity(id: String) = ledger.record(id)
}

package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.Activity_entry
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft

/** Keeps the original values of a corrected entry (spec §5). Call it inside the correction's transaction. */
internal class CorrectionHistory(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
) {
    private val corrections = database.activityCorrectionQueries

    fun record(current: Activity_entry, draft: ActivityDraft, reason: String?, now: Long) {
        val correctionId = ids.newId()
        corrections.insert(
            id = correctionId,
            activity_id = current.id,
            old_started_at = current.started_at,
            old_ended_at = current.ended_at,
            old_duration_ms = current.duration_ms,
            old_outcome = current.outcome,
            new_started_at = draft.startedAt.toEpochMilliseconds(),
            new_ended_at = draft.endedAt.toEpochMilliseconds(),
            new_duration_ms = draft.duration.inWholeMilliseconds,
            new_outcome = draft.outcome.name,
            reason = reason?.trim()?.ifBlank { null },
            corrected_at = now,
            device_id = outbox.deviceId(),
        )
        val row = corrections.selectForActivity(current.id).executeAsList().first { it.id == correctionId }
        outbox.record(
            TimerPayloads.ACTIVITY_CORRECTION,
            row.id,
            1,
            SyncOperation.UPSERT,
            TimerPayloads.correction(row),
            TimerPayloads.VERSION,
        )
    }
}

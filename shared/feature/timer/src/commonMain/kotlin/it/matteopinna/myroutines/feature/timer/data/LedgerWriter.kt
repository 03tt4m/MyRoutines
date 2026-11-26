package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivitySource
import kotlin.time.Clock

/** Inserts ledger entries. Shared by timers and manual entries; call it inside a transaction. */
internal class LedgerWriter(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    fun insert(draft: ActivityDraft, source: ActivitySource, sessionId: String?, interruptions: Int = 0): String {
        val id = ids.newId()
        val now = clock.now().toEpochMilliseconds()
        val queries = database.activityEntryQueries
        queries.insert(
            id = id,
            source = source.name,
            title = draft.title.trim(),
            task_id = draft.taskId,
            session_id = sessionId,
            started_at = draft.startedAt.toEpochMilliseconds(),
            ended_at = draft.endedAt.toEpochMilliseconds(),
            duration_ms = draft.duration.inWholeMilliseconds,
            pause_ms = draft.pause.inWholeMilliseconds,
            outcome = draft.outcome.name,
            notes = draft.notes,
            device_id = outbox.deviceId(),
            created_at = now,
            updated_at = now,
            interruptions = interruptions.toLong(),
        )
        recordActivity(id)
        return id
    }

    fun recordActivity(id: String) {
        val row = database.activityEntryQueries.selectById(id).executeAsOne()
        outbox.record(
            TimerPayloads.ACTIVITY,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            TimerPayloads.activity(row),
            TimerPayloads.VERSION,
        )
    }
}

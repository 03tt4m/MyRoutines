package it.matteopinna.myroutines.database.ledger

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.ledger.Attribution
import it.matteopinna.myroutines.core.ledger.EntryDetails
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** A new Activity Ledger row. [source] and [outcome] are the names stored in `activity_entry`. */
data class LedgerEntry(
    val source: String,
    val title: String,
    val startedAt: Instant,
    val endedAt: Instant,
    val duration: Duration,
    val pause: Duration,
    val outcome: String,
    val notes: String = "",
    val taskId: String? = null,
    val sessionId: String? = null,
    val routineId: String? = null,
    val interruptions: Int = 0,
    /** Logged for a goal directly, as from a goal block (step 9d). */
    val goalId: String? = null,
    val details: EntryDetails = EntryDetails(),
    /**
     * A fixed id, device and creation time, for entries two devices may write for the same thing
     * (a timer session, ADR 0009): the same values on both sides make sync see one row, not a conflict.
     */
    val id: String? = null,
    val deviceId: String? = null,
    val createdAt: Instant? = null,
)

/**
 * Writes the Activity Ledger (spec §5) for every area that produces actual activity: timers, manual
 * entries, routines. Call it inside the transaction of the change that caused the entry.
 */
class ActivityLedger(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    /** Writes a new entry. With a fixed [LedgerEntry.id] already present, nothing changes and that id is returned. */
    fun insert(entry: LedgerEntry): String {
        val id = entry.id ?: ids.newId()
        if (entry.id != null && database.activityEntryQueries.selectById(id).executeAsOneOrNull() != null) return id
        val now = (entry.createdAt ?: clock.now()).toEpochMilliseconds()
        database.activityEntryQueries.insert(
            id = id,
            source = entry.source,
            title = entry.title.trim(),
            task_id = entry.taskId,
            session_id = entry.sessionId,
            started_at = entry.startedAt.toEpochMilliseconds(),
            ended_at = entry.endedAt.toEpochMilliseconds(),
            duration_ms = entry.duration.inWholeMilliseconds,
            pause_ms = entry.pause.inWholeMilliseconds,
            outcome = entry.outcome,
            notes = entry.notes,
            device_id = entry.deviceId ?: outbox.deviceId(),
            created_at = now,
            updated_at = now,
            interruptions = entry.interruptions.toLong(),
            routine_id = entry.routineId,
            goal_id = entry.goalId,
        )
        writeDetails(id, entry.details)
        record(id)
        return id
    }

    /** Sets the optional details of an entry; call [record] after it, in the same transaction. */
    fun writeDetails(id: String, details: EntryDetails) {
        database.activityEntryQueries.setDetails(
            quantity = details.quantity,
            quantityUnit = details.quantityUnit?.trim()?.ifEmpty { null },
            quality = details.quality?.toLong(),
            energy = details.energy?.toLong(),
            id = id,
        )
    }

    /**
     * Replaces what an entry counts for (ADR 0020); rows no longer there are removed. Call it inside the
     * transaction of the change.
     */
    fun setAttributions(activityId: String, list: List<Attribution>) {
        val queries = database.activityAttributionQueries
        val now = clock.now().toEpochMilliseconds()
        val wanted = list.associateBy { it.rowId(activityId) }
        val stale = queries.selectForActivity(activityId).executeAsList().filter { it.id !in wanted }
        stale.forEach {
            queries.update(it.weight, now, now, it.id)
            recordAttribution(it.id)
        }
        wanted.forEach { (id, attribution) ->
            val row = queries.selectById(id).executeAsOneOrNull()
            val weight = attribution.weight.toLong()
            if (row == null) {
                queries.insert(id, activityId, attribution.type.name, attribution.targetId, weight, now, now)
            } else if (row.deleted_at != null || row.weight != weight) {
                queries.update(weight, now, null, id)
            } else {
                return@forEach
            }
            recordAttribution(id)
        }
    }

    private fun recordAttribution(id: String) {
        val row = database.activityAttributionQueries.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(ATTRIBUTION, row.id, row.version, operation, "", 1L)
    }

    /**
     * Rewrites end, duration, pause and outcome of an entry from its source, as when the end of a timer
     * session changes after sync (ADR 0009). An entry the user corrected stays as it is. Returns whether it changed.
     */
    fun refresh(id: String, endedAt: Instant, duration: Duration, pause: Duration, outcome: String): Boolean {
        val row = database.activityEntryQueries.selectById(id).executeAsOneOrNull() ?: return false
        if (database.activityCorrectionQueries
                .selectForActivity(id)
                .executeAsList()
                .isNotEmpty()
        ) {
            return false
        }
        val same =
            row.ended_at == endedAt.toEpochMilliseconds() && row.duration_ms == duration.inWholeMilliseconds &&
                row.pause_ms == pause.inWholeMilliseconds && row.outcome == outcome
        if (same) return false
        database.activityEntryQueries.update(
            title = row.title,
            taskId = row.task_id,
            startedAt = row.started_at,
            endedAt = endedAt.toEpochMilliseconds(),
            durationMs = duration.inWholeMilliseconds,
            pauseMs = pause.inWholeMilliseconds,
            outcome = outcome,
            notes = row.notes,
            // One past the row it fixes, not the clock: devices fixing the same row write the same values.
            updatedAt = row.updated_at + 1,
            id = id,
        )
        record(id)
        return true
    }

    /** Queues the current state of an entry for sync, after any change to it. */
    fun record(id: String) {
        val row = database.activityEntryQueries.selectById(id).executeAsOne()
        outbox.record(ENTITY, row.id, row.version, SyncOperation.UPSERT, activityPayload(row), PAYLOAD_VERSION)
    }

    companion object {
        const val ENTITY = "activity_entry"
        const val ATTRIBUTION = "activity_attribution"

        /** 3 adds routineId, 4 goalId, 5 quantity, unit, quality and energy (ADR 0020). */
        const val PAYLOAD_VERSION = 5L
    }
}

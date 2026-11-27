package it.matteopinna.myroutines.database.ledger

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.Activity_entry
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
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
    fun insert(entry: LedgerEntry): String {
        val id = ids.newId()
        val now = clock.now().toEpochMilliseconds()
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
            device_id = outbox.deviceId(),
            created_at = now,
            updated_at = now,
            interruptions = entry.interruptions.toLong(),
            routine_id = entry.routineId,
            goal_id = entry.goalId,
        )
        record(id)
        return id
    }

    /** Queues the current state of an entry for sync, after any change to it. */
    fun record(id: String) {
        val row = database.activityEntryQueries.selectById(id).executeAsOne()
        outbox.record(ENTITY, row.id, row.version, SyncOperation.UPSERT, payload(row), PAYLOAD_VERSION)
    }

    private fun payload(row: Activity_entry): String =
        json.encodeToString(
            ActivityPayload(
                id = row.id,
                source = row.source,
                title = row.title,
                taskId = row.task_id,
                sessionId = row.session_id,
                startedAt = row.started_at,
                endedAt = row.ended_at,
                durationMs = row.duration_ms,
                pauseMs = row.pause_ms,
                outcome = row.outcome,
                notes = row.notes,
                deviceId = row.device_id,
                createdAt = row.created_at,
                updatedAt = row.updated_at,
                deletedAt = row.deleted_at,
                version = row.version,
                interruptions = row.interruptions,
                routineId = row.routine_id,
                goalId = row.goal_id,
            ),
        )

    companion object {
        const val ENTITY = "activity_entry"

        /** 3 adds routineId, 4 goalId. */
        const val PAYLOAD_VERSION = 4L

        private val json = Json { encodeDefaults = true }
    }
}

@Serializable
private data class ActivityPayload(
    val id: String,
    val source: String,
    val title: String,
    val taskId: String?,
    val sessionId: String?,
    val startedAt: Long,
    val endedAt: Long,
    val durationMs: Long,
    val pauseMs: Long,
    val outcome: String,
    val notes: String,
    val deviceId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
    val interruptions: Long,
    val routineId: String?,
    val goalId: String?,
)

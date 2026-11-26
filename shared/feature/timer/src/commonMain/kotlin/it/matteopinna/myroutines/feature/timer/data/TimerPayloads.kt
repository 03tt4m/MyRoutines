package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.database.Activity_correction
import it.matteopinna.myroutines.database.Activity_entry
import it.matteopinna.myroutines.database.Timer_event
import it.matteopinna.myroutines.database.Timer_session
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Versioned sync DTOs (spec §15). Timer entities go first in the queue: they are the realtime ones. */
internal object TimerPayloads {
    const val TIMER_SESSION = "timer_session"
    const val TIMER_EVENT = "timer_event"
    const val ACTIVITY = "activity_entry"
    const val ACTIVITY_CORRECTION = "activity_correction"
    const val VERSION = 1L
    const val REALTIME_PRIORITY = 10L

    private val json = Json { encodeDefaults = true }

    fun session(row: Timer_session): String =
        json.encodeToString(
            TimerSessionPayload(
                id = row.id,
                kind = row.kind,
                title = row.title,
                taskId = row.task_id,
                targetMs = row.target_ms,
                seriesId = row.series_id,
                cycle = row.cycle,
                state = row.state,
                startedAt = row.started_at,
                endedAt = row.ended_at,
                outcome = row.outcome,
                activityId = row.activity_id,
                deviceId = row.device_id,
                createdAt = row.created_at,
                updatedAt = row.updated_at,
                deletedAt = row.deleted_at,
                version = row.version,
            ),
        )

    fun event(row: Timer_event): String =
        json.encodeToString(TimerEventPayload(row.id, row.session_id, row.kind, row.at, row.device_id))

    fun activity(row: Activity_entry): String =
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
            ),
        )

    fun correction(row: Activity_correction): String =
        json.encodeToString(
            ActivityCorrectionPayload(
                id = row.id,
                activityId = row.activity_id,
                oldStartedAt = row.old_started_at,
                oldEndedAt = row.old_ended_at,
                oldDurationMs = row.old_duration_ms,
                oldOutcome = row.old_outcome,
                newStartedAt = row.new_started_at,
                newEndedAt = row.new_ended_at,
                newDurationMs = row.new_duration_ms,
                newOutcome = row.new_outcome,
                reason = row.reason,
                correctedAt = row.corrected_at,
                deviceId = row.device_id,
            ),
        )
}

@Serializable
internal data class TimerSessionPayload(
    val id: String,
    val kind: String,
    val title: String,
    val taskId: String?,
    val targetMs: Long?,
    val seriesId: String?,
    val cycle: Long?,
    val state: String,
    val startedAt: Long,
    val endedAt: Long?,
    val outcome: String?,
    val activityId: String?,
    val deviceId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class TimerEventPayload(
    val id: String,
    val sessionId: String,
    val kind: String,
    val at: Long,
    val deviceId: String,
)

@Serializable
internal data class ActivityPayload(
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
)

@Serializable
internal data class ActivityCorrectionPayload(
    val id: String,
    val activityId: String,
    val oldStartedAt: Long,
    val oldEndedAt: Long,
    val oldDurationMs: Long,
    val oldOutcome: String,
    val newStartedAt: Long,
    val newEndedAt: Long,
    val newDurationMs: Long,
    val newOutcome: String,
    val reason: String?,
    val correctedAt: Long,
    val deviceId: String,
)

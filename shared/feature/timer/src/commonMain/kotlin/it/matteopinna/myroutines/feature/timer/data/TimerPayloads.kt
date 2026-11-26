package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.database.Activity_correction
import it.matteopinna.myroutines.database.Activity_entry
import it.matteopinna.myroutines.database.Timer_event
import it.matteopinna.myroutines.database.Timer_interruption
import it.matteopinna.myroutines.database.Timer_preset
import it.matteopinna.myroutines.database.Timer_session
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Versioned sync DTOs (spec §15). Timer entities go first in the queue: they are the realtime ones. */
internal object TimerPayloads {
    const val TIMER_SESSION = "timer_session"
    const val TIMER_EVENT = "timer_event"
    const val ACTIVITY = "activity_entry"
    const val ACTIVITY_CORRECTION = "activity_correction"
    const val TIMER_PRESET = "timer_preset"
    const val TIMER_INTERRUPTION = "timer_interruption"

    /** 2: sessions gained preset and automatic transitions, activities the interruption count. */
    const val VERSION = 2L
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
                presetId = row.preset_id,
                autoEnd = row.auto_end != 0L,
                autoNext = row.auto_next != 0L,
                notes = row.notes,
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
                interruptions = row.interruptions,
            ),
        )

    fun preset(row: Timer_preset): String =
        json.encodeToString(
            TimerPresetPayload(
                id = row.id,
                name = row.name,
                mode = row.mode,
                workMinutes = row.work_minutes,
                shortBreakMinutes = row.short_break_minutes,
                longBreakMinutes = row.long_break_minutes,
                cycles = row.cycles,
                autoStartBreak = row.auto_start_break != 0L,
                autoStartWork = row.auto_start_work != 0L,
                position = row.position,
                updatedAt = row.updated_at,
                deletedAt = row.deleted_at,
                version = row.version,
            ),
        )

    fun interruption(row: Timer_interruption): String =
        json.encodeToString(
            TimerInterruptionPayload(
                id = row.id,
                sessionId = row.session_id,
                category = row.category,
                reason = row.reason,
                startedAt = row.started_at,
                endedAt = row.ended_at,
                deviceId = row.device_id,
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
internal data class TimerPresetPayload(
    val id: String,
    val name: String,
    val mode: String,
    val workMinutes: Long,
    val shortBreakMinutes: Long,
    val longBreakMinutes: Long,
    val cycles: Long,
    val autoStartBreak: Boolean,
    val autoStartWork: Boolean,
    val position: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class TimerInterruptionPayload(
    val id: String,
    val sessionId: String,
    val category: String,
    val reason: String?,
    val startedAt: Long,
    val endedAt: Long?,
    val deviceId: String,
)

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
    val presetId: String? = null,
    val autoEnd: Boolean = false,
    val autoNext: Boolean = false,
    val notes: String = "",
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
    val interruptions: Long = 0,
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

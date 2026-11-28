package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.database.Routine_run
import it.matteopinna.myroutines.database.Routine_run_step
import it.matteopinna.myroutines.database.Routine_step
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import it.matteopinna.myroutines.database.Routine as RoutineRow

/** Versioned sync DTOs (spec §15) for routines. Call [record] inside the transaction of the change. */
internal class RoutinePayloads(
    private val outbox: SyncOutbox,
) {
    fun record(row: RoutineRow) =
        outbox.record(
            ROUTINE,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            json.encodeToString(
                RoutinePayload(
                    row.id,
                    row.title,
                    row.kind,
                    row.notes,
                    row.days,
                    row.preferred_minute,
                    row.default_variant,
                    row.position,
                    row.created_at,
                    row.updated_at,
                    row.deleted_at,
                    row.version,
                    row.repeat_unit,
                    row.repeat_interval,
                    row.anchor_day,
                    row.excluded_dates,
                    row.completion,
                    row.target_minutes,
                    row.weekly_target,
                    row.streak_grace,
                    row.trigger_mode,
                    row.trigger_conditions,
                ),
            ),
            VERSION,
        )

    fun record(row: Routine_step) =
        outbox.record(
            ROUTINE_STEP,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            json.encodeToString(
                RoutineStepPayload(
                    row.id,
                    row.routine_id,
                    row.title,
                    row.is_phase != 0L,
                    row.requirement,
                    row.minutes,
                    row.variants,
                    row.position,
                    row.updated_at,
                    row.deleted_at,
                    row.version,
                ),
            ),
            VERSION,
        )

    fun record(row: Routine_run) =
        outbox.record(
            ROUTINE_RUN,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            json.encodeToString(
                RoutineRunPayload(
                    row.id,
                    row.routine_id,
                    row.title,
                    row.variant,
                    row.source,
                    row.day,
                    row.state,
                    row.started_at,
                    row.ended_at,
                    row.paused_at,
                    row.pause_ms,
                    row.activity_id,
                    row.notes,
                    row.device_id,
                    row.updated_at,
                    row.deleted_at,
                    row.version,
                    row.template_version,
                ),
            ),
            VERSION,
        )

    fun record(row: Routine_run_step) =
        outbox.record(
            ROUTINE_RUN_STEP,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            json.encodeToString(
                RunStepPayload(
                    row.id,
                    row.run_id,
                    row.step_id,
                    row.title,
                    row.is_phase != 0L,
                    row.requirement,
                    row.minutes,
                    row.position,
                    row.state,
                    row.done_at,
                    row.updated_at,
                    row.version,
                    row.deleted_at,
                ),
            ),
            VERSION,
        )

    private companion object {
        const val ROUTINE = "routine"
        const val ROUTINE_STEP = "routine_step"
        const val ROUTINE_RUN = "routine_run"
        const val ROUTINE_RUN_STEP = "routine_run_step"

        // 2: step 4b fields (schedule, completion, streak rules, template version, removed run steps).
        // 3: routine trigger (mode + serialized conditions, ADR 0011).
        const val VERSION = 3L
        val json = Json { encodeDefaults = true }
    }
}

@Serializable
private data class RoutinePayload(
    val id: String,
    val title: String,
    val kind: String,
    val notes: String,
    val days: Long,
    val preferredMinute: Long?,
    val defaultVariant: String,
    val position: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
    val repeatUnit: String = "WEEK",
    val repeatInterval: Long = 1,
    val anchorDay: String? = null,
    val excludedDates: String = "",
    val completion: String = "STEPS",
    val targetMinutes: Long? = null,
    val weeklyTarget: Long? = null,
    val streakGrace: Long = 0,
    val triggerMode: String = "ALL",
    val triggerConditions: String = "",
)

@Serializable
private data class RoutineStepPayload(
    val id: String,
    val routineId: String,
    val title: String,
    val isPhase: Boolean,
    val requirement: String,
    val minutes: Long?,
    val variants: Long,
    val position: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
private data class RoutineRunPayload(
    val id: String,
    val routineId: String,
    val title: String,
    val variant: String,
    val source: String,
    val day: String,
    val state: String,
    val startedAt: Long,
    val endedAt: Long?,
    val pausedAt: Long?,
    val pauseMs: Long,
    val activityId: String?,
    val notes: String,
    val deviceId: String,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
    val templateVersion: Long? = null,
)

@Serializable
private data class RunStepPayload(
    val id: String,
    val runId: String,
    val stepId: String?,
    val title: String,
    val isPhase: Boolean,
    val requirement: String,
    val minutes: Long?,
    val position: Long,
    val state: String,
    val doneAt: Long?,
    val updatedAt: Long,
    val version: Long,
    val deletedAt: Long? = null,
)

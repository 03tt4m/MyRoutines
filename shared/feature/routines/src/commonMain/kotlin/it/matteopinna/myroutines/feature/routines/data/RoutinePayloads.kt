package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.database.Routine_run
import it.matteopinna.myroutines.database.Routine_run_step
import it.matteopinna.myroutines.database.Routine_step
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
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
                    row.source_id,
                    row.source_version,
                    row.link_mode,
                    row.target_quantity,
                    row.quantity_unit,
                    row.result_goal,
                    row.variant_names,
                    row.schedule_history,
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
                    row.source_step_id,
                    row.condition,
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
                    row.quantity,
                    row.result_reached,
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
        // 4: conditional steps and linked copies (ADR 0022).
        // 5: quantity and result criteria, custom variants (ADR 0036).
        // 6: rules before a change of frequency.
        const val VERSION = 6L
        val json = Json { encodeDefaults = true }
    }
}

package it.matteopinna.myroutines.database.ledger

import it.matteopinna.myroutines.database.Activity_entry
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val json = Json { encodeDefaults = true }

/** The versioned sync payload of a ledger row. */
internal fun activityPayload(row: Activity_entry): String =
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
            quantity = row.quantity,
            quantityUnit = row.quantity_unit,
            quality = row.quality,
            energy = row.energy,
        ),
    )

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
    val quantity: Double?,
    val quantityUnit: String?,
    val quality: Long?,
    val energy: Long?,
)

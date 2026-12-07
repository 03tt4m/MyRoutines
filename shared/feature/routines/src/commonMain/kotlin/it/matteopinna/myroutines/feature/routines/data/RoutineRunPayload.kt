package it.matteopinna.myroutines.feature.routines.data

import kotlinx.serialization.Serializable

@Serializable
internal data class RoutineRunPayload(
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
    val quantity: Long? = null,
    val resultReached: Long? = null,
)

@Serializable
internal data class RunStepPayload(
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

package it.matteopinna.myroutines.feature.routines.data

import kotlinx.serialization.Serializable

@Serializable
internal data class RoutinePayload(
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
    val sourceId: String? = null,
    val sourceVersion: Long? = null,
    val linkMode: String = "",
    val targetQuantity: Long? = null,
    val quantityUnit: String = "",
    val resultGoal: String = "",
    val variantNames: String = "",
    val scheduleHistory: String = "",
)

@Serializable
internal data class RoutineStepPayload(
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
    val sourceStepId: String? = null,
    val condition: String = "",
)

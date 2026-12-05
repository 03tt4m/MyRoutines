package it.matteopinna.myroutines.feature.goals.data

import kotlinx.serialization.Serializable

@Serializable
internal data class EntryPayload(
    val id: String,
    val goalId: String,
    val day: String,
    val amount: Double,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
internal data class EventPayload(
    val id: String,
    val goalId: String,
    val kind: String,
    val oldMinimum: Double?,
    val oldTarget: Double?,
    val oldIdeal: Double?,
    val newMinimum: Double?,
    val newTarget: Double?,
    val newIdeal: Double?,
    val oldDueDate: String?,
    val newDueDate: String?,
    val reason: String,
    val happenedAt: Long,
)

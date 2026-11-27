package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Queues the current state of goal rows for sync (spec §15). Call it inside the transaction of the change. */
internal class GoalSync(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
) {
    fun goal(id: String) {
        val row = database.goalQueries.selectById(id).executeAsOne()
        val payload =
            GoalPayload(
                row.id,
                row.title,
                row.notes,
                row.kind,
                row.unit,
                row.period,
                row.start_date,
                row.due_date,
                row.minimum_value,
                row.target_value,
                row.ideal_value,
                row.original_minimum,
                row.original_target,
                row.original_ideal,
                row.state,
                row.state_reason,
                row.color,
                row.position,
                row.created_at,
                row.updated_at,
                row.deleted_at,
                row.version,
                row.parent_id,
                row.start_value,
            )
        put("goal", row.id, row.version, json.encodeToString(payload))
    }

    fun link(id: String) {
        val row = database.goalLinkQueries.selectById(id).executeAsOne()
        val payload =
            GoalLinkPayload(
                row.id,
                row.goal_id,
                row.target_type,
                row.target_id,
                row.created_at,
                row.updated_at,
                row.deleted_at,
                row.version,
            )
        put("goal_link", row.id, row.version, json.encodeToString(payload))
    }

    fun milestone(id: String) {
        val row = database.goalMilestoneQueries.selectById(id).executeAsOne()
        val payload =
            MilestonePayload(
                row.id,
                row.goal_id,
                row.title,
                row.threshold,
                row.due_date,
                row.reached_at,
                row.position,
                row.created_at,
                row.updated_at,
                row.deleted_at,
                row.version,
            )
        put("goal_milestone", row.id, row.version, json.encodeToString(payload))
    }

    fun entry(id: String) {
        val row = database.goalEntryQueries.selectById(id).executeAsOne()
        val payload =
            EntryPayload(
                row.id,
                row.goal_id,
                row.day,
                row.amount,
                row.note,
                row.created_at,
                row.updated_at,
                row.deleted_at,
                row.version,
            )
        put("goal_entry", row.id, row.version, json.encodeToString(payload))
    }

    /** History rows never change, so their version is always 1. */
    fun event(id: String) {
        val row = database.goalEventQueries.selectById(id).executeAsOne()
        val payload =
            EventPayload(
                row.id,
                row.goal_id,
                row.kind,
                row.old_minimum,
                row.old_target,
                row.old_ideal,
                row.new_minimum,
                row.new_target,
                row.new_ideal,
                row.old_due_date,
                row.new_due_date,
                row.reason,
                row.happened_at,
            )
        put("goal_event", row.id, 1, json.encodeToString(payload))
    }

    private fun put(entity: String, id: String, version: Long, payload: String) {
        outbox.record(entity, id, version, SyncOperation.UPSERT, payload, PAYLOAD_VERSION)
    }

    private companion object {
        // 2: parentId and startValue.
        const val PAYLOAD_VERSION = 2L
        val json = Json { encodeDefaults = true }
    }
}

@Serializable
private data class GoalPayload(
    val id: String,
    val title: String,
    val notes: String,
    val kind: String,
    val unit: String,
    val period: String,
    val startDate: String,
    val dueDate: String?,
    val minimum: Double?,
    val target: Double,
    val ideal: Double?,
    val originalMinimum: Double?,
    val originalTarget: Double,
    val originalIdeal: Double?,
    val state: String,
    val stateReason: String,
    val color: Long,
    val position: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
    val parentId: String? = null,
    val startValue: Double? = null,
)

@Serializable
private data class GoalLinkPayload(
    val id: String,
    val goalId: String,
    val targetType: String,
    val targetId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
private data class MilestonePayload(
    val id: String,
    val goalId: String,
    val title: String,
    val threshold: Double?,
    val dueDate: String?,
    val reachedAt: Long?,
    val position: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

@Serializable
private data class EntryPayload(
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
private data class EventPayload(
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

package it.matteopinna.myroutines.automation.data

import it.matteopinna.myroutines.database.Automation_rule
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Versioned sync DTO (spec §15) of the rules. The log of runs stays on the device. */
internal class AutomationPayloads(
    private val outbox: SyncOutbox,
) {
    fun record(row: Automation_rule) =
        outbox.record(
            ENTITY,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            json.encodeToString(
                RulePayload(
                    row.id,
                    row.name,
                    row.enabled != 0L,
                    row.trigger_type,
                    row.trigger_target,
                    row.trigger_minute,
                    row.trigger_days,
                    row.conditions,
                    row.actions,
                    row.confirm != 0L,
                    row.device_id,
                    row.created_at,
                    row.updated_at,
                    row.deleted_at,
                    row.version,
                ),
            ),
            VERSION,
        )

    private companion object {
        const val ENTITY = "automation_rule"
        const val VERSION = 1L
        val json = Json { encodeDefaults = true }
    }
}

@Serializable
private data class RulePayload(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val triggerType: String,
    val triggerTarget: String,
    val triggerMinute: Long?,
    val triggerDays: Long,
    val conditions: String,
    val actions: String,
    val confirm: Boolean,
    val deviceId: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

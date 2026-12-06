package it.matteopinna.myroutines.notifications.data

import it.matteopinna.myroutines.database.Quiet_period
import it.matteopinna.myroutines.database.Reminder
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Versioned sync DTOs (spec §15) for reminders and quiet hours. The center history is device-local. */
internal class NotificationPayloads(
    private val outbox: SyncOutbox,
) {
    fun record(row: Reminder) =
        outbox.record(
            REMINDER,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            json.encodeToString(
                ReminderPayload(
                    row.id,
                    row.target_type,
                    row.target_id,
                    row.anchor,
                    row.offset_minutes,
                    row.at_minute,
                    row.important != 0L,
                    row.created_at,
                    row.updated_at,
                    row.deleted_at,
                    row.version,
                    row.repeat_minutes,
                    row.repeat_times,
                    row.escalate != 0L,
                ),
            ),
            REMINDER_VERSION,
        )

    fun record(row: Quiet_period) =
        outbox.record(
            QUIET_PERIOD,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            json.encodeToString(
                QuietPeriodPayload(
                    row.id,
                    row.start_minute,
                    row.end_minute,
                    row.days,
                    row.enabled != 0L,
                    row.created_at,
                    row.updated_at,
                    row.deleted_at,
                    row.version,
                ),
            ),
            VERSION,
        )

    private companion object {
        const val REMINDER = "reminder"
        const val QUIET_PERIOD = "quiet_period"
        const val VERSION = 1L

        /** 2: repetition and escalation (ADR 0023). */
        const val REMINDER_VERSION = 2L
        val json = Json { encodeDefaults = true }
    }
}

@Serializable
internal data class ReminderPayload(
    val id: String,
    val targetType: String,
    val targetId: String,
    val anchor: String,
    val offsetMinutes: Long,
    val atMinute: Long?,
    val important: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
    val repeatMinutes: Long? = null,
    val repeatTimes: Long = 0,
    val escalate: Boolean = false,
)

@Serializable
internal data class QuietPeriodPayload(
    val id: String,
    val startMinute: Long,
    val endMinute: Long,
    val days: Long,
    val enabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

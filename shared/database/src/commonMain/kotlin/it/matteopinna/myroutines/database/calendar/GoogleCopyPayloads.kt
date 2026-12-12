package it.matteopinna.myroutines.database.calendar

import it.matteopinna.myroutines.database.Google_copy
import it.matteopinna.myroutines.database.Google_copy_device
import kotlinx.serialization.Serializable

/** Versioned sync DTO of a copy of an internal item on Google (spec §15). */
@Serializable
internal data class GoogleCopyPayload(
    val id: String,
    val calendarId: String,
    val contentHash: String,
    val copiedAt: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

internal fun Google_copy.toPayload() =
    GoogleCopyPayload(id, calendar_id, content_hash, copied_at, created_at, updated_at, deleted_at, version)

/** Versioned sync DTO of a device that can copy to Google (spec §15). */
@Serializable
internal data class GoogleCopyDevicePayload(
    val id: String,
    val name: String,
    val platform: String,
    val ready: Long,
    val tasksReady: Long = 0,
    val excluded: Long = 0,
    val seenAt: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

internal fun Google_copy_device.toPayload() =
    GoogleCopyDevicePayload(
        id,
        name,
        platform,
        ready,
        tasks_ready,
        excluded,
        seen_at,
        created_at,
        updated_at,
        deleted_at,
        version,
    )

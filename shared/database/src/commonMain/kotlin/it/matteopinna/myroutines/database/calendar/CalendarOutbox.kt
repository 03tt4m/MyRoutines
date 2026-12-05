package it.matteopinna.myroutines.database.calendar

import it.matteopinna.myroutines.database.Calendar_event
import it.matteopinna.myroutines.database.Google_copy
import it.matteopinna.myroutines.database.Google_copy_device
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import kotlinx.serialization.json.Json

private const val EVENT_ENTITY = "calendar_event"

/** 4 adds presence. */
private const val EVENT_VERSION = 4L
private const val COPY_ENTITY = "google_copy"
private const val DEVICE_ENTITY = "google_copy_device"

private val json = Json { encodeDefaults = true }

private fun operationFor(deletedAt: Long?): SyncOperation =
    if (deletedAt == null) SyncOperation.UPSERT else SyncOperation.DELETE

/**
 * Queues calendar rows for sync with their whole content, for every module that writes them. Call inside the
 * transaction that changed the row.
 */
fun SyncOutbox.recordCalendarEvent(row: Calendar_event) {
    val payload = json.encodeToString(row.toPayload())
    // Deletions travel as upserts of the soft-deleted row, as the calendar has always queued them.
    record(EVENT_ENTITY, row.id, row.version, SyncOperation.UPSERT, payload, EVENT_VERSION)
}

fun SyncOutbox.recordGoogleCopy(row: Google_copy) {
    val payload = json.encodeToString(row.toPayload())
    record(COPY_ENTITY, row.id, row.version, operationFor(row.deleted_at), payload)
}

fun SyncOutbox.recordGoogleCopyDevice(row: Google_copy_device) {
    val payload = json.encodeToString(row.toPayload())
    record(DEVICE_ENTITY, row.id, row.version, SyncOperation.UPSERT, payload)
}

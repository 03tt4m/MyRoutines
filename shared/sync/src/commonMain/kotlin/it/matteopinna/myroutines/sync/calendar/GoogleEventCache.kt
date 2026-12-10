package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.Google_event
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SelectGooglePending
import it.matteopinna.myroutines.database.toLong
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Clock

internal val CLIENT_ERRORS = setOf(400, 403)

internal fun conflictJson(fields: LocalEventFields, pending: String?, reason: ConflictReason): JsonObject =
    buildJsonObject {
        put("reason", reason.name)
        put("pending", pending)
        put("title", fields.title)
        put("notes", fields.notes)
        put("location", fields.location)
        put("startAt", fields.startAt)
        put("endAt", fields.endAt)
        put("startDate", fields.startDate)
        put("endDate", fields.endDate)
        put("timeZone", fields.timeZone)
    }

internal fun Google_event.fields() =
    LocalEventFields(title, notes, location, start_at, end_at, start_date, end_date, time_zone, color_id, label_id)

internal fun SelectGooglePending.fields() =
    LocalEventFields(title, notes, location, start_at, end_at, start_date, end_date, time_zone, color_id, label_id)

/** Writes to the cache of Google events: what Google sends, and the local versions set aside. */
internal class GoogleEventCache(
    private val database: MyRoutinesDatabase,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    private val queries get() = database.googleCalendarQueries

    fun now(): Long = clock.now().toEpochMilliseconds()

    fun insert(calendarId: String, remote: RemoteEvent) {
        val now = now()
        val id = ids.newId()
        queries.insertEvent(
            id = id,
            calendar_id = calendarId,
            google_id = remote.googleId,
            etag = remote.etag,
            title = remote.title,
            notes = remote.notes,
            location = remote.location,
            start_at = remote.startAt,
            end_at = remote.endAt,
            start_date = remote.startDate,
            end_date = remote.endDate,
            time_zone = remote.timeZone,
            busy = remote.busy.toLong(),
            recurring_id = remote.recurringId,
            guests = remote.guests.toLong(),
            can_edit = remote.canEdit.toLong(),
            link = remote.link,
            pending = null,
            created_at = now,
            updated_at = now,
        )
        queries.setEventColorId(remote.colorId, remote.labelId, id)
    }

    fun applyRemote(id: String, remote: RemoteEvent) {
        queries.updateFromGoogle(
            etag = remote.etag,
            title = remote.title,
            notes = remote.notes,
            location = remote.location,
            start_at = remote.startAt,
            end_at = remote.endAt,
            start_date = remote.startDate,
            end_date = remote.endDate,
            time_zone = remote.timeZone,
            busy = remote.busy.toLong(),
            recurring_id = remote.recurringId,
            guests = remote.guests.toLong(),
            can_edit = remote.canEdit.toLong(),
            link = remote.link,
            updated_at = now(),
            id = id,
        )
        queries.setEventColorId(remote.colorId, remote.labelId, id)
    }

    fun setAside(row: SelectGooglePending, reason: ConflictReason) {
        queries.setConflict(conflictJson(row.fields(), row.pending, reason).toString(), row.id)
    }

    fun detach(id: String, fields: LocalEventFields, pending: String?) {
        queries.detachEvent(conflictJson(fields, pending, ConflictReason.DELETED_ON_GOOGLE).toString(), id)
    }
}

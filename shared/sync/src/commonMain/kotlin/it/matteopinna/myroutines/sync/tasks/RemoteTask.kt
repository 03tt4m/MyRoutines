package it.matteopinna.myroutines.sync.tasks

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.time.Instant

/** Limits of the Tasks API for the two text fields. */
internal const val TITLE_LIMIT = 1024
internal const val NOTES_LIMIT = 8192

private const val DAY_LENGTH = 10
private const val COMPLETED = "completed"
private const val OPEN = "needsAction"

internal data class RemoteTaskList(
    val id: String,
    val title: String,
)

/** A task as Google has it. [updatedAt] is 0 when Google does not say. */
internal data class RemoteTask(
    val id: String,
    val parentId: String?,
    val fields: TaskSnapshot,
    val updatedAt: Long,
    val deleted: Boolean,
)

internal fun JsonObject.text(name: String): String? =
    (
        get(name)?.takeIf {
            it !is JsonNull
        }
    )?.jsonPrimitive?.contentOrNull

/** Null when the answer has no id: nothing can be done with such a row. */
internal fun parseRemoteTask(json: JsonObject): RemoteTask? {
    val id = json.text("id") ?: return null
    return RemoteTask(
        id = id,
        parentId = json.text("parent"),
        fields =
            TaskSnapshot(
                title = json.text("title").orEmpty(),
                notes = json.text("notes").orEmpty(),
                // Google keeps the day only: read it as written, with no time zone conversion.
                due = json.text("due")?.take(DAY_LENGTH)?.takeIf { it.length == DAY_LENGTH },
                completed = json.text("status") == COMPLETED,
            ),
        updatedAt =
            json.text("updated")?.let { runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull() } ?: 0,
        deleted = json["deleted"]?.jsonPrimitive?.booleanOrNull == true,
    )
}

/** The body of an insert or a patch: explicit nulls clear what the app no longer has. */
internal fun taskBody(fields: TaskSnapshot): JsonObject =
    buildJsonObject {
        put("title", fields.title.take(TITLE_LIMIT))
        put("notes", fields.notes.take(NOTES_LIMIT))
        put("due", fields.due?.let { "${it}T00:00:00.000Z" })
        put("status", if (fields.completed) COMPLETED else OPEN)
        if (!fields.completed) put("completed", JsonNull)
    }

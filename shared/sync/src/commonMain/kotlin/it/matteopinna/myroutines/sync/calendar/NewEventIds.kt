package it.matteopinna.myroutines.sync.calendar

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The id a new event gets on Google, decided before the request. If the answer is lost the next pass sends the same
 * id, so Google replies "already exists" instead of creating a second event (and a second invitation). The prefix
 * differs from the one of the copies, which [EventCopies.isCopy] recognises.
 */
internal object NewEventIds {
    private const val PREFIX = "ev"
    private const val MIN_LENGTH = 5

    /** Google ids use only the digits and the letters a-v. */
    fun forRow(rowId: String): String {
        val body = rowId.lowercase().filter { it in '0'..'9' || it in 'a'..'v' }
        return PREFIX + body.padEnd(MIN_LENGTH, '0')
    }

    fun JsonObject.withId(id: String): JsonObject = JsonObject(this + ("id" to JsonPrimitive(id)))
}

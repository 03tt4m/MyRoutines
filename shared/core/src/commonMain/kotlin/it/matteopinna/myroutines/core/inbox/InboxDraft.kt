package it.matteopinna.myroutines.core.inbox

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** What an Inbox capture can become besides a task; the name is stored in inbox_item.converted_type. */
enum class ConversionType { PROJECT, EVENT, ROUTINE, GOAL }

/** A draft prepared from an Inbox capture, ready to be opened in the editor of [type]. */
data class InboxDraft(
    val itemId: String,
    val type: ConversionType,
    val title: String,
    val notes: String,
    /** Optional recognised date (EVENT/ROUTINE/GOAL). */
    val date: LocalDate? = null,
    /** Optional recognised time (EVENT). */
    val time: LocalTime? = null,
    /** Optional recognised project (PROJECT). */
    val projectId: String? = null,
) {
    companion object {
        fun of(itemId: String, type: ConversionType, text: String): InboxDraft {
            val lines = text.trim().lines()
            return InboxDraft(itemId, type, lines.first().trim(), lines.drop(1).joinToString("\n").trim())
        }
    }
}
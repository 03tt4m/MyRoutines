package it.matteopinna.myroutines.core.inbox

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.random.Random

/** What an Inbox capture can become besides a task; the name is stored in inbox_item.converted_type. */
enum class ConversionType { PROJECT, EVENT, ROUTINE, GOAL }

private const val SAVED_FIELDS = 8

/** A draft prepared from an Inbox capture, ready to be opened in the editor of [type]. */
data class InboxDraft(
    val itemId: String,
    val type: ConversionType,
    val title: String,
    val notes: String,
    /** Recognised day, only when the user applies a suggestion (EVENT). */
    val date: LocalDate? = null,
    /** Recognised time, only when the user applies a suggestion (EVENT). */
    val time: LocalTime? = null,
    /** Recognised project, only when the user applies a suggestion (EVENT). */
    val projectId: String? = null,
    /** Tells apart two conversions of the same capture, so each one gets a fresh editor. */
    val requestId: String = "",
) {
    /** Plain strings, to keep the draft across configuration changes and process death. */
    fun toSaved(): List<String> =
        listOf(
            itemId,
            type.name,
            title,
            notes,
            date?.toString().orEmpty(),
            time?.toString().orEmpty(),
            projectId.orEmpty(),
            requestId,
        )

    companion object {
        /** The first line is the title, the rest are the notes. */
        fun of(itemId: String, type: ConversionType, text: String): InboxDraft {
            val lines = text.trim().lines()
            return InboxDraft(
                itemId = itemId,
                type = type,
                title = lines.first().trim(),
                notes = lines.drop(1).joinToString("\n").trim(),
                requestId = Random.nextLong().toString(),
            )
        }

        /** The draft written by [toSaved]; null when the values cannot be read. */
        fun fromSaved(values: List<String>): InboxDraft? {
            if (values.size != SAVED_FIELDS) return null
            return runCatching {
                InboxDraft(
                    itemId = values[0],
                    type = ConversionType.valueOf(values[1]),
                    title = values[2],
                    notes = values[3],
                    date = values[4].ifEmpty { null }?.let(LocalDate::parse),
                    time = values[5].ifEmpty { null }?.let(LocalTime::parse),
                    projectId = values[6].ifEmpty { null },
                    requestId = values[7],
                )
            }.getOrNull()
        }
    }
}

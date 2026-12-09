package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** What an Inbox capture can be kept as when it is not something to do (spec §2, ADR 0024). */
enum class NoteKind {
    IDEA,
    NOTE,
    LINK,
    REFERENCE,
    ;

    companion object {
        fun fromStorage(value: String): NoteKind = entries.firstOrNull { it.name == value } ?: NOTE
    }
}

data class Note(
    val id: String,
    val kind: NoteKind,
    val title: String,
    val body: String,
    val url: String,
    val createdAt: Instant,
)

interface NoteRepository {
    fun observeAll(): Flow<List<Note>>

    /** A note written directly in Appunti. Returns its id. */
    suspend fun create(kind: NoteKind, title: String, body: String, url: String): Outcome<String>

    suspend fun update(note: Note): Outcome<Unit>

    suspend fun delete(id: String): Outcome<Unit>

    suspend fun restore(id: String): Outcome<Unit>
}

/** The title, text and address a capture gives to a note of a kind. */
data class NoteContent(
    val title: String,
    val body: String,
    val url: String,
) {
    companion object {
        private val address = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
        private val lead = Regex("""^(idea|nota|appunto|riferimento|rif)\b\.?\s*[:\-]?\s*""", RegexOption.IGNORE_CASE)

        /** The first web address in [text], without the punctuation that ends a sentence. */
        fun addressIn(text: String): String? =
            address.find(text)?.value?.trimEnd('.', ',', ';', ')', '!', '?')

        fun from(kind: NoteKind, text: String): NoteContent {
            val clean = text.trim()
            if (kind == NoteKind.LINK) {
                val url = addressIn(clean).orEmpty()
                val rest = clean.replace(address.find(clean)?.value.orEmpty(), "").trim().ifEmpty { url }
                return NoteContent(
                    rest
                        .lines()
                        .first()
                        .trim()
                        .ifEmpty { url },
                    "",
                    url,
                )
            }
            val lines = clean.replace(lead, "").trim().lines()
            val title = lines.first().trim().ifEmpty { clean }
            return NoteContent(title, lines.drop(1).joinToString("\n").trim(), addressIn(clean).orEmpty())
        }
    }
}

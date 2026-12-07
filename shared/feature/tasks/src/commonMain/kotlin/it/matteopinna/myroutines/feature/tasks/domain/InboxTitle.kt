package it.matteopinna.myroutines.feature.tasks.domain

/**
 * The title left once the details a proposal reads (day, time, duration, urgency, place, tags) have become
 * fields. Names of projects and categories stay: they are part of what the sentence says (ADR 0040).
 */
internal object InboxTitle {
    private fun words(pattern: String) =
        Regex("""(?<![\p{L}\p{N}/#])(?:$pattern)(?![\p{L}\p{N}/])""", RegexOption.IGNORE_CASE)

    private const val WEEKDAYS = "luned[ìi]|marted[ìi]|mercoled[ìi]|gioved[ìi]|venerd[ìi]|sabato|domenica"

    private val date =
        words(
            """(?:(?:entro|per|il)\s+)?(?:dopodomani|domani|oggi|$WEEKDAYS|""" +
                """tra\s+\d{1,4}\s+(?:giorn[oi]|settiman[ae])|\d{1,2}/\d{1,2}(?:/\d{4})?)""",
        )
    private val time = words("""alle\s+\d{1,2}(?:[:.]\d{2})?""")
    private val duration =
        words("""(?:per|da|circa)\s+(?:\d{1,4}\s*(?:minuti|min)|\d{1,2}\s*or[ae]|un'?\s*ora|mezz'ora)""")

    // "importante" stays: it is often just an adjective of what has to be done.
    private val urgency = words("urgente|subito|quando puoi|senza fretta")
    private val place =
        words("a casa|in palestra|in biblioteca|all'università|in università|al computer|al pc|al telefono|online")
    private val hashtag = Regex("""#([\p{L}\p{N}_-]+)""")
    private val spaces = Regex("""\s{2,}""")
    private val danglingPunctuation = Regex("""\s+([,;.:!?])""")

    /** [tagNames] are the tags the proposal applies; other hashtags stay. The text itself when nothing is left. */
    fun clean(text: String, hint: InboxHint, tagNames: Set<String>): String {
        val patterns =
            listOfNotNull(
                date.takeIf { hint.date != null },
                time.takeIf { hint.time != null && hint.type != null },
                duration.takeIf { hint.estimateMinutes != null },
                urgency.takeIf { hint.priority != null },
                place.takeIf { hint.context != null },
            )
        val known = tagNames.map { it.trim().lowercase() }.toSet()
        val cleaned =
            patterns
                .fold(text) { rest, pattern -> pattern.replace(rest, " ") }
                .let { rest -> hashtag.replace(rest) { if (it.groupValues[1].lowercase() in known) " " else it.value } }
                .replace(danglingPunctuation, "$1")
                .replace(spaces, " ")
                .trim()
                .trim(',', ';', ':', '-', ' ')
        return cleaned.ifBlank { text }
    }
}

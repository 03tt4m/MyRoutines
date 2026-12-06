package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.work.WorkContext

/** What the local rules read in a capture besides day, time and project (spec §2 Classification, ADR 0024). */
internal data class InboxFacts(
    val priority: Priority?,
    val minutes: Int?,
    val categoryId: String?,
    val tagIds: Set<String>,
    val context: WorkContext?,
) {
    val any: Boolean get() =
        priority != null || minutes != null || categoryId != null || tagIds.isNotEmpty() ||
            context != null

    companion object {
        private const val MINUTES_PER_HOUR = 60
        private const val HALF_HOUR = 30
        private const val MAX_MINUTES = 24 * MINUTES_PER_HOUR

        private fun words(pattern: String) =
            Regex("""(?<![\p{L}\p{N}])(?:$pattern)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)

        private val high = words("urgente|importante|subito")
        private val low = words("quando puoi|senza fretta")
        private val minutesPattern = words("""(?:per|da|circa)\s+(\d{1,4})\s*(?:min|minuti)""")
        private val hoursPattern = words("""(?:per|da|circa)\s+(\d{1,2})\s*or[ae]""")
        private val oneHour = words("""(?:per|da|circa)\s+(?:un'ora|un\s+ora|un'\s*ora)""")
        private val halfHour = words("""(?:per|da|circa)\s+mezz'ora""")
        private val hashtag = Regex("""#([\p{L}\p{N}_-]+)""")

        private val contexts =
            listOf(
                words("a casa") to WorkContext.HOME,
                words("in palestra") to WorkContext.GYM,
                words("in biblioteca") to WorkContext.LIBRARY,
                words("all'università|in università") to WorkContext.UNIVERSITY,
                words("al computer|al pc") to WorkContext.COMPUTER,
                words("al telefono") to WorkContext.PHONE,
                words("online") to WorkContext.ONLINE,
            )

        fun read(text: String, categories: List<Label>, tags: List<Label>): InboxFacts =
            InboxFacts(
                priority = priority(text),
                minutes = minutes(text),
                categoryId = category(text, categories),
                tagIds = tagsIn(text, tags),
                context = contexts.firstOrNull { (pattern, _) -> pattern.containsMatchIn(text) }?.second,
            )

        private fun priority(text: String): Priority? =
            when {
                high.containsMatchIn(text) -> Priority.HIGH
                low.containsMatchIn(text) -> Priority.LOW
                else -> null
            }

        private fun minutes(text: String): Int? {
            val value =
                minutesPattern
                    .find(text)
                    ?.groupValues
                    ?.get(1)
                    ?.toInt()
                    ?: hoursPattern
                        .find(text)
                        ?.groupValues
                        ?.get(1)
                        ?.toInt()
                        ?.times(MINUTES_PER_HOUR)
                    ?: MINUTES_PER_HOUR.takeIf { oneHour.containsMatchIn(text) }
                    ?: HALF_HOUR.takeIf { halfHour.containsMatchIn(text) }
            return value?.takeIf { it in 1..MAX_MINUTES }
        }

        private fun category(text: String, categories: List<Label>): String? =
            categories
                .filter { it.name.isNotBlank() && words(Regex.escape(it.name.trim())).containsMatchIn(text) }
                .maxByOrNull { it.name.length }
                ?.id

        private fun tagsIn(text: String, tags: List<Label>): Set<String> {
            val named = hashtag.findAll(text).map { it.groupValues[1].lowercase() }.toSet()
            return tags.filter { it.name.trim().lowercase() in named }.mapTo(mutableSetOf()) { it.id }
        }
    }
}

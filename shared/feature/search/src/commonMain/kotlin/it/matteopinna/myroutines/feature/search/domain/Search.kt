package it.matteopinna.myroutines.feature.search.domain

import kotlinx.datetime.LocalDate

/** What universal search covers (spec §11). The order is the one shown in the filter row and in the results. */
enum class SearchKind {
    TASK,
    PROJECT,
    ROUTINE,
    EVENT,
    GOAL,
    ACTIVITY,
    INBOX,
    NOTE,
}

/**
 * One hit. [date] means the due day for a task and the day itself for events and ledger entries.
 * [closed] is a finished or cancelled task, project or goal; [archived] is the archive.
 */
data class SearchResult(
    val kind: SearchKind,
    val id: String,
    val title: String,
    val date: LocalDate? = null,
    val location: String = "",
    val closed: Boolean = false,
    val archived: Boolean = false,
)

/** An empty [kinds] means every kind. Archived tasks, projects and goals show up only with [includeArchived]. */
data class SearchFilter(
    val kinds: Set<SearchKind> = emptySet(),
    val includeArchived: Boolean = false,
) {
    fun covers(kind: SearchKind): Boolean = kinds.isEmpty() || kind in kinds

    fun toggle(kind: SearchKind): SearchFilter = copy(kinds = if (kind in kinds) kinds - kind else kinds + kind)
}

interface SearchSource {
    /** Hits for [query], at most [perKind] for each kind, kinds in [SearchKind] order. A blank query finds nothing. */
    suspend fun search(query: String, filter: SearchFilter, perKind: Int): List<SearchResult>
}

const val MIN_QUERY_LENGTH = 2

/** LIKE pattern matching [query] anywhere, with `%`, `_` and `\` taken literally (the SQL uses ESCAPE '\'). */
fun containsPattern(query: String): String = "%${escapeLike(query.trim())}%"

fun prefixPattern(query: String): String = "${escapeLike(query.trim())}%"

private fun escapeLike(text: String): String =
    buildString(text.length) {
        for (c in text) {
            if (c == '\\' || c == '%' || c == '_') append('\\')
            append(c)
        }
    }

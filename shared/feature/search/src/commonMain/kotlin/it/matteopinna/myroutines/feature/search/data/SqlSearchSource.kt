package it.matteopinna.myroutines.feature.search.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.search.domain.MIN_QUERY_LENGTH
import it.matteopinna.myroutines.feature.search.domain.SearchFilter
import it.matteopinna.myroutines.feature.search.domain.SearchKind
import it.matteopinna.myroutines.feature.search.domain.SearchResult
import it.matteopinna.myroutines.feature.search.domain.SearchSource
import it.matteopinna.myroutines.feature.search.domain.containsPattern
import it.matteopinna.myroutines.feature.search.domain.prefixPattern
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private val CLOSED_TASK = setOf("COMPLETED", "CANCELLED", "ARCHIVED")
private val CLOSED_PROJECT = setOf("COMPLETED", "CANCELLED", "ARCHIVED")
private val CLOSED_GOAL = setOf("COMPLETED", "ABANDONED", "ARCHIVED")
private const val ARCHIVED = "ARCHIVED"

/** LIKE queries over the shared schema (ADR 0002): no index of its own, so nothing to keep in sync. */
internal class SqlSearchSource(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
    private val zones: ZoneProvider,
) : SearchSource {
    private val queries = database.searchQueries

    override suspend fun search(query: String, filter: SearchFilter, perKind: Int): List<SearchResult> {
        if (query.trim().length < MIN_QUERY_LENGTH) return emptyList()
        val pattern = containsPattern(query)
        val prefix = prefixPattern(query)
        val archived = if (filter.includeArchived) 1L else 0L
        val limit = perKind.toLong()
        return withContext(dispatchers.io) {
            SearchKind.entries.filter(filter::covers).flatMap { kind ->
                when (kind) {
                    SearchKind.TASK -> tasks(pattern, prefix, archived, limit)
                    SearchKind.PROJECT -> projects(pattern, prefix, archived, limit)
                    SearchKind.ROUTINE -> routines(pattern, prefix, limit)
                    SearchKind.EVENT -> events(pattern, prefix, limit)
                    SearchKind.GOAL -> goals(pattern, prefix, archived, limit)
                    SearchKind.ACTIVITY -> activity(pattern, prefix, limit)
                    SearchKind.INBOX -> inbox(pattern, limit)
                    SearchKind.NOTE -> notes(pattern, limit)
                }
            }
        }
    }

    private fun tasks(pattern: String, prefix: String, archived: Long, limit: Long) =
        queries.searchTasks(archived, pattern, prefix, limit).executeAsList().map {
            SearchResult(
                kind = SearchKind.TASK,
                id = it.id,
                title = it.title,
                date = it.due_date?.let(LocalDate::parse),
                closed = it.state in CLOSED_TASK,
                archived = it.state == ARCHIVED,
            )
        }

    private fun projects(pattern: String, prefix: String, archived: Long, limit: Long) =
        queries.searchProjects(archived, pattern, prefix, limit).executeAsList().map {
            SearchResult(
                kind = SearchKind.PROJECT,
                id = it.id,
                title = it.name,
                closed = it.state in CLOSED_PROJECT,
                archived = it.state == ARCHIVED,
            )
        }

    private fun routines(pattern: String, prefix: String, limit: Long) =
        queries.searchRoutines(pattern, prefix, limit).executeAsList().map {
            SearchResult(kind = SearchKind.ROUTINE, id = it.id, title = it.title)
        }

    private fun events(pattern: String, prefix: String, limit: Long) =
        queries.searchEvents(pattern, prefix, limit).executeAsList().map {
            SearchResult(
                kind = SearchKind.EVENT,
                id = it.id,
                title = it.title,
                date = LocalDate.parse(it.start_date),
                location = it.location,
            )
        }

    private fun goals(pattern: String, prefix: String, archived: Long, limit: Long) =
        queries.searchGoals(archived, pattern, prefix, limit).executeAsList().map {
            SearchResult(
                kind = SearchKind.GOAL,
                id = it.id,
                title = it.title,
                closed = it.state in CLOSED_GOAL,
                archived = it.state == ARCHIVED,
            )
        }

    private fun activity(pattern: String, prefix: String, limit: Long) =
        queries.searchActivity(pattern, prefix, limit).executeAsList().map {
            SearchResult(
                kind = SearchKind.ACTIVITY,
                id = it.id,
                title = it.title,
                date = Instant.fromEpochMilliseconds(it.started_at).toLocalDateTime(zones.current()).date,
            )
        }

    private fun notes(pattern: String, limit: Long) =
        queries.searchNotes(pattern, limit).executeAsList().map {
            SearchResult(kind = SearchKind.NOTE, id = it.id, title = it.title)
        }

    private fun inbox(pattern: String, limit: Long) =
        queries.searchInbox(pattern, limit).executeAsList().map {
            SearchResult(kind = SearchKind.INBOX, id = it.id, title = it.raw_text)
        }
}

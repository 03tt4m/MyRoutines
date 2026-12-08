package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/** Web addresses, routines and checklists a project links to. */
internal class ProjectLinks(
    private val database: MyRoutinesDatabase,
    private val rows: ProjectLinkRows,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) {
    private val links = database.projectLinkQueries

    fun observe(projectId: String): Flow<List<ProjectLink>> =
        links.selectForProject(projectId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map {
                ProjectLink(
                    id = it.id,
                    kind = ProjectLinkKind.fromStorage(it.kind),
                    title = it.title,
                    url = it.url,
                    targetId = it.target_id,
                    targetTitle = it.target_title,
                )
            }
        }

    suspend fun addUrl(projectId: String, title: String, url: String): Outcome<String> =
        insertLink(projectId, ProjectLinkKind.URL, title, url, targetId = null)

    suspend fun addRoutine(projectId: String, routineId: String): Outcome<String> {
        val routine =
            database.routineQueries
                .selectById(routineId)
                .executeAsOneOrNull()
                ?.takeIf { it.deleted_at == null }
                ?: return Outcome.Failure(
                    AppError.Validation("routine", "Routine not found", AppError.Validation.Reason.NOT_FOUND),
                )
        return insertLink(projectId, ProjectLinkKind.ROUTINE, routine.title, url = null, targetId = routineId)
    }

    suspend fun addChecklist(projectId: String, checklistId: String): Outcome<String> {
        val checklist =
            database.standaloneChecklistQueries
                .selectById(checklistId)
                .executeAsOneOrNull()
                ?.takeIf { it.deleted_at == null }
                ?: return Outcome.Failure(
                    AppError.Validation("checklist", "Checklist not found", AppError.Validation.Reason.NOT_FOUND),
                )
        return insertLink(projectId, ProjectLinkKind.CHECKLIST, checklist.title, url = null, targetId = checklistId)
    }

    private suspend fun insertLink(
        projectId: String,
        kind: ProjectLinkKind,
        title: String,
        url: String?,
        targetId: String?,
    ): Outcome<String> {
        if (title.isBlank()) return emptyTitle()
        return database.write(dispatchers) { rows.insert(projectId, kind, title.trim(), url, targetId, now()) }
    }

    suspend fun update(id: String, title: String, url: String?): Outcome<Unit> {
        if (title.isBlank()) return emptyTitle()
        return database.write(dispatchers) {
            val current = links.selectById(id).executeAsOneOrNull() ?: return@write
            // Only an address link has an address: the others change their title alone.
            val kept = if (current.kind == ProjectLinkKind.URL.name) url ?: current.url else null
            links.update(title = title.trim(), url = kept, updatedAt = now(), id = id)
            rows.record(id)
        }
    }

    suspend fun delete(id: String): Outcome<Unit> = database.write(dispatchers) { rows.delete(id, now()) }

    fun removeAllOf(projectId: String, now: Long) {
        links.selectIdsForProject(projectId).executeAsList().forEach { rows.delete(it, now) }
    }

    private fun emptyTitle(): Outcome.Failure =
        Outcome.Failure(AppError.Validation("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT))

    private fun now(): Long = clock.now().toEpochMilliseconds()
}

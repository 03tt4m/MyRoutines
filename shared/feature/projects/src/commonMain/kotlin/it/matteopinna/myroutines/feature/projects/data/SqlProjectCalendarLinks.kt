package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarLink
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.core.project.ProjectCalendarSource
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/** Which project each calendar event belongs to: one link per event, referenced without copying the event. */
internal class SqlProjectCalendarLinks(
    private val database: MyRoutinesDatabase,
    private val rows: ProjectLinkRows,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : ProjectCalendarLinkRepository {
    private val links = database.projectLinkQueries

    override fun observeProjects(): Flow<List<ProjectCalendarProject>> =
        database.projectQueries
            .selectAll()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { ProjectCalendarProject(it.id, it.name) } }

    override fun observeProjectEventLinks(projectId: String): Flow<List<ProjectCalendarLink>> =
        links.selectCalendarEventsForProject(projectId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.mapNotNull { row ->
                row.target_id?.let(ProjectCalendarEventReference::decode)?.let { ProjectCalendarLink(row.id, it) }
            }
        }

    override fun observeProjectId(reference: ProjectCalendarEventReference): Flow<String?> =
        links
            .selectCalendarEventLinks(reference.encode())
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.firstOrNull()?.project_id }

    override suspend fun setProject(
        reference: ProjectCalendarEventReference,
        projectId: String?,
    ): Outcome<Unit> {
        problem(reference, projectId)?.let { return it }
        return database.write(dispatchers) {
            val now = now()
            val existing = links.selectCalendarEventLinks(reference.encode()).executeAsList()
            val kept = existing.firstOrNull()
            when {
                projectId == null -> {
                    existing.forEach { rows.delete(it.id, now) }
                }

                kept == null -> {
                    rows.insert(
                        projectId,
                        ProjectLinkKind.CALENDAR_EVENT,
                        CALENDAR_EVENT_LINK_TITLE,
                        url = null,
                        targetId = reference.encode(),
                        now = now,
                    )
                }

                else -> {
                    if (kept.project_id != projectId) move(kept.id, projectId, now)
                    existing.drop(1).forEach { rows.delete(it.id, now) }
                }
            }
        }
    }

    private fun move(linkId: String, projectId: String, now: Long) {
        links.moveCalendarEventLink(
            project_id = projectId,
            position = links.maxPosition(projectId).executeAsOne() + 1,
            updated_at = now,
            id = linkId,
        )
        rows.record(linkId)
    }

    private fun problem(reference: ProjectCalendarEventReference, projectId: String?): Outcome.Failure? {
        if (reference.eventId.isBlank() ||
            (reference.source == ProjectCalendarSource.GOOGLE && reference.calendarId.isNullOrBlank())
        ) {
            return Outcome.Failure(
                AppError.Validation("event", "Invalid calendar event reference", AppError.Validation.Reason.INVALID),
            )
        }
        if (projectId != null) {
            val project = database.projectQueries.selectById(projectId).executeAsOneOrNull()
            if (project == null || project.deleted_at != null) {
                return Outcome.Failure(
                    AppError.Validation("project", "Project not found", AppError.Validation.Reason.NOT_FOUND),
                )
            }
        }
        return null
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        const val CALENDAR_EVENT_LINK_TITLE = "Evento del calendario"
    }
}

package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarLink
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.core.project.ProjectCalendarSource
import it.matteopinna.myroutines.core.time.MS_PER_MINUTE
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.projects.domain.LinkedGoal
import it.matteopinna.myroutines.feature.projects.domain.ProjectDetailsRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectEntry
import it.matteopinna.myroutines.feature.projects.domain.ProjectEventKind
import it.matteopinna.myroutines.feature.projects.domain.ProjectHistoryItem
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.projects.domain.projectHistory
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.SyncPayloads
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

internal class SqlProjectDetailsRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val tasks: SqlTaskRepository,
    private val events: ProjectEvents,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : ProjectDetailsRepository,
    ProjectCalendarLinkRepository {
    private val milestones = database.projectMilestoneQueries
    private val links = database.projectLinkQueries

    override fun observeMilestones(projectId: String): Flow<List<ProjectMilestone>> =
        combine(
            milestones.selectForProject(projectId).asFlow().mapToList(dispatchers.io),
            milestones.countTasks(projectId).asFlow().mapToList(dispatchers.io),
        ) { rows, counts ->
            val progress =
                counts.associate { (it.milestone_id ?: "") to Progress((it.done ?: 0L).toInt(), it.total.toInt()) }
            rows.map { row ->
                ProjectMilestone(
                    id = row.id,
                    projectId = row.project_id,
                    title = row.title,
                    notes = row.notes,
                    dueDate = row.due_date?.let(LocalDate::parse),
                    reachedAt = row.reached_at?.let(Instant::fromEpochMilliseconds),
                    progress = progress[row.id] ?: Progress.NONE,
                )
            }
        }

    override suspend fun saveMilestone(milestone: ProjectMilestone): Outcome<String> {
        milestone.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) {
            val now = now()
            val existing =
                milestone.id.takeIf { it.isNotBlank() }?.let {
                    milestones
                        .selectById(
                            it,
                        ).executeAsOneOrNull()
                }
            val id = existing?.id ?: ids.newId()
            if (existing == null) {
                milestones.insert(
                    id = id,
                    project_id = milestone.projectId,
                    title = milestone.title.trim(),
                    notes = milestone.notes,
                    due_date = milestone.dueDate?.toString(),
                    position = milestones.maxPosition(milestone.projectId).executeAsOne() + 1,
                    created_at = now,
                    updated_at = now,
                )
                events.record(milestone.projectId, ProjectEventKind.MILESTONE_ADDED, null, milestone.title.trim(), now)
            } else {
                milestones.update(
                    title = milestone.title.trim(),
                    notes = milestone.notes,
                    dueDate = milestone.dueDate?.toString(),
                    updatedAt = now,
                    id = id,
                )
            }
            recordMilestone(id)
            id
        }
    }

    override suspend fun setReached(id: String, reached: Boolean): Outcome<Unit> =
        database.write(dispatchers) {
            val current = milestones.selectById(id).executeAsOneOrNull() ?: return@write
            if ((current.reached_at != null) == reached) return@write
            val now = now()
            milestones.setReached(reachedAt = if (reached) now else null, updatedAt = now, id = id)
            val kind = if (reached) ProjectEventKind.MILESTONE_REACHED else ProjectEventKind.MILESTONE_REOPENED
            events.record(current.project_id, kind, null, current.title, now)
            recordMilestone(id)
        }

    override suspend fun deleteMilestone(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            milestones.selectById(id).executeAsOneOrNull()?.takeIf { it.deleted_at == null }?.let {
                events.record(it.project_id, ProjectEventKind.MILESTONE_REMOVED, null, it.title, now)
            }
            removeMilestone(id, now)
        }

    override fun observeLinks(projectId: String): Flow<List<ProjectLink>> =
        links.selectForProject(projectId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map {
                ProjectLink(
                    id = it.id,
                    kind = ProjectLinkKind.fromStorage(it.kind),
                    title = it.title,
                    url = it.url,
                    targetId = it.target_id,
                    targetTitle = it.routine_title,
                )
            }
        }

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
        return database.write(dispatchers) {
            val now = now()
            val existing = links.selectCalendarEventLinks(reference.encode()).executeAsList()
            if (projectId == null) {
                existing.forEach { row ->
                    links.setDeleted(deletedAt = now, updatedAt = now, id = row.id)
                    recordLink(row.id)
                }
            } else {
                val current = existing.firstOrNull()
                if (current == null) {
                    insertLinkRow(
                        projectId,
                        ProjectLinkKind.CALENDAR_EVENT,
                        CALENDAR_EVENT_LINK_TITLE,
                        url = null,
                        targetId = reference.encode(),
                        now = now,
                    )
                } else {
                    if (current.project_id != projectId) {
                        links.moveCalendarEventLink(
                            project_id = projectId,
                            position = links.maxPosition(projectId).executeAsOne() + 1,
                            updated_at = now,
                            id = current.id,
                        )
                        recordLink(current.id)
                    }
                    existing.drop(1).forEach { duplicate ->
                        links.setDeleted(deletedAt = now, updatedAt = now, id = duplicate.id)
                        recordLink(duplicate.id)
                    }
                }
            }
        }
    }

    override suspend fun addUrl(projectId: String, title: String, url: String): Outcome<String> =
        insertLink(projectId, ProjectLinkKind.URL, title, url, targetId = null)

    override suspend fun addRoutine(projectId: String, routineId: String): Outcome<String> {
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

    private suspend fun insertLink(
        projectId: String,
        kind: ProjectLinkKind,
        title: String,
        url: String?,
        targetId: String?,
    ): Outcome<String> {
        if (title.isBlank()) {
            return Outcome.Failure(
                AppError.Validation("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        return database.write(dispatchers) {
            val id = ids.newId()
            val now = now()
            links.insert(
                id = id,
                project_id = projectId,
                kind = kind.name,
                title = title.trim(),
                url = url,
                target_id = targetId,
                position = links.maxPosition(projectId).executeAsOne() + 1,
                created_at = now,
                updated_at = now,
            )
            recordLink(id)
            id
        }
    }

    override suspend fun updateLink(id: String, title: String, url: String?): Outcome<Unit> {
        if (title.isBlank()) {
            return Outcome.Failure(
                AppError.Validation("title", "Title is empty", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        return database.write(dispatchers) {
            val current = links.selectById(id).executeAsOneOrNull() ?: return@write
            // A routine link keeps no address: only its title changes.
            val kept = if (current.kind == ProjectLinkKind.ROUTINE.name) null else url ?: current.url
            links.update(title = title.trim(), url = kept, updatedAt = now(), id = id)
            recordLink(id)
        }
    }

    override suspend fun deleteLink(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            links.setDeleted(deletedAt = now, updatedAt = now, id = id)
            recordLink(id)
        }

    override fun observeRoutines(): Flow<List<RoutineChoice>> =
        database.routineQueries.selectAll().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { RoutineChoice(it.id, it.title) }.sortedBy { it.title.lowercase() }
        }

    override fun observeGoals(projectId: String): Flow<List<LinkedGoal>> =
        database.projectQueries.selectGoals(projectId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { LinkedGoal(it.id, it.title, it.state) }
        }

    override fun observeEntries(projectId: String, limit: Long): Flow<List<ProjectEntry>> =
        database.projectQueries
            .selectEntries(projectId = projectId, limit = limit)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.map {
                    ProjectEntry(
                        id = it.id,
                        title = it.title,
                        taskTitle = it.task_title,
                        startedAt = Instant.fromEpochMilliseconds(it.started_at),
                        minutes = (it.duration_ms / MS_PER_MINUTE).toInt(),
                    )
                }
            }

    override fun observeEntryTimes(projectId: String, sinceMs: Long): Flow<List<Pair<Instant, Long>>> =
        database.projectQueries
            .selectEntryTimes(since = sinceMs, projectId = projectId)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { Instant.fromEpochMilliseconds(it.started_at) to it.duration_ms } }

    override fun observeHistory(projectId: String, limit: Int): Flow<List<ProjectHistoryItem>> =
        combine(
            database.projectEventQueries
                .selectForProject(projectId, limit.toLong())
                .asFlow()
                .mapToList(dispatchers.io),
            database.projectQueries
                .selectCompletedTasks(projectId, limit.toLong())
                .asFlow()
                .mapToList(dispatchers.io),
        ) { events, completed ->
            projectHistory(
                events.mapNotNull { row ->
                    ProjectEventKind.fromStorage(row.kind)?.let {
                        ProjectHistoryItem(
                            it,
                            Instant.fromEpochMilliseconds(row.happened_at),
                            row.old_value,
                            row.new_value,
                        )
                    }
                },
                completed.mapNotNull { row ->
                    row.completed_at?.let { row.title to Instant.fromEpochMilliseconds(it) }
                },
                limit,
            )
        }

    /** A milestone of a project created from a template, inside the caller's transaction. Returns its id. */
    internal fun insertMilestone(projectId: String, title: String, notes: String, due: LocalDate?, now: Long): String {
        val id = ids.newId()
        milestones.insert(
            id = id,
            project_id = projectId,
            title = title,
            notes = notes,
            due_date = due?.toString(),
            position = milestones.maxPosition(projectId).executeAsOne() + 1,
            created_at = now,
            updated_at = now,
        )
        recordMilestone(id)
        return id
    }

    /** A link of a project created from a template, inside the caller's transaction. */
    internal fun insertLinkRow(
        projectId: String,
        kind: ProjectLinkKind,
        title: String,
        url: String?,
        targetId: String?,
        now: Long,
    ) {
        val id = ids.newId()
        links.insert(
            id = id,
            project_id = projectId,
            kind = kind.name,
            title = title,
            url = url,
            target_id = targetId,
            position = links.maxPosition(projectId).executeAsOne() + 1,
            created_at = now,
            updated_at = now,
        )
        recordLink(id)
    }

    /**
     * Removes what the project holds besides its tasks, inside the project's delete transaction:
     * milestones (their tasks lose them) and links.
     */
    internal fun removeAllOf(projectId: String, now: Long) {
        milestones.selectIdsForProject(projectId).executeAsList().forEach { removeMilestone(it, now) }
        links.selectIdsForProject(projectId).executeAsList().forEach { id ->
            links.setDeleted(deletedAt = now, updatedAt = now, id = id)
            recordLink(id)
        }
    }

    private fun removeMilestone(id: String, now: Long) {
        val linked = database.taskQueries.selectIdsForMilestone(id).executeAsList()
        database.taskQueries.clearMilestone(updatedAt = now, milestoneId = id)
        linked.forEach(tasks::recordTask)
        milestones.setDeleted(deletedAt = now, updatedAt = now, id = id)
        recordMilestone(id)
    }

    private fun recordMilestone(id: String) {
        val row = milestones.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            ProjectPayloads.PROJECT_MILESTONE,
            id,
            row.version,
            operation,
            ProjectPayloads.milestone(row),
            SyncPayloads.VERSION,
        )
    }

    private fun recordLink(id: String) {
        val row = links.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            ProjectPayloads.PROJECT_LINK,
            id,
            row.version,
            operation,
            ProjectPayloads.link(row),
            SyncPayloads.VERSION,
        )
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private companion object {
        const val CALENDAR_EVENT_LINK_TITLE = "Evento del calendario"
    }
}

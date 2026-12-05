package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.time.MS_PER_MINUTE
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.projects.domain.ProjectEventKind
import it.matteopinna.myroutines.feature.projects.domain.ProjectRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectTime
import it.matteopinna.myroutines.feature.projects.domain.projectChanges
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.SyncPayloads
import it.matteopinna.myroutines.feature.tasks.data.ValidationException
import it.matteopinna.myroutines.feature.tasks.data.unwrapValidation
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateStore
import it.matteopinna.myroutines.feature.tasks.domain.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import it.matteopinna.myroutines.database.Project as ProjectRow

internal class SqlProjectRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val tasks: SqlTaskRepository,
    private val details: SqlProjectDetailsRepository,
    private val events: ProjectEvents,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : ProjectRepository,
    ProjectTemplateStore {
    private val projects = database.projectQueries

    private val progress: Flow<Map<String, Progress>> =
        projects.countTasks().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.associate {
                (it.project_id ?: "") to
                    Progress(
                        done = (it.done ?: 0L).toInt(),
                        total = it.total.toInt(),
                    )
            }
        }

    private val tags: Flow<Map<String, List<Label>>> =
        database.labelQueries.selectProjectTags().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.groupBy({ it.project_id }, { Label(it.id, it.name, it.color.toInt()) })
        }

    override fun observeAll(): Flow<List<Project>> =
        combine(projects.selectAll().asFlow().mapToList(dispatchers.io), progress, tags) { rows, counts, labels ->
            rows.map { it.toDomain(counts[it.id] ?: Progress.NONE, labels[it.id].orEmpty()) }
        }

    override fun observe(id: String): Flow<Project?> =
        combine(
            projects.selectById(id).asFlow().mapToOneOrNull(dispatchers.io),
            progress,
            tags,
        ) { row, counts, labels ->
            row?.takeIf { it.deleted_at == null }?.toDomain(counts[id] ?: Progress.NONE, labels[id].orEmpty())
        }

    override fun observeTasks(projectId: String): Flow<List<Task>> = tasks.observeForProject(projectId)

    override fun observeTime(projectId: String, sinceMs: Long): Flow<ProjectTime> =
        projects.timeSpent(since = sinceMs, projectId = projectId).asFlow().mapToOne(dispatchers.io).map {
            ProjectTime(
                totalMinutes = (it.total_ms / MS_PER_MINUTE).toInt(),
                recentMinutes = (it.recent_ms / MS_PER_MINUTE).toInt(),
            )
        }

    override suspend fun save(project: Project): Outcome<String> {
        project.validate()?.let { return Outcome.Failure(it) }
        return database
            .write(dispatchers) {
                val now = clock.now().toEpochMilliseconds()
                val existing =
                    project.id.takeIf { it.isNotBlank() }?.let { projects.selectById(it).executeAsOneOrNull() }
                if (existing == null) return@write insertProject(project, now, template = null)
                checkParent(existing.id, project.parentId)
                val before = existing.toDomain(Progress.NONE)
                update(existing.id, project, now)
                projectChanges(before, project, ::nameOf).forEach {
                    events.record(existing.id, it.kind, it.oldValue, it.newValue, now)
                }
                existing.id
            }.unwrapValidation()
    }

    /** Inserts a new project inside the caller's transaction, with its CREATED event ([template]: its name). */
    override fun insertProject(project: Project, now: Long, template: String?): String {
        val id = ids.newId()
        val parent =
            project.parentId?.takeIf { parentId ->
                projects.selectById(parentId).executeAsOneOrNull()?.let { it.deleted_at == null } == true
            }
        projects.insert(
            id = id,
            name = project.name.trim(),
            objective = project.objective,
            notes = project.notes,
            state = project.state.name,
            priority = project.priority.level.toLong(),
            start_date = project.startDate?.toString(),
            due_date = project.dueDate?.toString(),
            category_id = project.categoryId,
            color = project.color.toLong(),
            position = projects.maxPosition().executeAsOne() + 1,
            created_at = now,
            updated_at = now,
        )
        // A new project goes inside another one only if that one still exists.
        if (parent != null) projects.setParent(parentId = parent, updatedAt = now, id = id)
        events.record(id, ProjectEventKind.CREATED, null, template, now)
        record(id)
        return id
    }

    override fun insertMilestone(projectId: String, title: String, notes: String, due: LocalDate?, now: Long): String =
        details.insertMilestone(projectId, title, notes, due, now)

    override fun insertLinkRow(
        projectId: String,
        kind: ProjectLinkKind,
        title: String,
        url: String?,
        targetId: String?,
        now: Long,
    ) {
        details.insertLinkRow(projectId, kind, title, url, targetId, now)
    }

    override suspend fun delete(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            val linked = database.taskQueries.selectIdsForProject(id).executeAsList()
            database.taskQueries.clearProject(updatedAt = now, projectId = id)
            linked.forEach(tasks::recordTask)
            details.removeAllOf(id, now)
            val row = projects.selectById(id).executeAsOneOrNull()
            // Projects inside it move up one level instead of disappearing with it.
            projects.selectChildIds(id).executeAsList().forEach { child ->
                projects.setParent(parentId = row?.parent_id, updatedAt = now, id = child)
                events.record(child, ProjectEventKind.PARENT, row?.name, nameOf(row?.parent_id), now)
                record(child)
            }
            projects.setDeleted(deletedAt = now, updatedAt = now, id = id)
            record(id)
        }

    override suspend fun restore(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            projects.setDeleted(deletedAt = null, updatedAt = clock.now().toEpochMilliseconds(), id = id)
            record(id)
        }

    /** A project cannot sit inside itself or inside one of its own projects. */
    private fun checkParent(id: String, parentId: String?) {
        var current = parentId
        val seen = mutableSetOf<String>()
        while (current != null && seen.add(current)) {
            if (current ==
                id
            ) {
                throw ValidationException(
                    AppError.Validation(FIELD_PARENT, "Parent inside project", AppError.Validation.Reason.CYCLE),
                )
            }
            current = projects.selectById(current).executeAsOneOrNull()?.parent_id
        }
    }

    private fun nameOf(id: String?): String? = id?.let { projects.selectById(it).executeAsOneOrNull()?.name }

    private fun update(id: String, project: Project, now: Long) {
        projects.update(
            name = project.name.trim(),
            objective = project.objective,
            notes = project.notes,
            state = project.state.name,
            priority = project.priority.level.toLong(),
            startDate = project.startDate?.toString(),
            dueDate = project.dueDate?.toString(),
            categoryId = project.categoryId,
            color = project.color.toLong(),
            parentId = project.parentId,
            updatedAt = now,
            id = id,
        )
        record(id)
    }

    private fun record(id: String) {
        val row = projects.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            ProjectPayloads.PROJECT,
            id,
            row.version,
            operation,
            ProjectPayloads.project(row),
            SyncPayloads.VERSION,
        )
    }
}

internal const val FIELD_PARENT = "parent"

private fun ProjectRow.toDomain(progress: Progress, tags: List<Label> = emptyList()) =
    Project(
        id = id,
        name = name,
        objective = objective,
        notes = notes,
        state = ProjectState.fromStorage(state),
        priority = Priority.fromLevel(priority),
        startDate = start_date?.let(LocalDate::parse),
        dueDate = due_date?.let(LocalDate::parse),
        categoryId = category_id,
        color = color.toInt(),
        progress = progress,
        parentId = parent_id,
        tags = tags,
    )

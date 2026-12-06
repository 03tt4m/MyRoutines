package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.projects.domain.ProjectEventKind
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.data.SyncPayloads
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

/** Milestones of the projects: reading, writing and queueing for sync. */
internal class ProjectMilestones(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val tasks: SqlTaskRepository,
    private val events: ProjectEvents,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) {
    private val milestones = database.projectMilestoneQueries

    fun observe(projectId: String): Flow<List<ProjectMilestone>> =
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

    suspend fun save(milestone: ProjectMilestone): Outcome<String> {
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
            record(id)
            id
        }
    }

    suspend fun setReached(id: String, reached: Boolean): Outcome<Unit> =
        database.write(dispatchers) {
            val current = milestones.selectById(id).executeAsOneOrNull() ?: return@write
            if ((current.reached_at != null) == reached) return@write
            val now = now()
            milestones.setReached(reachedAt = if (reached) now else null, updatedAt = now, id = id)
            val kind = if (reached) ProjectEventKind.MILESTONE_REACHED else ProjectEventKind.MILESTONE_REOPENED
            events.record(current.project_id, kind, null, current.title, now)
            record(id)
        }

    suspend fun delete(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            milestones.selectById(id).executeAsOneOrNull()?.takeIf { it.deleted_at == null }?.let {
                events.record(it.project_id, ProjectEventKind.MILESTONE_REMOVED, null, it.title, now)
            }
            remove(id, now)
        }

    /** A milestone of a project created from a template, inside the caller's transaction. Returns its id. */
    fun insert(projectId: String, title: String, notes: String, due: LocalDate?, now: Long): String {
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
        record(id)
        return id
    }

    fun removeAllOf(projectId: String, now: Long) {
        milestones.selectIdsForProject(projectId).executeAsList().forEach { remove(it, now) }
    }

    private fun remove(id: String, now: Long) {
        val linked = database.taskQueries.selectIdsForMilestone(id).executeAsList()
        database.taskQueries.clearMilestone(updatedAt = now, milestoneId = id)
        linked.forEach(tasks.shared::recordTask)
        milestones.setDeleted(deletedAt = now, updatedAt = now, id = id)
        record(id)
    }

    private fun record(id: String) {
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

    private fun now(): Long = clock.now().toEpochMilliseconds()
}

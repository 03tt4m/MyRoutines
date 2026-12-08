package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.feature.projects.domain.ChecklistChoice
import it.matteopinna.myroutines.feature.projects.domain.LinkedGoal
import it.matteopinna.myroutines.feature.projects.domain.ProjectDetailsRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectEntry
import it.matteopinna.myroutines.feature.projects.domain.ProjectHistoryItem
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.tasks.data.SqlTaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

internal class SqlProjectDetailsRepository(
    database: MyRoutinesDatabase,
    outbox: SyncOutbox,
    tasks: SqlTaskRepository,
    events: ProjectEvents,
    ids: IdGenerator,
    clock: Clock,
    dispatchers: AppDispatchers,
) : ProjectDetailsRepository,
    ProjectCalendarLinkRepository by SqlProjectCalendarLinks(
        database,
        ProjectLinkRows(database, outbox, ids),
        clock,
        dispatchers,
    ) {
    private val linkRows = ProjectLinkRows(database, outbox, ids)
    private val milestones = ProjectMilestones(database, outbox, tasks, events, ids, clock, dispatchers)
    private val links = ProjectLinks(database, linkRows, clock, dispatchers)
    private val reads = ProjectActivityReads(database, dispatchers)

    override fun observeMilestones(projectId: String): Flow<List<ProjectMilestone>> = milestones.observe(projectId)

    override suspend fun saveMilestone(milestone: ProjectMilestone): Outcome<String> = milestones.save(milestone)

    override suspend fun setReached(id: String, reached: Boolean): Outcome<Unit> = milestones.setReached(id, reached)

    override suspend fun deleteMilestone(id: String): Outcome<Unit> = milestones.delete(id)

    override fun observeLinks(projectId: String): Flow<List<ProjectLink>> = links.observe(projectId)

    override suspend fun addUrl(projectId: String, title: String, url: String): Outcome<String> =
        links.addUrl(projectId, title, url)

    override suspend fun addRoutine(projectId: String, routineId: String): Outcome<String> =
        links.addRoutine(projectId, routineId)

    override suspend fun addChecklist(projectId: String, checklistId: String): Outcome<String> =
        links.addChecklist(projectId, checklistId)

    override suspend fun updateLink(id: String, title: String, url: String?): Outcome<Unit> =
        links.update(id, title, url)

    override suspend fun deleteLink(id: String): Outcome<Unit> = links.delete(id)

    override fun observeRoutines(): Flow<List<RoutineChoice>> = reads.observeRoutines()

    override fun observeChecklists(): Flow<List<ChecklistChoice>> = reads.observeChecklists()

    override fun observeGoals(projectId: String): Flow<List<LinkedGoal>> = reads.observeGoals(projectId)

    override fun observeEntries(projectId: String, limit: Long): Flow<List<ProjectEntry>> =
        reads.observeEntries(projectId, limit)

    override fun observeEntryTimes(projectId: String, sinceMs: Long): Flow<List<Pair<Instant, Long>>> =
        reads.observeEntryTimes(projectId, sinceMs)

    override fun observeHistory(projectId: String, limit: Int): Flow<List<ProjectHistoryItem>> =
        reads.observeHistory(projectId, limit)

    /** A milestone of a project created from a template, inside the caller's transaction. Returns its id. */
    internal fun insertMilestone(projectId: String, title: String, notes: String, due: LocalDate?, now: Long): String =
        milestones.insert(projectId, title, notes, due, now)

    /** A link of a project created from a template, inside the caller's transaction. */
    internal fun insertLinkRow(
        projectId: String,
        kind: ProjectLinkKind,
        title: String,
        url: String?,
        targetId: String?,
        now: Long,
    ) {
        linkRows.insert(projectId, kind, title, url, targetId, now)
    }

    /**
     * Removes what the project holds besides its tasks, inside the project's delete transaction:
     * milestones (their tasks lose them) and links.
     */
    internal fun removeAllOf(projectId: String, now: Long) {
        milestones.removeAllOf(projectId, now)
        links.removeAllOf(projectId, now)
    }
}

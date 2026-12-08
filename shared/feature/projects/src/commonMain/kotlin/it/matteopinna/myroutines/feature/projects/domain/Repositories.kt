package it.matteopinna.myroutines.feature.projects.domain

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.projects.domain.LinkedGoal
import it.matteopinna.myroutines.feature.projects.domain.ProjectEntry
import it.matteopinna.myroutines.feature.projects.domain.ProjectHistoryItem
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.domain.ProjectTime
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.tasks.domain.MilestoneSource
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectCatalog
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface ProjectRepository : ProjectCatalog {
    override suspend fun createNamed(name: String): Outcome<String> = save(Project(id = "", name = name.trim()))

    fun observe(id: String): Flow<Project?>

    /** Top-level tasks of the project, open first. */
    fun observeTasks(projectId: String): Flow<List<Task>>

    /** Ledger time of the project's tasks; [sinceMs] (epoch milliseconds) opens the "recent" window. */
    fun observeTime(projectId: String, sinceMs: Long): Flow<ProjectTime>

    /** Creates the project when its id is blank. Returns the id. */
    suspend fun save(project: Project): Outcome<String>

    /** Deletes the project; its tasks stay, without a project, and the projects inside it move up one level. */
    suspend fun delete(id: String): Outcome<Unit>

    /** Brings a deleted project back from the Trash; the links its deletion removed stay removed. */
    suspend fun restore(id: String): Outcome<Unit>
}

/** What a project holds besides its tasks (spec §3 Projects): milestones, links, Ledger, goals, analysis. */
interface ProjectDetailsRepository : MilestoneSource {
    /** Creates the milestone when its id is blank. Returns the id. */
    suspend fun saveMilestone(milestone: ProjectMilestone): Outcome<String>

    suspend fun setReached(id: String, reached: Boolean): Outcome<Unit>

    /** Deletes the milestone; its tasks stay in the project, without a milestone. */
    suspend fun deleteMilestone(id: String): Outcome<Unit>

    fun observeLinks(projectId: String): Flow<List<ProjectLink>>

    /** Adds an address; [url] must already be normalized. */
    suspend fun addUrl(projectId: String, title: String, url: String): Outcome<String>

    suspend fun addRoutine(projectId: String, routineId: String): Outcome<String>

    suspend fun addChecklist(projectId: String, checklistId: String): Outcome<String>

    suspend fun updateLink(id: String, title: String, url: String?): Outcome<Unit>

    suspend fun deleteLink(id: String): Outcome<Unit>

    /** Routines that can be linked, by title. */
    fun observeRoutines(): Flow<List<RoutineChoice>>

    /** Checklists that can be linked, by title. */
    fun observeChecklists(): Flow<List<ChecklistChoice>>

    /** Goals that count the project. */
    fun observeGoals(projectId: String): Flow<List<LinkedGoal>>

    /** The newest [limit] Ledger entries on the project. */
    fun observeEntries(projectId: String, limit: Long): Flow<List<ProjectEntry>>

    /** Start and milliseconds of the project's Ledger entries from [sinceMs] on. */
    fun observeEntryTimes(projectId: String, sinceMs: Long): Flow<List<Pair<Instant, Long>>>

    /** Changes, milestones and completed tasks, newest first. */
    fun observeHistory(projectId: String, limit: Int): Flow<List<ProjectHistoryItem>>
}

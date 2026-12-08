package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.time.MS_PER_MINUTE
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.projects.domain.ChecklistChoice
import it.matteopinna.myroutines.feature.projects.domain.LinkedGoal
import it.matteopinna.myroutines.feature.projects.domain.ProjectEntry
import it.matteopinna.myroutines.feature.projects.domain.ProjectEventKind
import it.matteopinna.myroutines.feature.projects.domain.ProjectHistoryItem
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.projects.domain.projectHistory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/** What a project page only reads: routines and checklists to link, linked goals, logged time and history. */
internal class ProjectActivityReads(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) {
    fun observeRoutines(): Flow<List<RoutineChoice>> =
        database.routineQueries.selectAll().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { RoutineChoice(it.id, it.title) }.sortedBy { it.title.lowercase() }
        }

    fun observeChecklists(): Flow<List<ChecklistChoice>> =
        database.standaloneChecklistQueries.selectAll().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { ChecklistChoice(it.id, it.title) }.sortedBy { it.title.lowercase() }
        }

    fun observeGoals(projectId: String): Flow<List<LinkedGoal>> =
        database.projectQueries.selectGoals(projectId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { LinkedGoal(it.id, it.title, it.state) }
        }

    fun observeEntries(projectId: String, limit: Long): Flow<List<ProjectEntry>> =
        database.projectQueries
            .selectEntries(projectId = projectId, limit = limit)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.map {
                    ProjectEntry(
                        id = it.id,
                        title = it.title,
                        // An entry attributed straight to the project has no task: the row shows the time alone.
                        taskTitle = it.task_title ?: it.title,
                        startedAt = Instant.fromEpochMilliseconds(it.started_at),
                        minutes = (it.duration_ms / MS_PER_MINUTE).toInt(),
                    )
                }
            }

    fun observeEntryTimes(projectId: String, sinceMs: Long): Flow<List<Pair<Instant, Long>>> =
        database.projectQueries
            .selectEntryTimes(since = sinceMs, projectId = projectId)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { Instant.fromEpochMilliseconds(it.started_at) to it.duration_ms } }

    fun observeHistory(projectId: String, limit: Int): Flow<List<ProjectHistoryItem>> =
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
}

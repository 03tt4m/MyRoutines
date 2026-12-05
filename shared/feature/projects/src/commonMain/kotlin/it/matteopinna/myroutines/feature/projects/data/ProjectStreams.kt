package it.matteopinna.myroutines.feature.projects.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.Project
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Projects as the screens read them: rows with task progress and tags. */
internal class ProjectStreams(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) {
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

    fun observeAll(): Flow<List<Project>> =
        combine(projects.selectAll().asFlow().mapToList(dispatchers.io), progress, tags) { rows, counts, labels ->
            rows.map { it.toDomain(counts[it.id] ?: Progress.NONE, labels[it.id].orEmpty()) }
        }

    fun observe(id: String): Flow<Project?> =
        combine(
            projects.selectById(id).asFlow().mapToOneOrNull(dispatchers.io),
            progress,
            tags,
        ) { row, counts, labels ->
            row?.takeIf { it.deleted_at == null }?.toDomain(counts[id] ?: Progress.NONE, labels[id].orEmpty())
        }
}

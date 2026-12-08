package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails

/** [id] if that place still exists: an editor draft may hold one deleted meanwhile. */
internal fun MyRoutinesDatabase.livePlace(id: String?): String? =
    id?.takeIf {
        placeQueries
            .selectById(it)
            .executeAsOneOrNull()
            ?.let { row -> row.deleted_at == null } ==
            true
    }

/** The milestone of [details] if it belongs to its project and still exists; otherwise none. */
internal fun MyRoutinesDatabase.milestoneOf(details: TaskDetails): String? {
    val id = details.milestoneId ?: return null
    val milestone = projectMilestoneQueries.selectById(id).executeAsOneOrNull() ?: return null
    return id.takeIf { milestone.deleted_at == null && milestone.project_id == details.projectId }
}

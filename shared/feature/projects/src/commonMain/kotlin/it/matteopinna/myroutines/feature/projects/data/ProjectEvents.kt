package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.feature.projects.domain.ProjectEventKind
import it.matteopinna.myroutines.feature.tasks.data.SyncPayloads

/** Appends to a project's history inside the caller's transaction; events are never changed afterwards. */
class ProjectEvents(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
) {
    fun record(projectId: String, kind: ProjectEventKind, oldValue: String?, newValue: String?, at: Long) {
        val id = ids.newId()
        val events = database.projectEventQueries
        events.insert(id, projectId, kind.name, oldValue, newValue, at, at, at)
        val row = events.selectById(id).executeAsOne()
        outbox.record(
            ProjectPayloads.PROJECT_EVENT,
            id,
            row.version,
            SyncOperation.UPSERT,
            ProjectPayloads.projectEvent(row),
            SyncPayloads.VERSION,
        )
    }
}

package it.matteopinna.myroutines.feature.projects.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.feature.tasks.data.SyncPayloads
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind

/** The link rows of the projects: every insert, removal and sync record goes through here. */
internal class ProjectLinkRows(
    database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
) {
    private val links = database.projectLinkQueries

    /** A link of a project created from a template, inside the caller's transaction. */
    fun insert(
        projectId: String,
        kind: ProjectLinkKind,
        title: String,
        url: String?,
        targetId: String?,
        now: Long,
    ): String {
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
        record(id)
        return id
    }

    fun delete(id: String, now: Long) {
        links.setDeleted(deletedAt = now, updatedAt = now, id = id)
        record(id)
    }

    fun record(id: String) {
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
}

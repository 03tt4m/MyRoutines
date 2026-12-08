package it.matteopinna.myroutines.feature.tasks.domain

import app.cash.sqldelight.coroutines.asFlow
import it.matteopinna.myroutines.core.project.ProjectCreator
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** What tasks need to know about projects (ADR 0018); implemented by feature/projects. */
interface ProjectCatalog : ProjectCreator {
    fun observeAll(): Flow<List<Project>>
}

/** What tasks need to know about project milestones (ADR 0018); implemented by feature/projects. */
interface MilestoneSource {
    fun observeMilestones(projectId: String): Flow<List<ProjectMilestone>>
}

/** Writing a project created from a template, inside the caller's transaction (ADR 0018).
 * These functions are not suspending: they are called inside an existing database transaction. */
interface ProjectTemplateStore {
    /** Inserts a new project inside the caller's transaction, with its CREATED event ([template]: its name). Returns the id. */
    fun insertProject(project: Project, now: Long, template: String?): String

    /** A milestone of a project created from a template, inside the caller's transaction. Returns its id. */
    fun insertMilestone(projectId: String, title: String, notes: String, due: LocalDate?, now: Long): String

    /** A link of a project created from a template, inside the caller's transaction. */
    fun insertLinkRow(
        projectId: String,
        kind: ProjectLinkKind,
        title: String,
        url: String?,
        targetId: String?,
        now: Long,
    )
}

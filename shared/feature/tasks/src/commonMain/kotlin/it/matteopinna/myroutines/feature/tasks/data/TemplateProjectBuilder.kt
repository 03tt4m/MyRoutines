package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.error.map
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateDates
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** Turns a project blueprint into a new project with its milestones, links and tasks, inside a transaction. */
internal class TemplateProjectBuilder(
    private val database: MyRoutinesDatabase,
    private val parts: TemplateParts,
    private val clock: Clock,
    private val tasks: TemplateTaskBuilder,
) {
    fun build(
        blueprint: ProjectBlueprint,
        templateName: String?,
        name: String,
        start: LocalDate,
        templateId: String? = null,
        repeatUntil: LocalDate? = null,
    ): Built {
        val now = clock.now().toEpochMilliseconds()
        val projectId = insertProject(blueprint, templateName, name, start, now)
        parts.labels.linkProjectTags(projectId, blueprint.tagIds.toSet(), now)
        blueprint.fields.forEach { (field, value) -> parts.fields.writeValue(field, projectId, value, now) }
        val milestoneIds =
            blueprint.milestones.map {
                val due = TemplateDates.dateAt(it.dueOffset, start)
                parts.details.insertMilestone(projectId, it.title, it.notes, due, now)
            }
        blueprint.links.forEach {
            val kind = ProjectLinkKind.fromStorage(it.kind)
            parts.details.insertLinkRow(projectId, kind, it.title, it.url, it.targetId, now)
        }
        val built =
            blueprint.tasks.map { item ->
                val milestone = item.milestone?.let(milestoneIds::getOrNull)
                tasks.task(item, projectId, milestone, start, templateId, RepeatWindow(repeatUntil))
            }
        return Built(projectId, built.flatMap { it.reminders }, built.flatMap { it.occurrences })
    }

    private fun insertProject(
        blueprint: ProjectBlueprint,
        templateName: String?,
        name: String,
        start: LocalDate,
        now: Long,
    ): String =
        parts.projects.insertProject(
            Project(
                id = "",
                name = name.trim(),
                objective = blueprint.objective,
                notes = blueprint.notes,
                priority = Priority.fromLevel(blueprint.priority.toLong()),
                startDate = start,
                dueDate = TemplateDates.dateAt(blueprint.dueOffset, start),
                categoryId = blueprint.categoryId?.takeIf(tasks::categoryExists),
                color = blueprint.color,
            ),
            now,
            template = templateName,
        )
}

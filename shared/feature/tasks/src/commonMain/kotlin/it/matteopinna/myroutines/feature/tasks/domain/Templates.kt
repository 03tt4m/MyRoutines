package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

enum class TemplateKind {
    TASK,
    PROJECT,
    ;

    companion object {
        fun fromStorage(value: String): TemplateKind = entries.firstOrNull { it.name == value } ?: TASK
    }
}

/** A saved template, with what it holds so the list can say it without opening it. */
data class ItemTemplate(
    val id: String,
    val kind: TemplateKind,
    val name: String,
    val description: String = "",
    val summary: TemplateSummary = TemplateSummary(),
)

/** Counts shown under a template; [tasks] counts the tasks of a project template. */
data class TemplateSummary(
    val tasks: Int = 0,
    val subtasks: Int = 0,
    val checklist: Int = 0,
    val milestones: Int = 0,
    val links: Int = 0,
    val fields: Int = 0,
    val reminders: Int = 0,
    val repeats: Boolean = false,
)

/** The task content entered when creating a task template without an existing task. */
data class TaskTemplateContent(
    val title: String,
    val notes: String = "",
    val priority: Priority = Priority.NONE,
    val fields: Map<String, String> = emptyMap(),
    val asap: Boolean = false,
    val tier: Tier = Tier.TARGET,
    val estimateMinutes: Int? = null,
    val context: WorkContext? = null,
    val energy: Energy? = null,
    val dueOffsetDays: Int? = null,
    val hardDeadline: Boolean = false,
    val plannedOffsetDays: Int? = null,
    val checklist: List<String> = emptyList(),
    val subtasks: List<String> = emptyList(),
)

/** The project content entered when creating a project template without an existing project. */
data class ProjectTemplateContent(
    val objective: String = "",
    val notes: String = "",
    val priority: Priority = Priority.NONE,
    val fields: Map<String, String> = emptyMap(),
    val dueOffsetDays: Int? = null,
    val milestones: List<String> = emptyList(),
    val taskTitles: List<String> = emptyList(),
)

/**
 * Template dates are kept as days from an anchor: the day a task template is saved or used, the start of a
 * project template. A date before the anchor becomes the anchor itself, so a template never makes late work.
 */
object TemplateDates {
    fun offset(date: LocalDate?, anchor: LocalDate): Int? = date?.let { anchor.daysUntil(it).coerceAtLeast(0) }

    fun dateAt(offset: Int?, anchor: LocalDate): LocalDate? = offset?.let { anchor.plus(it, DateTimeUnit.DAY) }
}

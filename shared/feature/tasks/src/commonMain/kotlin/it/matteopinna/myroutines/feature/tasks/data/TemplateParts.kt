package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateStore
import it.matteopinna.myroutines.notifications.domain.ReminderRepository

/** The collaborators a template needs to read and rebuild tasks and projects. */
class TemplateParts(
    val tasks: SqlTaskRepository,
    val projects: ProjectTemplateStore,
    val details: ProjectTemplateStore,
    val labels: SqlLabelRepository,
    val fields: SqlCustomFieldRepository,
    val recurrences: TaskRecurrences,
    val reminders: ReminderRepository,
    val copier: ReminderCopier,
)

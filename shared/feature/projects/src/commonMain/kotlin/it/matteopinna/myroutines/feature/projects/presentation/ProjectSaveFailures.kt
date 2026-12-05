package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.project_error_dates
import it.matteopinna.myroutines.feature.projects.resources.project_error_name
import it.matteopinna.myroutines.feature.projects.resources.project_error_parent
import it.matteopinna.myroutines.feature.projects.resources.template_error_name
import it.matteopinna.myroutines.feature.projects.resources.template_saved
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository

/** Says which field the project was refused for. */
internal fun MessageQueue.reportProjectFailure(outcome: Outcome.Failure) {
    val error = outcome.error as? AppError.Validation ?: return reportFailure(outcome)
    val text =
        when (error.field) {
            "name" -> Res.string.project_error_name
            "parent" -> Res.string.project_error_parent
            else -> Res.string.project_error_dates
        }
    send(UserMessage(text))
}

/** Copies the project as it is saved now into a new template, saying whether it worked. */
internal suspend fun MessageQueue.saveProjectTemplate(
    templates: TemplateRepository,
    projectId: String,
    name: String,
    description: String,
) {
    when (val outcome = templates.saveProject(projectId, name, description)) {
        is Outcome.Success<*> -> {
            send(UserMessage(Res.string.template_saved))
        }

        is Outcome.Failure -> {
            if (outcome.error is AppError.Validation) {
                send(UserMessage(Res.string.template_error_name))
            } else {
                reportFailure(outcome)
            }
        }
    }
}

package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.template_error_name
import it.matteopinna.myroutines.feature.tasks.resources.template_saved

/** Copies the task as it is now into a new template, saying whether it worked. */
internal suspend fun MessageQueue.saveTaskTemplate(
    templates: TemplateRepository,
    taskId: String,
    name: String,
    description: String,
) {
    when (val outcome = templates.saveTask(taskId, name, description)) {
        is Outcome.Success -> {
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

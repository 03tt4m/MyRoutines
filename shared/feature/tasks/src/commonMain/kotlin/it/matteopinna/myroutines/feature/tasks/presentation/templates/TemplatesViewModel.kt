package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.domain.ProjectTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TaskTemplateContent
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.delete
import it.matteopinna.myroutines.feature.tasks.resources.field_error_duplicate
import it.matteopinna.myroutines.feature.tasks.resources.field_error_formula
import it.matteopinna.myroutines.feature.tasks.resources.field_error_name
import it.matteopinna.myroutines.feature.tasks.resources.field_error_options
import it.matteopinna.myroutines.feature.tasks.resources.template_error_name
import it.matteopinna.myroutines.feature.tasks.resources.template_error_title
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Clock

class TemplatesViewModel(
    private val fields: CustomFieldRepository,
    private val templates: TemplateRepository,
    clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    val taskFields: StateFlow<List<CustomField>> = fields.observeFields(FieldScope.TASK).shared()
    val projectFields: StateFlow<List<CustomField>> = fields.observeFields(FieldScope.PROJECT).shared()
    val taskTemplates: StateFlow<List<ItemTemplate>> = templates.observe(TemplateKind.TASK).shared()
    val projectTemplates: StateFlow<List<ItemTemplate>> = templates.observe(TemplateKind.PROJECT).shared()
    val linkTargets: StateFlow<List<LinkChoice>> = fields.observeLinkTargets().shared()
    val today: LocalDate = clock.today(zones.current())

    /** Closes the dialog through [onSaved] only when the field is valid; otherwise says what is wrong. */
    fun saveField(field: CustomField, onSaved: () -> Unit) {
        viewModelScope.launch {
            when (val outcome = fields.saveField(field)) {
                is Outcome.Success -> {
                    onSaved()
                }

                is Outcome.Failure -> {
                    val error = outcome.error as? AppError.Validation
                    if (error ==
                        null
                    ) {
                        queue.reportFailure(outcome)
                    } else {
                        queue.send(UserMessage(fieldError(error.field)))
                    }
                }
            }
        }
    }

    fun moveField(field: CustomField, offset: Int) = perform { fields.moveField(field.id, offset) }

    fun deleteField(field: CustomField) = perform { fields.deleteField(field.id) }

    fun renameTemplate(template: ItemTemplate, name: String, description: String) =
        perform { templates.rename(template.id, name, description) }

    fun createTaskTemplate(
        name: String,
        description: String,
        content: TaskTemplateContent,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            when (val outcome = templates.createTaskFromScratch(name, description, content)) {
                is Outcome.Success -> {
                    onSaved()
                }

                is Outcome.Failure -> {
                    val validation = outcome.error as? AppError.Validation
                    if (validation?.field == "title") {
                        queue.send(UserMessage(Res.string.template_error_title))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }
            }
        }
    }

    fun createProjectTemplate(
        name: String,
        description: String,
        content: ProjectTemplateContent,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            when (val outcome = templates.createProjectFromScratch(name, description, content)) {
                is Outcome.Success -> {
                    onSaved()
                }

                is Outcome.Failure -> {
                    val validation = outcome.error as? AppError.Validation
                    if (validation?.field == "name") {
                        queue.send(UserMessage(Res.string.template_error_name))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }
            }
        }
    }

    fun deleteTemplate(template: ItemTemplate) = perform { templates.delete(template.id) }

    private fun perform(action: suspend () -> Outcome<*>) = viewModelScope.launch { queue.reportFailure(action()) }

    private fun <T> Flow<List<T>>.shared(): StateFlow<List<T>> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
}

private fun fieldError(field: String): StringResource =
    when (field) {
        CustomField.FIELD_DUPLICATE -> Res.string.field_error_duplicate
        CustomField.FIELD_OPTIONS -> Res.string.field_error_options
        CustomField.FIELD_FORMULA -> Res.string.field_error_formula
        else -> Res.string.field_error_name
    }

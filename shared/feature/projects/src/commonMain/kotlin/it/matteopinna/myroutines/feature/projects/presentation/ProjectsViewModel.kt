package it.matteopinna.myroutines.feature.projects.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.projects.domain.ProjectRepository
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.template_error
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

data class ProjectsUiState(
    val open: List<Project>,
    val closed: List<Project>,
    val categories: List<Label>,
)

class ProjectsViewModel(
    projects: ProjectRepository,
    labels: LabelRepository,
    private val templates: TemplateRepository,
    clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    val today: LocalDate = clock.today(zones.current())

    val state: StateFlow<ProjectsUiState?> =
        combine(projects.observeAll(), labels.observeCategories()) { all, categories ->
            val (open, closed) = all.partition { it.realState().isOpen }
            ProjectsUiState(open, closed, categories)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val projectTemplates: StateFlow<List<ItemTemplate>> =
        templates
            .observe(TemplateKind.PROJECT)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun createFromTemplate(
        template: ItemTemplate,
        name: String,
        start: LocalDate,
        repeatUntil: LocalDate? = null,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            when (val outcome = templates.createProject(template.id, name, start, repeatUntil)) {
                is Outcome.Success -> onCreated(outcome.value)
                is Outcome.Failure -> queue.send(UserMessage(Res.string.template_error))
            }
        }
    }
}

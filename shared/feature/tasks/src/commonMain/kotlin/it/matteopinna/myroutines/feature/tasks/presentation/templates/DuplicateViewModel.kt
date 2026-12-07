package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.domain.TemplateRepository
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.duplicate_done
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

class DuplicateViewModel(
    private val templates: TemplateRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : ViewModel() {
    fun today(): LocalDate = clock.today(zones.current())

    private val queue = MessageQueue()
    val messages = queue.messages

    fun task(taskId: String, title: String, date: LocalDate) =
        report { templates.duplicateTask(taskId, title, date) }

    fun project(projectId: String, name: String, start: LocalDate) =
        report { templates.duplicateProject(projectId, name, start) }

    private fun report(duplicate: suspend () -> Outcome<String>) {
        viewModelScope.launch {
            when (val outcome = duplicate()) {
                is Outcome.Success -> queue.send(UserMessage(Res.string.duplicate_done))
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }
    }
}

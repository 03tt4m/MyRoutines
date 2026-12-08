package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.project.ProjectCreator
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import kotlinx.coroutines.launch

/** "New project" in the project selector of an event: creates it and hands back its id. */
class NewProjectViewModel(
    private val projects: ProjectCreator,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    fun create(name: String, onCreated: (String) -> Unit) {
        if (name.isBlank()) return
        viewModelScope.launch {
            when (val outcome = projects.createNamed(name.trim())) {
                is Outcome.Success -> onCreated(outcome.value)
                is Outcome.Failure -> queue.reportFailure(outcome)
            }
        }
    }
}

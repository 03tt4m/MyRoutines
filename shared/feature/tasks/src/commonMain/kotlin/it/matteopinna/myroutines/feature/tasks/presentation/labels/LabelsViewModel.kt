package it.matteopinna.myroutines.feature.tasks.presentation.labels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.LabelRepository
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import it.matteopinna.myroutines.feature.tasks.resources.delete
import it.matteopinna.myroutines.feature.tasks.resources.save
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LabelsViewModel(
    private val labels: LabelRepository,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    val categories: StateFlow<List<Label>> =
        labels.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val tags: StateFlow<List<Label>> =
        labels.observeTags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun addCategory(name: String) = perform { labels.saveCategory(Label("", name, 0)) }

    fun addTag(name: String) = perform { labels.tagNamed(name) }

    fun save(label: Label, isCategory: Boolean) =
        perform {
            if (isCategory) labels.saveCategory(label) else labels.saveTag(label)
        }

    fun delete(label: Label, isCategory: Boolean) =
        perform {
            if (isCategory) labels.deleteCategory(label.id) else labels.deleteTag(label.id)
        }

    private fun perform(action: suspend () -> Outcome<*>) = viewModelScope.launch { queue.reportFailure(action()) }
}

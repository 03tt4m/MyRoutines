package it.matteopinna.myroutines.automation.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.automation.data.SqlAutomationRepository
import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.automation.domain.AutomationRun
import it.matteopinna.myroutines.automation.engine.AutomationEngine
import it.matteopinna.myroutines.automation.resources.Res
import it.matteopinna.myroutines.automation.resources.automation_error
import it.matteopinna.myroutines.core.automation.AutomationActionHandler
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.core.automation.AutomationChoice
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MS = 5_000L

/** A run with the name of its rule, for the lists. */
internal data class RunItem(
    val run: AutomationRun,
    val ruleName: String,
)

internal class AutomationViewModel(
    private val repository: SqlAutomationRepository,
    private val engine: AutomationEngine,
    private val handlers: List<AutomationActionHandler>,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    val rules: StateFlow<List<AutomationRule>> =
        repository.observeRules().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val pending: StateFlow<List<RunItem>> = items(repository.observePending())

    val recent: StateFlow<List<RunItem>> = items(repository.observeRecent())

    private fun items(runs: Flow<List<AutomationRun>>): StateFlow<List<RunItem>> =
        combine(runs, repository.observeRules()) { list, all ->
            list.map { run -> RunItem(run, all.firstOrNull { it.id == run.ruleId }?.name.orEmpty()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun templates(): Flow<List<AutomationChoice>> = repository.observeTemplates()

    fun choices(type: AutomationActionType): Flow<List<AutomationChoice>> =
        handlers.firstOrNull { type in it.types }?.choices(type) ?: flowOf(emptyList())

    fun save(rule: AutomationRule, onSaved: () -> Unit) =
        viewModelScope.launch {
            when (val outcome = repository.save(rule)) {
                is Outcome.Success -> onSaved()
                is Outcome.Failure -> queue.send(UserMessage(Res.string.automation_error))
            }
        }

    fun setEnabled(rule: AutomationRule, enabled: Boolean) =
        viewModelScope.launch { queue.reportFailure(repository.setEnabled(rule, enabled)) }

    fun delete(rule: AutomationRule) = viewModelScope.launch { queue.reportFailure(repository.delete(rule.id)) }

    fun confirm(run: AutomationRun) = viewModelScope.launch { queue.reportFailure(engine.confirm(run.id)) }

    fun ignore(run: AutomationRun) = viewModelScope.launch { engine.ignore(run.id) }
}

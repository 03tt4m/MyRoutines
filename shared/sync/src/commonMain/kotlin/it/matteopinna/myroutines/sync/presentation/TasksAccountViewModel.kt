package it.matteopinna.myroutines.sync.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.sync.auth.SignInCancelled
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.tasks_action_failed
import it.matteopinna.myroutines.sync.resources.tasks_connect_failed
import it.matteopinna.myroutines.sync.resources.tasks_error_api_disabled
import it.matteopinna.myroutines.sync.resources.tasks_error_scopes
import it.matteopinna.myroutines.sync.tasks.BindingTargets
import it.matteopinna.myroutines.sync.tasks.TaskClash
import it.matteopinna.myroutines.sync.tasks.TaskListChoiceRow
import it.matteopinna.myroutines.sync.tasks.TasksConsent
import it.matteopinna.myroutines.sync.tasks.TasksCoordinator
import it.matteopinna.myroutines.sync.tasks.TasksOverview
import it.matteopinna.myroutines.sync.tasks.TasksSettings
import it.matteopinna.myroutines.sync.tasks.TasksStatus
import it.matteopinna.myroutines.sync.tasks.WaitingTask
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Settings, "Google Tasks": connection, lists, tasks waiting to be accepted and values set aside. */
data class TasksDevice(
    val thisOne: Boolean = false,
    val otherName: String? = null,
)

class TasksAccountViewModel(
    private val coordinator: TasksCoordinator,
    private val overview: TasksOverview,
    private val settings: TasksSettings,
) : ViewModel() {
    val status: StateFlow<TasksStatus> = coordinator.status
    val messages = MessageQueue()
    val lists: StateFlow<List<TaskListChoiceRow>> = overview.lists().shown(emptyList())
    val targets: StateFlow<BindingTargets> = overview.targets().shown(BindingTargets())
    val waiting: StateFlow<List<WaitingTask>> = overview.waiting().shown(emptyList())
    val clashes: StateFlow<List<TaskClash>> = overview.clashes().shown(emptyList())
    val confirmImports: StateFlow<Boolean> = settings.confirmImports.shown(false)
    val automaticWriters: Boolean = coordinator.automaticWriters
    val device: StateFlow<TasksDevice> =
        settings.deviceChanges
            .map { id ->
                when {
                    settings.isThisDevice(id) -> TasksDevice(thisOne = true)
                    id.isNullOrBlank() -> TasksDevice()
                    else -> TasksDevice(otherName = settings.deviceName())
                }
            }.shown(TasksDevice())

    private val _connecting = MutableStateFlow(false)
    val connecting: StateFlow<Boolean> = _connecting.asStateFlow()

    fun connect(consent: TasksConsent) {
        if (_connecting.value) return
        _connecting.value = true
        viewModelScope.launch {
            try {
                coordinator.connect(consent)
            } catch (error: CancellationException) {
                throw error
            } catch (_: SignInCancelled) {
                // Closed the consent screen: nothing to say.
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                messages.send(
                    googleFailure(
                        error,
                        Res.string.tasks_connect_failed,
                        Res.string.tasks_error_scopes,
                        Res.string.tasks_error_api_disabled,
                    ),
                )
            } finally {
                _connecting.value = false
            }
        }
    }

    fun disconnect() = act { coordinator.disconnect() }

    fun takeOver() = act { coordinator.takeOver() }

    fun refresh() = coordinator.request()

    fun setConfirmImports(confirm: Boolean) =
        act {
            settings.setConfirmImports(confirm)
            coordinator.request()
        }

    fun save(list: TaskListChoiceRow) = act { overview.save(list) }

    fun accept(googleId: String, priority: Int) = act { overview.accept(googleId, priority) }

    fun dismiss(googleId: String) = act { overview.dismiss(googleId) }

    fun deleteDuplicate(googleId: String) = act { overview.deleteDuplicate(googleId) }

    fun applyLost(taskId: String) = act { overview.applyLost(taskId) }

    fun discardLost(taskId: String) = act { overview.discardLost(taskId) }

    private fun act(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception,
            ) {
                messages.send(googleFailure(error, Res.string.tasks_action_failed))
            }
        }
    }

    private fun <T> Flow<T>.shown(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), initial)

    private companion object {
        const val STOP_MS = 5_000L
    }
}

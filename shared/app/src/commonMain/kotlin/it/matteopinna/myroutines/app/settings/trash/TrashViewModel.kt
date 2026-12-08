package it.matteopinna.myroutines.app.settings.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.trash_purged
import it.matteopinna.myroutines.app.resources.trash_purged_all
import it.matteopinna.myroutines.app.resources.trash_restored
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.database.trash.Trash
import it.matteopinna.myroutines.database.trash.TrashItem
import it.matteopinna.myroutines.database.trash.TrashKind
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.goals.domain.GoalRepository
import it.matteopinna.myroutines.feature.projects.domain.ProjectRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.tasks.domain.InboxRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/**
 * Settings > Trash (ADR 0014). Restoring goes through each feature's repository, which knows its own side
 * effects; deleting for good goes through [Trash], which keeps the other devices in step.
 */
class TrashViewModel(
    private val trash: Trash,
    private val tasks: TaskRepository,
    private val projects: ProjectRepository,
    private val events: EventRepository,
    private val routines: RoutineRepository,
    private val goals: GoalRepository,
    private val inbox: InboxRepository,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    /** Null until read, most recently deleted first. */
    val items: StateFlow<List<TrashItem>?> =
        trash.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun restore(item: TrashItem) {
        viewModelScope.launch {
            val outcome =
                when (item.kind) {
                    TrashKind.TASK -> tasks.restore(item.id)
                    TrashKind.PROJECT -> projects.restore(item.id)
                    TrashKind.EVENT -> events.restore(item.id)
                    TrashKind.ROUTINE -> routines.restore(item.id)
                    TrashKind.GOAL -> goals.restore(item.id)
                    TrashKind.INBOX -> inbox.restore(item.id)
                    TrashKind.COMMITMENT -> trash.restoreCommitment(item.id)
                }
            report(outcome, Res.string.trash_restored)
        }
    }

    fun purge(item: TrashItem) {
        viewModelScope.launch { report(trash.purge(listOf(item)), Res.string.trash_purged) }
    }

    fun purgeAll() {
        val current = items.value.orEmpty()
        if (current.isEmpty()) return
        viewModelScope.launch { report(trash.purge(current), Res.string.trash_purged_all) }
    }

    private fun report(outcome: Outcome<*>, done: StringResource) {
        if (outcome is Outcome.Success) queue.send(UserMessage(done)) else queue.reportFailure(outcome)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

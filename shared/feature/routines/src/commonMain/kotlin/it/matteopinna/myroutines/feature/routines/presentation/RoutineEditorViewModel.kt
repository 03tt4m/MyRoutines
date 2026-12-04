package it.matteopinna.myroutines.feature.routines.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.duplicate_suffix
import it.matteopinna.myroutines.feature.routines.resources.error_interval
import it.matteopinna.myroutines.feature.routines.resources.error_step_title
import it.matteopinna.myroutines.feature.routines.resources.error_step_variants
import it.matteopinna.myroutines.feature.routines.resources.error_streak
import it.matteopinna.myroutines.feature.routines.resources.error_target
import it.matteopinna.myroutines.feature.routines.resources.error_title
import it.matteopinna.myroutines.feature.routines.resources.routine_duplicated
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.domain.fitTo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock

/**
 * Edits a routine template ([routineId] blank for a new one). Changes stay in a draft until "Salva":
 * a half-edited routine must never be what a run starts from.
 */
class RoutineEditorViewModel(
    private val routineId: String,
    private val routines: RoutineRepository,
    private val reminderRepository: ReminderRepository,
    clock: Clock,
    private val zones: ZoneProvider,
    private val prefill: InboxDraft? = null,
) : ViewModel() {
    /** Anchors a new repetition and labels dates in the editor. */
    val today: LocalDate = clock.today(zones.current())

    private val queue = MessageQueue()
    val messages = queue.messages
    private val mutableDraft = MutableStateFlow<Routine?>(null)
    val draft: StateFlow<Routine?> = mutableDraft
    private var newSteps = 0

    val isNew: Boolean get() = routineId.isBlank()

    /** Other routines, to pick one for a "completed routine" trigger condition. */
    val others: StateFlow<List<Routine>> =
        routines
            .observeAll()
            .map { list -> list.filter { it.id != routineId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Saved with the routine on "Salva", like the rest of the draft. */
    private val mutableReminders = MutableStateFlow<List<ReminderSpec>>(emptyList())
    val reminders: StateFlow<List<ReminderSpec>> = mutableReminders

    init {
        viewModelScope.launch {
            mutableDraft.value =
                if (isNew) {
                    Routine(id = "", title = prefill?.title.orEmpty(), notes = prefill?.notes.orEmpty())
                } else {
                    routines.observe(routineId).first()
                }
            if (!isNew) mutableReminders.value = reminderRepository.observe(target(routineId)).first()
        }
    }

    fun update(transform: (Routine) -> Routine) = mutableDraft.update { it?.let(transform) }

    fun setReminders(specs: List<ReminderSpec>) {
        mutableReminders.value = specs
    }

    private fun target(id: String) = ReminderTarget(ReminderTargetType.ROUTINE, id)

    fun addStep(title: String, isPhase: Boolean) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        // Temporary id: the repository gives a real one to steps it does not know.
        val step = RoutineStep(id = "new-${++newSteps}", title = clean, isPhase = isPhase)
        update { it.copy(steps = it.steps + step) }
    }

    fun updateStep(step: RoutineStep) =
        update { routine ->
            routine.copy(
                steps =
                    routine.steps.map {
                        if (it.id ==
                            step.id
                        ) {
                            step
                        } else {
                            it
                        }
                    },
            )
        }

    fun moveStep(step: RoutineStep, offset: Int) =
        update { routine ->
            val index = routine.steps.indexOfFirst { it.id == step.id }
            val target = index + offset
            if (index < 0 || target !in routine.steps.indices) {
                routine
            } else {
                routine.copy(steps = routine.steps.toMutableList().apply { add(target, removeAt(index)) })
            }
        }

    fun removeStep(step: RoutineStep) =
        update { routine ->
            routine.copy(
                steps =
                    routine.steps.filterNot {
                        it.id ==
                            step.id
                    },
            )
        }

    fun save(onSaved: (String) -> Unit) {
        val current = mutableDraft.value ?: return
        viewModelScope.launch {
            when (val outcome = routines.save(current)) {
                is Outcome.Success -> {
                    val timed = current.preferredTime != null
                    queue.reportFailure(
                        reminderRepository.replace(target(outcome.value), reminders.value.map { it.fitTo(timed) }),
                    )
                    if (isNew) mutableReminders.value = emptyList()
                    // The "new" editor is reused for the next new routine: start it empty again.
                    if (isNew) mutableDraft.value = Routine(id = "", title = "")
                    onSaved(outcome.value)
                }

                is Outcome.Failure -> {
                    val error = outcome.error
                    val message =
                        when {
                            error !is AppError.Validation -> null
                            error.field == "title" -> Res.string.error_title
                            error.field == "variants" -> Res.string.error_step_variants
                            error.field == "interval" -> Res.string.error_interval
                            error.field == "target" -> Res.string.error_target
                            error.field == "streak" -> Res.string.error_streak
                            else -> Res.string.error_step_title
                        }
                    if (message != null) queue.send(UserMessage(message)) else queue.reportFailure(outcome)
                }
            }
        }
    }

    /** An independent copy of the saved routine (spec §4 Types and templates); opens it through [onDone]. */
    fun duplicate(onDone: (String) -> Unit) {
        val current = mutableDraft.value ?: return
        if (isNew) return
        viewModelScope.launch {
            val title = current.title.trim() + " " + getString(Res.string.duplicate_suffix)
            when (val outcome = routines.duplicate(routineId, title)) {
                is Outcome.Success -> {
                    queue.send(UserMessage(Res.string.routine_duplicated))
                    onDone(outcome.value)
                }

                is Outcome.Failure -> {
                    queue.reportFailure(outcome)
                }
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (isNew) return onDeleted()
        viewModelScope.launch {
            val outcome = routines.delete(routineId)
            if (outcome is Outcome.Success) onDeleted() else queue.reportFailure(outcome)
        }
    }
}

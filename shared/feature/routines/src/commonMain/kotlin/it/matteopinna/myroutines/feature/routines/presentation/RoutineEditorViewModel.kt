package it.matteopinna.myroutines.feature.routines.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.EditTracker
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.resources.Res
import it.matteopinna.myroutines.feature.routines.resources.duplicate_suffix
import it.matteopinna.myroutines.feature.routines.resources.routine_duplicated
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.domain.fitTo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    private var stored: Routine? = null

    /** The days the new frequency can start from, while the choice is being asked. */
    private val mutableFirstDays = MutableStateFlow<List<LocalDate>>(emptyList())
    val firstDays: StateFlow<List<LocalDate>> = mutableFirstDays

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

    private val tracker =
        EditTracker(
            combine(mutableDraft, mutableReminders) { routine, specs -> routine?.to(specs) },
            viewModelScope,
        )

    /** True when leaving the form would lose something. */
    val dirty: StateFlow<Boolean> = tracker.dirty

    init {
        viewModelScope.launch { load() }
    }

    /** "Annulla": the form goes back to what is stored. */
    fun discard() {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val routine =
            if (isNew) {
                Routine(id = "", title = prefill?.title.orEmpty(), notes = prefill?.notes.orEmpty())
            } else {
                routines.observe(routineId).first()
            }
        val specs = if (isNew) emptyList() else reminderRepository.observe(target(routineId)).first()
        mutableReminders.value = specs
        mutableDraft.value = routine
        stored = routine.takeUnless { isNew }
        tracker.mark(routine?.to(specs))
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

    fun updateStep(step: RoutineStep) = update { it.withStep(step) }

    fun moveStep(step: RoutineStep, offset: Int) = update { it.withStepMoved(step, offset) }

    fun removeStep(step: RoutineStep) = update { it.withoutStep(step) }

    fun cancelFirstDay() {
        mutableFirstDays.value = emptyList()
    }

    /** [first] answers the question of when a changed frequency starts. */
    fun save(first: LocalDate? = null, onSaved: (String) -> Unit) {
        val draft = mutableDraft.value ?: return
        val change = FrequencyChange(draft, stored, today)
        if (first == null && change.options.size > 1) {
            mutableFirstDays.value = change.options
            return
        }
        mutableFirstDays.value = emptyList()
        val current = change.apply(first)
        viewModelScope.launch {
            when (val outcome = routines.save(current)) {
                is Outcome.Success -> {
                    val timed = current.preferredTime != null
                    queue.reportFailure(
                        reminderRepository.replace(target(outcome.value), reminders.value.map { it.fitTo(timed) }),
                    )
                    // The "new" editor is reused for the next new routine: start it empty again.
                    if (isNew) {
                        mutableReminders.value = emptyList()
                        mutableDraft.value = Routine(id = "", title = "")
                        tracker.mark(mutableDraft.value?.to(emptyList()))
                    } else {
                        load()
                    }
                    onSaved(outcome.value)
                }

                is Outcome.Failure -> {
                    val message = outcome.error.routineMessage()
                    if (message != null) queue.send(UserMessage(message)) else queue.reportFailure(outcome)
                }
            }
        }
    }

    /** An independent copy of the saved routine (spec §4 Types and templates); opens it through [onDone]. */
    fun duplicate(onDone: (String) -> Unit) = copyAndOpen(onDone, routines::duplicate)

    /** A copy that keeps following the steps of this routine (ADR 0022); opens it through [onDone]. */
    fun createLinkedCopy(onDone: (String) -> Unit) = copyAndOpen(onDone, routines::createLinkedCopy)

    private fun copyAndOpen(onDone: (String) -> Unit, copy: suspend (String, String) -> Outcome<String>) {
        val current = mutableDraft.value ?: return
        if (isNew) return
        viewModelScope.launch {
            val title = current.title.trim() + " " + getString(Res.string.duplicate_suffix)
            when (val outcome = copy(routineId, title)) {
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

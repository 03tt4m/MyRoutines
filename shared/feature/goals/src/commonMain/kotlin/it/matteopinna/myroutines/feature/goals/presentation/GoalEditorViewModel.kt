package it.matteopinna.myroutines.feature.goals.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.EditTracker
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.GoalPeriod
import it.matteopinna.myroutines.feature.goals.domain.GoalRepository
import it.matteopinna.myroutines.feature.goals.domain.Levels
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.editor_error_dates
import it.matteopinna.myroutines.feature.goals.resources.editor_error_levels
import it.matteopinna.myroutines.feature.goals.resources.editor_error_parent
import it.matteopinna.myroutines.feature.goals.resources.editor_error_percent
import it.matteopinna.myroutines.feature.goals.resources.editor_error_start
import it.matteopinna.myroutines.feature.goals.resources.editor_error_target
import it.matteopinna.myroutines.feature.goals.resources.editor_error_title
import it.matteopinna.myroutines.feature.goals.resources.editor_saved
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** Creates a goal (blank id) or edits one. Kind and period are fixed after creation, so history stays comparable. */
class GoalEditorViewModel(
    private val goalId: String,
    private val repository: GoalRepository,
    clock: Clock,
    private val zones: ZoneProvider,
    private val prefill: InboxDraft? = null,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    val today: LocalDate = clock.today(zones.current())
    val isNew: Boolean get() = goalId.isBlank()
    private var stored: Goal? = null
    private val mutableForm = MutableStateFlow<GoalForm?>(null)
    val form: StateFlow<GoalForm?> = mutableForm

    /** Compound goals this one can belong to: open, on their own, not itself. */
    val parents: StateFlow<List<Goal>> =
        repository
            .observeAll(zones.current())
            .map { all ->
                val goals = all.map { it.goal }
                val inside = descendantsOf(goalId, goals)
                goals.filter {
                    it.kind == GoalKind.COMPOUND && it.id != goalId && it.id !in inside && it.state.isOpen
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val tracker = EditTracker(mutableForm, viewModelScope)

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
        mutableForm.value =
            if (isNew) {
                GoalForm(
                    title = prefill?.title.orEmpty(),
                    kind = GoalKind.TIME,
                    period = GoalPeriod.WEEK,
                    startDate = today,
                    notes = prefill?.notes.orEmpty(),
                )
            } else {
                val goal =
                    repository
                        .observeAll(zones.current())
                        .first()
                        .firstOrNull { it.goal.id == goalId }
                        ?.goal ?: return
                stored = goal
                goal.toForm()
            }
        tracker.mark(mutableForm.value)
    }

    /** True when saving will record a change of levels or deadline, so the editor asks why. */
    val changesPlan: Boolean
        get() {
            val goal = stored ?: return false
            val current = form.value ?: return false
            return current.levels() != goal.levels || current.dueDate != goal.dueDate
        }

    fun update(transform: (GoalForm) -> GoalForm) = mutableForm.update { it?.let(transform) }

    fun save(onSaved: (String) -> Unit) {
        val current = form.value ?: return
        val levels = current.levels()
        if (levels == null) {
            queue.send(UserMessage(Res.string.editor_error_target))
            return
        }
        val goal =
            Goal(
                id = goalId,
                title = current.title,
                kind = current.kind,
                levels = levels,
                startDate = current.startDate,
                period = current.period,
                dueDate = current.dueDate,
                unit = current.unit,
                notes = current.notes,
                color = current.color,
                parentId = current.parentId.takeIf { current.kind != GoalKind.COMPOUND },
                startValue = current.start(),
            )
        viewModelScope.launch {
            val outcome =
                if (isNew) {
                    repository.create(goal)
                } else {
                    val previous = stored ?: return@launch
                    val edited =
                        previous.copy(
                            title = goal.title,
                            startDate = goal.startDate,
                            dueDate = goal.dueDate,
                            unit = goal.unit,
                            notes = goal.notes,
                            color = goal.color,
                            parentId = goal.parentId,
                            startValue = goal.startValue,
                        )
                    // Check the whole goal first, so a bad level does not leave half the change saved.
                    val invalid = edited.copy(levels = levels).validate()
                    when {
                        invalid != null -> Outcome.Failure(invalid)
                        else -> saveExisting(edited, levels, current.reason)
                    }
                }
            when (outcome) {
                is Outcome.Success -> {
                    queue.send(UserMessage(Res.string.editor_saved))
                    load()
                    onSaved(outcome.value)
                }

                is Outcome.Failure -> {
                    report(outcome.error)
                }
            }
        }
    }

    private suspend fun saveExisting(edited: Goal, levels: Levels, reason: String): Outcome<String> {
        val details = repository.updateDetails(edited, reason)
        if (details is Outcome.Failure) return details
        val resized = repository.resize(goalId, levels, reason)
        if (resized is Outcome.Failure) return resized
        stored = edited.copy(levels = levels)
        return Outcome.Success(goalId)
    }

    private fun report(error: AppError) {
        val message =
            when {
                error !is AppError.Validation -> null
                error.field == "title" -> Res.string.editor_error_title
                error.field == "dueDate" -> Res.string.editor_error_dates
                error.field == "startValue" -> Res.string.editor_error_start
                error.field == "parentId" -> Res.string.editor_error_parent
                error.field == "target" && form.value?.kind == GoalKind.COMPLETION -> Res.string.editor_error_percent
                error.field == "target" -> Res.string.editor_error_target
                else -> Res.string.editor_error_levels
            }
        if (message != null) queue.send(UserMessage(message)) else queue.reportFailure(Outcome.Failure(error))
    }
}

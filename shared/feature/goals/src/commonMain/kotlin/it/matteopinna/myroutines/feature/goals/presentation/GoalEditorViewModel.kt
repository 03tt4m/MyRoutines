package it.matteopinna.myroutines.feature.goals.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.today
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
import it.matteopinna.myroutines.feature.goals.resources.editor_error_percent
import it.matteopinna.myroutines.feature.goals.resources.editor_error_target
import it.matteopinna.myroutines.feature.goals.resources.editor_error_title
import it.matteopinna.myroutines.feature.goals.resources.editor_saved
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.math.roundToInt
import kotlin.time.Clock

private const val MINUTES_PER_HOUR = 60.0

/** The editor's fields. Levels stay text while typing; time goals are typed in hours, stored in minutes. */
data class GoalForm(
    val title: String,
    val kind: GoalKind,
    val period: GoalPeriod,
    val startDate: LocalDate,
    val dueDate: LocalDate? = null,
    val unit: String = "",
    val minimum: String = "",
    val target: String = "",
    val ideal: String = "",
    val color: Int = 0,
    val notes: String = "",
    val reason: String = "",
) {
    fun levels(): Levels? {
        val target = parseLevel(target) ?: return null
        return Levels(parseLevel(minimum), target, parseLevel(ideal))
    }

    /** Time levels are typed in hours and kept in whole minutes, so editing never drifts by rounding. */
    private fun parseLevel(text: String): Double? =
        parseNumber(text)?.let { if (kind == GoalKind.TIME) (it * MINUTES_PER_HOUR).roundToInt().toDouble() else it }
}

/** Creates a goal (blank id) or edits one. Kind and period are fixed after creation, so history stays comparable. */
class GoalEditorViewModel(
    private val goalId: String,
    private val repository: GoalRepository,
    clock: Clock,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages
    val today: LocalDate = clock.today()
    val isNew: Boolean get() = goalId.isBlank()
    private var stored: Goal? = null
    private val mutableForm = MutableStateFlow<GoalForm?>(null)
    val form: StateFlow<GoalForm?> = mutableForm

    init {
        viewModelScope.launch {
            mutableForm.value =
                if (isNew) {
                    GoalForm(title = "", kind = GoalKind.TIME, period = GoalPeriod.WEEK, startDate = today)
                } else {
                    val goal =
                        repository
                            .observeAll(TimeZone.currentSystemDefault())
                            .first()
                            .firstOrNull { it.goal.id == goalId }
                            ?.goal ?: return@launch
                    stored = goal
                    goal.toForm()
                }
        }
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
                error.field == "target" && form.value?.kind == GoalKind.COMPLETION -> Res.string.editor_error_percent
                error.field == "target" -> Res.string.editor_error_target
                else -> Res.string.editor_error_levels
            }
        if (message != null) queue.send(UserMessage(message)) else queue.reportFailure(Outcome.Failure(error))
    }
}

private fun Goal.toForm(): GoalForm {
    fun text(value: Double?): String =
        value?.let { formatNumber(if (kind == GoalKind.TIME) it / MINUTES_PER_HOUR else it, decimals = 2) }.orEmpty()
    return GoalForm(
        title = title,
        kind = kind,
        period = period,
        startDate = startDate,
        dueDate = dueDate,
        unit = unit,
        minimum = text(levels.minimum),
        target = text(levels.target),
        ideal = text(levels.ideal),
        color = color,
        notes = notes,
    )
}

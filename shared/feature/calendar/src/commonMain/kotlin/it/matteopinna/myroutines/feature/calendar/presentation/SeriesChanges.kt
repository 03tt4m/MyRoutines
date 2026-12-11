package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.task.SeriesReach
import it.matteopinna.myroutines.core.task.TaskSeries
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EditScope
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEvent
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.QuickTasks
import it.matteopinna.myroutines.feature.calendar.domain.TaskShape
import it.matteopinna.myroutines.feature.calendar.domain.asSeriesEdit
import it.matteopinna.myroutines.feature.calendar.domain.onOccurrence
import it.matteopinna.myroutines.feature.calendar.domain.seriesEditScopes
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.google_series_mixed
import it.matteopinna.myroutines.feature.calendar.resources.quick_saved
import it.matteopinna.myroutines.feature.calendar.resources.scope_edit_title
import it.matteopinna.myroutines.feature.calendar.resources.scope_task_title
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** The question on screen: which occurrences take the change. */
internal class ScopeQuestion(
    val task: Boolean,
    val scopes: List<EditScope>,
    val onScope: (EditScope) -> Unit,
)

/**
 * Writes a change to something that repeats, after asking which occurrences take it: from the quick card, a
 * drag or a resize. Closing the question leaves everything as it was.
 */
internal class SeriesChanges(
    private val events: EventRepository,
    private val google: GoogleEventRepository,
    private val tasks: QuickTasks?,
    private val series: TaskSeries?,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    private val pending = MutableStateFlow<ScopeQuestion?>(null)
    val question: StateFlow<ScopeQuestion?> = pending

    fun dismiss() {
        pending.value = null
    }

    /** [change] of the occurrence on [day] of a series of the app. */
    fun event(master: CalendarEvent, day: LocalDate, change: (CalendarEvent) -> CalendarEvent) {
        val original = master.onOccurrence(day)
        val edited = change(original)
        if (edited == original) return
        ask(task = false, EditScope.entries) { reach ->
            val wanted = if (reach == EditScope.THIS) edited else edited.asSeriesEdit(original)
            events.saveOccurrence(master.id, day, wanted, reach)
        }
    }

    /** A change to an occurrence of a Google series; [id] is the event's local id. */
    fun google(id: String, before: GoogleEvent, edited: CalendarEvent) {
        if (edited == before.event) return
        val scopes = seriesEditScopes(before.event, edited, ruleKnown = before.seriesRecurrence != null)
        ask(task = false, scopes) { reach -> google.saveChange(id, edited, before.event, reach, calendarId = null) }
    }

    /**
     * Asks and writes when the task [id] repeats and [shape] changes what its series carries; false when the
     * caller has only to save it. A change of day alone stays with its occurrence.
     */
    suspend fun task(id: String, shape: TaskShape): Boolean {
        val tasks = tasks ?: return false
        val series = series ?: return false
        val before = tasks.load(id) ?: return false
        if (before.copy(day = shape.day) == shape || series.snapshot(id) == null) return false
        ask(task = true, EditScope.entries) { reach ->
            val snapshot = series.snapshot(id)
            val saved = tasks.save(id, shape)
            if (saved is Outcome.Success && snapshot != null) {
                series.applyEdit(id, snapshot, reach.toReach())
            } else {
                saved
            }
        }
        return true
    }

    private fun ask(task: Boolean, scopes: List<EditScope>, write: suspend (EditScope) -> Outcome<*>) {
        pending.value =
            ScopeQuestion(task, scopes) { reach ->
                dismiss()
                scope.launch {
                    val outcome = write(reach)
                    if (outcome is Outcome.Success) {
                        queue.send(UserMessage(Res.string.quick_saved))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }
            }
    }

    private fun EditScope.toReach(): SeriesReach =
        when (this) {
            EditScope.THIS -> SeriesReach.THIS
            EditScope.FOLLOWING -> SeriesReach.FOLLOWING
            EditScope.ALL -> SeriesReach.ALL
        }
}

@Composable
internal fun SeriesQuestion(changes: SeriesChanges) {
    val question by changes.question.collectAsStateWithLifecycle()
    val shown = question ?: return
    ScopeDialog(
        title = stringResource(if (shown.task) Res.string.scope_task_title else Res.string.scope_edit_title),
        onDismiss = changes::dismiss,
        scopes = shown.scopes,
        noChoice = stringResource(Res.string.google_series_mixed),
        onScope = shown.onScope,
    )
}
